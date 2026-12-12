package ma.emsi.tbiblmakina.intervention.order;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderAccess.AdditionAccess;
import ma.emsi.tbiblmakina.attachment.Attachment;
import ma.emsi.tbiblmakina.attachment.AttachmentKind;
import ma.emsi.tbiblmakina.attachment.AttachmentRepository;
import ma.emsi.tbiblmakina.attachment.AttachmentUploadService;
import ma.emsi.tbiblmakina.attachment.AttachmentUploadService.AttachmentResponse;
import ma.emsi.tbiblmakina.attachment.AttachmentUploadService.SignedUrl;
import ma.emsi.tbiblmakina.attachment.AttachmentUploadService.Upload;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.failurecode.FailureCodeService;
import ma.emsi.tbiblmakina.failurecode.FailureCodeType;
import ma.emsi.tbiblmakina.intervention.EquipmentStatusUpdater;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.DowntimeRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.LaborEntryRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.LockoutResponse;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.ReportRequest;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.WorkOrderDetail;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.sync.ConflictKind;
import ma.emsi.tbiblmakina.sync.ConflictResolver;
import ma.emsi.tbiblmakina.sync.MobileClient;
import ma.emsi.tbiblmakina.sync.SyncConflictRecorder;
import ma.emsi.tbiblmakina.sync.SyncConflictRecorder.Draft;
import ma.emsi.tbiblmakina.user.User;
import ma.emsi.tbiblmakina.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Exécution d'un OT par le technicien (EF-15, EF-16, EI-07) : rapport, temps passés, photos
 * avant/après, signature, consignation, correction des horodatages d'arrêt.
 * Pièces, photos et temps sont en ajout seul (§7.1).
 */
@Service
@RequiredArgsConstructor
public class WorkOrderExecutionService {

    private static final Set<WorkOrderStatus> REPORTABLE =
            EnumSet.of(WorkOrderStatus.IN_PROGRESS, WorkOrderStatus.WAITING_PARTS, WorkOrderStatus.DONE);
    private static final Set<WorkOrderStatus> BEFORE_START = EnumSet.of(WorkOrderStatus.NEW, WorkOrderStatus.PLANNED);
    private static final Set<AttachmentKind> WORK_ORDER_KINDS = EnumSet.of(AttachmentKind.PHOTO_BEFORE,
            AttachmentKind.PHOTO_AFTER, AttachmentKind.SIGNATURE, AttachmentKind.LOTO_PROOF);

    private final WorkOrderService workOrderService;
    private final WorkOrderAccess access;
    private final WorkOrderMapper mapper;
    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderLaborRepository laborRepository;
    private final WorkOrderLockoutStepRepository lockoutStepRepository;
    private final WorkOrderAssignmentRepository assignmentRepository;
    private final AttachmentRepository attachmentRepository;
    private final AttachmentUploadService uploadService;
    private final FailureCodeService failureCodeService;
    private final EquipmentStatusUpdater equipmentStatus;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final SyncConflictRecorder conflicts;
    private final Clock clock;

    // ---- Rapport (EF-15, EF-18) ----

    @Transactional
    public WorkOrderDetail report(UUID id, ReportRequest r) {
        WorkOrder wo = executable(id);
        if (r.base() != null) {
            mergeReport(wo, r);
            auditService.record("WorkOrder", id, AuditAction.UPDATE, Map.of("report", "merged"));
            workOrderRepository.flush();
            return mapper.detail(wo);
        }
        ApiException.checkVersion(r.version(), wo.getVersion());
        requireStatus(wo, REPORTABLE, "The report can be written once the work has started");
        wo.setSymptomCodeId(code(r.symptomCodeId(), FailureCodeType.SYMPTOM));
        wo.setCauseCodeId(code(r.causeCodeId(), FailureCodeType.CAUSE));
        wo.setRemedyCodeId(code(r.remedyCodeId(), FailureCodeType.REMEDY));
        wo.setActionReport(WorkOrderService.blankToNull(r.actionReport()));
        auditService.record("WorkOrder", id, AuditAction.UPDATE, Map.of("report", "updated"));
        workOrderRepository.flush();
        return mapper.detail(wo);
    }

    /** Fusion champ par champ du rapport saisi hors ligne (§7.1, ADR 0015). */
    private void mergeReport(WorkOrder wo, ReportRequest r) {
        var b = r.base();
        boolean editable = REPORTABLE.contains(wo.getStatus());
        UUID op = r.operationId();
        merge(wo, op, editable, "symptomCodeId", b.symptomCodeId(), r.symptomCodeId(), wo.getSymptomCodeId(),
                v -> wo.setSymptomCodeId(code(v, FailureCodeType.SYMPTOM)));
        merge(wo, op, editable, "causeCodeId", b.causeCodeId(), r.causeCodeId(), wo.getCauseCodeId(),
                v -> wo.setCauseCodeId(code(v, FailureCodeType.CAUSE)));
        merge(wo, op, editable, "remedyCodeId", b.remedyCodeId(), r.remedyCodeId(), wo.getRemedyCodeId(),
                v -> wo.setRemedyCodeId(code(v, FailureCodeType.REMEDY)));
        merge(wo, op, editable, "actionReport", WorkOrderService.blankToNull(b.actionReport()),
                WorkOrderService.blankToNull(r.actionReport()), wo.getActionReport(), wo::setActionReport);
    }

    private <T> void merge(WorkOrder wo, UUID operationId, boolean editable, String field, T base, T mobile, T server,
            Consumer<T> apply) {
        switch (ConflictResolver.mergeField(base, mobile, server)) {
            case APPLY -> {
                if (editable) {
                    apply.accept(mobile);
                } else {
                    conflicts.record(wo, Draft.field(null, operationId, ConflictKind.LATE_UPDATE, field, base, mobile,
                            server));
                }
            }
            case CONFLICT -> conflicts.record(wo, Draft.field(null, operationId,
                    editable ? ConflictKind.FIELD : ConflictKind.LATE_UPDATE, field, base, mobile, server));
            default -> {
                // Champ non modifié par le mobile, ou déjà à la même valeur.
            }
        }
    }

    /** Décision « appliquer la saisie du mobile » sur un champ du rapport (responsable, ADR 0015). */
    @Transactional
    public void applyReportField(WorkOrder wo, String field, String value) {
        switch (field) {
            case "symptomCodeId" -> wo.setSymptomCodeId(code(uuid(value), FailureCodeType.SYMPTOM));
            case "causeCodeId" -> wo.setCauseCodeId(code(uuid(value), FailureCodeType.CAUSE));
            case "remedyCodeId" -> wo.setRemedyCodeId(code(uuid(value), FailureCodeType.REMEDY));
            case "actionReport" -> wo.setActionReport(WorkOrderService.blankToNull(value));
            default -> throw ApiException.conflict(ErrorCodes.CONFLICT_NOT_RESOLVABLE, "Unknown report field " + field);
        }
        workOrderRepository.flush();
    }

    /** Décision « garder le bureau » sur un ajout tardif : le temps ou la photo est retiré (suppression logique). */
    @Transactional
    public void discardLateAddition(String entity, UUID entityId) {
        Instant now = clock.instant();
        switch (entity) {
            case "LABOR" -> laborRepository.findById(entityId).ifPresent(l -> l.markDeleted(now));
            case "ATTACHMENT" -> attachmentRepository.findById(entityId).ifPresent(a -> a.markDeleted(now));
            case "STOCK_MOVEMENT" -> {
                // Une pièce sortie est un fait physique : le stock, recalculé à partir des mouvements, en tient
                // déjà compte. « Garder le bureau » ne l'efface pas ; un retour en magasin la corrige au besoin.
            }
            default -> throw ApiException.conflict(ErrorCodes.CONFLICT_NOT_RESOLVABLE, "Unknown addition " + entity);
        }
    }

    private static UUID uuid(String value) {
        return value == null || value.isBlank() ? null : UUID.fromString(value);
    }

    /**
     * Ajout seul (§7.1) : un temps ou une photo du mobile arrivé après la clôture ou l'annulation est conservé, et
     * signalé au responsable, au lieu d'être refusé (rien n'est perdu).
     */
    private static boolean lateMobileAddition(WorkOrder wo) {
        return MobileClient.isMobile() && WorkOrderStateMachine.isTerminal(wo.getStatus());
    }

    // ---- Temps passés (EF-15, EF-16) ----

    /** Démarre le chronomètre du technicien connecté (il doit être affecté à l'OT). */
    @Transactional
    public WorkOrderDetail startLabor(UUID id, String notes) {
        WorkOrder wo = executable(id);
        UUID me = CurrentUser.requireId();
        requireAssignee(wo, me);
        requireStatus(wo, EnumSet.of(WorkOrderStatus.IN_PROGRESS), "Start the work order before the timer");
        if (laborRepository.findFirstByWorkOrderIdAndTechnicianIdAndFinishedAtIsNull(id, me).isPresent()) {
            throw ApiException.conflict(ErrorCodes.LABOR_ALREADY_RUNNING, "Your timer is already running");
        }
        laborRepository.save(new WorkOrderLabor(id, me, clock.instant(), null, rateOf(me),
                WorkOrderService.blankToNull(notes)));
        laborRepository.flush();
        return mapper.detail(wo);
    }

    @Transactional
    public WorkOrderDetail stopLabor(UUID id) {
        WorkOrder wo = executable(id);
        UUID me = CurrentUser.requireId();
        WorkOrderLabor labor = laborRepository.findFirstByWorkOrderIdAndTechnicianIdAndFinishedAtIsNull(id, me)
                .orElseThrow(() -> ApiException.conflict(ErrorCodes.LABOR_NOT_RUNNING, "No running timer"));
        Instant now = clock.instant();
        if (!now.isAfter(labor.getStartedAt())) {
            throw WorkOrderService.invalidTime("The timer has just started");
        }
        labor.stop(now);
        laborRepository.flush();
        return mapper.detail(wo);
    }

    /**
     * Saisie a posteriori d'un temps (idempotente si {@code id} est fourni). Un technicien saisit ses
     * propres temps ; le responsable peut saisir pour un technicien affecté.
     */
    @Transactional
    public WorkOrderDetail addLabor(UUID id, LaborEntryRequest r) {
        AdditionAccess a = access.forAddition(id, r.occurredAt() != null ? r.occurredAt() : r.finishedAt());
        WorkOrder wo = a.workOrder();
        if (!a.removed()) {
            workOrderService.requireExecute(wo);
        }
        if (r.id() != null && laborRepository.existsById(r.id())) {
            return mapper.detail(wo);
        }
        UUID me = CurrentUser.requireId();
        UUID technician = r.technicianId() == null ? me : r.technicianId();
        if (a.removed()) {
            if (!technician.equals(me)) {
                throw ApiException.notFound("WorkOrder", id);
            }
        } else {
            if (!technician.equals(me)) {
                workOrderService.requireManage(wo);
            }
            requireAssignee(wo, technician);
        }
        boolean late = a.removed() || lateMobileAddition(wo);
        if (!late) {
            requireStatus(wo, REPORTABLE, "Time can be recorded once the work has started");
        }
        if (!r.finishedAt().isAfter(r.startedAt())
                || r.finishedAt().isAfter(clock.instant().plus(WorkOrderService.CLOCK_SKEW))) {
            throw WorkOrderService.invalidTime("finishedAt must be after startedAt and not in the future");
        }
        WorkOrderLabor labor = new WorkOrderLabor(id, technician, r.startedAt(), r.finishedAt(), rateOf(technician),
                WorkOrderService.blankToNull(r.notes()));
        if (r.id() != null) {
            labor.assignId(r.id());
        }
        laborRepository.saveAndFlush(labor);
        if (late) {
            conflicts.record(wo, new Draft(null, labor.getId(), ConflictKind.LATE_ADDITION, null, null, null,
                    lateReason(wo, a), mapOf("entity", "LABOR", "id", labor.getId().toString(),
                            "startedAt", r.startedAt().toString(), "finishedAt", r.finishedAt().toString(),
                            "removedAt", a.removed() ? a.removedAt().toString() : null)));
        }
        return mapper.detail(wo);
    }

    /** Valeur « serveur » d'un ajout tardif : technicien retiré de l'OT, ou statut final de l'OT. */
    static Object lateReason(WorkOrder wo, AdditionAccess a) {
        return a.removed() ? REMOVED_FROM_WORK_ORDER : wo.getStatus();
    }

    /** Raison d'un ajout tardif fait par un technicien retiré de l'OT depuis (ADR 0015). */
    public static final String REMOVED_FROM_WORK_ORDER = "REMOVED_FROM_WORK_ORDER";

    // ---- Photos, signature, preuve de consignation (EF-15, EI-07) ----

    @Transactional
    public Upload upload(UUID id, MultipartFile file, AttachmentKind kind, UUID clientId) {
        return upload(id, file, kind, clientId, null);
    }

    /** {@code occurredAt} : heure de la prise de vue sur le téléphone (technicien retiré depuis, ADR 0015). */
    @Transactional
    public Upload upload(UUID id, MultipartFile file, AttachmentKind kind, UUID clientId, Instant occurredAt) {
        AdditionAccess a = access.forAddition(id, occurredAt);
        WorkOrder wo = a.workOrder();
        if (!a.removed()) {
            workOrderService.requireExecute(wo);
        }
        if (!WORK_ORDER_KINDS.contains(kind)) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "Allowed kinds: " + WORK_ORDER_KINDS);
        }
        // Rejeu de la file du mobile : répondu avant le contrôle de statut (l'OT a pu être terminé depuis).
        Optional<Attachment> replayed = uploadService.replay(clientId, file, kind, null, id);
        if (replayed.isPresent()) {
            return new Upload(AttachmentResponse.from(replayed.get()), true);
        }
        boolean late = a.removed() || lateMobileAddition(wo);
        if (!late) {
            WorkOrderService.requireEditable(wo);
        }
        Attachment attachment = uploadService.storeForWorkOrder(id, file, kind, clientId);
        auditService.record("WorkOrder", id, AuditAction.UPDATE,
                Map.of("attachment", attachment.getId(), "kind", kind));
        if (late) {
            conflicts.record(wo, new Draft(null, attachment.getId(), ConflictKind.LATE_ADDITION, null, null, null,
                    lateReason(wo, a), mapOf("entity", "ATTACHMENT", "id", attachment.getId().toString(),
                            "kind", kind.name(), "removedAt", a.removed() ? a.removedAt().toString() : null)));
        }
        return new Upload(AttachmentResponse.from(attachment), false);
    }

    @Transactional(readOnly = true)
    public List<AttachmentResponse> attachments(UUID id) {
        access.readable(id);
        return attachmentRepository.findByWorkOrderIdOrderByCreatedAtAsc(id).stream()
                .map(AttachmentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public SignedUrl attachmentUrl(UUID id, UUID attachmentId) {
        access.readable(id);
        Attachment attachment = attachmentRepository.findById(attachmentId)
                .filter(a -> id.equals(a.getWorkOrderId()))
                .orElseThrow(() -> ApiException.notFound("Attachment", attachmentId));
        return uploadService.signedUrl(attachment);
    }

    // ---- Consignation (EI-07) ----

    /** État de la consignation ; copie la check-list si la consignation vient de devenir obligatoire. */
    @Transactional
    public LockoutResponse lockout(UUID id) {
        WorkOrder wo = access.readable(id);
        if (!WorkOrderStateMachine.isTerminal(wo.getStatus())) {
            workOrderService.ensureLockout(wo);
            lockoutStepRepository.flush();
        }
        return mapper.lockout(wo);
    }

    @Transactional
    public LockoutResponse checkStep(UUID id, UUID stepId, boolean checked) {
        WorkOrder wo = executable(id);
        requireStatus(wo, BEFORE_START, "The lockout is done before starting the work");
        if (wo.isLockoutCompleted()) {
            throw ApiException.conflict(ErrorCodes.WORK_ORDER_NOT_EDITABLE, "The lockout is already completed");
        }
        WorkOrderLockoutStep step = lockoutStepRepository.findByIdAndWorkOrderId(stepId, id)
                .orElseThrow(() -> ApiException.notFound("LockoutStep", stepId));
        if (checked) {
            step.check(CurrentUser.requireId(), clock.instant());
        } else {
            step.uncheck();
        }
        lockoutStepRepository.flush();
        return mapper.lockout(wo);
    }

    /** Consignation terminée : toutes les étapes cochées et au moins une photo de preuve. */
    @Transactional
    public LockoutResponse completeLockout(UUID id) {
        WorkOrder wo = executable(id);
        requireStatus(wo, BEFORE_START, "The lockout is done before starting the work");
        workOrderService.ensureLockout(wo);
        lockoutStepRepository.flush();
        if (!wo.isLotoRequired() || wo.isLockoutCompleted()) {
            return mapper.lockout(wo);
        }
        List<WorkOrderLockoutStep> steps = lockoutStepRepository.findByWorkOrderIdOrderByPositionAsc(id);
        long unchecked = steps.stream().filter(s -> !s.isChecked()).count();
        boolean proof = attachmentRepository.existsByWorkOrderIdAndKind(id, AttachmentKind.LOTO_PROOF);
        if (unchecked > 0 || !proof) {
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("uncheckedSteps", unchecked);
            details.put("proofPhoto", proof);
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.LOCKOUT_INCOMPLETE,
                    "Check every step and add a proof photo", details);
        }
        wo.completeLockout(CurrentUser.requireId(), clock.instant());
        auditService.record("WorkOrder", id, AuditAction.UPDATE, Map.of("lockout", "completed"));
        workOrderRepository.flush();
        return mapper.lockout(wo);
    }

    // ---- Horodatages d'arrêt (EF-16, ADR 0009) ----

    /**
     * Correction du début ou de la fin d'arrêt jusqu'à la clôture. La fin (remise en marche) n'est
     * acceptée qu'une fois l'OT terminé (DONE).
     */
    @Transactional
    public WorkOrderDetail downtime(UUID id, DowntimeRequest r) {
        WorkOrder wo = executable(id);
        ApiException.checkVersion(r.version(), wo.getVersion());
        WorkOrderService.requireEditable(wo);
        Instant now = clock.instant().plus(WorkOrderService.CLOCK_SKEW);
        if (r.downtimeEnd() != null) {
            if (wo.getStatus() != WorkOrderStatus.DONE) {
                throw WorkOrderService.invalidTime("The restart time is set when the work order is DONE");
            }
            if (r.downtimeStart() == null || r.downtimeEnd().isBefore(r.downtimeStart()) || r.downtimeEnd().isAfter(now)) {
                throw WorkOrderService.invalidTime("downtimeEnd must be after downtimeStart and not in the future");
            }
        }
        if (r.downtimeStart() != null && r.downtimeStart().isAfter(now)) {
            throw WorkOrderService.invalidTime("downtimeStart is in the future");
        }
        if (wo.getStatus() == WorkOrderStatus.DONE && r.downtimeStart() != null && r.downtimeEnd() == null) {
            throw WorkOrderService.invalidTime("A DONE work order needs the restart time of the machine");
        }
        wo.setDowntimeStart(r.downtimeStart());
        wo.setDowntimeEnd(r.downtimeStart() == null ? null : r.downtimeEnd());
        auditService.record("WorkOrder", id, AuditAction.UPDATE,
                mapOf("downtimeStart", wo.getDowntimeStart(), "downtimeEnd", wo.getDowntimeEnd()));
        workOrderRepository.flush();
        if (wo.hasOpenDowntime()) {
            equipmentStatus.markDown(wo.getEquipment().getId());
        } else {
            equipmentStatus.restoreIfNoOpenStoppage(wo.getEquipment().getId());
        }
        return mapper.detail(wo);
    }

    // ---- Utilitaires ----

    private WorkOrder executable(UUID id) {
        WorkOrder wo = access.readable(id);
        workOrderService.requireExecute(wo);
        return wo;
    }

    private void requireAssignee(WorkOrder wo, UUID technicianId) {
        if (!assignmentRepository.existsByWorkOrderIdAndTechnicianId(wo.getId(), technicianId)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.INVALID_ASSIGNEE,
                    "The technician is not assigned to this work order", Map.of("technicianId", technicianId));
        }
    }

    private static void requireStatus(WorkOrder wo, Set<WorkOrderStatus> allowed, String message) {
        if (!allowed.contains(wo.getStatus())) {
            throw ApiException.conflict(ErrorCodes.WORK_ORDER_NOT_EDITABLE, message);
        }
    }

    private UUID code(UUID id, FailureCodeType type) {
        return id == null ? null : failureCodeService.require(id, type).getId();
    }

    private java.math.BigDecimal rateOf(UUID userId) {
        return userRepository.findById(userId).map(User::getHourlyRate).orElse(null);
    }

    private static Map<String, Object> mapOf(String k1, Object v1, String k2, Object v2) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(k1, v1);
        map.put(k2, v2);
        return map;
    }

    private static Map<String, Object> mapOf(Object... kv) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            if (kv[i] != null && kv[i + 1] != null) {
                map.put((String) kv[i], kv[i + 1]);
            }
        }
        return map;
    }
}

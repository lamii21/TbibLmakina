package ma.emsi.tbiblmakina.intervention.order;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.attachment.Attachment;
import ma.emsi.tbiblmakina.attachment.AttachmentKind;
import ma.emsi.tbiblmakina.attachment.AttachmentRepository;
import ma.emsi.tbiblmakina.attachment.AttachmentUploadService;
import ma.emsi.tbiblmakina.attachment.AttachmentUploadService.AttachmentResponse;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.intervention.Priority;
import ma.emsi.tbiblmakina.intervention.UserDirectory;
import ma.emsi.tbiblmakina.intervention.UserDirectory.PersonRef;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestDtos.WorkRequestCreateRequest;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestDtos.WorkRequestResponse;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestService;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestSource;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.sync.ConflictKind;
import ma.emsi.tbiblmakina.sync.ConflictResolver;
import ma.emsi.tbiblmakina.sync.SyncConflictRecorder;
import ma.emsi.tbiblmakina.sync.SyncConflictRecorder.Draft;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Saisie de la gamme opératoire d'un OT (EF-23) : cases à cocher, valeurs mesurées (hors seuil
 * signalées), photos obligatoires, DI depuis une étape (ADR 0011). Droits : ceux de l'exécution
 * de l'OT (un technicien ne saisit que sur ses OT, {@link WorkOrderAccess}).
 */
@Service
@RequiredArgsConstructor
public class WorkOrderTaskService {

    /** La gamme se remplit pendant l'intervention. */
    static final Set<WorkOrderStatus> EDITABLE = EnumSet.of(WorkOrderStatus.IN_PROGRESS, WorkOrderStatus.WAITING_PARTS);

    private final WorkOrderTaskRepository taskRepository;
    private final WorkOrderService workOrderService;
    private final WorkOrderAccess access;
    private final AttachmentRepository attachmentRepository;
    private final AttachmentUploadService uploadService;
    private final WorkRequestService workRequestService;
    private final UserDirectory userDirectory;
    private final AuditService auditService;
    private final NamedParameterJdbcTemplate jdbc;
    private final SyncConflictRecorder conflicts;
    private final Clock clock;

    /**
     * Saisie d'une étape (corps complet, version lue). Selon le type : {@code checked} (CHECK),
     * {@code measuredValue} (MEASURE, nulle = effacée). La photo d'une étape PHOTO s'envoie à part.
     */
    /**
     * Saisie d'une étape. Avec {@code base} (valeurs lues par le mobile avant sa saisie hors ligne, ADR 0015), la
     * fusion se fait champ par champ au lieu du verrouillage optimiste.
     */
    public record TaskUpdateRequest(Boolean checked, BigDecimal measuredValue, @Size(max = 2000) String comment,
            @NotNull Long version, TaskBase base, UUID operationId) {

        public TaskUpdateRequest(Boolean checked, BigDecimal measuredValue, String comment, Long version) {
            this(checked, measuredValue, comment, version, null, null);
        }
    }

    /** Valeurs de l'étape lues par le mobile avant sa saisie hors ligne. */
    public record TaskBase(Boolean checked, BigDecimal measuredValue, String comment) {
    }

    /** DI depuis une étape : description et urgence ; source WEB ou MOBILE. */
    public record TaskWorkRequestRequest(UUID id, @Size(max = 2000) String description, Priority urgency,
            boolean equipmentStopped, WorkRequestSource source) {
    }

    public record WorkRequestRef(UUID id, String number) {
    }

    public record TaskResponse(UUID id, int position, TaskType type, String label, String unit, BigDecimal minValue,
            BigDecimal maxValue, BigDecimal measuredValue, boolean outOfRange, boolean done, PersonRef doneBy,
            Instant doneAt, String comment, AttachmentResponse photo, WorkRequestRef workRequest, Long version) {
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> list(UUID workOrderId) {
        access.readable(workOrderId);
        return responses(taskRepository.findByWorkOrderIdOrderByPositionAsc(workOrderId));
    }

    @Transactional
    public TaskResponse update(UUID workOrderId, UUID taskId, TaskUpdateRequest r) {
        if (r.base() != null) {
            return merge(workOrderId, taskId, r);
        }
        WorkOrderTask task = editableTask(workOrderId, taskId);
        ApiException.checkVersion(r.version(), task.getVersion());
        UUID me = CurrentUser.requireId();
        Instant now = clock.instant();
        switch (task.getTaskType()) {
            case CHECK -> {
                if (r.measuredValue() != null) {
                    throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "A CHECK step has no measured value");
                }
                if (r.checked() != null) {
                    task.check(r.checked(), me, now);
                }
            }
            case MEASURE -> {
                if (r.checked() != null) {
                    throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED,
                            "A MEASURE step is done when its value is entered");
                }
                task.measure(r.measuredValue(), me, now);
            }
            case PHOTO -> {
                if (r.checked() != null || r.measuredValue() != null) {
                    throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED,
                            "A PHOTO step is done when its photo is sent");
                }
            }
        }
        task.setComment(WorkOrderService.blankToNull(r.comment()));
        taskRepository.flush();
        auditService.record("WorkOrder", workOrderId, AuditAction.UPDATE, Map.of("task", taskId,
                "done", task.isDone(), "outOfRange", task.isOutOfRange()));
        return responses(List.of(task)).get(0);
    }

    /** Fusion champ par champ d'une étape saisie hors ligne (§7.1, ADR 0015). */
    private TaskResponse merge(UUID workOrderId, UUID taskId, TaskUpdateRequest r) {
        WorkOrder wo = access.readable(workOrderId);
        workOrderService.requireExecute(wo);
        WorkOrderTask task = taskRepository.findByIdAndWorkOrderId(taskId, workOrderId)
                .orElseThrow(() -> ApiException.notFound("WorkOrderTask", taskId));
        validateShape(task, r);
        boolean editable = EDITABLE.contains(wo.getStatus());
        UUID me = CurrentUser.requireId();
        Instant now = clock.instant();
        TaskBase b = r.base();
        switch (task.getTaskType()) {
            case CHECK -> {
                if (r.checked() != null) {
                    merge(wo, task, r.operationId(), editable, "checked", b.checked() == null ? Boolean.FALSE : b.checked(),
                            r.checked(), task.isDone(), v -> task.check(v, me, now));
                }
            }
            case MEASURE -> merge(wo, task, r.operationId(), editable, "measuredValue", b.measuredValue(),
                    r.measuredValue(), task.getMeasuredValue(), v -> task.measure(v, me, now));
            case PHOTO -> {
                // La photo arrive par son propre envoi (ajout seul).
            }
        }
        merge(wo, task, r.operationId(), editable, "comment", WorkOrderService.blankToNull(b.comment()),
                WorkOrderService.blankToNull(r.comment()), task.getComment(), task::setComment);
        taskRepository.flush();
        auditService.record("WorkOrder", workOrderId, AuditAction.UPDATE, Map.of("task", taskId, "merged", true));
        return responses(List.of(task)).get(0);
    }

    private <T> void merge(WorkOrder wo, WorkOrderTask task, UUID operationId, boolean editable, String field, T base,
            T mobile, T server, java.util.function.Consumer<T> apply) {
        switch (ConflictResolver.mergeField(base, mobile, server)) {
            case APPLY -> {
                if (editable) {
                    apply.accept(mobile);
                } else {
                    conflicts.record(wo, Draft.field(task.getId(), operationId, ConflictKind.LATE_UPDATE, field, base,
                            mobile, server));
                }
            }
            case CONFLICT -> conflicts.record(wo, Draft.field(task.getId(), operationId,
                    editable ? ConflictKind.FIELD : ConflictKind.LATE_UPDATE, field, base, mobile, server));
            default -> {
                // Champ non modifié par le mobile, ou déjà à la même valeur.
            }
        }
    }

    private static void validateShape(WorkOrderTask task, TaskUpdateRequest r) {
        switch (task.getTaskType()) {
            case CHECK -> {
                if (r.measuredValue() != null) {
                    throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "A CHECK step has no measured value");
                }
            }
            case MEASURE -> {
                if (r.checked() != null) {
                    throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED,
                            "A MEASURE step is done when its value is entered");
                }
            }
            case PHOTO -> {
                if (r.checked() != null || r.measuredValue() != null) {
                    throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED,
                            "A PHOTO step is done when its photo is sent");
                }
            }
        }
    }

    /** Décision « appliquer la saisie du mobile » sur un champ d'étape (responsable, ADR 0015). */
    @Transactional
    public void applyTaskField(UUID workOrderId, UUID taskId, String field, String value) {
        WorkOrderTask task = taskRepository.findByIdAndWorkOrderId(taskId, workOrderId)
                .orElseThrow(() -> ApiException.notFound("WorkOrderTask", taskId));
        UUID me = CurrentUser.requireId();
        Instant now = clock.instant();
        switch (field) {
            case "checked" -> task.check(Boolean.parseBoolean(value), me, now);
            case "measuredValue" -> task.measure(value == null ? null : new BigDecimal(value), me, now);
            case "comment" -> task.setComment(WorkOrderService.blankToNull(value));
            default -> throw ApiException.conflict(ErrorCodes.CONFLICT_NOT_RESOLVABLE, "Unknown step field " + field);
        }
        taskRepository.flush();
    }

    /** Photo d'une étape PHOTO (ajout seul : une nouvelle photo remplace la référence, l'ancienne reste). */
    @Transactional
    public TaskResponse photo(UUID workOrderId, UUID taskId, MultipartFile file, UUID clientId) {
        // Rejeu de la file du mobile (ADR 0014) : la photo est déjà rattachée à l'étape, rien ne change.
        access.readable(workOrderId);
        Optional<Attachment> replayed = uploadService.replay(clientId, file, AttachmentKind.TASK_PHOTO, null,
                workOrderId);
        if (replayed.isPresent()) {
            WorkOrderTask task = taskRepository.findByIdAndWorkOrderId(taskId, workOrderId)
                    .orElseThrow(() -> ApiException.notFound("WorkOrderTask", taskId));
            return responses(List.of(task)).get(0);
        }
        WorkOrderTask task = editableTask(workOrderId, taskId);
        if (task.getTaskType() != TaskType.PHOTO) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "Only a PHOTO step takes a photo");
        }
        Attachment attachment = uploadService.storeForWorkOrder(workOrderId, file, AttachmentKind.TASK_PHOTO,
                clientId);
        task.attachPhoto(attachment.getId(), CurrentUser.requireId(), clock.instant());
        taskRepository.flush();
        auditService.record("WorkOrder", workOrderId, AuditAction.UPDATE, Map.of("task", taskId,
                "attachment", attachment.getId()));
        return responses(List.of(task)).get(0);
    }

    /**
     * DI depuis une étape (valeur hors seuil, anomalie constatée), au plus une par étape. Le droit
     * de créer une DI est vérifié par le contrôleur ; l'OT doit être lisible par l'utilisateur.
     */
    @Transactional
    public WorkRequestResponse createWorkRequest(UUID workOrderId, UUID taskId, TaskWorkRequestRequest r) {
        WorkOrder wo = access.readable(workOrderId);
        WorkOrderTask task = taskRepository.findByIdAndWorkOrderId(taskId, workOrderId)
                .orElseThrow(() -> ApiException.notFound("WorkOrderTask", taskId));
        if (task.getWorkRequestId() != null) {
            throw ApiException.conflict(ErrorCodes.WORK_REQUEST_ALREADY_CONVERTED,
                    "A work request was already created from this step");
        }
        WorkRequestSource source = r.source() == null ? WorkRequestSource.WEB : r.source();
        if (source != WorkRequestSource.WEB && source != WorkRequestSource.MOBILE) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "source must be WEB or MOBILE");
        }
        String description = r.description() != null && !r.description().isBlank() ? r.description().trim()
                : defaultDescription(wo, task);
        WorkRequestResponse created = workRequestService.createFromSignal(new WorkRequestCreateRequest(r.id(),
                wo.getEquipment().getId(), null, description, r.urgency() == null ? Priority.HIGH : r.urgency(),
                r.equipmentStopped(), null, null, source));
        task.setWorkRequestId(created.id());
        taskRepository.flush();
        return created;
    }

    private WorkOrderTask editableTask(UUID workOrderId, UUID taskId) {
        WorkOrder wo = access.readable(workOrderId);
        workOrderService.requireExecute(wo);
        if (!EDITABLE.contains(wo.getStatus())) {
            throw ApiException.conflict(ErrorCodes.TASK_NOT_EDITABLE,
                    "The routine is filled in while the work order is in progress");
        }
        return taskRepository.findByIdAndWorkOrderId(taskId, workOrderId)
                .orElseThrow(() -> ApiException.notFound("WorkOrderTask", taskId));
    }

    private List<TaskResponse> responses(List<WorkOrderTask> tasks) {
        Map<UUID, PersonRef> people = userDirectory.resolve(tasks.stream().map(WorkOrderTask::getDoneBy).toList());
        Set<UUID> photoIds = tasks.stream().map(WorkOrderTask::getPhotoAttachmentId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<UUID, AttachmentResponse> photos = attachmentRepository.findAllById(photoIds).stream()
                .collect(Collectors.toMap(Attachment::getId, AttachmentResponse::from));
        Set<UUID> requestIds = new HashSet<>();
        tasks.forEach(t -> {
            if (t.getWorkRequestId() != null) {
                requestIds.add(t.getWorkRequestId());
            }
        });
        Map<UUID, String> numbers = new java.util.HashMap<>();
        if (!requestIds.isEmpty()) {
            jdbc.query("SELECT id, number FROM work_requests WHERE id IN (:ids)",
                    new MapSqlParameterSource("ids", requestIds),
                    rs -> {
                        numbers.put(rs.getObject("id", UUID.class), rs.getString("number"));
                    });
        }
        return tasks.stream().map(t -> new TaskResponse(t.getId(), t.getPosition(), t.getTaskType(), t.getLabel(),
                t.getUnit(), t.getMinValue(), t.getMaxValue(), t.getMeasuredValue(), t.isOutOfRange(), t.isDone(),
                UserDirectory.ref(people, t.getDoneBy()), t.getDoneAt(), t.getComment(),
                t.getPhotoAttachmentId() == null ? null : photos.get(t.getPhotoAttachmentId()),
                t.getWorkRequestId() == null ? null : new WorkRequestRef(t.getWorkRequestId(),
                        numbers.get(t.getWorkRequestId())),
                t.getVersion())).toList();
    }

    /** Description par défaut (données, pas texte d'interface) : étape, valeur et seuils. */
    private static String defaultDescription(WorkOrder wo, WorkOrderTask task) {
        StringBuilder text = new StringBuilder(wo.getNumber()).append(" — ").append(task.getLabel());
        if (task.getMeasuredValue() != null) {
            text.append(" : ").append(task.getMeasuredValue().stripTrailingZeros().toPlainString());
            if (task.getUnit() != null) {
                text.append(' ').append(task.getUnit());
            }
            if (task.getMinValue() != null || task.getMaxValue() != null) {
                text.append(" [").append(task.getMinValue() == null ? "" : task.getMinValue().stripTrailingZeros()
                        .toPlainString()).append(" ; ").append(task.getMaxValue() == null ? ""
                        : task.getMaxValue().stripTrailingZeros().toPlainString()).append(']');
            }
        }
        return text.length() <= 2000 ? text.toString() : text.substring(0, 2000);
    }
}

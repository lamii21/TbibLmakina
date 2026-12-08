package ma.emsi.tbiblmakina.intervention.request;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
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
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.common.web.Pagination;
import ma.emsi.tbiblmakina.equipment.Equipment;
import ma.emsi.tbiblmakina.equipment.EquipmentRepository;
import ma.emsi.tbiblmakina.failurecode.FailureCode;
import ma.emsi.tbiblmakina.failurecode.FailureCodeRepository;
import ma.emsi.tbiblmakina.failurecode.FailureCodeService;
import ma.emsi.tbiblmakina.failurecode.FailureCodeType;
import ma.emsi.tbiblmakina.intervention.EquipmentStatusUpdater;
import ma.emsi.tbiblmakina.intervention.InterventionNumbers;
import ma.emsi.tbiblmakina.intervention.Priority;
import ma.emsi.tbiblmakina.intervention.UserDirectory;
import ma.emsi.tbiblmakina.intervention.UserDirectory.PersonRef;
import ma.emsi.tbiblmakina.intervention.order.WorkOrder;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.EquipmentRef;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderDtos.FailureCodeRef;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderService;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderService.CreateCommand;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestDtos.ConvertRequest;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestDtos.RejectRequest;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestDtos.ReviewRequest;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestDtos.WorkOrderRef;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestDtos.WorkRequestCreateRequest;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestDtos.WorkRequestResponse;
import ma.emsi.tbiblmakina.notification.NotificationService;
import ma.emsi.tbiblmakina.notification.NotificationType;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.security.Permission;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Demandes d'intervention (EF-10 à EF-12). Un opérateur (WORK_REQUEST_READ_OWN) ne voit que les
 * siennes (règle appliquée ici, 404 sinon). Machine à l'arrêt : l'équipement passe DOWN et
 * l'heure du constat devient le début de l'arrêt (ADR 0009).
 */
@Service
@RequiredArgsConstructor
public class WorkRequestService {

    static final Set<String> SORTABLE = Set.of("createdAt", "observedAt", "urgency", "number", "status");
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "createdAt");
    static final int MAX_PHOTOS = 5;

    private final WorkRequestRepository repository;
    private final EquipmentRepository equipmentRepository;
    private final AttachmentRepository attachmentRepository;
    private final AttachmentUploadService uploadService;
    private final FailureCodeService failureCodeService;
    private final FailureCodeRepository failureCodeRepository;
    private final EquipmentStatusUpdater equipmentStatus;
    private final InterventionNumbers numbers;
    private final WorkOrderService workOrderService;
    private final NotificationService notificationService;
    private final UserDirectory userDirectory;
    private final AuditService auditService;
    private final NamedParameterJdbcTemplate jdbc;
    private final Clock clock;

    // ---- Création (EF-10) ----

    @Transactional
    public WorkRequestResponse create(WorkRequestCreateRequest r) {
        return create(r, false);
    }

    /**
     * DI issue d'un signal technique : alerte de seuil (source IOT, ADR 0011) ou étape de gamme hors
     * seuil. Mêmes règles que {@link #create(WorkRequestCreateRequest)}, la source IOT en plus.
     */
    @Transactional
    public WorkRequestResponse createFromSignal(WorkRequestCreateRequest r) {
        return create(r, true);
    }

    private WorkRequestResponse create(WorkRequestCreateRequest r, boolean allowIot) {
        UUID me = CurrentUser.requireId();
        if (r.id() != null) {
            var existing = repository.findWithEquipmentById(r.id());
            if (existing.isPresent()) {
                // Création idempotente : même id renvoyé par un client qui réessaie.
                if (!existing.get().getRequestedBy().equals(me)) {
                    throw ApiException.conflict(ErrorCodes.DATA_INTEGRITY_VIOLATION, "Id already used");
                }
                return response(existing.get());
            }
        }
        if ((r.equipmentId() == null) == (r.qrToken() == null || r.qrToken().isBlank())) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "Give either equipmentId or qrToken");
        }
        Equipment equipment = r.equipmentId() != null
                ? equipmentRepository.findWithDetailsById(r.equipmentId())
                        .orElseThrow(() -> ApiException.notFound("Equipment", r.equipmentId()))
                : equipmentRepository.findByQrToken(r.qrToken().trim())
                        .orElseThrow(() -> ApiException.notFound("Equipment", "QR"));
        Instant now = clock.instant();
        Instant observedAt = r.observedAt() == null ? now : r.observedAt();
        if (observedAt.isAfter(now.plus(WorkOrderService.CLOCK_SKEW))) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.INVALID_TIME_RANGE,
                    "observedAt is in the future");
        }
        UUID symptom = r.symptomCodeId() == null ? null
                : failureCodeService.require(r.symptomCodeId(), FailureCodeType.SYMPTOM).getId();
        WorkRequestSource source = r.source() != null ? r.source()
                : (r.qrToken() != null ? WorkRequestSource.QR : WorkRequestSource.WEB);
        if (source == WorkRequestSource.VOICE || source == WorkRequestSource.WHATSAPP
                || (source == WorkRequestSource.IOT && !allowIot)) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "Unsupported source: " + source);
        }

        WorkRequest request = new WorkRequest(numbers.nextWorkRequestNumber(), equipment, me, r.description().trim(),
                r.urgency() == null ? Priority.MEDIUM : r.urgency(), r.equipmentStopped(), observedAt, symptom, source);
        if (r.id() != null) {
            request.assignId(r.id());
        }
        repository.saveAndFlush(request);
        if (r.equipmentStopped()) {
            equipmentStatus.markDown(equipment.getId());
        }
        notificationService.notify(managersFor(equipment), NotificationType.WORK_REQUEST_CREATED, "WorkRequest",
                request.getId(), payload(request));
        auditService.record("WorkRequest", request.getId(), AuditAction.CREATE, Map.of("number", request.getNumber(),
                "equipmentId", equipment.getId(), "equipmentStopped", r.equipmentStopped()));
        return response(request);
    }

    // ---- Lecture ----

    @Transactional(readOnly = true)
    public PageResponse<WorkRequestResponse> search(Set<WorkRequestStatus> statuses, UUID equipmentId,
            Set<Priority> urgencies, String q, boolean mine, Pageable pageable) {
        Pageable page = Pagination.sanitize(pageable, SORTABLE, DEFAULT_SORT);
        UUID requestedBy = mine || !CurrentUser.has(Permission.WORK_REQUEST_READ_ALL) ? CurrentUser.requireId() : null;
        Page<WorkRequest> result = repository.findAll(
                new WorkRequestRepository.Filter(statuses, equipmentId, urgencies, q, requestedBy).toSpecification(), page);
        PageResponse<WorkRequest> raw = PageResponse.from(result, x -> x);
        return new PageResponse<>(responses(result.getContent()), raw.page(), raw.size(), raw.totalElements(),
                raw.totalPages(), raw.sort());
    }

    @Transactional(readOnly = true)
    public WorkRequestResponse get(UUID id) {
        return response(readable(id));
    }

    // ---- Photos (EF-10) ----

    @Transactional
    public Upload addPhoto(UUID id, MultipartFile file, UUID clientId) {
        WorkRequest request = readable(id);
        // Rejeu de la file du mobile (ADR 0014) : avant la limite de photos et le contrôle de statut.
        Optional<Attachment> replayed = uploadService.replay(clientId, file, AttachmentKind.PHOTO, id, null);
        if (replayed.isPresent()) {
            return new Upload(AttachmentResponse.from(replayed.get()), true);
        }
        boolean requester = request.getRequestedBy().equals(CurrentUser.requireId());
        if (!(requester && request.getStatus() == WorkRequestStatus.NEW)
                && !CurrentUser.has(Permission.WORK_REQUEST_UPDATE)) {
            throw new ApiException(HttpStatus.FORBIDDEN, ErrorCodes.ACCESS_DENIED,
                    "Only the requester can add photos while the request is new");
        }
        if (attachmentRepository.countByWorkRequestId(id) >= MAX_PHOTOS) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "At most " + MAX_PHOTOS + " photos");
        }
        Attachment attachment = uploadService.storeForWorkRequest(id, file, AttachmentKind.PHOTO, clientId);
        auditService.record("WorkRequest", id, AuditAction.UPDATE, Map.of("photo", attachment.getId()));
        return new Upload(AttachmentResponse.from(attachment), false);
    }

    @Transactional(readOnly = true)
    public List<AttachmentResponse> photos(UUID id) {
        readable(id);
        return attachmentRepository.findByWorkRequestIdOrderByCreatedAtAsc(id).stream()
                .map(AttachmentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public SignedUrl photoUrl(UUID id, UUID attachmentId) {
        readable(id);
        Attachment attachment = attachmentRepository.findById(attachmentId)
                .filter(a -> id.equals(a.getWorkRequestId()))
                .orElseThrow(() -> ApiException.notFound("Attachment", attachmentId));
        return uploadService.signedUrl(attachment);
    }

    // ---- Décisions du responsable (EF-11, EF-12) ----

    @Transactional
    public WorkRequestResponse accept(UUID id, ReviewRequest r) {
        WorkRequest request = reviewable(id, r.version());
        if (request.getStatus() != WorkRequestStatus.NEW) {
            throw invalidStatus(request);
        }
        request.accept(CurrentUser.requireId(), clock.instant());
        auditService.record("WorkRequest", id, AuditAction.STATUS_CHANGE, Map.of("to", WorkRequestStatus.ACCEPTED));
        repository.flush();
        return response(request);
    }

    /** Rejet motivé : le demandeur est notifié ; une machine signalée à l'arrêt repasse en marche. */
    @Transactional
    public WorkRequestResponse reject(UUID id, RejectRequest r) {
        WorkRequest request = reviewable(id, r.version());
        request.reject(CurrentUser.requireId(), clock.instant(), r.reason().trim());
        repository.flush();
        if (request.isEquipmentStopped()) {
            equipmentStatus.restoreIfNoOpenStoppage(request.getEquipment().getId());
        }
        Map<String, Object> payload = payload(request);
        payload.put("reason", request.getRejectionReason());
        notificationService.notify(List.of(request.getRequestedBy()), NotificationType.WORK_REQUEST_REJECTED,
                "WorkRequest", id, payload);
        auditService.record("WorkRequest", id, AuditAction.STATUS_CHANGE,
                Map.of("to", WorkRequestStatus.REJECTED, "reason", request.getRejectionReason()));
        return response(request);
    }

    /**
     * Transformation en OT (une DI donne au plus un OT). Si la machine est à l'arrêt, l'arrêt de
     * l'OT commence à l'heure du constat de la DI (ADR 0009).
     */
    @Transactional
    public WorkRequestResponse convert(UUID id, ConvertRequest r) {
        WorkRequest request = reviewable(id, r.version());
        String title = r.title() != null && !r.title().isBlank() ? r.title().trim() : defaultTitle(request);
        request.convert(CurrentUser.requireId(), clock.instant());
        repository.flush();
        WorkOrder workOrder = workOrderService.create(new CreateCommand(r.workOrderId(), request.getEquipment().getId(),
                r.type(), r.priority() == null ? request.getUrgency() : r.priority(), title, request.getDescription(),
                r.plannedStart(), r.dueAt(), r.estimatedMinutes(), r.requiredSkills(), r.technicianIds(),
                r.leadTechnicianId(), request.isEquipmentStopped() ? request.getObservedAt() : null, request.getId(),
                request.getSymptomCodeId()));
        auditService.record("WorkRequest", id, AuditAction.STATUS_CHANGE,
                Map.of("to", WorkRequestStatus.CONVERTED, "workOrderId", workOrder.getId()));
        return response(request);
    }

    // ---- Utilitaires ----

    private WorkRequest readable(UUID id) {
        WorkRequest request = repository.findWithEquipmentById(id)
                .orElseThrow(() -> ApiException.notFound("WorkRequest", id));
        if (!CurrentUser.has(Permission.WORK_REQUEST_READ_ALL)
                && !request.getRequestedBy().equals(CurrentUser.requireId())) {
            throw ApiException.notFound("WorkRequest", id);
        }
        return request;
    }

    private WorkRequest reviewable(UUID id, Long version) {
        WorkRequest request = readable(id);
        ApiException.checkVersion(version, request.getVersion());
        if (request.getStatus() == WorkRequestStatus.CONVERTED) {
            throw ApiException.conflict(ErrorCodes.WORK_REQUEST_ALREADY_CONVERTED,
                    "The request was already converted into a work order");
        }
        if (!request.isOpen()) {
            throw invalidStatus(request);
        }
        return request;
    }

    private static ApiException invalidStatus(WorkRequest request) {
        return new ApiException(HttpStatus.CONFLICT, ErrorCodes.INVALID_WORK_REQUEST_STATUS,
                "Not allowed for a " + request.getStatus() + " request", Map.of("status", request.getStatus()));
    }

    /** Responsables maintenance actifs du site de l'équipement (ou sans site). */
    private List<UUID> managersFor(Equipment equipment) {
        return userDirectory.managersOfSite(equipment.getArea().getSite().getId());
    }

    private static String defaultTitle(WorkRequest request) {
        String text = request.getDescription().replaceAll("\\s+", " ").trim();
        String title = request.getNumber() + " — " + text;
        return title.length() <= 200 ? title : title.substring(0, 199) + "…";
    }

    private static Map<String, Object> payload(WorkRequest request) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("number", request.getNumber());
        p.put("equipmentCode", request.getEquipment().getCode());
        p.put("equipmentName", request.getEquipment().getName());
        p.put("urgency", request.getUrgency().name());
        p.put("equipmentStopped", request.isEquipmentStopped());
        return p;
    }

    private WorkRequestResponse response(WorkRequest request) {
        return responses(List.of(request)).get(0);
    }

    private List<WorkRequestResponse> responses(List<WorkRequest> requests) {
        if (requests.isEmpty()) {
            return List.of();
        }
        List<UUID> ids = requests.stream().map(WorkRequest::getId).toList();
        Map<UUID, PersonRef> people = userDirectory.resolve(requests.stream()
                .flatMap(r -> Stream.of(r.getRequestedBy(), r.getReviewedBy())).toList());
        Map<UUID, FailureCodeRef> codes = new HashMap<>();
        List<UUID> codeIds = requests.stream().map(WorkRequest::getSymptomCodeId).filter(java.util.Objects::nonNull).toList();
        for (FailureCode f : failureCodeRepository.findAllById(codeIds)) {
            codes.put(f.getId(), new FailureCodeRef(f.getId(), f.getType(), f.getCode(), f.getLabelFr(), f.getLabelAr()));
        }
        MapSqlParameterSource params = new MapSqlParameterSource("ids", ids);
        Map<UUID, WorkOrderRef> orders = new HashMap<>();
        jdbc.query("SELECT id, number, work_request_id FROM work_orders WHERE work_request_id IN (:ids) AND deleted_at IS NULL",
                params, rs -> {
                    orders.put(rs.getObject("work_request_id", UUID.class),
                            new WorkOrderRef(rs.getObject("id", UUID.class), rs.getString("number")));
                });
        Map<UUID, Long> photos = new HashMap<>();
        jdbc.query("SELECT work_request_id, count(*) AS n FROM attachments WHERE work_request_id IN (:ids) "
                + "AND deleted_at IS NULL GROUP BY work_request_id", params,
                rs -> {
                    photos.put(rs.getObject("work_request_id", UUID.class), rs.getLong("n"));
                });
        List<WorkRequestResponse> result = new ArrayList<>();
        for (WorkRequest r : requests) {
            Equipment e = r.getEquipment();
            result.add(new WorkRequestResponse(r.getId(), r.getNumber(),
                    new EquipmentRef(e.getId(), e.getCode(), e.getName(), e.getCriticality(), e.getStatus(),
                            e.getArea() == null ? null : e.getArea().getName()),
                    UserDirectory.ref(people, r.getRequestedBy()), r.getDescription(), r.getUrgency(),
                    r.isEquipmentStopped(), r.getObservedAt(), r.getSource(), r.getStatus(),
                    codes.get(r.getSymptomCodeId()), UserDirectory.ref(people, r.getReviewedBy()), r.getReviewedAt(),
                    r.getRejectionReason(), orders.get(r.getId()), photos.getOrDefault(r.getId(), 0L),
                    r.getCreatedAt(), r.getUpdatedAt(), r.getVersion()));
        }
        return result;
    }
}

package ma.emsi.tbiblmakina.sync;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.attachment.Attachment;
import ma.emsi.tbiblmakina.attachment.AttachmentRepository;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.intervention.UserDirectory.PersonRef;
import ma.emsi.tbiblmakina.intervention.UserDirectory;
import ma.emsi.tbiblmakina.intervention.order.WorkOrder;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderExecutionService;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderRepository;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderService;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderTask;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderTaskRepository;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderTaskService;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.stock.Part;
import ma.emsi.tbiblmakina.stock.PartRepository;
import ma.emsi.tbiblmakina.sync.SyncDtos.AdditionSubject;
import ma.emsi.tbiblmakina.sync.SyncDtos.ConflictResponse;
import ma.emsi.tbiblmakina.sync.SyncDtos.ResolveRequest;
import ma.emsi.tbiblmakina.sync.SyncDtos.TaskRef;
import ma.emsi.tbiblmakina.user.User;
import ma.emsi.tbiblmakina.user.UserRepository;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Conflits de synchronisation vus et tranchés par le responsable (WORK_ORDER_VALIDATE, ADR 0015). Un responsable
 * rattaché à un site ne voit que les conflits des équipements de son site.
 */
@Service
@RequiredArgsConstructor
public class SyncConflictService {

    /** Commentaire des ajouts liés tranchés avec la réactivation d'un OT annulé (ADR 0015). */
    static final String REACTIVATION_COMMENT = "Suite à la réactivation de l'OT";
    /** Valeur « serveur » d'un ajout tardif né de l'annulation de l'OT. */
    private static final String CANCELLED = WorkOrderStatus.CANCELLED.name();

    private final SyncConflictRepository repository;
    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderService workOrderService;
    private final WorkOrderExecutionService executionService;
    private final WorkOrderTaskService taskService;
    private final UserRepository userRepository;
    private final UserDirectory userDirectory;
    private final AuditService auditService;
    private final NamedParameterJdbcTemplate jdbc;
    private final Clock clock;
    private final WorkOrderTaskRepository taskRepository;
    private final AttachmentRepository attachmentRepository;
    private final PartRepository partRepository;

    @Transactional(readOnly = true)
    public PageResponse<ConflictResponse> list(SyncConflict.Status status, UUID workOrderId, int page, int size) {
        int pageSize = Math.min(Math.max(size, 1), 100);
        MapSqlParameterSource p = new MapSqlParameterSource()
                .addValue("site", mySite())
                .addValue("status", status == null ? null : status.name())
                .addValue("wo", workOrderId)
                .addValue("limit", pageSize)
                .addValue("offset", (long) Math.max(page, 0) * pageSize);
        String where = """
                FROM sync_conflicts c
                JOIN work_orders w ON w.id = c.work_order_id
                JOIN equipment e ON e.id = w.equipment_id
                JOIN areas ar ON ar.id = e.area_id
                WHERE c.deleted_at IS NULL
                  AND (CAST(:site AS uuid) IS NULL OR ar.site_id = :site)
                  AND (CAST(:status AS varchar) IS NULL OR c.status = :status)
                  AND (CAST(:wo AS uuid) IS NULL OR c.work_order_id = :wo)
                """;
        long total = jdbc.queryForObject("SELECT count(*) " + where, p, Long.class);
        List<UUID> ids = jdbc.queryForList("SELECT c.id " + where
                + " ORDER BY c.created_at DESC, c.id LIMIT :limit OFFSET :offset", p, UUID.class);
        Map<UUID, SyncConflict> byId = repository.findAllById(ids).stream()
                .collect(Collectors.toMap(SyncConflict::getId, Function.identity()));
        List<ConflictResponse> content = responses(ids.stream().map(byId::get).toList());
        return PageResponse.from(new PageImpl<>(content,
                PageRequest.of(Math.max(page, 0), pageSize, Sort.by(Sort.Direction.DESC, "createdAt")), total),
                Function.identity());
    }

    @Transactional(readOnly = true)
    public ConflictResponse get(UUID id) {
        return responses(List.of(find(id))).get(0);
    }

    /**
     * Décision du responsable. « Garder le bureau » laisse les données telles quelles (un ajout tardif est retiré
     * par suppression logique) ; « appliquer le mobile » écrit la valeur du mobile ou rejoue sa transition (l'OT
     * annulé est réactivé). Une condition métier non remplie (rapport incomplet…) refuse la décision : le conflit
     * reste ouvert.
     */
    @Transactional
    public ConflictResponse resolve(UUID id, ResolveRequest r) {
        SyncConflict conflict = find(id);
        ApiException.checkVersion(r.version(), conflict.getVersion());
        if (!conflict.isOpen()) {
            throw ApiException.conflict(ErrorCodes.CONFLICT_ALREADY_RESOLVED, "This conflict is already resolved");
        }
        WorkOrder wo = workOrderRepository.findWithEquipmentById(conflict.getWorkOrderId())
                .orElseThrow(() -> ApiException.notFound("WorkOrder", conflict.getWorkOrderId()));
        String comment = WorkOrderServiceText.blankToNull(r.comment());
        Map<String, Object> payload = conflict.getPayload();
        boolean transition = conflict.getKind() == ConflictKind.STATUS_ROLLBACK
                || conflict.getKind() == ConflictKind.CANCELLED_WORK;
        if (r.resolution() == ConflictResolution.TAKE_MOBILE && transition && comment == null) {
            // Il passe dans l'historique de l'OT, comme une réouverture.
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.TRANSITION_PRECONDITION_FAILED,
                    "A comment is required to apply the technician's transition",
                    Map.of("reason", "COMMENT_REQUIRED"));
        }
        switch (r.resolution()) {
            case TAKE_MOBILE -> {
                switch (conflict.getKind()) {
                    case FIELD, LATE_UPDATE -> {
                        if (conflict.getTaskId() != null) {
                            taskService.applyTaskField(wo.getId(), conflict.getTaskId(), conflict.getField(),
                                    conflict.getMobileValue());
                        } else {
                            executionService.applyReportField(wo, conflict.getField(), conflict.getMobileValue());
                        }
                    }
                    case STATUS_ROLLBACK, CANCELLED_WORK -> workOrderService.applyMobileStatus(wo,
                            WorkOrderStatus.valueOf((String) payload.get("to")),
                            instant(payload.get("machineRestartedAt")), instant(payload.get("occurredAt")), comment);
                    case LATE_ADDITION -> {
                        // L'ajout est déjà enregistré : il compte désormais pour l'OT.
                    }
                }
            }
            case KEEP_SERVER -> {
                if (conflict.getKind() == ConflictKind.LATE_ADDITION) {
                    executionService.discardLateAddition((String) payload.get("entity"),
                            UUID.fromString((String) payload.get("id")));
                }
            }
        }
        Instant now = clock.instant();
        UUID me = CurrentUser.requireId();
        conflict.resolve(r.resolution(), me, now, comment);
        auditService.record("SyncConflict", conflict.getId(), AuditAction.UPDATE,
                Map.of("resolution", r.resolution().name(), "workOrder", wo.getId(), "kind", conflict.getKind().name()));
        if (r.resolution() == ConflictResolution.TAKE_MOBILE && conflict.getKind() == ConflictKind.CANCELLED_WORK) {
            // OT réactivé : ses ajouts tardifs nés de l'annulation comptent de nouveau (même transaction).
            for (SyncConflict linked : linkedAdditions(wo.getId())) {
                linked.resolve(ConflictResolution.TAKE_MOBILE, me, now, REACTIVATION_COMMENT);
                auditService.record("SyncConflict", linked.getId(), AuditAction.UPDATE,
                        Map.of("resolution", ConflictResolution.TAKE_MOBILE.name(), "workOrder", wo.getId(),
                                "kind", linked.getKind().name(), "linkedTo", conflict.getId()));
            }
        }
        repository.flush();
        return responses(List.of(conflict)).get(0);
    }

    /** Ajouts tardifs ouverts de l'OT nés de son annulation (pas d'un retrait de technicien). */
    private List<SyncConflict> linkedAdditions(UUID workOrderId) {
        return repository.findByWorkOrderIdOrderByCreatedAtAsc(workOrderId).stream()
                .filter(c -> c.isOpen() && c.getKind() == ConflictKind.LATE_ADDITION
                        && CANCELLED.equals(c.getServerValue()))
                .toList();
    }

    private SyncConflict find(UUID id) {
        SyncConflict conflict = repository.findById(id).orElseThrow(() -> ApiException.notFound("SyncConflict", id));
        UUID site = mySite();
        if (site != null) {
            WorkOrder wo = workOrderRepository.findWithEquipmentById(conflict.getWorkOrderId()).orElse(null);
            if (wo == null || !site.equals(wo.getEquipment().getArea().getSite().getId())) {
                throw ApiException.notFound("SyncConflict", id);
            }
        }
        return conflict;
    }

    private UUID mySite() {
        User me = userRepository.findById(CurrentUser.requireId()).orElseThrow();
        return me.getSite() == null ? null : me.getSite().getId();
    }

    private List<ConflictResponse> responses(List<SyncConflict> conflicts) {
        Map<UUID, WorkOrder> orders = workOrderRepository.findAllById(
                        conflicts.stream().map(SyncConflict::getWorkOrderId).distinct().toList()).stream()
                .collect(Collectors.toMap(WorkOrder::getId, Function.identity()));
        Map<UUID, PersonRef> people = userDirectory.resolve(conflicts.stream()
                .flatMap(c -> java.util.stream.Stream.of(c.getTechnicianId(), c.getResolvedBy())).toList());
        Map<UUID, WorkOrderTask> tasks = taskRepository.findAllById(conflicts.stream()
                        .map(SyncConflict::getTaskId).filter(java.util.Objects::nonNull).distinct().toList()).stream()
                .collect(Collectors.toMap(WorkOrderTask::getId, Function.identity()));
        return conflicts.stream().map(c -> {
            WorkOrder wo = orders.get(c.getWorkOrderId());
            WorkOrderTask task = c.getTaskId() == null ? null : tasks.get(c.getTaskId());
            return new ConflictResponse(c.getId(), c.getWorkOrderId(), wo == null ? null : wo.getNumber(),
                    wo == null ? null : wo.getEquipment().getCode(), c.getTaskId(),
                    UserDirectory.ref(people, c.getTechnicianId()), c.getKind(), c.getField(), c.getBaseValue(),
                    c.getMobileValue(), c.getServerValue(), c.getPayload(), c.getStatus(), c.getResolution(),
                    UserDirectory.ref(people, c.getResolvedBy()), c.getResolvedAt(), c.getResolutionComment(),
                    c.getCreatedAt(), c.getVersion(), wo == null ? null : wo.getStatus(),
                    currentValue(c, wo, task),
                    task == null ? null : new TaskRef(task.getLabel(), task.getTaskType().name(),
                            task.getUnit(), task.getMinValue(), task.getMaxValue()),
                    subject(c),
                    c.isOpen() && c.getKind() == ConflictKind.CANCELLED_WORK && wo != null
                            ? linkedAdditions(wo.getId()).size() : 0);
        }).toList();
    }

    /** Valeur actuelle du champ en conflit, au format des valeurs enregistrées (texte). */
    private static String currentValue(SyncConflict c, WorkOrder wo, WorkOrderTask task) {
        if ((c.getKind() != ConflictKind.FIELD && c.getKind() != ConflictKind.LATE_UPDATE) || c.getField() == null) {
            return null;
        }
        Object value;
        if (c.getTaskId() != null) {
            if (task == null) {
                return null;
            }
            value = switch (c.getField()) {
                case "checked" -> task.isDone();
                case "measuredValue" -> task.getMeasuredValue();
                case "comment" -> task.getComment();
                default -> null;
            };
        } else {
            if (wo == null) {
                return null;
            }
            value = switch (c.getField()) {
                case "symptomCodeId" -> wo.getSymptomCodeId();
                case "causeCodeId" -> wo.getCauseCodeId();
                case "remedyCodeId" -> wo.getRemedyCodeId();
                case "actionReport" -> wo.getActionReport();
                default -> null;
            };
        }
        if (value instanceof java.math.BigDecimal number) {
            return number.stripTrailingZeros().toPlainString();
        }
        return value == null ? null : value.toString();
    }

    /** Élément d'un ajout tardif, lu dans la charge utile et complété (pièce, nom du fichier). */
    private AdditionSubject subject(SyncConflict c) {
        if (c.getKind() != ConflictKind.LATE_ADDITION || c.getPayload() == null) {
            return null;
        }
        Map<String, Object> p = c.getPayload();
        String entity = (String) p.get("entity");
        UUID id = p.get("id") == null ? null : UUID.fromString(p.get("id").toString());
        Instant removedAt = instant(p.get("removedAt"));
        boolean discarded = c.getResolution() == ConflictResolution.KEEP_SERVER && !"STOCK_MOVEMENT".equals(entity);
        return switch (entity == null ? "" : entity) {
            case "LABOR" -> {
                Instant start = instant(p.get("startedAt"));
                Instant end = instant(p.get("finishedAt"));
                yield new AdditionSubject(entity, id, start, end,
                        start == null || end == null ? null : java.time.Duration.between(start, end).toMinutes(),
                        null, null, null, null, null, null, null, removedAt, discarded);
            }
            case "ATTACHMENT" -> new AdditionSubject(entity, id, null, null, null, (String) p.get("kind"),
                    id == null ? null : attachmentRepository.findById(id).map(Attachment::getFileName).orElse(null),
                    null, null, null, null, null, removedAt, discarded);
            case "STOCK_MOVEMENT" -> {
                Part part = p.get("partId") == null ? null
                        : partRepository.findById(UUID.fromString(p.get("partId").toString())).orElse(null);
                yield new AdditionSubject(entity, id, null, null, null, null, null, (String) p.get("type"),
                        p.get("quantity") == null ? null : new java.math.BigDecimal(p.get("quantity").toString()),
                        part == null ? null : part.getReference(), part == null ? null : part.getName(),
                        part == null ? null : part.getUnit(), removedAt, false);
            }
            default -> new AdditionSubject(entity, id, null, null, null, null, null, null, null, null, null, null,
                    removedAt, discarded);
        };
    }

    private static Instant instant(Object value) {
        return value == null ? null : Instant.parse(value.toString());
    }

    /** Petit utilitaire local (le service des OT garde le sien en visibilité paquet). */
    private static final class WorkOrderServiceText {
        static String blankToNull(String value) {
            return value == null || value.isBlank() ? null : value.trim();
        }
    }
}

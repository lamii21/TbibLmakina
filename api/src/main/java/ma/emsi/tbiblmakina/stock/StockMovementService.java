package ma.emsi.tbiblmakina.stock;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.common.web.Pagination;
import ma.emsi.tbiblmakina.intervention.UserDirectory;
import ma.emsi.tbiblmakina.intervention.UserDirectory.PersonRef;
import ma.emsi.tbiblmakina.intervention.order.WorkOrder;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderAccess;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderAccess.AdditionAccess;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderExecutionService;
import ma.emsi.tbiblmakina.sync.ConflictKind;
import ma.emsi.tbiblmakina.sync.SyncConflictRecorder;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.stock.MovementDtos.AdjustmentRequest;
import ma.emsi.tbiblmakina.stock.MovementDtos.MovementResponse;
import ma.emsi.tbiblmakina.stock.MovementDtos.MovementResult;
import ma.emsi.tbiblmakina.stock.MovementDtos.PurchaseRequestRef;
import ma.emsi.tbiblmakina.stock.MovementDtos.ReceiptRequest;
import ma.emsi.tbiblmakina.stock.MovementDtos.WorkOrderMovementRequest;
import ma.emsi.tbiblmakina.stock.MovementDtos.WorkOrderRef;
import ma.emsi.tbiblmakina.stock.StockLedger.Entry;
import ma.emsi.tbiblmakina.stock.StockLedger.Result;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Saisie des mouvements (EF-31) : entrée et inventaire au magasin, sortie et retour sur un OT.
 * Les droits viennent du contrôleur ; ici s'appliquent la règle « les siens » (un technicien ne
 * sort des pièces que sur ses OT, ADR 0004) et le statut de l'OT. Les invariants de stock sont
 * garantis par {@link StockLedger}.
 */
@Service
@RequiredArgsConstructor
public class StockMovementService {

    /** Statuts où l'on peut sortir des pièces : OT planifié ou en cours. */
    static final Set<WorkOrderStatus> ISSUE_STATUSES = EnumSet.of(WorkOrderStatus.PLANNED,
            WorkOrderStatus.IN_PROGRESS, WorkOrderStatus.WAITING_PARTS);
    /** Statuts où l'on peut encore rendre une pièce : tant que l'OT n'est pas clôturé. */
    static final Set<WorkOrderStatus> RETURN_STATUSES = EnumSet.of(WorkOrderStatus.PLANNED,
            WorkOrderStatus.IN_PROGRESS, WorkOrderStatus.WAITING_PARTS, WorkOrderStatus.DONE,
            WorkOrderStatus.CANCELLED);
    private static final Set<String> SORTABLE = Set.of("occurredAt", "type", "createdAt");
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "occurredAt");

    private final StockLedger ledger;
    private final PartService partService;
    private final StockMovementRepository movementRepository;
    private final WorkOrderAccess workOrderAccess;
    private final SyncConflictRecorder conflicts;
    private final UserDirectory userDirectory;
    private final AuditService auditService;
    private final NamedParameterJdbcTemplate jdbc;

    @Transactional
    public MovementResult receipt(ReceiptRequest r) {
        Result result = ledger.record(new Entry(r.id(), r.partId(), MovementType.RECEIPT, r.quantity(), r.unitCost(),
                null, null, CurrentUser.requireId(), r.occurredAt(), r.reason()));
        audit(result);
        return toResult(result);
    }

    @Transactional
    public MovementResult adjustment(AdjustmentRequest r) {
        Result result = ledger.adjustTo(r.id(), r.partId(), r.countedQuantity(), CurrentUser.requireId(),
                r.occurredAt(), r.reason());
        audit(result);
        return toResult(result);
    }

    /** Sortie sur un OT : technicien affecté ou magasinier (ADR 0004), OT planifié ou en cours. */
    @Transactional
    public MovementResult issue(UUID workOrderId, WorkOrderMovementRequest r) {
        AdditionAccess a = workOrderAccess.forAddition(workOrderId, r.occurredAt());
        WorkOrder wo = a.workOrder();
        requireStatus(wo, ISSUE_STATUSES);
        Result result = ledger.record(new Entry(r.id(), r.partId(), MovementType.ISSUE, r.quantity(), null,
                workOrderId, null, CurrentUser.requireId(), r.occurredAt(), r.reason()));
        audit(result);
        flagRemoved(wo, a, result);
        return toResult(result);
    }

    /** Retour d'une pièce non utilisée sur l'OT d'origine, tant qu'il n'est pas clôturé. */
    @Transactional
    public MovementResult giveBack(UUID workOrderId, WorkOrderMovementRequest r) {
        AdditionAccess a = workOrderAccess.forAddition(workOrderId, r.occurredAt());
        WorkOrder wo = a.workOrder();
        requireStatus(wo, RETURN_STATUSES);
        Result result = ledger.record(new Entry(r.id(), r.partId(), MovementType.RETURN, r.quantity(), null,
                workOrderId, null, CurrentUser.requireId(), r.occurredAt(), r.reason()));
        audit(result);
        flagRemoved(wo, a, result);
        return toResult(result);
    }

    /** Mouvement saisi hors ligne par un technicien retiré de l'OT depuis : enregistré et signalé (ADR 0015). */
    private void flagRemoved(WorkOrder wo, AdditionAccess a, Result result) {
        if (!a.removed()) {
            return;
        }
        StockMovement m = result.movement();
        Map<String, Object> payload = new java.util.LinkedHashMap<>();
        payload.put("entity", "STOCK_MOVEMENT");
        payload.put("id", m.getId().toString());
        payload.put("type", m.getType().name());
        payload.put("partId", m.getPartId().toString());
        payload.put("quantity", m.getQuantity().toPlainString());
        payload.put("removedAt", a.removedAt().toString());
        conflicts.record(wo, new SyncConflictRecorder.Draft(null, m.getId(), ConflictKind.LATE_ADDITION, null, null,
                null, WorkOrderExecutionService.REMOVED_FROM_WORK_ORDER, payload));
    }

    @Transactional(readOnly = true)
    public PageResponse<MovementResponse> ofPart(UUID partId, Pageable pageable) {
        Part part = partService.find(partId);
        Page<StockMovement> page = movementRepository.findByPartId(partId,
                Pagination.sanitize(pageable, SORTABLE, DEFAULT_SORT));
        Mapping mapping = mapping(page.getContent());
        return PageResponse.from(page, m -> toResponse(m, part, mapping));
    }

    // ---- lecture commune ----

    /** Noms, numéros d'OT et de demandes d'achat résolus en une requête chacun. */
    record Mapping(Map<UUID, PersonRef> people, Map<UUID, String> workOrders, Map<UUID, String> purchaseRequests) {
    }

    Mapping mapping(Collection<StockMovement> movements) {
        Map<UUID, PersonRef> people = userDirectory.resolve(movements.stream().map(StockMovement::getPerformedBy).toList());
        return new Mapping(people,
                numbers("work_orders", movements.stream().map(StockMovement::getWorkOrderId).toList()),
                numbers("purchase_requests", movements.stream().map(StockMovement::getPurchaseRequestId).toList()));
    }

    MovementResponse toResponse(StockMovement m, Part part, Mapping mapping) {
        BigDecimal signed = m.signedQuantity();
        return new MovementResponse(m.getId(), m.getPartId(), part.getReference(), part.getName(), m.getType(),
                m.getQuantity(), signed, m.getUnitCost(),
                signed.multiply(m.getUnitCost()).setScale(2, RoundingMode.HALF_UP),
                m.getWorkOrderId() == null ? null
                        : new WorkOrderRef(m.getWorkOrderId(), mapping.workOrders().get(m.getWorkOrderId())),
                m.getPurchaseRequestId() == null ? null
                        : new PurchaseRequestRef(m.getPurchaseRequestId(),
                                mapping.purchaseRequests().get(m.getPurchaseRequestId())),
                UserDirectory.ref(mapping.people(), m.getPerformedBy()), m.getOccurredAt(), m.getReason(),
                m.getCreatedAt());
    }

    MovementResult toResult(Result result) {
        MovementResponse movement = result.movement() == null ? null
                : toResponse(result.movement(), result.part(), mapping(List.of(result.movement())));
        return new MovementResult(movement, partService.toResponse(result.part()), result.replayed());
    }

    private Map<UUID, String> numbers(String table, List<UUID> ids) {
        Map<UUID, String> result = new HashMap<>();
        List<UUID> wanted = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (!wanted.isEmpty()) {
            jdbc.query("SELECT id, number FROM " + table + " WHERE id IN (:ids)", new MapSqlParameterSource("ids", wanted),
                    rs -> {
                        result.put(rs.getObject("id", UUID.class), rs.getString("number"));
                    });
        }
        return result;
    }

    private void audit(Result result) {
        if (result.replayed() || result.movement() == null) {
            return;
        }
        StockMovement m = result.movement();
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("partId", m.getPartId());
        details.put("type", m.getType());
        details.put("quantity", m.getQuantity());
        details.put("unitCost", m.getUnitCost());
        details.put("workOrderId", m.getWorkOrderId());
        details.put("reason", m.getReason());
        auditService.record("StockMovement", m.getId(), AuditAction.CREATE, details);
    }

    static void requireStatus(WorkOrder wo, Set<WorkOrderStatus> allowed) {
        if (!allowed.contains(wo.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, ErrorCodes.WORK_ORDER_NOT_OPEN,
                    "Not possible on a work order in status " + wo.getStatus(), Map.of("status", wo.getStatus()));
        }
    }
}

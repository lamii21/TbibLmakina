package ma.emsi.tbiblmakina.stock;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.intervention.UserDirectory;
import ma.emsi.tbiblmakina.intervention.order.WorkOrder;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderAccess;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStatus;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderStatusChanged;
import ma.emsi.tbiblmakina.notification.NotificationService;
import ma.emsi.tbiblmakina.notification.NotificationType;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.security.Permission;
import ma.emsi.tbiblmakina.stock.MovementDtos.MovementResponse;
import ma.emsi.tbiblmakina.stock.StockLedger.Issued;
import ma.emsi.tbiblmakina.stock.StockMovementService.Mapping;
import ma.emsi.tbiblmakina.stock.WorkOrderPartDtos.Capabilities;
import ma.emsi.tbiblmakina.stock.WorkOrderPartDtos.Line;
import ma.emsi.tbiblmakina.stock.WorkOrderPartDtos.ReservationRequest;
import ma.emsi.tbiblmakina.stock.WorkOrderPartDtos.TransferRequest;
import ma.emsi.tbiblmakina.stock.WorkOrderPartDtos.WorkOrderPartsResponse;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pièces d'un OT (EF-33) : réservation à la planification, transfert d'urgence entre OT
 * (magasinier), libération à l'annulation et à la clôture, vue « Pièces » avec le coût.
 */
@Service
@RequiredArgsConstructor
public class WorkOrderPartService {

    /** On réserve sur un OT tant qu'il n'est pas terminé. */
    static final Set<WorkOrderStatus> RESERVE_STATUSES = EnumSet.of(WorkOrderStatus.NEW, WorkOrderStatus.PLANNED,
            WorkOrderStatus.IN_PROGRESS, WorkOrderStatus.WAITING_PARTS);

    private final StockLedger ledger;
    private final PartRepository partRepository;
    private final WorkOrderPartRepository workOrderPartRepository;
    private final StockMovementRepository movementRepository;
    private final StockMovementService movementService;
    private final WorkOrderAccess workOrderAccess;
    private final UserDirectory userDirectory;
    private final NotificationService notificationService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public WorkOrderPartsResponse list(UUID workOrderId) {
        return view(workOrderAccess.readable(workOrderId));
    }

    /**
     * Fixe la quantité réservée d'une pièce sur l'OT : responsable (WORK_ORDER_UPDATE_ALL),
     * technicien affecté (WORK_ORDER_UPDATE_ASSIGNED) ou magasinier (STOCK_WRITE).
     */
    @Transactional
    public WorkOrderPartsResponse reserve(UUID workOrderId, UUID partId, ReservationRequest request) {
        WorkOrder wo = workOrderAccess.readable(workOrderId);
        if (!canReserve(wo)) {
            throw new ApiException(HttpStatus.FORBIDDEN, ErrorCodes.ACCESS_DENIED,
                    "You cannot reserve parts on this work order");
        }
        StockMovementService.requireStatus(wo, RESERVE_STATUSES);
        BigDecimal before = workOrderPartRepository.findByWorkOrderIdAndPartId(workOrderId, partId)
                .map(WorkOrderPart::getQuantityReserved).orElse(BigDecimal.ZERO);
        ledger.reserve(partId, workOrderId, request.quantity());
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("partId", partId);
        details.put("from", before);
        details.put("to", request.quantity());
        auditService.record("WorkOrderPart", workOrderId, AuditAction.UPDATE, details);
        return view(wo);
    }

    /**
     * Cas d'urgence (STOCK_VALIDATE) : prend une réservation d'un autre OT pour cet OT. Motif
     * obligatoire, audit, et les responsables du site de l'OT source sont prévenus.
     */
    @Transactional
    public WorkOrderPartsResponse transfer(UUID workOrderId, UUID partId, TransferRequest request) {
        WorkOrder target = workOrderAccess.readable(workOrderId);
        WorkOrder source = workOrderAccess.readable(request.fromWorkOrderId());
        if (target.getId().equals(source.getId())) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "Source and target work orders are the same");
        }
        StockMovementService.requireStatus(target, RESERVE_STATUSES);
        Part part = ledger.transfer(partId, source.getId(), target.getId(), request.quantity());
        String reason = request.reason().trim();

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("partId", partId);
        details.put("fromWorkOrderId", source.getId());
        details.put("toWorkOrderId", target.getId());
        details.put("quantity", request.quantity());
        details.put("reason", reason);
        auditService.record("WorkOrderPart", target.getId(), AuditAction.UPDATE, details);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("number", source.getNumber());
        payload.put("toNumber", target.getNumber());
        payload.put("partReference", part.getReference());
        payload.put("partName", part.getName());
        payload.put("quantity", request.quantity());
        payload.put("reason", reason);
        payload.put("equipmentCode", source.getEquipment().getCode());
        notificationService.notify(userDirectory.managersOfSite(source.getEquipment().getArea().getSite().getId()),
                NotificationType.WORK_ORDER_RESERVATION_TRANSFERRED, "WorkOrder", source.getId(), payload);
        return view(target);
    }

    /** Annulation ou clôture : les pièces réservées et non sorties redeviennent disponibles. */
    @EventListener
    public void onStatusChanged(WorkOrderStatusChanged event) {
        if (event.to() == WorkOrderStatus.CANCELLED || event.to() == WorkOrderStatus.CLOSED) {
            ledger.releaseReservations(event.workOrderId());
        }
    }

    // ---- vue ----

    private WorkOrderPartsResponse view(WorkOrder wo) {
        boolean costs = CurrentUser.has(Permission.KPI_READ_ALL) || CurrentUser.has(Permission.KPI_READ_STOCK);
        List<WorkOrderPart> lines = workOrderPartRepository.findByWorkOrderId(wo.getId());
        List<StockMovement> movements = movementRepository.findByWorkOrderIdOrderByOccurredAtAsc(wo.getId());
        Map<UUID, Part> parts = new HashMap<>();
        partRepository.findAllById(java.util.stream.Stream.concat(lines.stream().map(WorkOrderPart::getPartId),
                movements.stream().map(StockMovement::getPartId)).distinct().toList())
                .forEach(p -> parts.put(p.getId(), p));

        List<Line> lineResponses = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (WorkOrderPart line : lines) {
            Part part = parts.get(line.getPartId());
            if (part == null) {
                continue; // pièce supprimée depuis : ses mouvements restent dans l'historique
            }
            Issued issued = ledger.issued(wo.getId(), line.getPartId());
            total = total.add(issued.value());
            if (line.getQuantityReserved().signum() == 0 && issued.quantity().signum() == 0) {
                continue; // réservation annulée sans sortie
            }
            lineResponses.add(new Line(part.getId(), part.getReference(), part.getName(), part.getUnit(),
                    line.getQuantityReserved(), issued.quantity(), part.getQuantityAvailable(),
                    costs ? issued.value().setScale(2, RoundingMode.HALF_UP) : null));
        }
        lineResponses.sort(java.util.Comparator.comparing(Line::reference));

        Mapping mapping = movementService.mapping(movements);
        List<MovementResponse> movementResponses = movements.stream()
                .filter(m -> parts.containsKey(m.getPartId()))
                .map(m -> movementService.toResponse(m, parts.get(m.getPartId()), mapping))
                .map(m -> costs ? m : new MovementResponse(m.id(), m.partId(), m.partReference(), m.partName(),
                        m.type(), m.quantity(), m.signedQuantity(), null, null, m.workOrder(), m.purchaseRequest(),
                        m.performedBy(), m.occurredAt(), m.reason(), m.createdAt()))
                .toList();

        boolean issuable = StockMovementService.ISSUE_STATUSES.contains(wo.getStatus());
        boolean returnable = StockMovementService.RETURN_STATUSES.contains(wo.getStatus());
        boolean reservable = RESERVE_STATUSES.contains(wo.getStatus());
        boolean stockIssue = CurrentUser.has(Permission.STOCK_ISSUE);
        Capabilities can = new Capabilities(reservable && canReserve(wo), issuable && stockIssue,
                returnable && stockIssue, reservable && CurrentUser.has(Permission.STOCK_VALIDATE));
        return new WorkOrderPartsResponse(wo.getId(), wo.getStatus().name(), lineResponses, movementResponses,
                costs ? total.setScale(2, RoundingMode.HALF_UP) : null, can);
    }

    private boolean canReserve(WorkOrder wo) {
        return CurrentUser.has(Permission.WORK_ORDER_UPDATE_ALL) || CurrentUser.has(Permission.STOCK_WRITE)
                || (CurrentUser.has(Permission.WORK_ORDER_UPDATE_ASSIGNED) && workOrderAccess.isAssigned(wo.getId()));
    }
}

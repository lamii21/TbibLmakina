package ma.emsi.tbiblmakina.stock;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.intervention.order.WorkOrderService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Grand livre du stock (EF-31, EF-33, ADR 0013) : seul point d'écriture des mouvements, des
 * réservations et des valeurs dérivées de la pièce. Chaque opération prend le verrou pessimiste
 * de la pièce, applique sa règle, puis recalcule depuis la source :
 * <ul>
 *   <li>stock physique = somme signée des mouvements ;</li>
 *   <li>réservé = somme des réservations des OT ni clôturés ni annulés ;</li>
 *   <li>disponible = physique − réservé.</li>
 * </ul>
 * Les droits et l'accès à l'OT sont vérifiés par l'appelant ; le grand livre garantit les
 * invariants (pas de stock négatif, sortie limitée au disponible + réservation de l'OT, retour
 * limité aux sorties nettes de l'OT) même sous accès concurrent. Après chaque changement du
 * disponible, il publie {@link StockLevelChanged} dans la même transaction.
 */
@Component
@RequiredArgsConstructor
public class StockLedger {

    private final PartRepository partRepository;
    private final StockMovementRepository movementRepository;
    private final WorkOrderPartRepository workOrderPartRepository;
    private final NamedParameterJdbcTemplate jdbc;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    /** Mouvement à enregistrer ; {@code unitCost} n'est fourni que pour une entrée (prix d'achat). */
    public record Entry(UUID movementId, UUID partId, MovementType type, BigDecimal quantity, BigDecimal unitCost,
            UUID workOrderId, UUID purchaseRequestId, UUID performedBy, Instant occurredAt, String reason) {
    }

    /** Résultat : le mouvement (nul si un inventaire ne trouve aucun écart), la pièce à jour, renvoi idempotent. */
    public record Result(StockMovement movement, Part part, boolean replayed) {
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Result record(Entry e) {
        Part part = lock(e.partId());
        Optional<Result> replay = replay(e.movementId(), part, e.type(), e.workOrderId());
        if (replay.isPresent()) {
            return replay.get();
        }
        Instant occurredAt = checkTime(e.occurredAt());
        BigDecimal availableBefore = part.getQuantityAvailable();
        BigDecimal quantity = e.quantity();
        if (quantity == null || quantity.signum() <= 0) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "quantity must be positive");
        }
        BigDecimal averageCost = part.getAverageUnitCost();
        BigDecimal unitCost;
        switch (e.type()) {
            case RECEIPT -> {
                if (e.unitCost() == null || e.unitCost().signum() < 0) {
                    throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "A receipt needs a unit cost >= 0");
                }
                unitCost = e.unitCost();
                averageCost = WeightedAverageCost.afterEntry(part.getQuantityOnHand(), averageCost, quantity, unitCost);
            }
            case ISSUE -> {
                WorkOrderPart line = workOrderPartRepository.findByWorkOrderIdAndPartId(e.workOrderId(), part.getId())
                        .orElse(null);
                BigDecimal reservedHere = line == null ? BigDecimal.ZERO : line.getQuantityReserved();
                // Règle stricte (ADR 0013) : on ne prend pas les pièces réservées par un autre OT.
                BigDecimal allowed = part.getQuantityAvailable().add(reservedHere).min(part.getQuantityOnHand());
                if (quantity.compareTo(allowed) > 0) {
                    throw insufficient(part, quantity, reservedHere);
                }
                unitCost = averageCost;
                if (line != null && reservedHere.signum() > 0) {
                    line.setQuantityReserved(reservedHere.subtract(quantity.min(reservedHere)));
                }
            }
            case RETURN -> {
                Issued issued = issued(e.workOrderId(), part.getId());
                if (quantity.compareTo(issued.quantity()) > 0) {
                    throw new ApiException(HttpStatus.CONFLICT, ErrorCodes.RETURN_EXCEEDS_ISSUED,
                            "More parts returned than issued for this work order",
                            Map.of("issued", issued.quantity(), "requested", quantity));
                }
                unitCost = issued.averageCost();
                averageCost = WeightedAverageCost.afterEntry(part.getQuantityOnHand(), averageCost, quantity, unitCost);
            }
            default -> throw new IllegalArgumentException("Use adjustTo for an inventory adjustment");
        }
        StockMovement movement = save(e.movementId(), new StockMovement(part.getId(), e.type(), quantity, unitCost,
                e.workOrderId(), e.purchaseRequestId(), e.performedBy(), occurredAt, blankToNull(e.reason())));
        if (e.workOrderId() != null) {
            syncConsumed(e.workOrderId(), part.getId());
        }
        refresh(part, averageCost, availableBefore);
        return new Result(movement, part, false);
    }

    /**
     * Inventaire : ajuste le stock physique à la quantité comptée par un mouvement ADJUSTMENT de
     * l'écart, valorisé au PMP (sans le modifier). Aucun mouvement si le compte est juste.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public Result adjustTo(UUID movementId, UUID partId, BigDecimal counted, UUID performedBy, Instant occurredAt,
            String reason) {
        Part part = lock(partId);
        Optional<Result> replay = replay(movementId, part, MovementType.ADJUSTMENT, null);
        if (replay.isPresent()) {
            return replay.get();
        }
        if (counted == null || counted.signum() < 0) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "countedQuantity must be >= 0");
        }
        if (reason == null || reason.isBlank()) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "An inventory adjustment needs a reason");
        }
        Instant at = checkTime(occurredAt);
        BigDecimal delta = counted.subtract(part.getQuantityOnHand());
        if (delta.signum() == 0) {
            return new Result(null, part, false);
        }
        BigDecimal availableBefore = part.getQuantityAvailable();
        StockMovement movement = save(movementId, new StockMovement(part.getId(), MovementType.ADJUSTMENT, delta,
                part.getAverageUnitCost(), null, null, performedBy, at, reason.trim()));
        refresh(part, part.getAverageUnitCost(), availableBefore);
        return new Result(movement, part, false);
    }

    /**
     * Fixe la réservation d'une pièce sur un OT (EF-33). Une hausse est limitée au disponible
     * (409 INSUFFICIENT_STOCK) ; une baisse est toujours permise.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public Part reserve(UUID partId, UUID workOrderId, BigDecimal target) {
        if (target == null || target.signum() < 0) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "quantity must be >= 0");
        }
        Part part = lock(partId);
        BigDecimal availableBefore = part.getQuantityAvailable();
        WorkOrderPart line = line(workOrderId, partId);
        BigDecimal increase = target.subtract(line.getQuantityReserved());
        if (increase.signum() > 0 && increase.compareTo(part.getQuantityAvailable()) > 0) {
            throw insufficient(part, increase, line.getQuantityReserved());
        }
        line.setQuantityReserved(target);
        workOrderPartRepository.saveAndFlush(line);
        refresh(part, part.getAverageUnitCost(), availableBefore);
        return part;
    }

    /**
     * Transfert d'urgence d'une réservation d'un OT à un autre (magasinier) : le réservé total ne
     * change pas, seule sa répartition entre les OT.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public Part transfer(UUID partId, UUID fromWorkOrderId, UUID toWorkOrderId, BigDecimal quantity) {
        if (quantity == null || quantity.signum() <= 0) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "quantity must be positive");
        }
        Part part = lock(partId);
        BigDecimal availableBefore = part.getQuantityAvailable();
        WorkOrderPart from = workOrderPartRepository.findByWorkOrderIdAndPartId(fromWorkOrderId, partId).orElse(null);
        BigDecimal reservedOnSource = from == null ? BigDecimal.ZERO : from.getQuantityReserved();
        if (quantity.compareTo(reservedOnSource) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, ErrorCodes.INSUFFICIENT_RESERVATION,
                    "The source work order does not reserve that many parts",
                    Map.of("reserved", reservedOnSource, "requested", quantity));
        }
        WorkOrderPart to = line(toWorkOrderId, partId);
        from.setQuantityReserved(reservedOnSource.subtract(quantity));
        to.setQuantityReserved(to.getQuantityReserved().add(quantity));
        workOrderPartRepository.saveAllAndFlush(java.util.List.of(from, to));
        refresh(part, part.getAverageUnitCost(), availableBefore);
        return part;
    }

    /** Libère toutes les réservations d'un OT (annulation ou clôture). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void releaseReservations(UUID workOrderId) {
        for (WorkOrderPart line : workOrderPartRepository.findByWorkOrderId(workOrderId)) {
            if (line.getQuantityReserved().signum() == 0) {
                continue;
            }
            Part part = lock(line.getPartId());
            BigDecimal availableBefore = part.getQuantityAvailable();
            line.setQuantityReserved(BigDecimal.ZERO);
            workOrderPartRepository.saveAndFlush(line);
            refresh(part, part.getAverageUnitCost(), availableBefore);
        }
    }

    /** Sorties nettes d'une pièce sur un OT (quantité et coût moyen), base du retour et du coût de l'OT. */
    public record Issued(BigDecimal quantity, BigDecimal value) {

        BigDecimal averageCost() {
            return quantity.signum() == 0 ? BigDecimal.ZERO
                    : value.divide(quantity, WeightedAverageCost.SCALE, RoundingMode.HALF_UP);
        }
    }

    Issued issued(UUID workOrderId, UUID partId) {
        return jdbc.queryForObject("""
                SELECT COALESCE(SUM(CASE type WHEN 'ISSUE' THEN quantity ELSE -quantity END), 0) AS qty,
                       COALESCE(SUM(CASE type WHEN 'ISSUE' THEN quantity ELSE -quantity END * unit_cost), 0) AS value
                FROM stock_movements
                WHERE work_order_id = :workOrderId AND part_id = :partId AND type IN ('ISSUE', 'RETURN')
                  AND deleted_at IS NULL
                """, new MapSqlParameterSource().addValue("workOrderId", workOrderId).addValue("partId", partId),
                (rs, i) -> new Issued(rs.getBigDecimal("qty"), rs.getBigDecimal("value")));
    }

    // ---- interne ----

    private Part lock(UUID partId) {
        return partRepository.findByIdForUpdate(partId).orElseThrow(() -> ApiException.notFound("Part", partId));
    }

    /** Renvoi idempotent d'un mouvement déjà enregistré avec cet id (synchro mobile, phase 7). */
    private Optional<Result> replay(UUID movementId, Part part, MovementType type, UUID workOrderId) {
        if (movementId == null) {
            return Optional.empty();
        }
        return movementRepository.findById(movementId).map(existing -> {
            if (!existing.getPartId().equals(part.getId()) || existing.getType() != type
                    || (workOrderId != null && !workOrderId.equals(existing.getWorkOrderId()))) {
                throw ApiException.conflict(ErrorCodes.DATA_INTEGRITY_VIOLATION, "Movement id already used");
            }
            return new Result(existing, part, true);
        });
    }

    private StockMovement save(UUID movementId, StockMovement movement) {
        if (movementId != null) {
            movement.assignId(movementId);
        }
        return movementRepository.saveAndFlush(movement);
    }

    private WorkOrderPart line(UUID workOrderId, UUID partId) {
        return workOrderPartRepository.findByWorkOrderIdAndPartId(workOrderId, partId)
                .orElseGet(() -> new WorkOrderPart(workOrderId, partId));
    }

    private void syncConsumed(UUID workOrderId, UUID partId) {
        WorkOrderPart line = line(workOrderId, partId);
        line.setQuantityConsumed(issued(workOrderId, partId).quantity());
        workOrderPartRepository.saveAndFlush(line);
    }

    /** Recalcule les valeurs dérivées depuis la source, puis signale le changement du disponible. */
    private void refresh(Part part, BigDecimal averageCost, BigDecimal availableBefore) {
        MapSqlParameterSource params = new MapSqlParameterSource("partId", part.getId());
        BigDecimal onHand = jdbc.queryForObject("""
                SELECT COALESCE(SUM(CASE type WHEN 'ISSUE' THEN -quantity ELSE quantity END), 0)
                FROM stock_movements WHERE part_id = :partId AND deleted_at IS NULL
                """, params, BigDecimal.class);
        BigDecimal reserved = jdbc.queryForObject("""
                SELECT COALESCE(SUM(wop.quantity_reserved), 0)
                FROM work_order_parts wop JOIN work_orders wo ON wo.id = wop.work_order_id
                WHERE wop.part_id = :partId AND wop.deleted_at IS NULL
                  AND wo.status NOT IN ('CLOSED', 'CANCELLED') AND wo.deleted_at IS NULL
                """, params, BigDecimal.class);
        if (onHand.signum() < 0) {
            // Filet de sécurité : les règles ci-dessus l'empêchent déjà (contrainte ck_parts_values en base).
            throw insufficient(part, onHand.negate(), BigDecimal.ZERO);
        }
        part.applyLedger(onHand, reserved, averageCost);
        partRepository.saveAndFlush(part);
        if (availableBefore.compareTo(part.getQuantityAvailable()) != 0) {
            events.publishEvent(new StockLevelChanged(part.getId(), availableBefore, part.getQuantityAvailable()));
        }
    }

    private Instant checkTime(Instant occurredAt) {
        Instant now = clock.instant();
        if (occurredAt == null) {
            return now;
        }
        if (occurredAt.isAfter(now.plus(WorkOrderService.CLOCK_SKEW))) {
            throw ApiException.badRequest(ErrorCodes.INVALID_TIME_RANGE, "occurredAt cannot be in the future");
        }
        return occurredAt;
    }

    private static ApiException insufficient(Part part, BigDecimal requested, BigDecimal reservedHere) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("partId", part.getId());
        details.put("requested", requested);
        details.put("quantityOnHand", part.getQuantityOnHand());
        details.put("quantityAvailable", part.getQuantityAvailable());
        details.put("reservedForWorkOrder", reservedHere);
        return new ApiException(HttpStatus.CONFLICT, ErrorCodes.INSUFFICIENT_STOCK,
                "Not enough stock available for " + part.getReference(), details);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}

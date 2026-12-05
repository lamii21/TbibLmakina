package ma.emsi.tbiblmakina.lockout;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.equipment.EquipmentFamily;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Modèle de check-list de consignation (EI-07). L'administrateur remplace la liste entière
 * (ordre = position) ; une étape retirée est supprimée logiquement. Les OT existants gardent leur copie.
 */
@Service
@RequiredArgsConstructor
public class LockoutChecklistService {

    private final LockoutChecklistItemRepository repository;
    private final AuditService auditService;
    private final Clock clock;

    public record ItemRequest(
            UUID id,
            @NotBlank @Size(max = 300) String labelFr,
            @Size(max = 300) String labelAr,
            EquipmentFamily equipmentFamily,
            Boolean active) {
    }

    public record ChecklistRequest(@NotNull @Size(min = 1, max = 30) List<@Valid ItemRequest> items) {
    }

    public record ItemResponse(UUID id, int position, String labelFr, String labelAr,
            EquipmentFamily equipmentFamily, boolean active, Instant updatedAt) {

        static ItemResponse from(LockoutChecklistItem i) {
            return new ItemResponse(i.getId(), i.getPosition(), i.getLabelFr(), i.getLabelAr(), i.getEquipmentFamily(),
                    i.isActive(), i.getUpdatedAt());
        }
    }

    @Transactional(readOnly = true)
    public List<ItemResponse> list() {
        return repository.findAllByOrderByPositionAsc().stream().map(ItemResponse::from).toList();
    }

    @Transactional
    public List<ItemResponse> replace(ChecklistRequest request) {
        Map<UUID, LockoutChecklistItem> existing = new HashMap<>();
        repository.findAll().forEach(i -> existing.put(i.getId(), i));
        Set<UUID> kept = new HashSet<>();
        int position = 0;
        for (ItemRequest item : request.items()) {
            LockoutChecklistItem entity;
            if (item.id() != null && existing.containsKey(item.id())) {
                entity = existing.get(item.id());
                entity.setPosition(position);
                entity.setLabelFr(item.labelFr().trim());
            } else if (item.id() != null && repository.existsById(item.id())) {
                throw ApiException.conflict(ErrorCodes.DATA_INTEGRITY_VIOLATION, "Id already used");
            } else {
                entity = new LockoutChecklistItem(position, item.labelFr().trim());
                if (item.id() != null) {
                    entity.assignId(item.id());
                }
            }
            entity.setLabelAr(item.labelAr() == null || item.labelAr().isBlank() ? null : item.labelAr().trim());
            entity.setEquipmentFamily(item.equipmentFamily());
            entity.setActive(item.active() == null || item.active());
            repository.save(entity);
            kept.add(entity.getId());
            position++;
        }
        Instant now = clock.instant();
        existing.values().stream().filter(i -> !kept.contains(i.getId())).forEach(i -> i.markDeleted(now));
        repository.flush();
        auditService.record("LockoutChecklist", null, AuditAction.UPDATE, Map.of("items", request.items().size()));
        return list();
    }

    /** Étapes à copier sur un OT pour un équipement de cette famille. */
    @Transactional(readOnly = true)
    public List<LockoutChecklistItem> templateFor(EquipmentFamily family) {
        return repository.findApplicable(family);
    }
}

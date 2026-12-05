package ma.emsi.tbiblmakina.intervention;

import jakarta.persistence.EntityManager;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.equipment.Equipment;
import ma.emsi.tbiblmakina.equipment.EquipmentRepository;
import ma.emsi.tbiblmakina.equipment.EquipmentStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Statut de l'équipement piloté par les interventions (EF-07, ADR 0009) :
 * <ul>
 *   <li>DI « machine à l'arrêt » : DOWN ;</li>
 *   <li>OT démarré sur une machine arrêtée : UNDER_MAINTENANCE ;</li>
 *   <li>remise en marche (OT terminé, DI rejetée, OT annulé) : RUNNING, seulement si plus aucun
 *       arrêt n'est ouvert sur l'équipement (autre DI ou autre OT).</li>
 * </ul>
 * Un équipement OUT_OF_SERVICE (décision manuelle) n'est jamais modifié. L'équipement est lu sous
 * verrou pessimiste : deux DI simultanées sur la même machine ne se marchent pas dessus.
 */
@Component
@RequiredArgsConstructor
public class EquipmentStatusUpdater {

    private static final String OPEN_STOPPAGES = """
            SELECT EXISTS (SELECT 1 FROM work_orders
                           WHERE equipment_id = ? AND deleted_at IS NULL AND status <> 'CANCELLED'
                             AND downtime_start IS NOT NULL AND downtime_end IS NULL)
                OR EXISTS (SELECT 1 FROM work_requests
                           WHERE equipment_id = ? AND deleted_at IS NULL AND equipment_stopped
                             AND status IN ('NEW', 'ACCEPTED'))
            """;

    private final EquipmentRepository equipmentRepository;
    private final EntityManager entityManager;
    private final JdbcTemplate jdbc;
    private final AuditService auditService;

    public Equipment lock(UUID equipmentId) {
        return equipmentRepository.findLockedById(equipmentId)
                .orElseThrow(() -> ApiException.notFound("Equipment", equipmentId));
    }

    public void markDown(UUID equipmentId) {
        Equipment equipment = lock(equipmentId);
        if (equipment.getStatus() == EquipmentStatus.RUNNING || equipment.getStatus() == EquipmentStatus.UNDER_MAINTENANCE) {
            change(equipment, EquipmentStatus.DOWN);
        }
    }

    public void markUnderMaintenance(UUID equipmentId) {
        Equipment equipment = lock(equipmentId);
        if (equipment.getStatus() == EquipmentStatus.DOWN) {
            change(equipment, EquipmentStatus.UNDER_MAINTENANCE);
        }
    }

    /** RUNNING si l'équipement est arrêté et qu'aucun autre arrêt n'est ouvert. */
    public void restoreIfNoOpenStoppage(UUID equipmentId) {
        Equipment equipment = lock(equipmentId);
        if (equipment.getStatus() != EquipmentStatus.DOWN && equipment.getStatus() != EquipmentStatus.UNDER_MAINTENANCE) {
            return;
        }
        entityManager.flush(); // les changements de la transaction courante doivent être visibles en SQL
        Boolean open = jdbc.queryForObject(OPEN_STOPPAGES, Boolean.class, equipmentId, equipmentId);
        if (!Boolean.TRUE.equals(open)) {
            change(equipment, EquipmentStatus.RUNNING);
        }
    }

    private void change(Equipment equipment, EquipmentStatus status) {
        EquipmentStatus before = equipment.getStatus();
        equipment.setStatus(status);
        auditService.record("Equipment", equipment.getId(), AuditAction.STATUS_CHANGE,
                Map.of("before", before, "after", status, "source", "INTERVENTION"));
    }
}

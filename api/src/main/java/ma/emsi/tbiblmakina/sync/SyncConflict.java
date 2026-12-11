package ma.emsi.tbiblmakina.sync;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.type.SqlTypes;

/**
 * Conflit de synchronisation (§7.1, ADR 0015) : la saisie du mobile est conservée ici, intacte, jusqu'à la
 * décision du responsable. Rien n'est perdu : un conflit n'est jamais supprimé, seulement résolu.
 */
@Entity
@Table(name = "sync_conflicts")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SyncConflict extends BaseEntity {

    public enum Status { OPEN, RESOLVED }

    @Column(name = "work_order_id", nullable = false, updatable = false)
    private UUID workOrderId;

    @Column(name = "task_id", updatable = false)
    private UUID taskId;

    /** Technicien dont la saisie n'a pas été appliquée. */
    @Column(name = "technician_id", nullable = false, updatable = false)
    private UUID technicianId;

    /** Identifiant de l'opération du mobile (rejeu sans doublon de conflit). */
    @Column(name = "operation_id", updatable = false)
    private UUID operationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private ConflictKind kind;

    @Column(length = 40, updatable = false)
    private String field;

    @Column(name = "base_value", columnDefinition = "text", updatable = false)
    private String baseValue;

    @Column(name = "mobile_value", columnDefinition = "text", updatable = false)
    private String mobileValue;

    @Column(name = "server_value", columnDefinition = "text", updatable = false)
    private String serverValue;

    /** Saisie complète du mobile (transition visée, heure de remise en marche, ajout tardif…). */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false, updatable = false)
    private Map<String, Object> payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Status status = Status.OPEN;

    @Enumerated(EnumType.STRING)
    @Column(length = 12)
    private ConflictResolution resolution;

    @Column(name = "resolved_by")
    private UUID resolvedBy;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "resolution_comment", columnDefinition = "text")
    private String resolutionComment;

    public SyncConflict(UUID workOrderId, UUID taskId, UUID technicianId, UUID operationId, ConflictKind kind,
            String field, String baseValue, String mobileValue, String serverValue, Map<String, Object> payload) {
        this.workOrderId = workOrderId;
        this.taskId = taskId;
        this.technicianId = technicianId;
        this.operationId = operationId;
        this.kind = kind;
        this.field = field;
        this.baseValue = baseValue;
        this.mobileValue = mobileValue;
        this.serverValue = serverValue;
        this.payload = payload == null ? Map.of() : payload;
    }

    public boolean isOpen() {
        return status == Status.OPEN;
    }

    public void resolve(ConflictResolution decision, UUID by, Instant at, String comment) {
        this.status = Status.RESOLVED;
        this.resolution = decision;
        this.resolvedBy = by;
        this.resolvedAt = at;
        this.resolutionComment = comment;
    }
}

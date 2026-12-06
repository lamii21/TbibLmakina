package ma.emsi.tbiblmakina.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import org.hibernate.Hibernate;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * Champs communs à toutes les entités (docs/CONTRIBUTING.md, ADR 0002 et 0003) :
 * id UUID v7 (fourni par le client ou généré), horodatages serveur,
 * version de verrouillage optimiste et suppression logique.
 *
 * <p>Chaque entité concrète doit aussi porter {@code @SQLRestriction("deleted_at IS NULL")}.
 */
@Getter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Wrapper (et non primitif) : une version nulle signale à Spring Data une entité nouvelle. */
    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @PrePersist
    void assignIdIfMissing() {
        if (id == null) {
            id = UuidV7.generate();
        }
    }

    /** Affecte un identifiant généré côté client (création hors ligne, idempotente). */
    public void assignId(UUID clientId) {
        if (this.id != null) {
            throw new IllegalStateException("L'identifiant est déjà affecté");
        }
        this.id = Objects.requireNonNull(clientId);
    }

    public void markDeleted(Instant when) {
        this.deletedAt = Objects.requireNonNull(when);
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) {
            return false;
        }
        return id != null && id.equals(((BaseEntity) o).getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}

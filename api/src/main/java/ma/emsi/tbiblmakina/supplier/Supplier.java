package ma.emsi.tbiblmakina.supplier;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import org.hibernate.annotations.SQLRestriction;

/**
 * Fournisseur (table V3). Phase 2 : lecture seule, pour la fiche équipement (EF-02).
 * La gestion complète arrivera avec le module Stock.
 */
@Entity
@Table(name = "suppliers")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Supplier extends BaseEntity {

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 15)
    private String ice;

    @Column(name = "contact_name", length = 150)
    private String contactName;

    @Column(length = 30)
    private String phone;

    @Column(length = 254)
    private String email;

    @Column(name = "lead_time_days")
    private Integer leadTimeDays;
}

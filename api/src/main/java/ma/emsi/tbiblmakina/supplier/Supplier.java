package ma.emsi.tbiblmakina.supplier;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import org.hibernate.annotations.SQLRestriction;

/**
 * Fournisseur (table V3) : fiche équipement (EF-02) et module Stock (EF-30, délai de livraison
 * utilisé par le point de commande EI-14). Écriture réservée à STOCK_WRITE.
 */
@Entity
@Table(name = "suppliers")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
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

    @Column(length = 500)
    private String address;

    @Column(name = "lead_time_days")
    private Integer leadTimeDays;

    public Supplier(String name) {
        this.name = name;
    }
}

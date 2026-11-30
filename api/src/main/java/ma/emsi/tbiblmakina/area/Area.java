package ma.emsi.tbiblmakina.area;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import ma.emsi.tbiblmakina.site.Site;
import org.hibernate.annotations.SQLRestriction;

/** Atelier ou ligne de production d'un site (EF-01). */
@Entity
@Table(name = "areas")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Area extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "site_id", nullable = false)
    private Site site;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Area parent;

    @Column(nullable = false, length = 32)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AreaType type;

    /** Valeur de production par heure (MAD), défaut pour le coût d'arrêt des machines de la ligne (EI-11). */
    @Column(name = "production_value_per_hour", precision = 12, scale = 2)
    private BigDecimal productionValuePerHour;

    public Area(Site site, Area parent, String code, String name, AreaType type, BigDecimal productionValuePerHour) {
        this.site = site;
        this.parent = parent;
        this.code = code;
        this.name = name;
        this.type = type;
        this.productionValuePerHour = productionValuePerHour;
    }
}

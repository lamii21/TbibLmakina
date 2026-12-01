package ma.emsi.tbiblmakina.equipment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.emsi.tbiblmakina.area.Area;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import ma.emsi.tbiblmakina.supplier.Supplier;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.type.SqlTypes;

/**
 * Équipement (EF-01, EF-02, EF-07). Arborescence : site > atelier/ligne ({@link Area}) >
 * machine > sous-ensembles ({@code parent}, profondeur illimitée). Un sous-ensemble est
 * toujours dans la même zone que son parent.
 */
@Entity
@Table(name = "equipment")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Equipment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "area_id", nullable = false)
    private Area area;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Equipment parent;

    @Column(nullable = false, length = 32)
    private String code;

    @Column(nullable = false, length = 200)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private EquipmentFamily family;

    @Column(length = 100)
    private String brand;

    @Column(length = 100)
    private String model;

    @Column(name = "serial_number", length = 100)
    private String serialNumber;

    @Column(name = "commissioning_date")
    private LocalDate commissioningDate;

    /** varchar(1) en base : sans JdbcTypeCode, Hibernate attendrait un char(1). */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 1)
    private Criticality criticality;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EquipmentStatus status;

    /** MAD/h ; prioritaire sur la valeur de la ligne pour le coût de l'arrêt (EI-11). */
    @Column(name = "production_value_per_hour", precision = 12, scale = 2)
    private BigDecimal productionValuePerHour;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @Column(name = "warranty_end_date")
    private LocalDate warrantyEndDate;

    /** Contenu du QR code (EF-04) : jeton aléatoire, jamais modifiable par le client (ADR 0006). */
    @Setter(AccessLevel.NONE)
    @Column(name = "qr_token", nullable = false, length = 64, updatable = false)
    private String qrToken;

    public Equipment(Area area, String code, String name, EquipmentFamily family, String qrToken) {
        this.area = area;
        this.code = code;
        this.name = name;
        this.family = family;
        this.qrToken = qrToken;
        this.criticality = Criticality.B;
        this.status = EquipmentStatus.RUNNING;
    }
}

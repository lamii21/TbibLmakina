package ma.emsi.tbiblmakina.site;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import org.hibernate.annotations.SQLRestriction;

/** Site industriel (usine), racine de l'arborescence des équipements (EF-01). */
@Entity
@Table(name = "sites")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Site extends BaseEntity {

    @Column(nullable = false, length = 32)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 100)
    private String city;

    @Column(length = 500)
    private String address;

    public Site(String code, String name, String city, String address) {
        this.code = code;
        this.name = name;
        this.city = city;
        this.address = address;
    }
}

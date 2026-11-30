package ma.emsi.tbiblmakina.organization;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import org.hibernate.annotations.SQLRestriction;

/** La PME utilisatrice (une seule par installation). */
@Entity
@Table(name = "organization")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Organization extends BaseEntity {

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 15)
    private String ice;

    @Column(nullable = false, length = 3)
    private String currency = "MAD";

    @Column(nullable = false, length = 64)
    private String timezone = "Africa/Casablanca";

    public Organization(String name, String ice) {
        this.name = name;
        this.ice = ice;
    }
}

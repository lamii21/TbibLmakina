package ma.emsi.tbiblmakina.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import ma.emsi.tbiblmakina.security.RoleCode;
import org.hibernate.annotations.SQLRestriction;

/** Rôle (données de référence insérées par la migration V2). */
@Entity
@Table(name = "roles")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Role extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private RoleCode code;

    @Column(name = "label_fr", nullable = false, length = 100)
    private String labelFr;

    @Column(name = "label_ar", nullable = false, length = 100)
    private String labelAr;
}

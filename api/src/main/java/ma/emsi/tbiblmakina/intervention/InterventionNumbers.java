package ma.emsi.tbiblmakina.intervention;

import java.time.Clock;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.organization.Organization;
import ma.emsi.tbiblmakina.organization.OrganizationRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Numéros lisibles attribués par le serveur : DI-AAAA-NNNNNN, OT-AAAA-NNNNNN et DA-AAAA-NNNNNN. L'année est celle
 * du fuseau de l'organisation ; le compteur (séquence PostgreSQL) est global, il ne repart pas à
 * zéro chaque année, ce qui garantit l'unicité même autour du 1er janvier.
 */
@Component
@RequiredArgsConstructor
public class InterventionNumbers {

    public static final ZoneId DEFAULT_ZONE = ZoneId.of("Africa/Casablanca");

    private final JdbcTemplate jdbc;
    private final OrganizationRepository organizationRepository;
    private final Clock clock;

    public String nextWorkRequestNumber() {
        return format("DI", "work_request_number_seq");
    }

    public String nextWorkOrderNumber() {
        return format("OT", "work_order_number_seq");
    }

    /** Demande d'achat du module Stock (EF-32) : DA-AAAA-NNNNNN. */
    public String nextPurchaseRequestNumber() {
        return format("DA", "purchase_request_number_seq");
    }

    /** Fuseau de l'organisation (dates locales : numérotation, planning, charge). */
    public ZoneId organizationZone() {
        return organizationRepository.findAll().stream().findFirst()
                .map(Organization::getTimezone).map(ZoneId::of).orElse(DEFAULT_ZONE);
    }

    private String format(String prefix, String sequence) {
        Long next = jdbc.queryForObject("SELECT nextval('" + sequence + "')", Long.class);
        int year = clock.instant().atZone(organizationZone()).getYear();
        return String.format("%s-%d-%06d", prefix, year, next);
    }
}

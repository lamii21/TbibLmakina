package ma.emsi.tbiblmakina.intervention;

import java.time.Clock;
import java.time.Instant;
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
 *
 * <p>Sans date, l'année est celle de maintenant (création en direct). Une pièce datée du passé
 * (historique de démo, import) passe sa date de création : un OT de mars 2025 est OT-2025-….
 */
@Component
@RequiredArgsConstructor
public class InterventionNumbers {

    public static final ZoneId DEFAULT_ZONE = ZoneId.of("Africa/Casablanca");

    private final JdbcTemplate jdbc;
    private final OrganizationRepository organizationRepository;
    private final Clock clock;

    public String nextWorkRequestNumber() {
        return nextWorkRequestNumber(clock.instant());
    }

    public String nextWorkRequestNumber(Instant createdAt) {
        return format("DI", "work_request_number_seq", createdAt);
    }

    public String nextWorkOrderNumber() {
        return nextWorkOrderNumber(clock.instant());
    }

    public String nextWorkOrderNumber(Instant createdAt) {
        return format("OT", "work_order_number_seq", createdAt);
    }

    /** Demande d'achat du module Stock (EF-32) : DA-AAAA-NNNNNN. */
    public String nextPurchaseRequestNumber() {
        return nextPurchaseRequestNumber(clock.instant());
    }

    public String nextPurchaseRequestNumber(Instant createdAt) {
        return format("DA", "purchase_request_number_seq", createdAt);
    }

    /** Fuseau de l'organisation (dates locales : numérotation, planning, charge). */
    public ZoneId organizationZone() {
        return organizationRepository.findAll().stream().findFirst()
                .map(Organization::getTimezone).map(ZoneId::of).orElse(DEFAULT_ZONE);
    }

    private String format(String prefix, String sequence, Instant createdAt) {
        Long next = jdbc.queryForObject("SELECT nextval('" + sequence + "')", Long.class);
        int year = createdAt.atZone(organizationZone()).getYear();
        return String.format("%s-%d-%06d", prefix, year, next);
    }
}

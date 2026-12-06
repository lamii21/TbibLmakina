package ma.emsi.tbiblmakina.organization;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Fuseau et date du jour de l'organisation (docs/CONTRIBUTING.md, « Dates et fuseaux ») : une
 * échéance de calendrier s'interprète dans le fuseau de l'usine, jamais dans celui du serveur.
 */
@Component
@RequiredArgsConstructor
public class OrganizationTime {

    public static final ZoneId DEFAULT_ZONE = ZoneId.of("Africa/Casablanca");

    private final OrganizationRepository organizationRepository;
    private final Clock clock;

    public ZoneId zone() {
        return organizationRepository.findAll().stream().findFirst().map(Organization::getTimezone)
                .map(ZoneId::of).orElse(DEFAULT_ZONE);
    }

    public LocalDate today() {
        return LocalDate.now(clock.withZone(zone()));
    }
}

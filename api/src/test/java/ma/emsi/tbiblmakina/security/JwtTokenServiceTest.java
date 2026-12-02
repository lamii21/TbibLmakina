package ma.emsi.tbiblmakina.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidationException;

class JwtTokenServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-29T10:00:00Z");

    private final SecurityProperties properties = new SecurityProperties(
            new SecurityProperties.Jwt("test-secret-0123456789abcdef-0123456789", "tbiblmakina", Duration.ofMinutes(15)),
            new SecurityProperties.Refresh(Duration.ofDays(7), Duration.ofDays(30), "tbl_refresh", "/api/auth", false),
            new SecurityProperties.Lockout(5, Duration.ofMinutes(15)),
            List.of());
    private final JwtConfig config = new JwtConfig();

    @Test
    void accessTokenLastsFifteenMinutesAndCarriesRolesAndPermissions() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        JwtTokenService service = new JwtTokenService(config.jwtEncoder(properties), properties, clock);
        UUID userId = UUID.randomUUID();

        JwtTokenService.AccessToken token = service.issue(userId, "tech@atlas-demo.test", Set.of(RoleCode.TECHNICIAN));
        Jwt jwt = config.jwtDecoder(properties, clock).decode(token.value());

        assertThat(token.expiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(15)));
        assertThat(jwt.getSubject()).isEqualTo(userId.toString());
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("TECHNICIAN");
        assertThat(jwt.getClaimAsStringList("perms")).contains("WORK_ORDER_READ_ASSIGNED").doesNotContain("USER_MANAGE");
    }

    @Test
    void expiredTokenIsRejected() {
        JwtTokenService service = new JwtTokenService(config.jwtEncoder(properties), properties,
                Clock.fixed(NOW, ZoneOffset.UTC));
        String token = service.issue(UUID.randomUUID(), "a@b.test", Set.of(RoleCode.ADMIN)).value();

        // 16 min plus tard (+ tolérance d'horloge de 60 s par défaut)
        JwtDecoder decoder = config.jwtDecoder(properties, Clock.fixed(NOW.plus(Duration.ofMinutes(17)), ZoneOffset.UTC));

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtValidationException.class);
    }
}

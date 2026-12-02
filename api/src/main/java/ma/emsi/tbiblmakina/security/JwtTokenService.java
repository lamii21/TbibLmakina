package ma.emsi.tbiblmakina.security;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * Émet les access tokens (15 min par défaut). Les permissions sont incluses dans le jeton :
 * une modification de rôle prend effet au plus tard à l'expiration du jeton courant.
 *
 * <p>Claim {@code auth_method} : {@code password} ou {@code pin}. Un jeton {@code pin} ne porte
 * que le rôle OPERATOR (ADR 0008) ; {@link SecurityConfig} le vérifie encore à la lecture.
 */
@Service
@RequiredArgsConstructor
public class JwtTokenService {

    public static final String CLAIM_EMAIL = "email";
    public static final String CLAIM_ROLES = "roles";
    public static final String CLAIM_PERMISSIONS = "perms";
    public static final String CLAIM_AUTH_METHOD = "auth_method";

    private final JwtEncoder encoder;
    private final SecurityProperties properties;
    private final Clock clock;

    public AccessToken issue(UUID userId, String email, Collection<RoleCode> roles) {
        return issue(userId, email, roles, AuthMethod.PASSWORD);
    }

    public AccessToken issue(UUID userId, String email, Collection<RoleCode> roles, AuthMethod method) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(properties.jwt().accessTokenTtl());
        Set<RoleCode> effective = method.effectiveRoles(Set.copyOf(roles));
        List<String> roleNames = effective.stream().map(Enum::name).sorted().toList();
        List<String> permissions = RolePermissions.of(effective).stream().map(Enum::name).sorted().toList();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.jwt().issuer())
                .subject(userId.toString())
                .id(UUID.randomUUID().toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(CLAIM_EMAIL, email)
                .claim(CLAIM_ROLES, roleNames)
                .claim(CLAIM_PERMISSIONS, permissions)
                .claim(CLAIM_AUTH_METHOD, method.claimValue())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AccessToken(token, expiresAt);
    }

    public record AccessToken(String value, Instant expiresAt) {
    }
}

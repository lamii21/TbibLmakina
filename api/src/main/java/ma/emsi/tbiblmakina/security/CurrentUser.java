package ma.emsi.tbiblmakina.security;

import java.util.Optional;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** Accès à l'utilisateur authentifié (sujet du JWT = id utilisateur). */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static Optional<UUID> id() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwt) {
            return Optional.of(UUID.fromString(jwt.getToken().getSubject()));
        }
        return Optional.empty();
    }

    /** Vrai si l'utilisateur courant possède cette autorité (permission ou ROLE_xxx). */
    public static boolean has(Permission permission) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> permission.name().equals(a.getAuthority()));
    }

    /** Méthode d'authentification de la session courante (PASSWORD si inconnue). */
    public static AuthMethod authMethod() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwt) {
            return AuthMethod.fromClaim(jwt.getToken().getClaimAsString(JwtTokenService.CLAIM_AUTH_METHOD));
        }
        return AuthMethod.PASSWORD;
    }

    public static UUID requireId() {
        return id().orElseThrow(() -> new IllegalStateException("No authenticated user"));
    }
}

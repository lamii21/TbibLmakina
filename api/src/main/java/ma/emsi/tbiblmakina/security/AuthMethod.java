package ma.emsi.tbiblmakina.security;

import java.util.Set;

/**
 * Méthode d'authentification à l'origine d'une session (claim {@code auth_method} du JWT,
 * colonne {@code refresh_tokens.auth_method}).
 *
 * <p>Une session ouverte par PIN (portail opérateur, ADR 0008) ne porte que le rôle OPERATOR et
 * ses permissions, même si le compte possède d'autres rôles.
 */
public enum AuthMethod {
    PASSWORD,
    PIN;

    /** Valeur du claim JWT. */
    public String claimValue() {
        return name().toLowerCase();
    }

    public static AuthMethod fromClaim(String value) {
        return "pin".equalsIgnoreCase(value) ? PIN : PASSWORD;
    }

    /** Rôles effectifs d'une session : une session PIN est réduite à OPERATOR. */
    public Set<RoleCode> effectiveRoles(Set<RoleCode> accountRoles) {
        if (this == PIN) {
            return accountRoles.contains(RoleCode.OPERATOR) ? Set.of(RoleCode.OPERATOR) : Set.of();
        }
        return accountRoles;
    }
}

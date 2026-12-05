package ma.emsi.tbiblmakina.auth.dto;

import java.util.List;
import java.util.UUID;

/** Profil de l'utilisateur connecté ; l'interface adapte son menu à {@code permissions}. */
public record MeResponse(
        UUID id,
        String email,
        String firstName,
        String lastName,
        String preferredLanguage,
        SiteRef site,
        List<String> roles,
        List<String> permissions,
        /** PASSWORD ou PIN (portail opérateur, ADR 0008). */
        String authMethod,
        String employeeNumber) {

    public record SiteRef(UUID id, String code, String name) {
    }
}

package ma.emsi.tbiblmakina.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

/**
 * Réponse de /login et /refresh. {@code refreshToken} et {@code refreshTokenExpiresAt} ne sont
 * renseignés que pour le client mobile ; le web reçoit le refresh token dans un cookie HttpOnly.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        Instant accessTokenExpiresAt,
        String refreshToken,
        Instant refreshTokenExpiresAt) {
}

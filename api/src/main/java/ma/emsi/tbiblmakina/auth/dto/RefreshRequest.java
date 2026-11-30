package ma.emsi.tbiblmakina.auth.dto;

import jakarta.validation.constraints.Size;

/** Corps de /refresh et /logout pour le client mobile (le web utilise le cookie). */
public record RefreshRequest(@Size(max = 200) String refreshToken) {
}

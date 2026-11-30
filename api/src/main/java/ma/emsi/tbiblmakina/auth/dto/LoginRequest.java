package ma.emsi.tbiblmakina.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 128) String password,
        /** Libellé de l'appareil (mobile), affiché dans la liste des sessions. Facultatif. */
        @Size(max = 200) String deviceLabel) {
}

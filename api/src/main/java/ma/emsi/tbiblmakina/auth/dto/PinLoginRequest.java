package ma.emsi.tbiblmakina.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Connexion au portail opérateur (EF-10, ADR 0008). */
public record PinLoginRequest(
        @NotBlank @Size(max = 32) String employeeNumber,
        @NotBlank @Pattern(regexp = "^\\d{4}$", message = "must be 4 digits") String pin,
        @Size(max = 200) String deviceLabel) {
}

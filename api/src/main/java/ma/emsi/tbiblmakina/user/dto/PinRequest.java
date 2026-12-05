package ma.emsi.tbiblmakina.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** PIN opérateur à 4 chiffres (ADR 0008) ; la politique anti-PIN trivial est appliquée par le service. */
public record PinRequest(@NotBlank @Pattern(regexp = "^\\d{4}$", message = "must be 4 digits") String pin) {
}

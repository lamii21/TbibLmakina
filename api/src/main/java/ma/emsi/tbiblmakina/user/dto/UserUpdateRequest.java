package ma.emsi.tbiblmakina.user.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import ma.emsi.tbiblmakina.security.RoleCode;

/** Mise à jour complète. {@code version} = version lue par le client (verrouillage optimiste). */
public record UserUpdateRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @Size(max = 30) @Pattern(regexp = UserValidation.PHONE_PATTERN) String phone,
        @NotBlank @Pattern(regexp = UserValidation.LANGUAGE_PATTERN) String preferredLanguage,
        UUID siteId,
        @DecimalMin("0") BigDecimal hourlyRate,
        @NotEmpty Set<RoleCode> roles,
        boolean active,
        /** Nouveau mot de passe ; laisser vide pour ne pas le changer. */
        @Size(min = 10, max = 128)
        @Pattern(regexp = UserValidation.PASSWORD_PATTERN, message = UserValidation.PASSWORD_MESSAGE)
        String newPassword,
        /**
         * Matricule (ADR 0008). {@code null} = inchangé (clients antérieurs à la phase 3),
         * chaîne vide = matricule retiré (le PIN est alors supprimé aussi).
         */
        @Size(max = 32) @Pattern(regexp = UserValidation.EMPLOYEE_NUMBER_PATTERN) String employeeNumber,
        @NotNull Long version) {
}

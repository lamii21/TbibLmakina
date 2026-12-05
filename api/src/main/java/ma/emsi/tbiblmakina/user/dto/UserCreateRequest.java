package ma.emsi.tbiblmakina.user.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import ma.emsi.tbiblmakina.security.RoleCode;

public record UserCreateRequest(
        /** Identifiant UUID v7 généré côté client (facultatif, ADR 0002). */
        UUID id,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 10, max = 128)
        @Pattern(regexp = UserValidation.PASSWORD_PATTERN, message = UserValidation.PASSWORD_MESSAGE)
        String password,
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @Size(max = 30) @Pattern(regexp = UserValidation.PHONE_PATTERN) String phone,
        @Pattern(regexp = UserValidation.LANGUAGE_PATTERN) String preferredLanguage,
        UUID siteId,
        @DecimalMin("0") BigDecimal hourlyRate,
        @NotEmpty Set<RoleCode> roles,
        Boolean active,
        /** Matricule (portail opérateur, ADR 0008). Facultatif. */
        @Size(max = 32) @Pattern(regexp = UserValidation.EMPLOYEE_NUMBER_PATTERN) String employeeNumber) {
}

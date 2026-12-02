package ma.emsi.tbiblmakina.user.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import ma.emsi.tbiblmakina.user.User;

public record UserResponse(
        UUID id,
        String email,
        String firstName,
        String lastName,
        String phone,
        String preferredLanguage,
        SiteSummary site,
        BigDecimal hourlyRate,
        boolean active,
        boolean locked,
        Instant lockedUntil,
        Instant lastLoginAt,
        List<String> roles,
        String employeeNumber,
        /** Un PIN est défini (sa valeur n'est jamais exposée). */
        boolean hasPin,
        boolean pinLocked,
        Instant pinUpdatedAt,
        Instant createdAt,
        Instant updatedAt,
        Long version) {

    public record SiteSummary(UUID id, String code, String name) {
    }

    public static UserResponse from(User user, Instant now) {
        SiteSummary site = user.getSite() == null ? null
                : new SiteSummary(user.getSite().getId(), user.getSite().getCode(), user.getSite().getName());
        return new UserResponse(
                user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(), user.getPhone(),
                user.getPreferredLanguage(), site, user.getHourlyRate(), user.isActive(), user.isLocked(now),
                user.getLockedUntil(), user.getLastLoginAt(),
                user.roleCodes().stream().map(Enum::name).sorted(Comparator.naturalOrder()).toList(),
                user.getEmployeeNumber(), user.hasPin(), user.isPinLocked(now), user.getPinUpdatedAt(),
                user.getCreatedAt(), user.getUpdatedAt(), user.getVersion());
    }
}

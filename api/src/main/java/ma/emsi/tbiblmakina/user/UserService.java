package ma.emsi.tbiblmakina.user;

import java.time.Clock;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.push.PushDeviceService;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.auth.RefreshToken.RevokedReason;
import ma.emsi.tbiblmakina.auth.RefreshTokenService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.common.web.Pagination;
import ma.emsi.tbiblmakina.security.AuthMethod;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.site.Site;
import ma.emsi.tbiblmakina.site.SiteRepository;
import ma.emsi.tbiblmakina.user.dto.RoleResponse;
import ma.emsi.tbiblmakina.user.dto.UserCreateRequest;
import ma.emsi.tbiblmakina.user.dto.UserResponse;
import ma.emsi.tbiblmakina.user.dto.UserUpdateRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Administration des utilisateurs (réservée à ADMIN, voir UserAdminController). */
@Service
@RequiredArgsConstructor
public class UserService {

    static final Set<String> SORTABLE = Set.of("lastName", "firstName", "email", "createdAt", "lastLoginAt", "active");
    private static final Sort DEFAULT_SORT = Sort.by("lastName", "firstName");

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final SiteRepository siteRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final PushDeviceService pushDeviceService;
    private final AuditService auditService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> search(String q, RoleCode role, UUID siteId, Boolean active, Pageable pageable) {
        Pageable page = Pagination.sanitize(pageable, SORTABLE, DEFAULT_SORT);
        return PageResponse.from(
                userRepository.findAll(UserSpecifications.matches(q, role, siteId, active), page),
                user -> UserResponse.from(user, clock.instant()));
    }

    @Transactional(readOnly = true)
    public UserResponse get(UUID id) {
        return UserResponse.from(find(id), clock.instant());
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> roles() {
        return roleRepository.findAll(Sort.by("code")).stream().map(RoleResponse::from).toList();
    }

    @Transactional
    public UserResponse create(UserCreateRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict(ErrorCodes.EMAIL_ALREADY_USED, "Email already used: " + email);
        }
        String employeeNumber = blankToNull(request.employeeNumber());
        if (employeeNumber != null && userRepository.existsByEmployeeNumberIgnoreCase(employeeNumber)) {
            throw employeeNumberUsed(employeeNumber);
        }
        User user = new User(email, passwordEncoder.encode(request.password()),
                request.firstName().trim(), request.lastName().trim());
        user.setEmployeeNumber(employeeNumber);
        if (request.id() != null) {
            if (userRepository.existsById(request.id())) {
                throw ApiException.conflict(ErrorCodes.DATA_INTEGRITY_VIOLATION, "Id already used");
            }
            user.assignId(request.id());
        }
        user.setPhone(blankToNull(request.phone()));
        user.setPreferredLanguage(request.preferredLanguage() == null ? "fr" : request.preferredLanguage());
        user.setSite(resolveSite(request.siteId()));
        user.setHourlyRate(request.hourlyRate());
        user.setActive(request.active() == null || request.active());
        user.replaceRoles(resolveRoles(request.roles()));
        User saved = userRepository.saveAndFlush(user);
        auditService.record("User", saved.getId(), AuditAction.CREATE,
                Map.of("email", email, "roles", sortedNames(request.roles())));
        return UserResponse.from(saved, clock.instant());
    }

    @Transactional
    public UserResponse update(UUID id, UserUpdateRequest request) {
        User user = find(id);
        ApiException.checkVersion(request.version(), user.getVersion());

        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw ApiException.conflict(ErrorCodes.EMAIL_ALREADY_USED, "Email already used: " + email);
        }
        guardAdminChanges(user, request.roles(), request.active());
        String employeeNumber = request.employeeNumber() == null ? user.getEmployeeNumber()
                : blankToNull(request.employeeNumber());
        if (employeeNumber != null && userRepository.existsByEmployeeNumberIgnoreCaseAndIdNot(employeeNumber, id)) {
            throw employeeNumberUsed(employeeNumber);
        }

        Map<String, Object> changes = new LinkedHashMap<>();
        track(changes, "email", user.getEmail(), email);
        track(changes, "active", user.isActive(), request.active());
        track(changes, "roles", sortedNames(user.roleCodes()), sortedNames(request.roles()));
        track(changes, "siteId", user.getSite() == null ? null : user.getSite().getId(), request.siteId());
        track(changes, "employeeNumber", user.getEmployeeNumber(), employeeNumber);

        boolean deactivated = user.isActive() && !request.active();
        user.setEmail(email);
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setPhone(blankToNull(request.phone()));
        user.setPreferredLanguage(request.preferredLanguage());
        user.setSite(resolveSite(request.siteId()));
        user.setHourlyRate(request.hourlyRate());
        user.setActive(request.active());
        user.replaceRoles(resolveRoles(request.roles()));
        user.setEmployeeNumber(employeeNumber);
        // Un PIN n'a de sens que pour un opérateur doté d'un matricule (contrainte en base, ADR 0008).
        if (user.hasPin() && (employeeNumber == null || !user.hasRole(RoleCode.OPERATOR))) {
            user.clearPin(clock.instant());
            refreshTokenService.revokeAll(id, AuthMethod.PIN, RevokedReason.ADMIN_REVOKED);
            changes.put("pin", "removed");
        }
        if (request.newPassword() != null && !request.newPassword().isBlank()) {
            user.changePasswordHash(passwordEncoder.encode(request.newPassword()));
            changes.put("password", "changed");
        }
        if (deactivated) {
            refreshTokenService.revokeAll(id, RevokedReason.USER_DISABLED);
        }
        auditService.record("User", id, AuditAction.UPDATE, changes);
        userRepository.flush(); // version et updated_at à jour dans la réponse
        return UserResponse.from(user, clock.instant());
    }

    @Transactional
    public void delete(UUID id) {
        User user = find(id);
        if (isCurrentUser(id)) {
            throw ApiException.conflict(ErrorCodes.SELF_LOCKOUT, "You cannot delete your own account");
        }
        ensureNotLastAdmin(user);
        user.markDeleted(clock.instant());
        user.setActive(false);
        refreshTokenService.revokeAll(id, RevokedReason.USER_DISABLED);
        pushDeviceService.removeAll(id);
        auditService.record("User", id, AuditAction.DELETE, Map.of("email", user.getEmail()));
    }

    /** Déconnexion à distance (ex. téléphone perdu, ENF-20). */
    @Transactional
    public int revokeSessions(UUID id) {
        find(id);
        int revoked = refreshTokenService.revokeAll(id, RevokedReason.ADMIN_REVOKED);
        // Téléphone perdu : il ne reçoit plus de notifications push (EF-45).
        int devices = pushDeviceService.removeAll(id);
        auditService.record("User", id, AuditAction.SESSIONS_REVOKED, Map.of("count", revoked, "pushDevices", devices));
        return revoked;
    }

    @Transactional
    public UserResponse unlock(UUID id) {
        User user = find(id);
        user.unlock();
        auditService.record("User", id, AuditAction.UPDATE, Map.of("unlocked", true));
        userRepository.flush();
        return UserResponse.from(user, clock.instant());
    }

    /**
     * Définit ou réinitialise le PIN d'un opérateur (ADR 0008). Les sessions PIN ouvertes sont
     * révoquées : un PIN réinitialisé est peut-être compromis.
     */
    @Transactional
    public UserResponse setPin(UUID id, String pin) {
        User user = find(id);
        if (!user.hasRole(RoleCode.OPERATOR)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.PIN_REQUIRES_OPERATOR,
                    "Only an OPERATOR can have a PIN");
        }
        if (user.getEmployeeNumber() == null) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.PIN_REQUIRES_EMPLOYEE_NUMBER,
                    "Set an employee number before the PIN");
        }
        PinPolicy.check(pin);
        boolean reset = user.hasPin();
        user.changePinHash(passwordEncoder.encode(pin), clock.instant());
        int revoked = refreshTokenService.revokeAll(id, AuthMethod.PIN, RevokedReason.ADMIN_REVOKED);
        auditService.record("User", id, AuditAction.UPDATE,
                Map.of("pin", reset ? "reset" : "set", "pinSessionsRevoked", revoked));
        userRepository.flush();
        return UserResponse.from(user, clock.instant());
    }

    @Transactional
    public UserResponse clearPin(UUID id) {
        User user = find(id);
        if (user.hasPin()) {
            user.clearPin(clock.instant());
            int revoked = refreshTokenService.revokeAll(id, AuthMethod.PIN, RevokedReason.ADMIN_REVOKED);
            auditService.record("User", id, AuditAction.UPDATE, Map.of("pin", "removed", "pinSessionsRevoked", revoked));
            userRepository.flush();
        }
        return UserResponse.from(user, clock.instant());
    }

    private static ApiException employeeNumberUsed(String employeeNumber) {
        return ApiException.conflict(ErrorCodes.EMPLOYEE_NUMBER_ALREADY_USED,
                "Employee number already used: " + employeeNumber);
    }

    private void guardAdminChanges(User user, Set<RoleCode> newRoles, boolean newActive) {
        boolean losesAdmin = user.hasRole(RoleCode.ADMIN) && (!newRoles.contains(RoleCode.ADMIN) || !newActive);
        if (!losesAdmin) {
            return;
        }
        if (isCurrentUser(user.getId())) {
            throw ApiException.conflict(ErrorCodes.SELF_LOCKOUT,
                    "You cannot remove your own administrator access");
        }
        ensureNotLastAdmin(user);
    }

    private void ensureNotLastAdmin(User user) {
        if (user.hasRole(RoleCode.ADMIN) && user.isActive()
                && userRepository.countActiveWithRole(RoleCode.ADMIN) <= 1) {
            throw ApiException.conflict(ErrorCodes.LAST_ADMIN, "At least one active administrator is required");
        }
    }

    private User find(UUID id) {
        return userRepository.findById(id).orElseThrow(() -> ApiException.notFound("User", id));
    }

    private Site resolveSite(UUID siteId) {
        return siteId == null ? null
                : siteRepository.findById(siteId).orElseThrow(() -> ApiException.notFound("Site", siteId));
    }

    private Set<Role> resolveRoles(Set<RoleCode> codes) {
        List<Role> roles = roleRepository.findByCodeIn(codes);
        if (roles.size() != codes.size()) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "Unknown role in " + codes);
        }
        return new HashSet<>(roles);
    }

    private static boolean isCurrentUser(UUID id) {
        return CurrentUser.id().map(id::equals).orElse(false);
    }

    private static void track(Map<String, Object> changes, String field, Object before, Object after) {
        if (!Objects.equals(before, after)) {
            Map<String, Object> diff = new LinkedHashMap<>();
            diff.put("before", before);
            diff.put("after", after);
            changes.put(field, diff);
        }
    }

    private static List<String> sortedNames(Set<RoleCode> roles) {
        return EnumSet.copyOf(roles).stream().map(Enum::name).toList();
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

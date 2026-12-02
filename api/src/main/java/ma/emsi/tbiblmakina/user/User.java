package ma.emsi.tbiblmakina.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.emsi.tbiblmakina.common.domain.BaseEntity;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.site.Site;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "users")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseEntity {

    @Column(nullable = false, length = 254)
    private String email;

    @Setter(AccessLevel.NONE)
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(length = 30)
    private String phone;

    @Column(name = "preferred_language", nullable = false, length = 2)
    private String preferredLanguage = "fr";

    /** Site de rattachement ; null = accès à tous les sites (direction, administrateur). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "site_id")
    private Site site;

    /** Coût horaire de main-d'œuvre (EF-51). */
    @Column(name = "hourly_rate", precision = 12, scale = 2)
    private BigDecimal hourlyRate;

    @Column(nullable = false)
    private boolean active = true;

    @Setter(AccessLevel.NONE)
    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    @Setter(AccessLevel.NONE)
    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Setter(AccessLevel.NONE)
    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    /** Matricule (portail opérateur, ADR 0008) ; unique parmi les comptes actifs. */
    @Column(name = "employee_number", length = 32)
    private String employeeNumber;

    /** PIN à 4 chiffres haché en Argon2id ; jamais exposé. */
    @Setter(AccessLevel.NONE)
    @Column(name = "pin_hash")
    private String pinHash;

    @Setter(AccessLevel.NONE)
    @Column(name = "pin_updated_at")
    private Instant pinUpdatedAt;

    @Setter(AccessLevel.NONE)
    @Column(name = "pin_failed_attempts", nullable = false)
    private int pinFailedAttempts;

    @Setter(AccessLevel.NONE)
    @Column(name = "pin_locked_until")
    private Instant pinLockedUntil;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<Role> roles = new HashSet<>();

    public User(String email, String passwordHash, String firstName, String lastName) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.firstName = firstName;
        this.lastName = lastName;
    }

    public Set<RoleCode> roleCodes() {
        return roles.stream().map(Role::getCode).collect(Collectors.toUnmodifiableSet());
    }

    public boolean hasRole(RoleCode code) {
        return roleCodes().contains(code);
    }

    public void replaceRoles(Set<Role> newRoles) {
        roles.clear();
        roles.addAll(newRoles);
    }

    public void changePasswordHash(String newHash) {
        this.passwordHash = newHash;
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    /** Protection force brute (OWASP) : verrouillage temporaire après N échecs consécutifs. */
    public void registerFailedLogin(Instant now, int maxAttempts, Duration lockDuration) {
        failedLoginAttempts++;
        if (failedLoginAttempts >= maxAttempts) {
            lockedUntil = now.plus(lockDuration);
            failedLoginAttempts = 0;
        }
    }

    public void registerSuccessfulLogin(Instant now) {
        failedLoginAttempts = 0;
        lockedUntil = null;
        lastLoginAt = now;
    }

    public void unlock() {
        failedLoginAttempts = 0;
        lockedUntil = null;
        pinFailedAttempts = 0;
        pinLockedUntil = null;
    }

    public boolean hasPin() {
        return pinHash != null;
    }

    public void changePinHash(String newHash, Instant now) {
        this.pinHash = newHash;
        this.pinUpdatedAt = now;
        this.pinFailedAttempts = 0;
        this.pinLockedUntil = null;
    }

    public void clearPin(Instant now) {
        changePinHash(null, now);
    }

    public boolean isPinLocked(Instant now) {
        return pinLockedUntil != null && pinLockedUntil.isAfter(now);
    }

    /** Même règle que le mot de passe, avec un compteur distinct (ADR 0008). */
    public void registerFailedPin(Instant now, int maxAttempts, Duration lockDuration) {
        pinFailedAttempts++;
        if (pinFailedAttempts >= maxAttempts) {
            pinLockedUntil = now.plus(lockDuration);
            pinFailedAttempts = 0;
        }
    }

    public void registerSuccessfulPinLogin(Instant now) {
        pinFailedAttempts = 0;
        pinLockedUntil = null;
        lastLoginAt = now;
    }

    public String fullName() {
        return firstName + " " + lastName;
    }
}

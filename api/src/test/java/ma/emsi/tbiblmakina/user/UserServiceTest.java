package ma.emsi.tbiblmakina.user;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.auth.RefreshTokenService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.push.PushDeviceService;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.site.SiteRepository;
import ma.emsi.tbiblmakina.user.dto.UserUpdateRequest;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

/** Règle « au moins un administrateur actif » (non testable en intégration : base partagée). */
class UserServiceTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final UserService service = new UserService(userRepository, roleRepository, mock(SiteRepository.class),
            mock(PasswordEncoder.class), mock(RefreshTokenService.class), mock(PushDeviceService.class),
            mock(AuditService.class),
            Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"), ZoneOffset.UTC));

    @Test
    void lastActiveAdministratorCannotBeDemoted() {
        User lastAdmin = adminUser();
        when(userRepository.findById(lastAdmin.getId())).thenReturn(Optional.of(lastAdmin));
        when(userRepository.existsByEmailIgnoreCaseAndIdNot(any(), any())).thenReturn(false);
        when(userRepository.countActiveWithRole(RoleCode.ADMIN)).thenReturn(1L);

        UserUpdateRequest request = new UserUpdateRequest(lastAdmin.getEmail(), "A", "B", null, "fr", null, null,
                Set.of(RoleCode.TECHNICIAN), true, null, null, 0L);

        assertThatThrownBy(() -> service.update(lastAdmin.getId(), request))
                .isInstanceOf(ApiException.class)
                .extracting("code").isEqualTo("LAST_ADMIN");
    }

    @Test
    void lastActiveAdministratorCannotBeDeleted() {
        User lastAdmin = adminUser();
        when(userRepository.findById(lastAdmin.getId())).thenReturn(Optional.of(lastAdmin));
        when(userRepository.countActiveWithRole(RoleCode.ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service.delete(lastAdmin.getId()))
                .isInstanceOf(ApiException.class)
                .extracting("code").isEqualTo("LAST_ADMIN");
    }

    private User adminUser() {
        Role adminRole = mock(Role.class);
        when(adminRole.getCode()).thenReturn(RoleCode.ADMIN);
        User user = new User("admin@it.test", "hash", "A", "B");
        user.assignId(UUID.randomUUID());
        ReflectionTestUtils.setField(user, "version", 0L);
        user.replaceRoles(Set.of(adminRole));
        when(roleRepository.findByCodeIn(any())).thenReturn(List.of());
        return user;
    }
}

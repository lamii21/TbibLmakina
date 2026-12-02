package ma.emsi.tbiblmakina.security;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

/** ENF-20 : le cookie non Secure (démo HTTP) n'est accepté que dans le profil demo. */
class InsecureCookieGuardTest {

    private static MockEnvironment profiles(String... active) {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles(active);
        return environment;
    }

    @Test
    void secureCookieIsAlwaysAccepted() {
        assertThatCode(() -> InsecureCookieGuard.check(false, profiles())).doesNotThrowAnyException();
        assertThatCode(() -> InsecureCookieGuard.check(false, profiles("docker"))).doesNotThrowAnyException();
    }

    @Test
    void insecureCookieIsAcceptedInTheDemoProfile() {
        assertThatCode(() -> InsecureCookieGuard.check(true, profiles("docker", "demo"))).doesNotThrowAnyException();
    }

    @Test
    void insecureCookieOutsideTheDemoProfilePreventsStartup() {
        assertThatThrownBy(() -> InsecureCookieGuard.check(true, profiles("docker")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("HTTPS");
        assertThatThrownBy(() -> InsecureCookieGuard.check(true, profiles()))
                .isInstanceOf(IllegalStateException.class);
    }
}

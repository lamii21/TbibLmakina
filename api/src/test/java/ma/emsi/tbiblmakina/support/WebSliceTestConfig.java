package ma.emsi.tbiblmakina.support;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import ma.emsi.tbiblmakina.common.error.ProblemFactory;
import ma.emsi.tbiblmakina.security.JwtConfig;
import ma.emsi.tbiblmakina.security.ProblemResponseWriter;
import ma.emsi.tbiblmakina.security.SecurityConfig;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/** À importer dans les tests @WebMvcTest : sécurité réelle de l'API + horloge figée. */
@TestConfiguration
@Import({SecurityConfig.class, JwtConfig.class, ProblemResponseWriter.class, ProblemFactory.class})
public class WebSliceTestConfig {

    public static final Instant NOW = Instant.parse("2026-11-29T10:00:00Z");

    @Bean
    Clock clock() {
        return Clock.fixed(NOW, ZoneOffset.UTC);
    }
}

package ma.emsi.tbiblmakina.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Remplace MinIO par un stockage en mémoire dans les tests d'intégration. */
@TestConfiguration(proxyBeanMethods = false)
public class TestStorageConfig {

    @Bean
    @Primary
    InMemoryFileStorage inMemoryFileStorage() {
        return new InMemoryFileStorage();
    }
}

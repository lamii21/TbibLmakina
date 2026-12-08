package ma.emsi.tbiblmakina.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Arrays;
import java.util.HashSet;
import java.util.UUID;
import ma.emsi.tbiblmakina.security.JwtTokenService;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.RoleRepository;
import ma.emsi.tbiblmakina.user.User;
import ma.emsi.tbiblmakina.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Base des tests d'intégration : application complète contre un vrai PostgreSQL 16 + pgvector
 * (Testcontainers), migrations Flyway comprises. Un seul conteneur partagé par toutes les
 * classes (contexte Spring mis en cache). Ignorés en local sans Docker, obligatoires en CI
 * (voir {@link DockerRequiredInCi}).
 *
 * <p>Les fichiers sont stockés en mémoire ({@link InMemoryFileStorage}) : MinIO n'est pas nécessaire.
 *
 * <p>La base est partagée : chaque test crée ses propres données avec des valeurs uniques.
 */
@SpringBootTest(properties = {
        // Les tâches planifiées et l'abonnement MQTT sont appelés directement par les tests.
        "app.scheduling.enabled=false",
        "app.telemetry.mqtt.enabled=false"})
@Import({TestStorageConfig.class, TestPushConfig.class})
@AutoConfigureMockMvc
@ExtendWith(DockerRequiredInCi.class)
public abstract class AbstractIntegrationTest {

    public static final String TEST_PASSWORD = "Passw0rd-Test!";

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("pgvector/pgvector:pg16").asCompatibleSubstituteFor("postgres"));

    static {
        if (DockerRequiredInCi.isCi() || DockerClientFactory.instance().isDockerAvailable()) {
            POSTGRES.start();
        }
    }

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected RoleRepository roleRepository;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    protected JwtTokenService jwtTokenService;

    /** Crée un utilisateur actif (mot de passe {@link #TEST_PASSWORD}) avec un e-mail unique. */
    protected User createUser(RoleCode... roles) {
        String email = Arrays.stream(roles).map(r -> r.name().toLowerCase()).findFirst().orElse("user")
                + "-" + UUID.randomUUID().toString().substring(0, 8) + "@it.test";
        User user = new User(email, passwordEncoder.encode(TEST_PASSWORD), "Test", roles.length > 0 ? roles[0].name() : "User");
        user.replaceRoles(new HashSet<>(roleRepository.findByCodeIn(Arrays.asList(roles))));
        return userRepository.saveAndFlush(user);
    }

    /** En-tête Authorization avec un access token valide pour cet utilisateur. */
    protected String bearer(User user) {
        return "Bearer " + jwtTokenService.issue(user.getId(), user.getEmail(), user.roleCodes()).value();
    }

    protected JsonNode json(MvcResult result) throws Exception {
        // Octets lus directement : JSON est en UTF-8 (RFC 8259), quel que soit le charset annoncé.
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }

    protected String toJson(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}

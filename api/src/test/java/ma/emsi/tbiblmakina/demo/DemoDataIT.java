package ma.emsi.tbiblmakina.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import ma.emsi.tbiblmakina.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("demo")
class DemoDataIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private DemoDataSeeder seeder;

    @Test
    void seedsTheFictionalCompany() {
        assertThat(count("SELECT count(*) FROM organization")).isEqualTo(1);
        assertThat(count("SELECT count(*) FROM sites WHERE code IN ('CAS','TNG')")).isEqualTo(2);
        assertThat(count("""
                SELECT count(*) FROM areas a JOIN sites s ON s.id = a.site_id
                WHERE a.type = 'LINE' AND s.code IN ('CAS','TNG')""")).isEqualTo(6);
        assertThat(count("""
                SELECT count(*) FROM equipment e JOIN areas a ON a.id = e.area_id JOIN sites s ON s.id = a.site_id
                WHERE s.code IN ('CAS','TNG')""")).isEqualTo(40);
        assertThat(count("SELECT count(*) FROM users WHERE email LIKE '%@atlas-demo.test'")).isEqualTo(12);
        assertThat(count("SELECT count(*) FROM meters m JOIN equipment e ON e.id = m.equipment_id "
                + "WHERE e.code LIKE 'CAS-%' OR e.code LIKE 'TNG-%'")).isGreaterThanOrEqualTo(40);
    }

    @Test
    void demoUsersCoverAllSixRoles() {
        List<String> roles = jdbc.queryForList("""
                SELECT DISTINCT r.code FROM users u
                JOIN user_roles ur ON ur.user_id = u.id JOIN roles r ON r.id = ur.role_id
                WHERE u.email LIKE '%@atlas-demo.test' ORDER BY r.code""", String.class);
        assertThat(roles).hasSize(6);
    }

    @Test
    void demoTechnicianCanLogInWithDocumentedPassword() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("email", "hamza.ouazzani@atlas-demo.test", "password", "Demo@2026!"))))
                .andExpect(status().isOk());
    }

    @Test
    void seederIsIdempotent() {
        ApplicationArguments noArgs = new DefaultApplicationArguments();
        seeder.run(noArgs);
        assertThat(count("SELECT count(*) FROM users WHERE email LIKE '%@atlas-demo.test'")).isEqualTo(12);
    }

    private long count(String sql) {
        Long value = jdbc.queryForObject(sql, Long.class);
        return value == null ? 0 : value;
    }
}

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
    void demoOperatorLogsInWithEmployeeNumberAndDocumentedPin() throws Exception {
        mvc.perform(post("/api/auth/pin-login").contentType(MediaType.APPLICATION_JSON)
                        .with(r -> { r.setRemoteAddr("10.55.0.1"); return r; })
                        .content(toJson(Map.of("employeeNumber", "OP-0001", "pin", "4739"))))
                .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT pin_hash FROM users WHERE employee_number = 'OP-0002'", String.class))
                .startsWith("$argon2id$");
    }

    @Test
    void seedsWorkRequestsAndWorkOrdersCoveringEveryStatus() {
        String demoEquipment = "(SELECT id FROM equipment WHERE code LIKE 'CAS-%' OR code LIKE 'TNG-%')";
        assertThat(jdbc.queryForList("SELECT DISTINCT status FROM work_orders WHERE equipment_id IN " + demoEquipment,
                String.class)).containsExactlyInAnyOrder("NEW", "PLANNED", "IN_PROGRESS", "WAITING_PARTS", "DONE",
                "CLOSED", "CANCELLED");
        assertThat(jdbc.queryForList("SELECT DISTINCT status FROM work_requests WHERE equipment_id IN " + demoEquipment,
                String.class)).containsExactlyInAnyOrder("NEW", "ACCEPTED", "REJECTED", "CONVERTED");
        assertThat(count("SELECT count(*) FROM failure_codes WHERE code IN ('LEAK','WEAR','REPLACE')")).isEqualTo(3);
        // Chaque équipement arrêté a un arrêt ouvert (DI ou OT) : l'état de la démo est cohérent.
        assertThat(count("""
                SELECT count(*) FROM equipment e
                WHERE e.status IN ('DOWN', 'UNDER_MAINTENANCE') AND (e.code LIKE 'CAS-%' OR e.code LIKE 'TNG-%')
                  AND NOT EXISTS (SELECT 1 FROM work_orders wo WHERE wo.equipment_id = e.id
                                  AND wo.downtime_start IS NOT NULL AND wo.downtime_end IS NULL)
                  AND NOT EXISTS (SELECT 1 FROM work_requests wr WHERE wr.equipment_id = e.id
                                  AND wr.equipment_stopped AND wr.status IN ('NEW', 'ACCEPTED'))""")).isZero();
        // Les OT planifiés sur des équipements critiques de la démo ont leur check-list de consignation
        // (base partagée : on ignore les OT créés par les autres tests, ex. LockoutIT).
        assertThat(count("""
                SELECT count(*) FROM work_orders wo JOIN equipment e ON e.id = wo.equipment_id
                WHERE e.criticality = 'A' AND wo.status = 'PLANNED' AND wo.loto_required
                  AND (e.code LIKE 'CAS-%' OR e.code LIKE 'TNG-%')
                  AND EXISTS (SELECT 1 FROM work_order_lockout_steps s WHERE s.work_order_id = wo.id)""")).isEqualTo(2);
    }

    @Test
    void seedsPreventivePlansWithPastCompletionsAndTelemetry() {
        String demoPlans = "FROM preventive_plans p JOIN equipment e ON e.id = p.equipment_id "
                + "WHERE e.code LIKE 'CAS-%' OR e.code LIKE 'TNG-%'";
        assertThat(count("SELECT count(*) " + demoPlans)).isEqualTo(8);
        assertThat(jdbc.queryForList("SELECT DISTINCT p.trigger_type " + demoPlans, String.class))
                .containsExactlyInAnyOrder("CALENDAR", "METER", "MIXED");
        assertThat(count("SELECT count(*) FROM plan_tasks t JOIN preventive_plans p ON p.id = t.plan_id "
                + "JOIN equipment e ON e.id = p.equipment_id WHERE e.code LIKE 'CAS-%' OR e.code LIKE 'TNG-%'"))
                .isGreaterThanOrEqualTo(24);
        assertThat(count("""
                SELECT count(*) FROM work_orders wo JOIN equipment e ON e.id = wo.equipment_id
                WHERE wo.type = 'PREVENTIVE' AND wo.status = 'CLOSED' AND wo.actual_end IS NOT NULL
                  AND (e.code LIKE 'CAS-%' OR e.code LIKE 'TNG-%')""")).isEqualTo(9);

        // Échéances calculées (cache de tri) : un plan en retard, la vidange due dans 48 h de marche.
        assertThat(jdbc.queryForObject("""
                SELECT p.next_due_date < CURRENT_DATE FROM preventive_plans p JOIN equipment e ON e.id = p.equipment_id
                WHERE e.code = 'CAS-PRS-02'""", Boolean.class)).isTrue();
        assertThat(jdbc.queryForObject("""
                SELECT p.next_due_meter_value - m.current_value FROM preventive_plans p
                JOIN meters m ON m.id = p.meter_id JOIN equipment e ON e.id = p.equipment_id WHERE e.code = 'CAS-CMP-01'
                """, java.math.BigDecimal.class)).isEqualByComparingTo("48");

        // Compteurs reliés à la télémétrie du simulateur, seuil de température sur les presses.
        Map<String, Object> temperature = jdbc.queryForMap("""
                SELECT m.telemetry_key, m.alert_high FROM meters m JOIN equipment e ON e.id = m.equipment_id
                WHERE e.code = 'CAS-PRS-01' AND m.name = 'Température'""");
        assertThat(temperature.get("telemetry_key")).isEqualTo("temperature");
        assertThat((java.math.BigDecimal) temperature.get("alert_high")).isEqualByComparingTo("60");
        assertThat(count("""
                SELECT count(*) FROM meters m JOIN equipment e ON e.id = m.equipment_id
                WHERE e.code = 'TNG-ROB-01' AND m.telemetry_key IN ('runHours', 'cycles')""")).isEqualTo(2);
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

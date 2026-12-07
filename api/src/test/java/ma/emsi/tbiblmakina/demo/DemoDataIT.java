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
                  AND (e.code LIKE 'CAS-%' OR e.code LIKE 'TNG-%')""")).isEqualTo(9 + 20);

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
    void seedsTheReferenceHistory() {
        String history = """
                FROM work_orders wo JOIN equipment e ON e.id = wo.equipment_id
                WHERE wo.status = 'CLOSED' AND wo.actual_end < now() - interval '14 days'
                  AND (e.code LIKE 'CAS-%' OR e.code LIKE 'TNG-%')""";
        // + 7 réalisations du DemoPreventiveSeeder de plus de 14 jours.
        assertThat(count("SELECT count(*) " + history)).isEqualTo(DemoHistorySeeder.size() + 7);
        // Correctifs : issus d'une DI « machine à l'arrêt », arrêt horodaté et codés.
        assertThat(count("SELECT count(*) " + history + """
                 AND wo.type = 'CORRECTIVE' AND wo.work_request_id IS NOT NULL AND wo.downtime_start IS NOT NULL
                 AND wo.downtime_end > wo.actual_end AND wo.actual_start > wo.downtime_start
                 AND wo.symptom_code_id IS NOT NULL AND wo.cause_code_id IS NOT NULL AND wo.remedy_code_id IS NOT NULL
                 AND EXISTS (SELECT 1 FROM work_order_labor l WHERE l.work_order_id = wo.id)""")).isEqualTo(31);
        // Préventifs sans arrêt.
        assertThat(count("SELECT count(*) " + history + " AND wo.type = 'PREVENTIVE' AND wo.downtime_start IS NOT NULL"))
                .isZero();
        // Machines à problème en tête du Pareto des pannes.
        assertThat(jdbc.queryForList("""
                SELECT e.code FROM work_orders wo JOIN equipment e ON e.id = wo.equipment_id
                WHERE wo.type = 'CORRECTIVE' AND wo.status = 'CLOSED' AND (e.code LIKE 'CAS-%' OR e.code LIKE 'TNG-%')
                GROUP BY e.code ORDER BY count(*) DESC, e.code LIMIT 3""", String.class))
                .containsExactly("CAS-PRS-02", "TNG-CNV-02", "CAS-TRN-03");
    }

    @Test
    void numbersCarryTheYearOfTheirCreationDate() {
        // AAAA de OT-AAAA-NNNNNN / DI-… / DA-… = année de created_at dans le fuseau de l'organisation,
        // y compris pour l'historique de référence qui remonte à l'année précédente.
        String mismatch = """
                SELECT count(*) FROM %s x %s
                WHERE substring(x.number from 4 for 4)::int
                      <> extract(year from x.created_at AT TIME ZONE (SELECT timezone FROM organization LIMIT 1))""";
        String demoEquipment = "JOIN equipment e ON e.id = x.equipment_id AND (e.code LIKE 'CAS-%' OR e.code LIKE 'TNG-%')";
        assertThat(count("SELECT count(*) FROM work_orders x " + demoEquipment)).isGreaterThanOrEqualTo(60);
        assertThat(count(mismatch.formatted("work_orders", demoEquipment))).isZero();
        assertThat(count(mismatch.formatted("work_requests", demoEquipment))).isZero();
        assertThat(count(mismatch.formatted("purchase_requests",
                "JOIN parts p ON p.id = x.part_id AND p.warehouse IN ('MAG-CAS', 'MAG-TNG')"))).isZero();
    }

    @Test
    void seedsTheStockConsistentWithItsLedger() {
        String demoParts = "FROM parts p WHERE p.warehouse IN ('MAG-CAS', 'MAG-TNG')";
        assertThat(count("SELECT count(*) " + demoParts)).isEqualTo(40);
        assertThat(count("SELECT count(*) FROM suppliers WHERE name LIKE '%(démo)'")).isEqualTo(6);
        assertThat(count("SELECT count(*) " + demoParts
                + " AND NOT EXISTS (SELECT 1 FROM equipment_parts ep WHERE ep.part_id = p.id)")).isZero();
        // Le cache de chaque pièce est égal à la somme de son journal, jamais négatif.
        assertThat(count("SELECT count(*) " + demoParts + """
                 AND p.quantity_on_hand <> (SELECT COALESCE(sum(CASE WHEN m.type = 'ISSUE' THEN -m.quantity
                                                ELSE m.quantity END), 0)
                                            FROM stock_movements m WHERE m.part_id = p.id)""")).isZero();
        assertThat(count("SELECT count(DISTINCT m.type) FROM stock_movements m JOIN parts p ON p.id = m.part_id "
                + "WHERE p.warehouse IN ('MAG-CAS', 'MAG-TNG')")).isEqualTo(4);
        // Toute sortie de la démo est sur un OT et valorisée au PMP du moment (> 0).
        assertThat(count("""
                SELECT count(*) FROM stock_movements m JOIN parts p ON p.id = m.part_id
                WHERE p.warehouse IN ('MAG-CAS', 'MAG-TNG') AND m.type = 'ISSUE'
                  AND (m.work_order_id IS NULL OR m.unit_cost <= 0)""")).isZero();
        assertThat(count("SELECT count(*) FROM stock_movements m JOIN parts p ON p.id = m.part_id "
                + "WHERE p.warehouse IN ('MAG-CAS', 'MAG-TNG') AND m.occurred_at < now() - interval '330 days'"))
                .isPositive();

        // Trois pièces sous le seuil, chacune avec sa demande ouverte : une envoyée, deux brouillons automatiques.
        assertThat(jdbc.queryForList("SELECT p.reference " + demoParts
                + " AND p.min_stock > 0 AND p.quantity_on_hand - p.quantity_reserved < p.min_stock ORDER BY p.reference",
                String.class)).containsExactly("CRR-SPA-1250", "FLT-SEP-GA22", "FLX-HP-DN12");
        assertThat(jdbc.queryForList("""
                SELECT p.reference || ':' || r.status || ':' || r.auto_generated FROM purchase_requests r
                JOIN parts p ON p.id = r.part_id WHERE p.warehouse IN ('MAG-CAS', 'MAG-TNG')
                  AND r.status IN ('DRAFT', 'SENT') ORDER BY p.reference""", String.class))
                .containsExactly("CRR-SPA-1250:DRAFT:true", "FLT-SEP-GA22:SENT:false", "FLX-HP-DN12:DRAFT:true");
        assertThat(count("""
                SELECT count(*) FROM purchase_requests r JOIN parts p ON p.id = r.part_id
                WHERE p.warehouse IN ('MAG-CAS', 'MAG-TNG') AND r.status = 'RECEIVED'
                  AND NOT EXISTS (SELECT 1 FROM stock_movements m WHERE m.purchase_request_id = r.id
                                  AND m.type = 'RECEIPT')""")).isZero();

        // Scénario Playwright : graisse de broche, 4 en stock, seuil 3, aucune réservation ni demande ouverte.
        Map<String, Object> grease = jdbc.queryForMap("""
                SELECT quantity_on_hand, quantity_reserved, min_stock,
                    (SELECT count(*) FROM purchase_requests r WHERE r.part_id = p.id AND r.status IN ('DRAFT', 'SENT'))
                        AS open_requests
                FROM parts p WHERE reference = 'GRS-BRO-400'""");
        assertThat((java.math.BigDecimal) grease.get("quantity_on_hand")).isEqualByComparingTo("4");
        assertThat((java.math.BigDecimal) grease.get("quantity_reserved")).isEqualByComparingTo("0");
        assertThat((java.math.BigDecimal) grease.get("min_stock")).isEqualByComparingTo("3");
        assertThat(((Number) grease.get("open_requests")).longValue()).isZero();
        assertThat(count("""
                SELECT count(*) FROM equipment_parts ep JOIN parts p ON p.id = ep.part_id
                JOIN equipment e ON e.id = ep.equipment_id WHERE p.reference = 'GRS-BRO-400' AND e.code = 'CAS-TRN-03'"""))
                .isEqualTo(1);

        // Réservations sur l'OT planifié de la presse 250 t, sans faire passer les pièces sous le seuil.
        assertThat(count("""
                SELECT count(*) FROM work_order_parts l JOIN work_orders wo ON wo.id = l.work_order_id
                JOIN equipment e ON e.id = wo.equipment_id
                WHERE e.code = 'CAS-PRS-02' AND wo.status = 'PLANNED' AND l.quantity_reserved > 0""")).isEqualTo(2);
        // Classes ABC calculées sur la consommation des 12 derniers mois. Le classement porte sur toutes
        // les pièces de la base (partagée avec les autres tests) : on vérifie que chaque pièce de démo est
        // classée et qu'une pièce plus consommée n'a jamais une classe moins bonne.
        assertThat(count("SELECT count(*) " + demoParts + " AND p.abc_class IS NULL")).isZero();
        assertThat(count("""
                WITH v AS (
                    SELECT p.id, p.abc_class, COALESCE((
                        SELECT sum(CASE m.type WHEN 'ISSUE' THEN m.quantity ELSE -m.quantity END * m.unit_cost)
                        FROM stock_movements m WHERE m.part_id = p.id AND m.type IN ('ISSUE', 'RETURN')
                          AND m.occurred_at >= now() - interval '365 days'), 0) AS consumed
                    FROM parts p WHERE p.warehouse IN ('MAG-CAS', 'MAG-TNG'))
                SELECT count(*) FROM v a JOIN v b ON a.consumed > b.consumed AND a.abc_class > b.abc_class
                """)).isZero();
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

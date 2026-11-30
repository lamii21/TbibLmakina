package ma.emsi.tbiblmakina;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** Migrations Flyway V1 à V7 appliquées sur PostgreSQL réel, cohérentes avec les entités (ddl-auto=validate). */
class SchemaIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void healthEndpointReportsDatabaseUp() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.database").value("UP"));
    }

    @Test
    void extensionsAndAllTablesExist() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM pg_extension WHERE extname IN ('vector','pgcrypto')",
                Integer.class)).isEqualTo(2);

        List<String> tables = jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public'", String.class);
        assertThat(tables).contains(
                "organization", "sites", "areas", "users", "roles", "user_roles", "refresh_tokens",
                "suppliers", "equipment", "meters", "meter_readings", "parts", "part_suppliers", "equipment_parts",
                "preventive_plans", "plan_tasks",
                "failure_codes", "work_requests", "work_orders", "work_order_assignments",
                "work_order_status_history", "work_order_labor", "work_order_tasks", "work_order_parts",
                "attachments", "equipment_documents",
                "purchase_requests", "stock_movements", "audit_log");
    }

    @Test
    void sixRolesAreSeeded() {
        assertThat(jdbc.queryForList("SELECT code FROM roles ORDER BY code", String.class))
                .containsExactly("ADMIN", "MAINTENANCE_MANAGER", "MANAGEMENT", "OPERATOR", "STOREKEEPER", "TECHNICIAN");
    }

    @Test
    void auditLogIsAppendOnly() {
        UUID id = UuidV7.generate();
        jdbc.update("INSERT INTO audit_log (id, entity_type, action, occurred_at) VALUES (?, 'Test', 'CREATE', now())", id);

        assertThatThrownBy(() -> jdbc.update("UPDATE audit_log SET entity_type = 'X' WHERE id = ?", id))
                .hasMessageContaining("append-only");
        assertThatThrownBy(() -> jdbc.update("DELETE FROM audit_log WHERE id = ?", id))
                .hasMessageContaining("append-only");
    }

    @Test
    void workOrderDowntimeMustEndAfterItStarts() {
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO work_orders (id, number, equipment_id, type, title, created_by, downtime_start, downtime_end)
                VALUES (?, 'OT-X', ?, 'CORRECTIVE', 't', ?, now(), now() - interval '1 hour')
                """, UuidV7.generate(), UuidV7.generate(), UuidV7.generate()))
                .hasMessageContaining("ck_work_orders_downtime");
    }
}

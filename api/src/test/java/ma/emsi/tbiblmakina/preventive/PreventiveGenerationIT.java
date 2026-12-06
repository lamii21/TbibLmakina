package ma.emsi.tbiblmakina.preventive;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.sql.DataSource;
import ma.emsi.tbiblmakina.organization.OrganizationTime;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Génération automatique des OT préventifs (EF-22, ADR 0010) : copie de la gamme, acteur système,
 * idempotence, exécution concurrente, verrou de la tâche, réalisation par compteur.
 */
class PreventiveGenerationIT extends PreventiveTestSupport {

    @Autowired
    private PreventiveGenerator generator;

    @Autowired
    private OrganizationTime organizationTime;

    @Autowired
    private DataSource dataSource;

    private LocalDate today;

    @BeforeEach
    void today() {
        today = organizationTime.today();
    }

    @Test
    void dueCalendarPlanGeneratesOneSystemWorkOrderWithItsRoutine() throws Exception {
        User manager = manager();
        UUID equipmentId = equipment(manager, "B");
        UUID planId = planId(createPlan(manager, calendarPlan(equipmentId, 14, today.minusDays(15).toString())));

        generator.runAll();
        generator.runAll(); // idempotent : le plan a déjà un OT ouvert

        List<UUID> workOrders = workOrdersOfPlan(planId);
        assertThat(workOrders).hasSize(1);
        UUID woId = workOrders.get(0);
        Map<String, Object> wo = jdbcTemplate.queryForMap(
                "SELECT type, status, created_by, work_request_id, downtime_start, priority, estimated_minutes"
                        + " FROM work_orders WHERE id = ?", woId);
        assertThat(wo.get("type")).isEqualTo("PREVENTIVE");
        assertThat(wo.get("status")).isEqualTo("NEW");
        assertThat(wo.get("created_by")).isNull();
        assertThat(wo.get("work_request_id")).isNull();
        assertThat(wo.get("downtime_start")).isNull();
        assertThat(wo.get("priority")).isEqualTo("HIGH");
        assertThat(wo.get("estimated_minutes")).isEqualTo(45);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT changed_by IS NULL FROM work_order_status_history WHERE work_order_id = ?", Boolean.class, woId))
                .isTrue();

        // Gamme copiée dans l'ordre, avec types et seuils.
        List<Map<String, Object>> tasks = jdbcTemplate.queryForList("SELECT position, task_type, label, unit,"
                + " min_value, max_value, plan_task_id, done FROM work_order_tasks WHERE work_order_id = ? ORDER BY position",
                woId);
        assertThat(tasks).extracting(t -> t.get("task_type")).containsExactly("CHECK", "MEASURE", "PHOTO");
        assertThat(tasks.get(1).get("unit")).isEqualTo("bar");
        assertThat(tasks.get(1).get("min_value").toString()).isEqualTo("2.000");
        assertThat(tasks).allMatch(t -> t.get("plan_task_id") != null && Boolean.FALSE.equals(t.get("done")));

        // Sans technicien par défaut : les responsables du site sont notifiés.
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM notifications WHERE recipient_id = ?"
                + " AND type = 'PREVENTIVE_WORK_ORDER_GENERATED' AND entity_id = ?", Long.class, manager.getId(), woId))
                .isEqualTo(1);

        JsonNode detail = workOrder(manager, woId);
        assertThat(detail.get("createdBy").isNull()).isTrue();
        JsonNode plan = plan(manager, planId).get("summary");
        assertThat(plan.get("openWorkOrder").get("id").asText()).isEqualTo(woId.toString());
        assertThat(plan.get("schedule").get("dueNow").asBoolean()).isFalse();
        assertThat(plan.get("lastGeneratedAt").isNull()).isFalse();
    }

    @Test
    void withADefaultTechnicianTheWorkOrderIsPlannedAndAssigned() throws Exception {
        User manager = manager();
        User technician = createUser(RoleCode.TECHNICIAN);
        UUID equipmentId = equipment(manager, "B");
        Map<String, Object> body = calendarPlan(equipmentId, 7, today.minusDays(5).toString());
        body.put("leadTimeDays", 3); // échéance dans 2 jours, anticipation 3 jours
        body.put("defaultTechnicianId", technician.getId());
        UUID planId = planId(createPlan(manager, body));

        generator.runAll();

        UUID woId = workOrdersOfPlan(planId).get(0);
        JsonNode summary = workOrder(technician, woId).get("summary");
        assertThat(summary.get("status").asText()).isEqualTo("PLANNED");
        assertThat(summary.get("assignees").get(0).get("id").asText()).isEqualTo(technician.getId().toString());
        assertThat(LocalDate.ofInstant(Instant.parse(summary.get("plannedStart").asText()), organizationTime.zone()))
                .isEqualTo(today.plusDays(2));
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM notifications WHERE recipient_id = ?"
                + " AND type = 'WORK_ORDER_ASSIGNED' AND entity_id = ?", Long.class, technician.getId(), woId))
                .isEqualTo(1);
    }

    @Test
    void aPlanThatIsNotDueOrInactiveGeneratesNothing() throws Exception {
        User manager = manager();
        UUID equipmentId = equipment(manager, "B");
        UUID notDue = planId(createPlan(manager, calendarPlan(equipmentId, 30, today.toString())));
        Map<String, Object> inactiveBody = calendarPlan(equipmentId, 7, today.minusDays(30).toString());
        inactiveBody.put("active", false);
        UUID inactive = planId(createPlan(manager, inactiveBody));

        generator.runAll();

        assertThat(workOrdersOfPlan(notDue)).isEmpty();
        assertThat(workOrdersOfPlan(inactive)).isEmpty();
    }

    @Test
    void concurrentGenerationsCreateASingleWorkOrder() throws Exception {
        User manager = manager();
        UUID equipmentId = equipment(manager, "B");
        UUID planId = planId(createPlan(manager, calendarPlan(equipmentId, 30, today.toString())));

        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<PreventiveGenerator.Outcome>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            Callable<PreventiveGenerator.Outcome> call = () -> {
                start.await();
                return generator.generateNow(planId);
            };
            futures.add(pool.submit(call));
        }
        start.countDown();
        int created = 0;
        Set<UUID> referenced = new HashSet<>();
        for (Future<PreventiveGenerator.Outcome> f : futures) {
            PreventiveGenerator.Outcome outcome = f.get();
            created += outcome.created() ? 1 : 0;
            referenced.add(outcome.workOrder().id());
        }
        pool.shutdown();

        assertThat(created).isEqualTo(1);
        assertThat(workOrdersOfPlan(planId)).hasSize(1);
        assertThat(referenced).containsExactly(workOrdersOfPlan(planId).get(0));
    }

    @Test
    void theDatabaseRefusesASecondOpenPreventiveWorkOrder() throws Exception {
        User manager = manager();
        UUID equipmentId = equipment(manager, "B");
        UUID planId = planId(createPlan(manager, calendarPlan(equipmentId, 30, today.toString())));
        UUID woId = generator.generateNow(planId).workOrder().id();

        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO work_orders (id, number, equipment_id, preventive_plan_id, type, status, title)
                SELECT gen_random_uuid(), 'OT-TEST-' || substr(md5(random()::text), 1, 8), equipment_id,
                       preventive_plan_id, 'PREVENTIVE', 'NEW', title FROM work_orders WHERE id = ?""", woId))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_work_orders_open_preventive");
    }

    @Test
    void aRunIsSkippedWhileAnotherInstanceHoldsTheLock() throws Exception {
        try (Connection other = dataSource.getConnection()) {
            try (PreparedStatement lock = other.prepareStatement("SELECT pg_advisory_lock(?)")) {
                lock.setLong(1, PreventiveGenerator.LOCK_KEY);
                lock.execute();
            }
            assertThat(generator.runAll().ran()).isFalse();
            try (PreparedStatement unlock = other.prepareStatement("SELECT pg_advisory_unlock(?)")) {
                unlock.setLong(1, PreventiveGenerator.LOCK_KEY);
                unlock.execute();
            }
        }
        assertThat(generator.runAll().ran()).isTrue();
    }

    @Test
    void meterPlanCompletionFreezesTheMeterValueAndSupersededReopeningIsRefused() throws Exception {
        User manager = manager();
        User technician = createUser(RoleCode.TECHNICIAN);
        UUID equipmentId = equipment(manager, "B");
        UUID meterId = counter(manager, equipmentId);
        reading(manager, meterId, "1000", Instant.now().minus(2, ChronoUnit.DAYS));
        Map<String, Object> body = meterPlan(equipmentId, meterId, "500", "1000");
        body.put("defaultTechnicianId", technician.getId());
        body.put("tasks", List.of());
        UUID planId = planId(createPlan(manager, body));

        generator.runAll();
        assertThat(workOrdersOfPlan(planId)).isEmpty(); // 1000 < 1500

        reading(technician, meterId, "1520", Instant.now().minus(1, ChronoUnit.MINUTES));
        generator.runAll();
        List<UUID> generated = workOrdersOfPlan(planId);
        assertThat(generated).hasSize(1);
        UUID woId = generated.get(0);

        transition(technician, woId, "IN_PROGRESS").andExpect(status().isOk());
        report(technician, woId, null, null);
        labor(technician, woId, Instant.now().minus(50, ChronoUnit.MINUTES), Instant.now().minus(5, ChronoUnit.MINUTES))
                .andExpect(status().isOk());
        transition(technician, woId, "DONE").andExpect(status().isOk());

        assertThat(jdbcTemplate.queryForObject("SELECT meter_value_at_completion FROM work_orders WHERE id = ?",
                java.math.BigDecimal.class, woId)).isEqualByComparingTo("1520");
        assertThat(jdbcTemplate.queryForObject("SELECT completion_reading_id IS NOT NULL FROM work_orders WHERE id = ?",
                Boolean.class, woId)).isTrue();
        JsonNode schedule = plan(manager, planId).get("summary").get("schedule");
        assertThat(schedule.get("lastDoneMeterValue").decimalValue()).isEqualByComparingTo("1520");
        assertThat(schedule.get("nextDueMeterValue").decimalValue()).isEqualByComparingTo("2020");
        assertThat(schedule.get("dueNow").asBoolean()).isFalse();

        // Un nouvel OT du plan est ouvert : rouvrir l'ancien est refusé.
        UUID next = generator.generateNow(planId).workOrder().id();
        assertThat(next).isNotEqualTo(woId);
        transition(manager, woId, "IN_PROGRESS", Map.of("comment", "Fuite constatée après l'entretien"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.reason").value("PREVENTIVE_SUPERSEDED"));
    }

    @Test
    void generateNowEndpoint() throws Exception {
        User manager = manager();
        UUID equipmentId = equipment(manager, "B");
        UUID planId = planId(createPlan(manager, calendarPlan(equipmentId, 30, today.toString())));

        String created = mvc.perform(post("/api/preventive-plans/" + planId + "/generate")
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.created").value(true))
                .andReturn().getResponse().getContentAsString();
        String woId = objectMapper.readTree(created).get("workOrder").get("id").asText();
        mvc.perform(post("/api/preventive-plans/" + planId + "/generate").header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(false))
                .andExpect(jsonPath("$.workOrder.id").value(woId));
        mvc.perform(post("/api/preventive-plans/" + planId + "/generate")
                        .header("Authorization", bearer(createUser(RoleCode.TECHNICIAN))))
                .andExpect(status().isForbidden());
    }
}

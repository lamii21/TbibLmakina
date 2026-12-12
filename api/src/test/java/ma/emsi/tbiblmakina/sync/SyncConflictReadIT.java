package ma.emsi.tbiblmakina.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.failurecode.FailureCodeType;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Lecture et décision des conflits depuis la page web (phase 7b-2, ADR 0015) : contenu affiché, commentaire exigé,
 * ajouts liés à une annulation.
 */
class SyncConflictReadIT extends SyncTestSupport {

    @Test
    void fieldConflict_showsTheCurrentValueAndTheWorkOrderStatus() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User tech = technician(plant.site());
        UUID wo = plannedWorkOrder(manager, machine(manager, plant), null, tech);
        transition(tech, wo, "IN_PROGRESS").andExpect(status().isOk());
        report(manager, wo, null, failureCode(FailureCodeType.REMEDY)); // texte du bureau

        Map<String, Object> mine = new HashMap<>();
        mine.put("actionReport", "Texte du téléphone");
        mobileReport(tech, wo, mine, new HashMap<>(), UUID.randomUUID()).andExpect(status().isOk());
        JsonNode conflict = conflicts(manager, wo).get(0);
        assertThat(conflict.get("workOrderStatus").asText()).isEqualTo("IN_PROGRESS");
        assertThat(conflict.get("currentValue").asText()).isEqualTo(conflict.get("serverValue").asText());
        assertThat(conflict.get("task").isNull()).isTrue();
        assertThat(conflict.get("subject").isNull()).isTrue();
        assertThat(conflict.get("linkedAdditions").asInt()).isZero();
    }

    @Test
    void lateAdditions_describeTheAddedItem() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User tech = technician(plant.site());
        UUID wo = plannedWorkOrder(manager, machine(manager, plant), null, tech);
        transition(manager, wo, "CANCELLED", Map.of("comment", "Doublon")).andExpect(status().isOk());

        Instant start = Instant.now().minus(50, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.SECONDS);
        UUID laborId = UUID.randomUUID();
        mobileLabor(tech, wo, laborId, start, start.plus(35, ChronoUnit.MINUTES)).andExpect(status().isOk());
        UUID photoId = UUID.randomUUID();
        mobilePhoto(tech, wo, photoId, png(7)).andExpect(status().isCreated());

        JsonNode list = conflicts(manager, wo);
        JsonNode labor = byEntity(list, "LABOR").get("subject");
        assertThat(labor.get("id").asText()).isEqualTo(laborId.toString());
        assertThat(labor.get("minutes").asLong()).isEqualTo(35);
        assertThat(Instant.parse(labor.get("startedAt").asText())).isEqualTo(start);
        assertThat(labor.get("removedAt").isNull()).isTrue();
        JsonNode photo = byEntity(list, "ATTACHMENT");
        assertThat(photo.get("subject").get("attachmentKind").asText()).isEqualTo("PHOTO_AFTER");
        assertThat(photo.get("subject").get("fileName").asText()).isEqualTo("photo_after-" + photoId + ".png");
        assertThat(photo.get("serverValue").asText()).isEqualTo("CANCELLED");
        assertThat(photo.get("workOrderStatus").asText()).isEqualTo("CANCELLED");

        resolve(manager, photo, "KEEP_SERVER").andExpect(status().isOk())
                .andExpect(jsonPath("$.subject.discarded").value(true));
    }

    @Test
    void applyingTheTechnicianTransitionRequiresAComment() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User tech = technician(plant.site());
        UUID wo = plannedWorkOrder(manager, machine(manager, plant), null, tech);
        long base = version(manager, wo);
        transition(manager, wo, "CANCELLED", Map.of("comment", "Doublon")).andExpect(status().isOk());
        mobileTransition(tech, wo, "IN_PROGRESS", base, UUID.randomUUID(), Map.of()).andExpect(status().isOk());
        JsonNode conflict = conflicts(manager, wo).get(0);

        decide(manager, conflict, "TAKE_MOBILE", "  ").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("TRANSITION_PRECONDITION_FAILED"))
                .andExpect(jsonPath("$.reason").value("COMMENT_REQUIRED"));
        assertThat(conflicts(manager, wo).get(0).get("status").asText()).isEqualTo("OPEN");
        assertThat(workOrder(manager, wo).get("summary").get("status").asText()).isEqualTo("CANCELLED");

        // « Garder la version du bureau » : commentaire facultatif.
        decide(manager, conflict, "KEEP_SERVER", null).andExpect(status().isOk());
    }

    @Test
    void reactivatingACancelledWorkOrder_keepsTheLinkedAdditions() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User tech = technician(plant.site());
        UUID wo = plannedWorkOrder(manager, machine(manager, plant), null, tech);
        long base = version(manager, wo);
        transition(manager, wo, "CANCELLED", Map.of("comment", "Doublon")).andExpect(status().isOk());

        mobileTransition(tech, wo, "IN_PROGRESS", base, UUID.randomUUID(), Map.of()).andExpect(status().isOk());
        UUID laborId = UUID.randomUUID();
        mobileLabor(tech, wo, laborId, Instant.now().minusSeconds(1800), Instant.now().minusSeconds(600))
                .andExpect(status().isOk());
        UUID photoId = UUID.randomUUID();
        mobilePhoto(tech, wo, photoId, png(3)).andExpect(status().isCreated());

        JsonNode cancelled = byKind(conflicts(manager, wo), "CANCELLED_WORK");
        assertThat(cancelled.get("linkedAdditions").asInt()).isEqualTo(2);
        assertThat(cancelled.get("workOrderStatus").asText()).isEqualTo("CANCELLED");

        decide(manager, cancelled, "TAKE_MOBILE", "Intervention bien réalisée, OT réactivé")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.linkedAdditions").value(0));

        JsonNode detail = workOrder(manager, wo);
        assertThat(detail.get("summary").get("status").asText()).isEqualTo("IN_PROGRESS");
        assertThat(ids(detail.get("labor"))).contains(laborId.toString());
        for (JsonNode c : conflicts(manager, wo)) {
            assertThat(c.get("status").asText()).isEqualTo("RESOLVED");
            assertThat(c.get("resolution").asText()).isEqualTo("TAKE_MOBILE");
            if (c.get("kind").asText().equals("LATE_ADDITION")) {
                assertThat(c.get("resolutionComment").asText()).isEqualTo(SyncConflictService.REACTIVATION_COMMENT);
                assertThat(c.get("resolvedBy").get("id").asText()).isEqualTo(manager.getId().toString());
                assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log WHERE entity_type = 'SyncConflict' "
                        + "AND entity_id = ? AND changes->>'linkedTo' = ?", Integer.class,
                        UUID.fromString(c.get("id").asText()), cancelled.get("id").asText())).isEqualTo(1);
            }
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM attachments WHERE id = ? AND deleted_at IS NULL",
                Integer.class, photoId)).isEqualTo(1);
    }

    @Test
    void keepingTheCancellation_leavesTheLinkedAdditionsOpen() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User tech = technician(plant.site());
        UUID wo = plannedWorkOrder(manager, machine(manager, plant), null, tech);
        long base = version(manager, wo);
        transition(manager, wo, "CANCELLED", Map.of("comment", "Doublon")).andExpect(status().isOk());
        mobileTransition(tech, wo, "IN_PROGRESS", base, UUID.randomUUID(), Map.of()).andExpect(status().isOk());
        mobileLabor(tech, wo, UUID.randomUUID(), Instant.now().minusSeconds(1800), Instant.now().minusSeconds(600))
                .andExpect(status().isOk());

        decide(manager, byKind(conflicts(manager, wo), "CANCELLED_WORK"), "KEEP_SERVER", null)
                .andExpect(status().isOk());
        JsonNode late = byKind(conflicts(manager, wo), "LATE_ADDITION");
        assertThat(late.get("status").asText()).isEqualTo("OPEN"); // décision au cas par cas
        assertThat(workOrder(manager, wo).get("summary").get("status").asText()).isEqualTo("CANCELLED");
    }

    private ResultActions decide(User manager, JsonNode conflict, String resolution, String comment)
            throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("resolution", resolution);
        body.put("version", conflict.get("version").asLong());
        if (comment != null) {
            body.put("comment", comment);
        }
        return mvc.perform(post("/api/sync-conflicts/" + conflict.get("id").asText() + "/resolve")
                .header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                .content(toJson(body)));
    }

    private static JsonNode byKind(JsonNode list, String kind) {
        for (JsonNode n : list) {
            if (n.get("kind").asText().equals(kind)) {
                return n;
            }
        }
        throw new AssertionError(kind + " not in " + list);
    }

    private static JsonNode byEntity(JsonNode list, String entity) {
        for (JsonNode n : list) {
            if (n.get("payload").path("entity").asText().equals(entity)) {
                return n;
            }
        }
        throw new AssertionError(entity + " not in " + list);
    }
}

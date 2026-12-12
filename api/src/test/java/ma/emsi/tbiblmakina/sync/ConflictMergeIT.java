package ma.emsi.tbiblmakina.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.failurecode.FailureCodeType;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.Test;

/** Résolution des conflits de synchronisation (§7.1 du cahier des charges, ENF-41, ADR 0015). */
class ConflictMergeIT extends SyncTestSupport {

    private static final String SERVER_TEXT = "Joint du vérin remplacé, essais OK";

    @Test
    void reportMergedFieldByField_realConflictGoesToTheManager() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User imane = technician(plant.site());
        User hamza = technician(plant.site());
        UUID equipment = machine(manager, plant);
        UUID wo = plannedWorkOrder(manager, equipment, null, imane, hamza);
        transition(imane, wo, "IN_PROGRESS").andExpect(status().isOk());
        UUID cause = failureCode(FailureCodeType.CAUSE);
        UUID remedy = failureCode(FailureCodeType.REMEDY);
        // Base lue par les deux téléphones : rapport vide. Hamza, en ligne, écrit le premier.
        report(hamza, wo, null, remedy);

        Map<String, Object> base = new HashMap<>();
        Map<String, Object> mine = new HashMap<>();
        mine.put("causeCodeId", cause);
        mine.put("actionReport", "Vérin démonté, joint changé, fuite résolue");
        UUID op = UUID.randomUUID();
        String conflictId = mobileReport(imane, wo, mine, base, op).andExpect(status().isOk())
                .andExpect(header().exists(SyncConflictRecorder.CONFLICT_HEADER))
                .andReturn().getResponse().getHeader(SyncConflictRecorder.CONFLICT_HEADER);

        JsonNode detail = workOrder(manager, wo);
        assertThat(detail.get("causeCode").get("id").asText()).isEqualTo(cause.toString()); // champ libre : fusionné
        assertThat(detail.get("remedyCode").get("id").asText()).isEqualTo(remedy.toString()); // non touché par le mobile
        assertThat(detail.get("actionReport").asText()).isEqualTo(SERVER_TEXT); // conflit : le bureau garde sa valeur

        // Rejeu de la même opération (réponse perdue) : pas de second conflit, même identifiant renvoyé.
        mobileReport(imane, wo, mine, base, op).andExpect(status().isOk())
                .andExpect(header().string(SyncConflictRecorder.CONFLICT_HEADER, conflictId));
        JsonNode list = conflicts(manager, wo);
        assertThat(list).hasSize(1);
        JsonNode conflict = list.get(0);
        assertThat(conflict.get("kind").asText()).isEqualTo("FIELD");
        assertThat(conflict.get("field").asText()).isEqualTo("actionReport");
        assertThat(conflict.get("serverValue").asText()).isEqualTo(SERVER_TEXT);
        assertThat(conflict.get("mobileValue").asText()).startsWith("Vérin démonté");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM notifications WHERE type = 'SYNC_CONFLICT' "
                + "AND entity_id = ? AND recipient_id = ?", Integer.class, UUID.fromString(conflictId), manager.getId()))
                .isEqualTo(1);

        resolve(manager, conflict, "TAKE_MOBILE").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));
        assertThat(workOrder(manager, wo).get("actionReport").asText()).startsWith("Vérin démonté");
        resolve(manager, conflicts(manager, wo).get(0), "KEEP_SERVER").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT_ALREADY_RESOLVED"));
    }

    /** Cas A : le bureau a rouvert l'OT après la base du mobile ; « le plus avancé gagne » ne s'applique pas. */
    @Test
    void reopenedAtTheOfficeAfterTheMobileBase_mobileDoneBecomesAConflict() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User tech = technician(plant.site());
        UUID equipment = machine(manager, plant);
        UUID wo = readyToFinish(manager, equipment, tech);
        long base = version(manager, wo); // lue par le téléphone avant de passer hors ligne

        transition(tech, wo, "DONE").andExpect(status().isOk()); // première fin, en ligne
        transition(manager, wo, "IN_PROGRESS", Map.of("comment", "Essais non concluants, reprendre"))
                .andExpect(status().isOk());
        // Saisies hors ligne faites sur l'ancienne base : un temps puis « Terminé ».
        UUID laborId = UUID.randomUUID();
        mobileLabor(tech, wo, laborId, Instant.now().minusSeconds(900), Instant.now().minusSeconds(300))
                .andExpect(status().isOk());
        mobileTransition(tech, wo, "DONE", base, UUID.randomUUID(), Map.of()).andExpect(status().isOk())
                .andExpect(header().exists(SyncConflictRecorder.CONFLICT_HEADER));

        JsonNode detail = workOrder(manager, wo);
        assertThat(detail.get("summary").get("status").asText()).isEqualTo("IN_PROGRESS");
        assertThat(ids(detail.get("labor"))).contains(laborId.toString()); // saisies du mobile conservées
        JsonNode conflict = conflicts(manager, wo).get(0);
        assertThat(conflict.get("kind").asText()).isEqualTo("STATUS_ROLLBACK");

        resolve(manager, conflict, "TAKE_MOBILE").andExpect(status().isOk());
        assertThat(workOrder(manager, wo).get("summary").get("status").asText()).isEqualTo("DONE");
    }

    @Test
    void transitionOnABaseReadAfterTheReopening_isApplied() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User tech = technician(plant.site());
        UUID equipment = machine(manager, plant);
        UUID wo = readyToFinish(manager, equipment, tech);
        transition(tech, wo, "DONE").andExpect(status().isOk());
        transition(manager, wo, "IN_PROGRESS", Map.of("comment", "Reprendre")).andExpect(status().isOk());
        long base = version(manager, wo);

        mobileTransition(tech, wo, "DONE", base, UUID.randomUUID(), Map.of()).andExpect(status().isOk())
                .andExpect(header().doesNotExist(SyncConflictRecorder.CONFLICT_HEADER));
        assertThat(workOrder(manager, wo).get("summary").get("status").asText()).isEqualTo("DONE");
        assertThat(conflicts(manager, wo)).isEmpty();
    }

    @Test
    void mostAdvancedStatusWins() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User tech = technician(plant.site());
        UUID equipment = machine(manager, plant);
        UUID wo = readyToFinish(manager, equipment, tech);
        long base = version(manager, wo);
        transition(tech, wo, "DONE").andExpect(status().isOk()); // depuis la tablette de l'atelier

        // Le téléphone rejoue une mise en attente saisie plus tôt : le serveur est plus avancé, rien ne recule.
        mobileTransition(tech, wo, "WAITING_PARTS", base, UUID.randomUUID(), Map.of("comment", "Joint en commande"))
                .andExpect(status().isOk())
                .andExpect(header().string(SyncConflictRecorder.OUTCOME_HEADER, "SUPERSEDED"));
        // Même cible déjà atteinte : rien à faire, aucun en-tête.
        mobileTransition(tech, wo, "DONE", base, UUID.randomUUID(), Map.of()).andExpect(status().isOk())
                .andExpect(header().doesNotExist(SyncConflictRecorder.OUTCOME_HEADER))
                .andExpect(header().doesNotExist(SyncConflictRecorder.CONFLICT_HEADER));
        assertThat(workOrder(manager, wo).get("summary").get("status").asText()).isEqualTo("DONE");
        assertThat(conflicts(manager, wo)).isEmpty();
    }

    @Test
    void cancelledWhileTheTechnicianWorkedOffline_manualDecision() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User tech = technician(plant.site());
        UUID equipment = machine(manager, plant);
        UUID wo = plannedWorkOrder(manager, equipment, null, tech);
        long base = version(manager, wo);
        transition(manager, wo, "CANCELLED", Map.of("comment", "Doublon")).andExpect(status().isOk());

        mobileTransition(tech, wo, "IN_PROGRESS", base, UUID.randomUUID(), Map.of()).andExpect(status().isOk())
                .andExpect(header().exists(SyncConflictRecorder.CONFLICT_HEADER));
        UUID laborId = UUID.randomUUID();
        mobileLabor(tech, wo, laborId, Instant.now().minusSeconds(1200), Instant.now().minusSeconds(600))
                .andExpect(status().isOk()).andExpect(header().exists(SyncConflictRecorder.CONFLICT_HEADER));
        // Rejeu du temps : idempotent, pas de second conflit.
        mobileLabor(tech, wo, laborId, Instant.now().minusSeconds(1200), Instant.now().minusSeconds(600))
                .andExpect(status().isOk());

        JsonNode list = conflicts(manager, wo);
        assertThat(list).hasSize(2);
        JsonNode cancelled = byKind(list, "CANCELLED_WORK");
        JsonNode late = byKind(list, "LATE_ADDITION");
        assertThat(workOrder(manager, wo).get("summary").get("status").asText()).isEqualTo("CANCELLED");

        resolve(manager, late, "KEEP_SERVER").andExpect(status().isOk());
        assertThat(ids(workOrder(manager, wo).get("labor"))).doesNotContain(laborId.toString());
        resolve(manager, cancelled, "TAKE_MOBILE").andExpect(status().isOk());
        assertThat(workOrder(manager, wo).get("summary").get("status").asText()).isEqualTo("IN_PROGRESS");
    }

    @Test
    void occurredAtIsBoundedByTheServerClock() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User tech = technician(plant.site());
        UUID equipment = machine(manager, plant);
        UUID wo = plannedWorkOrder(manager, equipment, null, tech);
        long base = version(manager, wo);

        mobileTransition(tech, wo, "IN_PROGRESS", base, UUID.randomUUID(),
                Map.of("occurredAt", Instant.now().plus(1, ChronoUnit.HOURS)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVALID_TIME_RANGE"));

        // OT planifié il y a 3 h ; démarré hors ligne il y a 2 h : l'heure du téléphone est retenue.
        Instant plannedAt = Instant.now().minus(3, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
        jdbc.update("UPDATE work_order_status_history SET changed_at = ? WHERE work_order_id = ?",
                java.sql.Timestamp.from(plannedAt), wo);
        Instant startedOffline = plannedAt.plus(1, ChronoUnit.HOURS);
        mobileTransition(tech, wo, "IN_PROGRESS", base, UUID.randomUUID(), Map.of("occurredAt", startedOffline))
                .andExpect(status().isOk());
        JsonNode detail = workOrder(manager, wo);
        // Démarré avant la date prévue : l'heure réelle est gardée, plannedStart ne borne pas occurredAt.
        assertThat(startedOffline).isBefore(Instant.parse(detail.get("summary").get("plannedStart").asText()));
        assertThat(Instant.parse(detail.get("actualStart").asText())).isEqualTo(startedOffline);
    }

    @Test
    void occurredAtNeverPrecedesThePreviousTransition() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User tech = technician(plant.site());
        UUID wo = plannedWorkOrder(manager, machine(manager, plant), null, tech);
        long base = version(manager, wo);
        JsonNode history = workOrder(manager, wo).get("statusHistory");
        Instant planned = Instant.parse(history.get(history.size() - 1).get("changedAt").asText());

        // Horloge du téléphone en retard : démarrage daté avant la planification, ramené à celle-ci.
        mobileTransition(tech, wo, "IN_PROGRESS", base, UUID.randomUUID(),
                Map.of("occurredAt", planned.minus(2, ChronoUnit.HOURS))).andExpect(status().isOk());
        assertThat(Instant.parse(workOrder(manager, wo).get("actualStart").asText())).isEqualTo(planned);
    }

    @Test
    void conflictsAreForManagersOfTheSite() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User tech = technician(plant.site());
        UUID equipment = machine(manager, plant);
        UUID wo = plannedWorkOrder(manager, equipment, null, tech);
        long base = version(manager, wo);
        transition(manager, wo, "CANCELLED", Map.of("comment", "Doublon")).andExpect(status().isOk());
        mobileTransition(tech, wo, "IN_PROGRESS", base, UUID.randomUUID(), Map.of()).andExpect(status().isOk());
        JsonNode conflict = conflicts(manager, wo).get(0);

        User otherSiteManager = createUser(RoleCode.MAINTENANCE_MANAGER);
        otherSiteManager.setSite(createPlant().site());
        userRepository.saveAndFlush(otherSiteManager);
        resolve(otherSiteManager, conflict, "TAKE_MOBILE").andExpect(status().isNotFound());
        assertThat(conflicts(otherSiteManager, wo)).isEmpty();
        resolve(tech, conflict, "TAKE_MOBILE").andExpect(status().isForbidden());
    }

    private static JsonNode byKind(JsonNode list, String kind) {
        for (JsonNode n : list) {
            if (n.get("kind").asText().equals(kind)) {
                return n;
            }
        }
        throw new AssertionError(kind + " not in " + list);
    }
}

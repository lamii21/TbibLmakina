package ma.emsi.tbiblmakina.sync;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.failurecode.FailureCodeType;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Deux techniciens travaillent hors ligne sur le même OT puis retrouvent le réseau (ENF-41) : 20 opérations
 * entrelacées, rejouées deux fois (réponses perdues). Aucune saisie perdue, aucun doublon, un seul conflit réel.
 */
class TwoMobilesOfflineIT extends SyncTestSupport {

    @FunctionalInterface
    private interface Operation {
        ResultActions send() throws Exception;
    }

    @Test
    void twentyOperationsTwoTechniciansOneConflictNothingLost() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User imane = technician(plant.site());
        User hamza = technician(plant.site());
        UUID equipment = machine(manager, plant);
        UUID wo = plannedWorkOrder(manager, equipment, null, imane, hamza);
        long base = version(manager, wo); // lue par les deux téléphones avant la coupure
        UUID cause = failureCode(FailureCodeType.CAUSE);
        UUID remedy = failureCode(FailureCodeType.REMEDY);
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);

        List<Operation> imaneQueue = new ArrayList<>();
        List<Operation> hamzaQueue = new ArrayList<>();
        List<UUID> laborIds = new ArrayList<>();
        List<UUID> photoIds = new ArrayList<>();

        UUID imaneStart = UUID.randomUUID();
        imaneQueue.add(() -> mobileTransition(imane, wo, "IN_PROGRESS", base, imaneStart, Map.of()));
        UUID hamzaStart = UUID.randomUUID();
        hamzaQueue.add(() -> mobileTransition(hamza, wo, "IN_PROGRESS", base, hamzaStart, Map.of()));
        for (int k = 0; k < 6; k++) {
            if (k < 5) {
                imaneQueue.add(labor(imane, wo, laborIds, now, k));
            }
            hamzaQueue.add(labor(hamza, wo, laborIds, now, k));
        }
        for (int k = 0; k < 2; k++) {
            imaneQueue.add(photo(imane, wo, photoIds, 10 + k));
            hamzaQueue.add(photo(hamza, wo, photoIds, 20 + k));
        }
        Map<String, Object> emptyBase = new HashMap<>();
        Map<String, Object> imaneReport = Map.of("causeCodeId", cause, "remedyCodeId", remedy,
                "actionReport", "Roulement changé, alignement contrôlé");
        UUID imaneReportOp = UUID.randomUUID();
        imaneQueue.add(() -> mobileReport(imane, wo, imaneReport, emptyBase, imaneReportOp));
        Map<String, Object> hamzaReport = Map.of("actionReport", "Courroie retendue");
        UUID hamzaReportOp = UUID.randomUUID();
        hamzaQueue.add(() -> mobileReport(hamza, wo, hamzaReport, emptyBase, hamzaReportOp));
        UUID imaneDone = UUID.randomUUID();
        imaneQueue.add(() -> mobileTransition(imane, wo, "DONE", base, imaneDone, Map.of()));
        assertThat(imaneQueue.size() + hamzaQueue.size()).isEqualTo(20);

        // Chaque file part dans l'ordre de saisie ; les deux téléphones s'entrelacent. Deuxième passage : rejeu complet.
        for (int pass = 0; pass < 2; pass++) {
            int i = 0;
            int h = 0;
            while (i < imaneQueue.size() || h < hamzaQueue.size()) {
                if (i < imaneQueue.size()) {
                    expect2xx(imaneQueue.get(i++).send());
                }
                if (h < hamzaQueue.size()) {
                    expect2xx(hamzaQueue.get(h++).send());
                }
            }
        }

        JsonNode detail = workOrder(manager, wo);
        assertThat(detail.get("summary").get("status").asText()).isEqualTo("DONE");
        assertThat(ids(detail.get("labor"))).containsExactlyInAnyOrderElementsOf(
                laborIds.stream().map(UUID::toString).toList());
        assertThat(ids(detail.get("attachments"))).containsAll(photoIds.stream().map(UUID::toString).toList());
        assertThat(detail.get("attachments")).hasSize(4);
        assertThat(detail.get("actionReport").asText()).isEqualTo("Roulement changé, alignement contrôlé");

        JsonNode list = conflicts(manager, wo);
        assertThat(list).hasSize(1);
        assertThat(list.get(0).get("kind").asText()).isEqualTo("FIELD");
        assertThat(list.get(0).get("field").asText()).isEqualTo("actionReport");
        assertThat(list.get(0).get("mobileValue").asText()).isEqualTo("Courroie retendue");
    }

    private Operation labor(User tech, UUID wo, List<UUID> ids, Instant now, int k) {
        UUID id = UUID.randomUUID();
        ids.add(id);
        Instant start = now.minus(20L * (k + 1), ChronoUnit.MINUTES);
        return () -> mobileLabor(tech, wo, id, start, start.plus(10, ChronoUnit.MINUTES));
    }

    private Operation photo(User tech, UUID wo, List<UUID> ids, int variant) {
        UUID id = UUID.randomUUID();
        ids.add(id);
        return () -> mobilePhoto(tech, wo, id, png(variant));
    }

    private static void expect2xx(ResultActions result) throws Exception {
        int status = result.andReturn().getResponse().getStatus();
        assertThat(status).as(result.andReturn().getResponse().getContentAsString()).isBetween(200, 299);
    }
}

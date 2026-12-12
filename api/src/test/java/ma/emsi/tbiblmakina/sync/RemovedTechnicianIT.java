package ma.emsi.tbiblmakina.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * Technicien retiré d'un OT alors qu'il avait des saisies non envoyées (ADR 0015) : ce qui a été saisi AVANT le
 * retrait est accepté comme ajout tardif, ce qui est daté APRÈS reste refusé (404).
 */
class RemovedTechnicianIT extends SyncTestSupport {

    @Test
    void additionsMadeBeforeTheRemovalAreKeptAsLateAdditions() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User imane = technician(plant.site());
        User hamza = technician(plant.site());
        UUID wo = plannedWorkOrder(manager, machine(manager, plant), null, imane, hamza);
        transition(imane, wo, "IN_PROGRESS").andExpect(status().isOk());
        UUID part = part(storekeeper(), "0");
        receive(storekeeper(), part, "10", "12.50").andExpect(status().isCreated());
        Instant savedOffline = Instant.now().minus(10, ChronoUnit.MINUTES);

        removeFromWorkOrder(manager, wo, hamza);

        UUID laborId = UUID.randomUUID();
        mobileLabor(imane, wo, laborId, savedOffline.minus(30, ChronoUnit.MINUTES), savedOffline, savedOffline)
                .andExpect(status().isOk()).andExpect(header().exists(SyncConflictRecorder.CONFLICT_HEADER));
        // Rejeu (réponse perdue) : même temps, même conflit.
        mobileLabor(imane, wo, laborId, savedOffline.minus(30, ChronoUnit.MINUTES), savedOffline, savedOffline)
                .andExpect(status().isOk());
        UUID photoId = UUID.randomUUID();
        mobilePhoto(imane, wo, photoId, png(1), savedOffline).andExpect(status().isCreated())
                .andExpect(header().exists(SyncConflictRecorder.CONFLICT_HEADER));
        UUID issueId = UUID.randomUUID();
        mobileIssue(imane, wo, issueId, part, "2", savedOffline).andExpect(status().isCreated())
                .andExpect(header().exists(SyncConflictRecorder.CONFLICT_HEADER));

        JsonNode detail = workOrder(manager, wo);
        assertThat(ids(detail.get("labor"))).contains(laborId.toString());
        assertThat(ids(detail.get("attachments"))).contains(photoId.toString());
        assertThat(partState(manager, part).get("quantityOnHand").decimalValue()).isEqualByComparingTo("8");

        JsonNode list = conflicts(manager, wo);
        assertThat(list).hasSize(3);
        list.forEach(c -> {
            assertThat(c.get("kind").asText()).isEqualTo("LATE_ADDITION");
            assertThat(c.get("serverValue").asText()).isEqualTo("REMOVED_FROM_WORK_ORDER");
        });
        resolve(manager, byEntity(list, "LABOR"), "KEEP_SERVER").andExpect(status().isOk());
        assertThat(ids(workOrder(manager, wo).get("labor"))).doesNotContain(laborId.toString());
        // Une pièce sortie reste sortie : le stock suit les mouvements, un retour le corrigerait.
        resolve(manager, byEntity(list, "STOCK_MOVEMENT"), "KEEP_SERVER").andExpect(status().isOk());
        assertThat(partState(manager, part).get("quantityOnHand").decimalValue()).isEqualByComparingTo("8");
    }

    @Test
    void additionsDatedAfterTheRemovalAreRefused() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User imane = technician(plant.site());
        User hamza = technician(plant.site());
        UUID wo = plannedWorkOrder(manager, machine(manager, plant), null, imane, hamza);
        transition(imane, wo, "IN_PROGRESS").andExpect(status().isOk());
        removeFromWorkOrder(manager, wo, hamza);
        Instant afterRemoval = Instant.now().plusSeconds(1);

        mobileLabor(imane, wo, UUID.randomUUID(), afterRemoval.minus(20, ChronoUnit.MINUTES), afterRemoval,
                afterRemoval).andExpect(status().isNotFound());
        // Sans heure de saisie, la fin du temps fait foi : postérieure au retrait, refusée.
        mobileLabor(imane, wo, UUID.randomUUID(), afterRemoval.minus(20, ChronoUnit.MINUTES), afterRemoval)
                .andExpect(status().isNotFound());
        mobilePhoto(imane, wo, UUID.randomUUID(), png(2), afterRemoval).andExpect(status().isNotFound());
        mobilePhoto(imane, wo, UUID.randomUUID(), png(3)).andExpect(status().isNotFound());
        // Hors mobile, aucune tolérance : un retiré ne lit plus l'OT.
        mvcLaborFromWeb(imane, wo).andExpect(status().isNotFound());
        assertThat(conflicts(manager, wo)).isEmpty();
        // Un technicien jamais affecté n'en bénéficie pas non plus.
        User stranger = technician(plant.site());
        mobileLabor(stranger, wo, UUID.randomUUID(), Instant.now().minus(2, ChronoUnit.HOURS),
                Instant.now().minus(1, ChronoUnit.HOURS), Instant.now().minus(1, ChronoUnit.HOURS))
                .andExpect(status().isNotFound());
    }

    private void removeFromWorkOrder(User manager, UUID wo, User remaining) throws Exception {
        mvc.perform(put("/api/work-orders/" + wo + "/assignments").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("technicianIds", List.of(remaining.getId()),
                                "version", version(manager, wo)))))
                .andExpect(status().isOk());
    }

    private org.springframework.test.web.servlet.ResultActions mvcLaborFromWeb(User tech, UUID wo) throws Exception {
        Instant end = Instant.now().minus(1, ChronoUnit.HOURS);
        return labor(tech, wo, end.minus(30, ChronoUnit.MINUTES), end);
    }

    private static JsonNode byEntity(JsonNode list, String entity) {
        for (JsonNode n : list) {
            if (n.get("payload").get("entity").asText().equals(entity)) {
                return n;
            }
        }
        throw new AssertionError(entity + " not in " + list);
    }
}

package ma.emsi.tbiblmakina.sync;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.site.Site;
import ma.emsi.tbiblmakina.stock.StockTestSupport;
import ma.emsi.tbiblmakina.user.User;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

/** Fixtures des tests de la synchronisation hors ligne (phase 7, ADR 0015) : requêtes telles que le mobile les envoie. */
public abstract class SyncTestSupport extends StockTestSupport {

    protected User technician(Site site) {
        User user = createUser(RoleCode.TECHNICIAN);
        user.setSite(site);
        return userRepository.saveAndFlush(user);
    }

    /** Machine de criticité C (pas de consignation LOTO au démarrage) dans la ligne 1 de l'usine. */
    protected UUID machine(User manager, Plant plant) throws Exception {
        Map<String, Object> body = equipmentBody(plant.line1().getId(), null, uniqueCode("SYN"));
        body.put("criticality", "C");
        return createEquipment(manager, body);
    }

    protected ResultActions changesRequest(User user, String cursor) throws Exception {
        var request = get("/api/sync/changes").header("Authorization", bearer(user)).header("X-Client", "mobile");
        if (cursor != null) {
            request.param("cursor", cursor);
        }
        return mvc.perform(request);
    }

    protected JsonNode changes(User user, String cursor) throws Exception {
        return json(changesRequest(user, cursor).andExpect(status().isOk()).andReturn());
    }

    protected static List<String> ids(JsonNode array) {
        List<String> ids = new ArrayList<>();
        array.forEach(n -> ids.add(n.isTextual() ? n.asText() : n.get("id").asText()));
        return ids;
    }

    /** Transition rejouée par la file du mobile : version de base lue au moment de la saisie hors ligne. */
    protected ResultActions mobileTransition(User technician, UUID workOrderId, String to, long baseVersion,
            UUID operationId, Map<String, Object> extra) throws Exception {
        Map<String, Object> body = new HashMap<>(extra);
        body.put("to", to);
        body.put("version", baseVersion);
        body.put("baseVersion", baseVersion);
        body.put("operationId", operationId);
        return mvc.perform(post("/api/work-orders/" + workOrderId + "/transitions")
                .header("Authorization", bearer(technician)).header("X-Client", "mobile")
                .contentType(MediaType.APPLICATION_JSON).content(toJson(body)));
    }

    /** Rapport rejoué par la file du mobile : valeurs saisies et valeurs lues avant la saisie. */
    protected ResultActions mobileReport(User technician, UUID workOrderId, Map<String, Object> values,
            Map<String, Object> base, UUID operationId) throws Exception {
        Map<String, Object> body = new HashMap<>(values);
        body.put("version", 0);
        body.put("base", base);
        body.put("operationId", operationId);
        return mvc.perform(put("/api/work-orders/" + workOrderId + "/report")
                .header("Authorization", bearer(technician)).header("X-Client", "mobile")
                .contentType(MediaType.APPLICATION_JSON).content(toJson(body)));
    }

    protected ResultActions mobileLabor(User technician, UUID workOrderId, UUID id, Instant start, Instant end)
            throws Exception {
        return mvc.perform(post("/api/work-orders/" + workOrderId + "/labor")
                .header("Authorization", bearer(technician)).header("X-Client", "mobile")
                .contentType(MediaType.APPLICATION_JSON)
                .content(toJson(Map.of("id", id, "startedAt", start, "finishedAt", end))));
    }

    protected ResultActions mobilePhoto(User technician, UUID workOrderId, UUID id, byte[] content) throws Exception {
        return mvc.perform(multipart("/api/work-orders/" + workOrderId + "/attachments")
                .file(new MockMultipartFile("file", "photo.png", "image/png", content))
                .param("kind", "PHOTO_AFTER")
                .param("id", id.toString())
                .header("Authorization", bearer(technician)).header("X-Client", "mobile"));
    }

    protected JsonNode conflicts(User manager, UUID workOrderId) throws Exception {
        return json(mvc.perform(get("/api/sync-conflicts").param("workOrderId", workOrderId.toString())
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andReturn()).get("content");
    }

    protected ResultActions resolve(User manager, JsonNode conflict, String resolution) throws Exception {
        return mvc.perform(post("/api/sync-conflicts/" + conflict.get("id").asText() + "/resolve")
                .header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                .content(toJson(Map.of("resolution", resolution, "comment", "Vu avec le technicien",
                        "version", conflict.get("version").asLong()))));
    }

    /** OT démarré, avec rapport complet et un temps clos : prêt à passer DONE. */
    protected UUID readyToFinish(User manager, UUID equipmentId, User technician) throws Exception {
        UUID wo = plannedWorkOrder(manager, equipmentId, null, technician);
        transition(technician, wo, "IN_PROGRESS").andExpect(status().isOk());
        report(technician, wo, failureCode(ma.emsi.tbiblmakina.failurecode.FailureCodeType.CAUSE),
                failureCode(ma.emsi.tbiblmakina.failurecode.FailureCodeType.REMEDY));
        labor(technician, wo, Instant.now().minusSeconds(3600), Instant.now().minusSeconds(60))
                .andExpect(status().isOk());
        return wo;
    }

    /** PNG distinct à chaque appel (contenu différent = autre fichier). */
    protected static byte[] png(int variant) {
        byte[] bytes = PNG.clone();
        byte[] withTail = new byte[bytes.length + 1];
        System.arraycopy(bytes, 0, withTail, 0, bytes.length);
        withTail[bytes.length] = (byte) variant;
        return withTail;
    }
}

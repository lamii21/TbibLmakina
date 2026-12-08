package ma.emsi.tbiblmakina.intervention.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.UUID;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.failurecode.FailureCodeType;
import ma.emsi.tbiblmakina.intervention.InterventionTestSupport;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

/**
 * File hors ligne du mobile (ADR 0014) : un fichier envoyé avec un id client (UUID v7) peut être renvoyé
 * sans créer de doublon, même après la clôture de l'OT ou au-delà de la limite de photos d'une DI.
 */
class UploadReplayIT extends InterventionTestSupport {

    /** Même en-tête PNG, contenu différent (SHA-256 différent). */
    private static final byte[] OTHER_PNG = Arrays.copyOf(PNG, PNG.length + 1);

    private User manager;
    private User technician;

    @BeforeEach
    void setUp() {
        manager = manager();
        technician = createUser(RoleCode.TECHNICIAN);
    }

    private ResultActions uploadWithId(User user, UUID workOrderId, String kind, UUID id, byte[] content)
            throws Exception {
        return mvc.perform(multipart("/api/work-orders/" + workOrderId + "/attachments")
                .file(new MockMultipartFile("file", "photo.png", "image/png", content))
                .param("kind", kind)
                .param("id", id.toString())
                .header("Authorization", bearer(user)));
    }

    @Test
    void aWorkOrderPhotoSentTwiceIsStoredOnceEvenAfterClosure() throws Exception {
        UUID wo = plannedWorkOrder(manager, equipment(manager, "B"), null, technician);
        transition(technician, wo, "IN_PROGRESS").andExpect(status().isOk());
        UUID photoId = UuidV7.generate();

        uploadWithId(technician, wo, "PHOTO_AFTER", photoId, PNG)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(photoId.toString()));
        uploadWithId(technician, wo, "PHOTO_AFTER", photoId, PNG)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(photoId.toString()));

        // Même id, autre contenu ou autre type : refusé, rien n'est écrasé.
        uploadWithId(technician, wo, "PHOTO_AFTER", photoId, OTHER_PNG)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DATA_INTEGRITY_VIOLATION"));
        uploadWithId(technician, wo, "SIGNATURE", photoId, PNG)
                .andExpect(status().isConflict());

        assertThat(attachments(wo).size()).isEqualTo(1);

        // L'OT est terminé puis clôturé : le renvoi tardif de la file répond toujours 200.
        report(technician, wo, failureCode(FailureCodeType.CAUSE), failureCode(FailureCodeType.REMEDY));
        labor(technician, wo, Instant.now().minus(30, ChronoUnit.MINUTES), Instant.now().minus(1, ChronoUnit.MINUTES))
                .andExpect(status().isOk());
        transition(technician, wo, "DONE").andExpect(status().isOk());
        transition(manager, wo, "CLOSED").andExpect(status().isOk());
        uploadWithId(technician, wo, "PHOTO_AFTER", photoId, PNG).andExpect(status().isOk());
        // Un nouvel envoi, lui, reste refusé sur un OT clôturé.
        uploadWithId(technician, wo, "PHOTO_AFTER", UuidV7.generate(), PNG)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORK_ORDER_NOT_EDITABLE"));
        assertThat(attachments(wo).size()).isEqualTo(1);
    }

    @Test
    void anIdAlreadyUsedOnAnotherWorkOrderIsRefused() throws Exception {
        UUID equipmentId = equipment(manager, "B");
        UUID first = plannedWorkOrder(manager, equipmentId, null, technician);
        UUID second = plannedWorkOrder(manager, equipmentId, null, technician);
        UUID photoId = UuidV7.generate();

        uploadWithId(technician, first, "PHOTO_BEFORE", photoId, PNG).andExpect(status().isCreated());
        uploadWithId(technician, second, "PHOTO_BEFORE", photoId, PNG)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DATA_INTEGRITY_VIOLATION"));
        // Un technicien qui n'est pas affecté ne découvre rien : 404 avant toute comparaison.
        uploadWithId(createUser(RoleCode.TECHNICIAN), first, "PHOTO_BEFORE", photoId, PNG)
                .andExpect(status().isNotFound());
    }

    @Test
    void aWorkRequestPhotoReplayIgnoresThePhotoLimit() throws Exception {
        User operator = createUser(RoleCode.OPERATOR);
        JsonNode request = workRequest(operator, equipment(manager, "B"), false, Instant.now());
        String id = request.get("id").asText();
        UUID firstPhoto = UuidV7.generate();

        diPhoto(operator, id, firstPhoto).andExpect(status().isCreated());
        diPhoto(operator, id, firstPhoto).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(firstPhoto.toString()));
        for (int i = 0; i < 4; i++) {
            diPhoto(operator, id, UuidV7.generate()).andExpect(status().isCreated());
        }
        // 5 photos : une sixième est refusée, mais le renvoi de la première répond 200.
        diPhoto(operator, id, UuidV7.generate()).andExpect(status().isBadRequest());
        diPhoto(operator, id, firstPhoto).andExpect(status().isOk());
        mvc.perform(get("/api/work-requests/" + id).header("Authorization", bearer(operator)))
                .andExpect(jsonPath("$.photoCount").value(5));
    }

    private ResultActions diPhoto(User operator, String workRequestId, UUID photoId) throws Exception {
        return mvc.perform(multipart("/api/work-requests/" + workRequestId + "/photos")
                .file(new MockMultipartFile("file", "panne.png", "image/png", PNG))
                .param("id", photoId.toString())
                .header("Authorization", bearer(operator)));
    }

    private JsonNode attachments(UUID workOrderId) throws Exception {
        return json(mvc.perform(get("/api/work-orders/" + workOrderId + "/attachments")
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andReturn());
    }
}

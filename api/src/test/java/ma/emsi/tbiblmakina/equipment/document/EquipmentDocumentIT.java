package ma.emsi.tbiblmakina.equipment.document;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import ma.emsi.tbiblmakina.equipment.EquipmentTestSupport;
import ma.emsi.tbiblmakina.support.InMemoryFileStorage;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;

/** EF-03 : documents d'équipement (stockage en mémoire à la place de MinIO). */
class EquipmentDocumentIT extends EquipmentTestSupport {

    @Autowired
    InMemoryFileStorage storage;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void uploadListSignedUrlAndLogicalDelete() throws Exception {
        User manager = manager();
        UUID equipmentId = createEquipment(manager, createPlant().line1().getId(), null, uniqueCode("DOC"));
        byte[] pdf = "%PDF-1.7\nnotice de la presse".getBytes(StandardCharsets.US_ASCII);

        JsonNode created = json(mvc.perform(multipart("/api/equipment/" + equipmentId + "/documents")
                        .file(new MockMultipartFile("file", "Notice Schuler.PDF", "application/octet-stream", pdf))
                        .param("docType", "MANUAL").param("title", "Notice constructeur")
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contentType").value("application/pdf"))
                .andExpect(jsonPath("$.fileName").value("Notice Schuler.pdf"))
                .andExpect(jsonPath("$.sizeBytes").value(pdf.length))
                .andReturn());
        String documentId = created.get("id").asText();

        String key = jdbc.queryForObject("""
                SELECT a.storage_key FROM equipment_documents d JOIN attachments a ON a.id = d.attachment_id
                WHERE d.id = ?::uuid""", String.class, documentId);
        assertThat(key).startsWith("equipment/" + equipmentId + "/").endsWith(".pdf");
        assertThat(storage.get(key).content()).isEqualTo(pdf);
        assertThat(jdbc.queryForObject("SELECT a.checksum_sha256 FROM attachments a WHERE a.storage_key = ?",
                String.class, key)).hasSize(64);

        mvc.perform(get("/api/equipment/" + equipmentId + "/documents").header("Authorization", bearer(manager)))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Notice constructeur"));
        mvc.perform(get("/api/equipment/" + equipmentId + "/documents/" + documentId + "/url")
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url", startsWith("http://storage.test/equipment/")))
                .andExpect(jsonPath("$.expiresAt").exists());

        mvc.perform(delete("/api/equipment/" + equipmentId + "/documents/" + documentId)
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/equipment/" + equipmentId + "/documents").header("Authorization", bearer(manager)))
                .andExpect(jsonPath("$", hasSize(0)));
        assertThat(storage.get(key)).as("le fichier est conservé (suppression logique)").isNotNull();
    }

    @Test
    void theRealContentDecidesNotTheAnnouncedType() throws Exception {
        User manager = manager();
        UUID equipmentId = createEquipment(manager, createPlant().line1().getId(), null, uniqueCode("DOC"));

        mvc.perform(multipart("/api/equipment/" + equipmentId + "/documents")
                        .file(new MockMultipartFile("file", "notice.pdf", "application/pdf", new byte[] {0x4D, 0x5A, 1, 2}))
                        .param("docType", "MANUAL").header("Authorization", bearer(manager)))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("FILE_TYPE_NOT_ALLOWED"));

        mvc.perform(multipart("/api/equipment/" + UUID.randomUUID() + "/documents")
                        .file(new MockMultipartFile("file", "n.pdf", "application/pdf", "%PDF-1.4".getBytes()))
                        .param("docType", "MANUAL").header("Authorization", bearer(manager)))
                .andExpect(status().isNotFound());
    }
}

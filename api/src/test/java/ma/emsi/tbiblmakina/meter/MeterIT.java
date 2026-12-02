package ma.emsi.tbiblmakina.meter;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.equipment.EquipmentTestSupport;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

/** EF-06 : compteurs, règle « un compteur ne recule pas », idempotence et import CSV. */
class MeterIT extends EquipmentTestSupport {

    private User manager;
    private User technician;
    private UUID equipmentId;
    private String equipmentCode;

    @BeforeEach
    void setUp() throws Exception {
        manager = manager();
        technician = createUser(RoleCode.TECHNICIAN);
        equipmentCode = uniqueCode("CMP");
        equipmentId = createEquipment(manager, createPlant().line1().getId(), null, equipmentCode);
    }

    private UUID createMeter(String name, String kind, String unit) throws Exception {
        return UUID.fromString(json(mvc.perform(post("/api/equipment/" + equipmentId + "/meters")
                        .header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("name", name, "kind", kind, "unit", unit))))
                .andExpect(status().isCreated()).andReturn()).get("id").asText());
    }

    private org.springframework.test.web.servlet.ResultActions reading(UUID meterId, Object value, String readAt)
            throws Exception {
        return mvc.perform(post("/api/meters/" + meterId + "/readings").header("Authorization", bearer(technician))
                .contentType(MediaType.APPLICATION_JSON).content(toJson(Map.of("value", value, "readAt", readAt))));
    }

    @Test
    void aCounterCannotGoBackwardsButAGaugeCan() throws Exception {
        UUID hours = createMeter("Heures de marche", "COUNTER", "h");
        UUID temperature = createMeter("Température", "GAUGE", "°C");

        reading(hours, 1000, "2026-11-28T08:00:00Z").andExpect(status().isCreated())
                .andExpect(jsonPath("$.source").value("MANUAL"))
                .andExpect(jsonPath("$.recordedBy").value(technician.getId().toString()));
        reading(hours, 1100, "2026-11-30T08:00:00Z").andExpect(status().isCreated());
        reading(hours, 999.5, "2026-11-30T09:00:00Z")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("METER_READING_DECREASING"))
                .andExpect(jsonPath("$.previousValue").value(1100.0));
        // Relevé antidaté (synchronisé après une période hors ligne) entre ses deux voisins.
        reading(hours, 1050, "2026-11-29T08:00:00Z").andExpect(status().isCreated());
        reading(hours, 1200, "2026-11-29T09:00:00Z")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("METER_READING_DECREASING"));
        reading(hours, 2000, "2099-01-01T00:00:00Z")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("METER_READING_IN_FUTURE"));

        // La valeur courante reste celle du relevé le plus récent dans le temps.
        mvc.perform(get("/api/meters/" + hours).header("Authorization", bearer(technician)))
                .andExpect(jsonPath("$.currentValue").value(1100.0))
                .andExpect(jsonPath("$.lastReadingAt").value("2026-11-30T08:00:00Z"));
        mvc.perform(get("/api/meters/" + hours + "/readings").header("Authorization", bearer(technician)))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].value").value(1100.0));

        reading(temperature, 78, "2026-11-30T08:00:00Z").andExpect(status().isCreated());
        reading(temperature, 41.5, "2026-11-30T09:00:00Z").andExpect(status().isCreated());
    }

    @Test
    void resendingTheSameReadingIdDoesNotCreateADuplicate() throws Exception {
        UUID hours = createMeter("Heures", "COUNTER", "h");
        UUID readingId = UuidV7.generate();
        Map<String, Object> body = Map.of("id", readingId, "value", 500, "readAt", "2026-11-30T08:00:00Z");

        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(post("/api/meters/" + hours + "/readings").header("Authorization", bearer(technician))
                            .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(readingId.toString()));
        }
        mvc.perform(get("/api/meters/" + hours + "/readings").header("Authorization", bearer(technician)))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void meterNamesAreUniquePerEquipmentAndKindIsFrozenOnceReadingsExist() throws Exception {
        UUID hours = createMeter("Heures", "COUNTER", "h");
        mvc.perform(post("/api/equipment/" + equipmentId + "/meters").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("name", "heures", "kind", "COUNTER", "unit", "h"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CODE_ALREADY_USED"));

        reading(hours, 10, "2026-11-30T08:00:00Z").andExpect(status().isCreated());
        long version = json(mvc.perform(get("/api/meters/" + hours).header("Authorization", bearer(manager)))
                .andReturn()).get("version").asLong();
        mvc.perform(put("/api/meters/" + hours).header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("name", "Heures", "kind", "GAUGE", "unit", "h", "version", version))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RESOURCE_IN_USE"));
    }

    @Test
    void csvImportIsAllOrNothing() throws Exception {
        UUID hours = createMeter("Heures de marche", "COUNTER", "h");
        createMeter("Cycles", "COUNTER", "cycles");

        String invalid = """
                equipment_code;meter_name;value;read_at
                %1$s;Heures de marche;100;2026-11-01T08:00:00Z
                %1$s;Heures de marche;90;2026-11-02T08:00:00Z
                %1$s;Pression;3;2026-11-02T08:00:00Z
                %1$s;Cycles;abc;2026-11-02T08:00:00Z
                """.formatted(equipmentCode);
        mvc.perform(multipart("/api/meters/readings/import").file(csv(invalid)).header("Authorization", bearer(technician)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CSV_INVALID"))
                .andExpect(jsonPath("$.errors", hasSize(3)))
                .andExpect(jsonPath("$.errors[0].line").value(3))
                .andExpect(jsonPath("$.errors[0].constraint").value("METER_READING_DECREASING"))
                .andExpect(jsonPath("$.errors[1].line").value(4))
                .andExpect(jsonPath("$.errors[2].field").value("value"));
        mvc.perform(get("/api/meters/" + hours + "/readings").header("Authorization", bearer(technician)))
                .andExpect(jsonPath("$.totalElements").value(0));

        // Lignes dans le désordre : elles sont appliquées dans l'ordre chronologique.
        String valid = """
                %1$s;heures de marche;120,5;2026-11-03 08:00
                %1$s;Heures de marche;100;2026-11-01 08:00
                %1$s;Cycles;5000;2026-11-02 08:00
                """.formatted(equipmentCode.toLowerCase());
        mvc.perform(multipart("/api/meters/readings/import").file(csv(valid)).header("Authorization", bearer(technician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(3))
                .andExpect(jsonPath("$.meters").value(2));
        mvc.perform(get("/api/meters/" + hours).header("Authorization", bearer(technician)))
                .andExpect(jsonPath("$.currentValue").value(120.5));
        mvc.perform(get("/api/meters/" + hours + "/readings").header("Authorization", bearer(technician)))
                .andExpect(jsonPath("$.content[0].source").value("CSV"));
    }

    private static MockMultipartFile csv(String content) {
        return new MockMultipartFile("file", "releves.csv", "text/csv", content.getBytes(StandardCharsets.UTF_8));
    }
}

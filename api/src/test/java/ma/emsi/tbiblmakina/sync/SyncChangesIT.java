package ma.emsi.tbiblmakina.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

/** Flux incrémental du mobile (ENF-04, ENF-06, ADR 0015). */
class SyncChangesIT extends SyncTestSupport {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private SyncTombstonePurge purge;

    @Test
    void fullDownloadThenOnlyWhatChanged() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User tech = technician(plant.site());
        UUID equipment = machine(manager, plant);
        UUID otherSite = createEquipment(manager, createPlant().line1().getId(), null, uniqueCode("SYN"));
        UUID mine = plannedWorkOrder(manager, equipment, null, tech);
        UUID notMine = plannedWorkOrder(manager, equipment, null, technician(plant.site()));

        JsonNode full = changes(tech, null);
        assertThat(full.get("full").asBoolean()).isTrue();
        assertThat(ids(full.get("workOrders"))).contains(mine.toString()).doesNotContain(notMine.toString());
        assertThat(ids(full.get("equipment"))).contains(equipment.toString()).doesNotContain(otherSite.toString());
        assertThat(full.get("equipment").get(0).get("qrToken").asText()).isNotBlank();
        String cursor = full.get("cursor").asText();

        JsonNode nothing = changes(tech, cursor);
        assertThat(nothing.get("full").asBoolean()).isFalse();
        assertThat(ids(nothing.get("workOrders"))).doesNotContain(mine.toString());
        assertThat(ids(nothing.get("equipment"))).doesNotContain(equipment.toString());

        transition(tech, mine, "IN_PROGRESS").andExpect(status().isOk());
        JsonNode started = changes(tech, nothing.get("cursor").asText());
        JsonNode change = find(started.get("workOrders"), mine);
        assertThat(change.get("status").asText()).isEqualTo("IN_PROGRESS");
        assertThat(change.get("version").asLong()).isEqualTo(version(manager, mine));

        // Un ajout d'élément (temps) fait réapparaître l'OT sans toucher à sa propre ligne.
        String afterStart = started.get("cursor").asText();
        labor(tech, mine, Instant.now().minusSeconds(600), Instant.now().minusSeconds(60)).andExpect(status().isOk());
        assertThat(ids(changes(tech, afterStart).get("workOrders"))).contains(mine.toString());
    }

    @Test
    void technicianRemovedFromAWorkOrder_itLeavesThePhoneAtTheNextDownload() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User imane = technician(plant.site());
        User hamza = technician(plant.site());
        UUID equipment = machine(manager, plant);
        UUID wo = plannedWorkOrder(manager, equipment, null, imane);
        String cursor = changes(imane, null).get("cursor").asText();

        mvc.perform(put("/api/work-orders/" + wo + "/assignments").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("technicianIds", List.of(hamza.getId()), "version", version(manager, wo)))))
                .andExpect(status().isOk());

        JsonNode imaneChanges = changes(imane, cursor);
        assertThat(ids(imaneChanges.get("removedWorkOrders"))).containsExactly(wo.toString());
        assertThat(ids(imaneChanges.get("workOrders"))).doesNotContain(wo.toString());
        assertThat(ids(changes(hamza, null).get("workOrders"))).contains(wo.toString());
        Integer tombstones = jdbc.queryForObject("SELECT count(*) FROM sync_tombstones WHERE entity = "
                + "'WORK_ORDER_ASSIGNMENT' AND entity_id = ? AND user_id = ?", Integer.class, wo, imane.getId());
        assertThat(tombstones).isEqualTo(1);

        // Réaffectée ensuite : l'OT revient, il n'est plus « retiré ».
        String later = imaneChanges.get("cursor").asText();
        mvc.perform(put("/api/work-orders/" + wo + "/assignments").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(Map.of("technicianIds",
                                List.of(hamza.getId(), imane.getId()), "version", version(manager, wo)))))
                .andExpect(status().isOk());
        JsonNode back = changes(imane, cursor);
        assertThat(ids(back.get("removedWorkOrders"))).doesNotContain(wo.toString());
        assertThat(ids(changes(imane, later).get("workOrders"))).contains(wo.toString());
    }

    @Test
    void compatiblePartPhysicallyRemoved_isReportedThroughATombstone() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User tech = technician(plant.site());
        User storekeeper = storekeeper();
        UUID equipment = machine(manager, plant);
        UUID part = part(storekeeper, "0");
        mvc.perform(put("/api/parts/" + part + "/equipment/" + equipment).header("Authorization", bearer(storekeeper)))
                .andExpect(status().isOk());
        String cursor = changes(tech, null).get("cursor").asText();

        mvc.perform(delete("/api/parts/" + part + "/equipment/" + equipment).header("Authorization", bearer(storekeeper)))
                .andExpect(status().isNoContent());

        assertThat(ids(changes(tech, cursor).get("equipmentDetails"))).contains(equipment.toString());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sync_tombstones WHERE entity = 'EQUIPMENT_PART' "
                + "AND entity_id = ? AND parent_id = ?", Integer.class, part, equipment)).isEqualTo(1);
    }

    @Test
    void aLongTransactionCommittedAfterTheDownloadIsNotMissed() throws Exception {
        User manager = manager();
        Plant plant = createPlant();
        User tech = technician(plant.site());
        UUID equipment = machine(manager, plant);
        UUID wo = plannedWorkOrder(manager, equipment, null, tech);

        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement update = connection.prepareStatement(
                    "UPDATE work_orders SET title = 'Titre changé par une longue transaction' WHERE id = ?")) {
                update.setObject(1, wo);
                update.executeUpdate();
            }
            // Téléchargement pendant que la transaction est ouverte : la modification n'est pas encore visible.
            JsonNode during = changes(tech, null);
            assertThat(Instant.EPOCH.plus(Long.parseLong(during.get("cursor").asText().substring(3)), ChronoUnit.MICROS))
                    .isBefore(Instant.now());
            connection.commit();
            // Le curseur rendu pendant la transaction est antérieur à son début : la ligne est relue ensuite.
            assertThat(ids(changes(tech, during.get("cursor").asText()).get("workOrders"))).contains(wo.toString());
        }
    }

    @Test
    void cursorErrors() throws Exception {
        User tech = createUser(RoleCode.TECHNICIAN);
        String old = "v1." + ChronoUnit.MICROS.between(Instant.EPOCH, Instant.now().minus(Duration.ofDays(31)));
        changesRequest(tech, old).andExpect(status().isGone()).andExpect(jsonPath("$.code").value("SYNC_CURSOR_EXPIRED"));
        changesRequest(tech, "2026-01-01").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SYNC_CURSOR_INVALID"));
    }

    @Test
    void onlyTechniciansUseTheFeed() throws Exception {
        changesRequest(createUser(RoleCode.OPERATOR), null).andExpect(status().isForbidden());
        changesRequest(createUser(RoleCode.STOREKEEPER), null).andExpect(status().isForbidden());
    }

    @Test
    void tombstonesOlderThanTheRetentionArePurged() {
        UUID oldId = UUID.randomUUID();
        UUID recentId = UUID.randomUUID();
        jdbc.update("INSERT INTO sync_tombstones (entity, entity_id, changed_at) VALUES ('EQUIPMENT_PART', ?, ?)",
                oldId, Timestamp.from(Instant.now().minus(Duration.ofDays(31))));
        jdbc.update("INSERT INTO sync_tombstones (entity, entity_id) VALUES ('EQUIPMENT_PART', ?)", recentId);

        assertThat(purge.purge()).isPositive();
        assertThat(jdbc.queryForList("SELECT entity_id FROM sync_tombstones WHERE entity_id IN (?, ?)", UUID.class,
                oldId, recentId)).containsExactly(recentId);
    }

    private static JsonNode find(JsonNode array, UUID id) {
        for (JsonNode n : array) {
            if (n.get("id").asText().equals(id.toString())) {
                return n;
            }
        }
        throw new AssertionError(id + " not in " + array);
    }
}

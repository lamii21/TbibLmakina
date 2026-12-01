package ma.emsi.tbiblmakina.equipment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import ma.emsi.tbiblmakina.area.Area;
import ma.emsi.tbiblmakina.area.AreaRepository;
import ma.emsi.tbiblmakina.area.AreaType;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.site.Site;
import ma.emsi.tbiblmakina.site.SiteRepository;
import ma.emsi.tbiblmakina.support.AbstractIntegrationTest;
import ma.emsi.tbiblmakina.user.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

/** Fixtures communes aux tests d'intégration du module Équipements : site, atelier, lignes. */
public abstract class EquipmentTestSupport extends AbstractIntegrationTest {

    @Autowired
    protected SiteRepository siteRepository;

    @Autowired
    protected AreaRepository areaRepository;

    /** Un site avec un atelier et deux lignes, codes uniques pour la base partagée. */
    protected record Plant(Site site, Area workshop, Area line1, Area line2) {
    }

    protected Plant createPlant() {
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Site site = siteRepository.saveAndFlush(new Site("S" + suffix, "Usine " + suffix, "Kénitra", null));
        Area workshop = areaRepository.saveAndFlush(
                new Area(site, null, "W" + suffix, "Atelier " + suffix, AreaType.WORKSHOP, null));
        Area line1 = areaRepository.saveAndFlush(
                new Area(site, workshop, "L1" + suffix, "Ligne 1 " + suffix, AreaType.LINE, null));
        Area line2 = areaRepository.saveAndFlush(
                new Area(site, workshop, "L2" + suffix, "Ligne 2 " + suffix, AreaType.LINE, null));
        return new Plant(site, workshop, line1, line2);
    }

    protected static String uniqueCode(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    protected Map<String, Object> equipmentBody(UUID areaId, UUID parentId, String code) {
        Map<String, Object> body = new HashMap<>();
        body.put("areaId", areaId);
        body.put("parentId", parentId);
        body.put("code", code);
        body.put("name", "Équipement " + code);
        body.put("family", "PRESS");
        body.put("brand", "Schuler");
        body.put("criticality", "A");
        body.put("status", "RUNNING");
        return body;
    }

    /** Crée un équipement via l'API (en tant qu'utilisateur donné) et renvoie son id. */
    protected UUID createEquipment(User user, Map<String, Object> body) throws Exception {
        return UUID.fromString(json(mvc.perform(post("/api/equipment").header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(body)))
                .andExpect(status().isCreated())
                .andReturn()).get("id").asText());
    }

    protected UUID createEquipment(User user, UUID areaId, UUID parentId, String code) throws Exception {
        return createEquipment(user, equipmentBody(areaId, parentId, code));
    }

    protected User manager() {
        return createUser(RoleCode.MAINTENANCE_MANAGER);
    }
}

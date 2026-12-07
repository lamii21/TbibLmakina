package ma.emsi.tbiblmakina.demo;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.sql.Date;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Base64;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.emsi.tbiblmakina.area.Area;
import ma.emsi.tbiblmakina.area.AreaRepository;
import ma.emsi.tbiblmakina.area.AreaType;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.organization.Organization;
import ma.emsi.tbiblmakina.organization.OrganizationRepository;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.site.Site;
import ma.emsi.tbiblmakina.site.SiteRepository;
import ma.emsi.tbiblmakina.user.PinPolicy;
import ma.emsi.tbiblmakina.user.Role;
import ma.emsi.tbiblmakina.user.RoleRepository;
import ma.emsi.tbiblmakina.user.User;
import ma.emsi.tbiblmakina.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Données de démonstration (profil Spring "demo") : une PME fictive marocaine, 2 sites,
 * 4 ateliers, 6 lignes, 40 équipements avec compteurs, 6 fournisseurs et 12 utilisateurs
 * couvrant les 6 rôles, puis les DI et OT de démonstration ({@link DemoInterventionsSeeder}), le
 * préventif ({@link DemoPreventiveSeeder}), l'historique de référence de 12 mois
 * ({@link DemoHistorySeeder}) et le stock ({@link DemoStockSeeder}).
 * Les opérateurs ont un matricule (OP-0001, OP-0002) et le PIN de démo. Idempotent : ne fait rien si une organisation existe déjà.
 *
 * <p>Tous les noms (entreprise, personnes, fournisseurs) sont fictifs. Les marques
 * d'équipements sont citées comme fabricants des machines. Domaine e-mail réservé .test (RFC 2606).
 */
@Slf4j
@Component
@Profile("demo")
@RequiredArgsConstructor
public class DemoDataSeeder implements ApplicationRunner {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String EMAIL_DOMAIN = "@atlas-demo.test";

    private final OrganizationRepository organizationRepository;
    private final SiteRepository siteRepository;
    private final AreaRepository areaRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;

    private final DemoInterventionsSeeder interventionsSeeder;
    private final DemoPreventiveSeeder preventiveSeeder;
    private final DemoHistorySeeder historySeeder;
    private final DemoStockSeeder stockSeeder;
    private final Clock clock;

    @Value("${app.demo.password}")
    private String demoPassword;

    /** PIN commun des opérateurs de démo (portail QR, ADR 0008), documenté dans le README. */
    @Value("${app.demo.pin}")
    private String demoPin;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (organizationRepository.count() > 0) {
            log.info("Données de démo déjà présentes : aucune insertion.");
            return;
        }
        organizationRepository.save(new Organization("Atlas Emboutissage SARL (démo)", "000000000000000"));

        Site casa = siteRepository.save(new Site("CAS", "Usine de Casablanca", "Casablanca",
                "Zone industrielle Aïn Sebaâ, Casablanca"));
        Site tanger = siteRepository.save(new Site("TNG", "Usine de Tanger", "Tanger",
                "Zone industrielle Gzenaya, Tanger"));

        Area embout = workshop(casa, "EMB", "Atelier Emboutissage");
        Area usinage = workshop(casa, "USI", "Atelier Usinage");
        Area assemblage = workshop(tanger, "ASM", "Atelier Assemblage");
        Area utilites = workshop(tanger, "UTL", "Atelier Utilités");

        Map<String, Area> lines = new HashMap<>();
        lines.put("L-EMB-1", line(casa, embout, "L-EMB-1", "Ligne presses", "6500"));
        lines.put("L-EMB-2", line(casa, embout, "L-EMB-2", "Ligne découpe et pliage", "3800"));
        lines.put("L-USI-1", line(casa, usinage, "L-USI-1", "Ligne tournage et fraisage CNC", "4500"));
        lines.put("L-ASM-1", line(tanger, assemblage, "L-ASM-1", "Ligne soudure robotisée", "7200"));
        lines.put("L-ASM-2", line(tanger, assemblage, "L-ASM-2", "Ligne convoyage et emballage", "5000"));
        lines.put("L-UTL-1", line(tanger, utilites, "L-UTL-1", "Air comprimé, froid et énergie", "2500"));

        // Les équipements sont insérés en JDBC : les sites et lignes (JPA) doivent d'abord être écrits en base.
        areaRepository.flush();

        Map<String, UUID> suppliers = insertSuppliers();
        int equipmentCount = insertEquipment(lines, suppliers);
        int userCount = insertUsers(casa, tanger);
        userRepository.flush();
        int workOrderCount = interventionsSeeder.seed();
        int planCount = preventiveSeeder.seed();
        int partCount = stockSeeder.seed(suppliers, historySeeder.seed());

        log.info("Données de démo insérées : 2 sites, 4 ateliers, {} lignes, {} équipements, {} utilisateurs, {} OT, "
                + "{} plans préventifs, {} OT d'historique, {} pièces.", lines.size(), equipmentCount, userCount,
                workOrderCount, planCount, DemoHistorySeeder.size(), partCount);
    }

    private Area workshop(Site site, String code, String name) {
        return areaRepository.save(new Area(site, null, code, name, AreaType.WORKSHOP, null));
    }

    private Area line(Site site, Area workshop, String code, String name, String valuePerHour) {
        return areaRepository.save(new Area(site, workshop, code, name, AreaType.LINE, new BigDecimal(valuePerHour)));
    }

    private Map<String, UUID> insertSuppliers() {
        Map<String, UUID> ids = new HashMap<>();
        Object[][] rows = {
                {"MIS", "Maroc Industrie Services (démo)", "Casablanca", 5},
                {"AHY", "Atlas Hydraulique et Pneumatique (démo)", "Mohammedia", 10},
                {"TAU", "Tanger Automation (démo)", "Tanger", 14},
                {"RDM", "Roulements du Maroc (démo)", "Casablanca", 7},
                {"LUB", "Lubrifiants Atlas (démo)", "Mohammedia", 4},
                {"SED", "Souss Électro Distribution (démo)", "Agadir", 12},
        };
        for (Object[] row : rows) {
            UUID id = UuidV7.generate();
            ids.put((String) row[0], id);
            jdbc.update("""
                    INSERT INTO suppliers (id, name, contact_name, phone, email, address, lead_time_days)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, id, row[1], "Service commercial", "+212 5 00 00 00 00",
                    "contact-" + ((String) row[0]).toLowerCase() + EMAIL_DOMAIN, row[2], row[3]);
        }
        return ids;
    }

    /** Équipement de démo : code, nom, famille, marque, modèle, ligne, criticité, MAD/h (null = ligne), statut, année, fournisseur. */
    private record Eq(String code, String name, String family, String brand, String model, String line,
            String criticality, String valuePerHour, String status, int year, String supplier) {
    }

    private int insertEquipment(Map<String, Area> lines, Map<String, UUID> suppliers) {
        List<Eq> equipment = List.of(
                // Casablanca — Ligne presses
                new Eq("CAS-PRS-01", "Presse hydraulique 400 t", "PRESS", "Schuler", "MSD 400", "L-EMB-1", "A", "9500", "RUNNING", 2016, "AHY"),
                new Eq("CAS-PRS-02", "Presse hydraulique 250 t", "PRESS", "Schuler", "MSD 250", "L-EMB-1", "A", "7000", "DOWN", 2018, "AHY"),
                new Eq("CAS-PRS-03", "Presse mécanique 160 t", "PRESS", "Aida", "NC1-160", "L-EMB-1", "B", null, "RUNNING", 2012, "AHY"),
                new Eq("CAS-ALM-01", "Dérouleur-redresseur de bobines", "OTHER", "Dimeco", "DR 1000", "L-EMB-1", "B", null, "RUNNING", 2016, "MIS"),
                new Eq("CAS-ROB-01", "Robot de transfert inter-presses", "ROBOT", "Fanuc", "M-20iD/25", "L-EMB-1", "B", null, "RUNNING", 2019, "MIS"),
                new Eq("CAS-CNV-01", "Convoyeur à bande sortie presses", "CONVEYOR", "Interroll", "Belt Conveyor 8220", "L-EMB-1", "C", null, "RUNNING", 2016, "MIS"),
                new Eq("CAS-PMP-01", "Centrale hydraulique presses", "PUMP", "Bosch Rexroth", "ABPAC", "L-EMB-1", "A", null, "RUNNING", 2016, "AHY"),
                // Casablanca — Ligne découpe et pliage
                new Eq("CAS-LAS-01", "Découpe laser fibre 6 kW", "OTHER", "Trumpf", "TruLaser 3030", "L-EMB-2", "A", "5200", "RUNNING", 2020, "MIS"),
                new Eq("CAS-PLI-01", "Presse plieuse 135 t", "PRESS", "Amada", "HFE 1303", "L-EMB-2", "B", null, "RUNNING", 2015, "MIS"),
                new Eq("CAS-CIS-01", "Cisaille guillotine 3 m", "OTHER", "LVD", "MVS 31/6", "L-EMB-2", "B", null, "RUNNING", 2011, "MIS"),
                new Eq("CAS-POI-01", "Poinçonneuse CNC", "PRESS", "Trumpf", "TruPunch 3000", "L-EMB-2", "B", null, "RUNNING", 2017, "MIS"),
                new Eq("CAS-CNV-02", "Convoyeur à rouleaux tôles", "CONVEYOR", "Interroll", "RollerDrive EC5000", "L-EMB-2", "C", null, "RUNNING", 2017, "MIS"),
                new Eq("CAS-CMP-01", "Compresseur d'atelier 22 kW", "COMPRESSOR", "Atlas Copco", "GA 22", "L-EMB-2", "B", null, "RUNNING", 2014, "AHY"),
                // Casablanca — Ligne tournage et fraisage CNC
                new Eq("CAS-TRN-01", "Tour CNC 2 axes", "CNC_LATHE", "Haas", "ST-20", "L-USI-1", "A", null, "RUNNING", 2019, "MIS"),
                new Eq("CAS-TRN-02", "Tour CNC multifonction", "CNC_LATHE", "DMG Mori", "CLX 450", "L-USI-1", "A", "5800", "RUNNING", 2021, "MIS"),
                new Eq("CAS-TRN-03", "Tour CNC bi-broche", "CNC_LATHE", "Mazak", "QTN 200", "L-USI-1", "B", null, "UNDER_MAINTENANCE", 2013, "MIS"),
                new Eq("CAS-FRS-01", "Centre d'usinage vertical", "CNC_MILL", "Haas", "VF-2", "L-USI-1", "A", null, "RUNNING", 2018, "MIS"),
                new Eq("CAS-FRS-02", "Centre d'usinage 5 axes", "CNC_MILL", "DMG Mori", "DMU 50", "L-USI-1", "A", "6400", "RUNNING", 2022, "MIS"),
                new Eq("CAS-CHL-01", "Groupe de refroidissement fluide de coupe", "CHILLER", "Hyfra", "Sigma Eco 20", "L-USI-1", "C", null, "RUNNING", 2018, "AHY"),
                new Eq("CAS-LAV-01", "Laveuse de pièces industrielle", "OTHER", "Dürr Ecoclean", "EcoCwave", "L-USI-1", "C", null, "OUT_OF_SERVICE", 2009, "MIS"),
                // Tanger — Ligne soudure robotisée
                new Eq("TNG-ROB-01", "Robot de soudure MIG cellule 1", "ROBOT", "Fanuc", "ARC Mate 100iD", "L-ASM-1", "A", null, "RUNNING", 2020, "TAU"),
                new Eq("TNG-ROB-02", "Robot de soudure MIG cellule 2", "ROBOT", "Fanuc", "ARC Mate 100iD", "L-ASM-1", "A", null, "RUNNING", 2020, "TAU"),
                new Eq("TNG-SPT-01", "Pince de soudure par points", "WELDING", "ARO", "Ewis", "L-ASM-1", "B", null, "RUNNING", 2017, "TAU"),
                new Eq("TNG-TIG-01", "Poste de soudure TIG", "WELDING", "Lincoln Electric", "Invertec 300TPX", "L-ASM-1", "C", null, "RUNNING", 2015, "TAU"),
                new Eq("TNG-CNV-01", "Convoyeur aérien à balancelles", "CONVEYOR", "Dematic", "Overhead Monorail", "L-ASM-1", "B", null, "RUNNING", 2017, "TAU"),
                new Eq("TNG-OVN-01", "Four de cuisson peinture", "OVEN", "Geico", "Cure Oven 200", "L-ASM-1", "A", "8000", "RUNNING", 2018, "TAU"),
                new Eq("TNG-INJ-01", "Presse à injecter 350 t", "INJECTION_MOLDING", "Engel", "victory 350", "L-ASM-1", "A", "6800", "DOWN", 2019, "TAU"),
                // Tanger — Ligne convoyage et emballage
                new Eq("TNG-CNV-02", "Convoyeur à bande principal", "CONVEYOR", "Interroll", "Belt Conveyor 8310", "L-ASM-2", "A", null, "RUNNING", 2018, "TAU"),
                new Eq("TNG-CNV-03", "Convoyeur à rouleaux motorisés", "CONVEYOR", "Interroll", "RollerDrive EC5000", "L-ASM-2", "B", null, "RUNNING", 2018, "TAU"),
                new Eq("TNG-PKG-01", "Banderoleuse automatique", "PACKAGING", "Robopac", "Helix 3", "L-ASM-2", "B", null, "RUNNING", 2019, "TAU"),
                new Eq("TNG-PKG-02", "Encartonneuse automatique", "PACKAGING", "Bosch Packaging", "Elematic 3000", "L-ASM-2", "B", null, "RUNNING", 2016, "TAU"),
                new Eq("TNG-PAL-01", "Palettiseur robotisé", "ROBOT", "Fanuc", "M-410iC/185", "L-ASM-2", "A", null, "RUNNING", 2021, "TAU"),
                new Eq("TNG-ETQ-01", "Étiqueteuse automatique", "PACKAGING", "Herma", "500", "L-ASM-2", "C", null, "RUNNING", 2017, "TAU"),
                new Eq("TNG-AGV-01", "Chariot autoguidé (AGV)", "OTHER", "Linde", "L-MATIC", "L-ASM-2", "C", null, "RUNNING", 2022, "TAU"),
                // Tanger — Air comprimé, froid et énergie
                new Eq("TNG-CMP-01", "Compresseur à vis 75 kW", "COMPRESSOR", "Atlas Copco", "GA 75 VSD", "L-UTL-1", "A", null, "RUNNING", 2017, "AHY"),
                new Eq("TNG-CMP-02", "Compresseur à vis 37 kW", "COMPRESSOR", "Kaeser", "ASD 37", "L-UTL-1", "B", null, "RUNNING", 2014, "AHY"),
                new Eq("TNG-SEC-01", "Sécheur d'air frigorifique", "OTHER", "Atlas Copco", "FD 260", "L-UTL-1", "C", null, "RUNNING", 2017, "AHY"),
                new Eq("TNG-CHL-01", "Groupe froid eau glacée", "CHILLER", "Carrier", "30RB 160", "L-UTL-1", "B", null, "RUNNING", 2016, "AHY"),
                new Eq("TNG-GEN-01", "Groupe électrogène 500 kVA", "GENERATOR", "Caterpillar", "C15", "L-UTL-1", "A", null, "RUNNING", 2015, "MIS"),
                new Eq("TNG-BLR-01", "Chaudière vapeur 2 t/h", "BOILER", "Viessmann", "Vitomax 200-HS", "L-UTL-1", "B", null, "RUNNING", 2013, "MIS"));

        Set<String> withCycles = Set.of("PRESS", "INJECTION_MOLDING", "ROBOT", "PACKAGING");
        // Température nominale par famille (°C) : base du futur simulateur IoT (EI-15).
        Map<String, String> nominalTemperature = Map.of(
                "PRESS", "45.0", "COMPRESSOR", "78.0", "OVEN", "180.0",
                "INJECTION_MOLDING", "55.0", "CHILLER", "7.0", "BOILER", "165.0");
        int serial = 1000;
        for (Eq eq : equipment) {
            UUID id = UuidV7.generate();
            LocalDate commissioning = LocalDate.of(eq.year(), 1 + (serial % 12), 1 + (serial % 27));
            jdbc.update("""
                            INSERT INTO equipment (id, area_id, code, name, family, brand, model, serial_number,
                                commissioning_date, criticality, status, production_value_per_hour, supplier_id,
                                warranty_end_date, qr_token)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                            """,
                    id, lines.get(eq.line()).getId(), eq.code(), eq.name(), eq.family(), eq.brand(), eq.model(),
                    eq.brand().substring(0, 2).toUpperCase() + "-" + eq.year() + "-" + (serial++),
                    Date.valueOf(commissioning), eq.criticality(), eq.status(),
                    eq.valuePerHour() == null ? null : new BigDecimal(eq.valuePerHour()),
                    suppliers.get(eq.supplier()), Date.valueOf(commissioning.plusYears(2)), qrToken());

            // Compteur d'heures de marche (~4 800 h/an en 2 équipes, à partir de la mise en service)
            int age = Math.max(1, 2026 - eq.year());
            insertMeter(id, "Heures de marche", "COUNTER", "h", new BigDecimal(age * 4800 + (serial % 500)));
            if (withCycles.contains(eq.family())) {
                insertMeter(id, "Cycles", "COUNTER", "cycles", new BigDecimal(age * 650_000L + serial * 37L));
            }
            if (nominalTemperature.containsKey(eq.family())) {
                insertMeter(id, "Température", "GAUGE", "°C", new BigDecimal(nominalTemperature.get(eq.family())));
            }
        }
        return equipment.size();
    }

    private void insertMeter(UUID equipmentId, String name, String kind, String unit, BigDecimal value) {
        jdbc.update("""
                INSERT INTO meters (id, equipment_id, name, kind, unit, current_value, last_reading_at)
                VALUES (?, ?, ?, ?, ?, ?, now())
                """, UuidV7.generate(), equipmentId, name, kind, unit, value);
    }

    private record DemoUser(String firstName, String lastName, RoleCode role, String site, String language,
            String hourlyRate) {
    }

    private int insertUsers(Site casa, Site tanger) {
        Map<RoleCode, Role> roles = new HashMap<>();
        roleRepository.findByCodeIn(EnumSet.allOf(RoleCode.class)).forEach(r -> roles.put(r.getCode(), r));

        List<DemoUser> users = List.of(
                new DemoUser("Youssef", "El Amrani", RoleCode.ADMIN, null, "fr", null),
                new DemoUser("Khadija", "Benjelloun", RoleCode.MAINTENANCE_MANAGER, "CAS", "fr", "180"),
                new DemoUser("Rachid", "Tazi", RoleCode.MAINTENANCE_MANAGER, "TNG", "ar", "180"),
                new DemoUser("Hamza", "Ouazzani", RoleCode.TECHNICIAN, "CAS", "fr", "95"),
                new DemoUser("Soufiane", "Alaoui", RoleCode.TECHNICIAN, "CAS", "ar", "90"),
                new DemoUser("Imane", "Berrada", RoleCode.TECHNICIAN, "CAS", "fr", "95"),
                new DemoUser("Mehdi", "Chraibi", RoleCode.TECHNICIAN, "TNG", "ar", "90"),
                new DemoUser("Ayoub", "Lahlou", RoleCode.TECHNICIAN, "TNG", "fr", "85"),
                new DemoUser("Fatima Zahra", "Idrissi", RoleCode.OPERATOR, "CAS", "ar", null),
                new DemoUser("Omar", "Bennani", RoleCode.OPERATOR, "TNG", "ar", null),
                new DemoUser("Nadia", "Fassi", RoleCode.STOREKEEPER, "CAS", "fr", null),
                new DemoUser("Karim", "Sefrioui", RoleCode.MANAGEMENT, null, "fr", null));

        // Le PIN de démo passe par la même politique que celui saisi par l'administrateur.
        PinPolicy.check(demoPin);
        int operatorNumber = 1;
        for (DemoUser demo : users) {
            User user = new User(email(demo), passwordEncoder.encode(demoPassword), demo.firstName(), demo.lastName());
            user.setPreferredLanguage(demo.language());
            user.setSite("CAS".equals(demo.site()) ? casa : "TNG".equals(demo.site()) ? tanger : null);
            user.setHourlyRate(demo.hourlyRate() == null ? null : new BigDecimal(demo.hourlyRate()));
            user.setPhone("+212 6 00 00 00 " + String.format("%02d", users.indexOf(demo) + 1));
            Set<Role> userRoles = new HashSet<>();
            userRoles.add(roles.get(demo.role()));
            user.replaceRoles(userRoles);
            if (demo.role() == RoleCode.OPERATOR) {
                user.setEmployeeNumber(String.format("OP-%04d", operatorNumber++));
                user.changePinHash(passwordEncoder.encode(demoPin), clock.instant());
            }
            userRepository.save(user);
        }
        return users.size();
    }

    /** prenom.nom@atlas-demo.test, sans accents ni espaces (ex. fatimazahra.idrissi). */
    static String email(DemoUser user) {
        String local = (user.firstName() + "." + user.lastName())
                .toLowerCase()
                .replace(" ", "");
        return java.text.Normalizer.normalize(local, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "") + EMAIL_DOMAIN;
    }

    private static String qrToken() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}

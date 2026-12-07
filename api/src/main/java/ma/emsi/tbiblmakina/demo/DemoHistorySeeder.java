package ma.emsi.tbiblmakina.demo;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.intervention.InterventionNumbers;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * <b>Historique de référence</b> de la démo (phase 5, ADR 0013) : environ 50 OT clôturés sur les
 * 12 derniers mois, base des indicateurs (phase 8) et du module IA (phase 9).
 *
 * <ul>
 *   <li>31 OT correctifs issus d'une DI « machine à l'arrêt », avec un arrêt horodaté cohérent
 *       (début = constat, fin = remise en marche après l'essai), codes symptôme / cause / remède,
 *       temps passés par technicien et pièces sorties cohérentes avec la panne ;</li>
 *   <li>3 machines « à problème » concentrent les pannes (Pareto) : CAS-PRS-02 et TNG-CNV-02, dont
 *       les pannes se rapprochent avec le temps (dérive), et CAS-TRN-03 ;</li>
 *   <li>20 OT préventifs réalisés avant les réalisations déjà créées par {@link DemoPreventiveSeeder}
 *       (l'échéance des plans ne change donc pas), sans arrêt.</li>
 * </ul>
 *
 * <p>Tout le tirage aléatoire part de la graine fixe {@link #SEED} : la même graine produit le même
 * historique (mêmes équipements, mêmes pannes, mêmes écarts relatifs), décalé selon la date de
 * chargement. En phase 9, le générateur de données de l'IA <b>étend</b> cet historique (même graine,
 * mêmes équipements) ; il ne crée pas d'historique concurrent.
 */
@Component
@Profile("demo")
@RequiredArgsConstructor
class DemoHistorySeeder {

    /** Graine de l'historique de référence : ne pas la changer, l'IA (phase 9) s'en sert. */
    static final long SEED = 20_260_501L;

    private static final String DOMAIN = "@atlas-demo.test";
    /** L'historique s'arrête deux semaines avant le chargement, avant les OT de démo du moment. */
    private static final int NEWEST_DAYS_AGO = 16;
    private static final int OLDEST_DAYS_AGO = 360;

    private final JdbcTemplate jdbc;
    private final InterventionNumbers numbers;
    private final Clock clock;

    /** Pièce sortie sur un OT (référence du catalogue), avec un éventuel retour de pièce non utilisée. */
    record Consumption(UUID workOrderId, String partReference, BigDecimal quantity, Instant issuedAt, UUID issuedBy,
            BigDecimal returned, Instant returnedAt) {

        static Consumption of(UUID workOrderId, String reference, String quantity, Instant at, UUID by) {
            return new Consumption(workOrderId, reference, new BigDecimal(quantity), at, by, null, null);
        }
    }

    private record Use(String reference, String quantity) {
    }

    /** Panne type : codes, libellés, durée de réparation (min) et pièces consommées. */
    private record Failure(String title, String request, String symptom, String cause, String remedy, String report,
            int minMinutes, int maxMinutes, String urgency, List<Use> parts) {
    }

    private record Site(UUID manager, UUID operator, List<UUID> technicians) {
    }

    /** OT à insérer : les insertions sont faites dans l'ordre chronologique (numéros croissants avec le temps). */
    private record Job(Instant at, Runnable insert) {
    }

    private Random random;
    private final Map<String, UUID> codes = new HashMap<>();
    private final Map<UUID, String> rates = new HashMap<>();
    private final List<Consumption> consumptions = new ArrayList<>();
    private final List<Job> jobs = new ArrayList<>();
    private Instant now;

    /** Insère l'historique et renvoie toutes les pièces consommées (historique et OT de démo existants). */
    List<Consumption> seed() {
        now = clock.instant().truncatedTo(ChronoUnit.MINUTES);
        random = new Random(SEED);
        addCauseCodes();
        jdbc.query("SELECT code, id, type FROM failure_codes WHERE deleted_at IS NULL",
                rs -> {
                    codes.put(rs.getString("type") + ":" + rs.getString("code"), rs.getObject("id", UUID.class));
                });
        jdbc.query("SELECT id, hourly_rate FROM users WHERE hourly_rate IS NOT NULL",
                rs -> {
                    rates.put(rs.getObject("id", UUID.class), rs.getBigDecimal("hourly_rate").toPlainString());
                });

        Site casa = new Site(user("khadija.benjelloun"), user("fatimazahra.idrissi"),
                List.of(user("hamza.ouazzani"), user("soufiane.alaoui"), user("imane.berrada")));
        Site tanger = new Site(user("rachid.tazi"), user("omar.bennani"),
                List.of(user("mehdi.chraibi"), user("ayoub.lahlou")));

        correctives(casa, tanger);
        preventives(casa, tanger);
        jobs.sort(Comparator.comparing(Job::at));
        jobs.forEach(job -> job.insert().run());
        currentWorkOrders();
        consumptions.sort(Comparator.comparing(Consumption::issuedAt));
        return List.copyOf(consumptions);
    }

    /** Nombre d'OT de l'historique de référence (contrôlé par DemoDataIT). */
    static int size() {
        return 31 + 20;
    }

    // ---- correctifs ----

    private void correctives(Site casa, Site tanger) {
        List<Failure> press = List.of(
                new Failure("Fuite d'huile sur le vérin principal", "Fuite d'huile sous le vérin, presse arrêtée",
                        "LEAK", "SEAL", "REPLACE", "Kit de joints du vérin remplacé, appoint d'huile, essais à vide et en charge OK",
                        180, 300, "CRITICAL", List.of(new Use("JNT-VER-250", "1"), new Use("HUI-HM46", "20"))),
                new Failure("Fuite sur flexible haute pression", "Flexible qui fuit au niveau du coulisseau",
                        "LEAK", "WEAR", "REPLACE", "Flexible HP remplacé, appoint d'huile, contrôle des raccords",
                        60, 120, "HIGH", List.of(new Use("FLX-HP-DN12", "1"), new Use("HUI-HM46", "10"))),
                new Failure("Défaut capteur position coulisseau", "Presse en défaut position, cycle bloqué",
                        "STOP", "ELEC", "REPLACE", "Capteur inductif remplacé et réglé, cycle d'essai OK",
                        30, 90, "HIGH", List.of(new Use("CPT-IND-M18", "1"))),
                new Failure("Surchauffe de l'huile hydraulique", "Alarme température huile, presse arrêtée",
                        "OVERHEAT", "CLOG", "REPLACE", "Élément filtrant colmaté remplacé, échangeur nettoyé",
                        60, 120, "HIGH", List.of(new Use("FLT-HYD-10", "1"))));
        List<Failure> lathe = List.of(
                new Failure("Bruit anormal de la broche principale", "Broche bruyante, vibrations sur les pièces",
                        "NOISE", "WEAR", "REPLACE", "Roulements de broche remplacés, graissage, rodage et contrôle du faux-rond",
                        240, 420, "HIGH", List.of(new Use("ROU-7014", "2"), new Use("GRS-BRO-400", "1"))),
                new Failure("Patinage de la courroie de broche", "Perte de vitesse broche en charge",
                        "NOISE", "WEAR", "REPLACE", "Courroie crantée remplacée et tendue",
                        60, 120, "MEDIUM", List.of(new Use("CRR-TRN-03", "1"))),
                new Failure("Vibrations de broche, graissage insuffisant", "Broche qui chauffe et vibre",
                        "NOISE", "LUBR", "ADJUST", "Regraissage des roulements de broche, réglage de la précharge",
                        45, 90, "MEDIUM", List.of(new Use("GRS-BRO-400", "1"))));
        List<Failure> conveyor = List.of(
                new Failure("Bruit de roulement sur le tambour de tête", "Grincement fort côté tambour, convoyeur arrêté",
                        "NOISE", "WEAR", "REPLACE", "Paliers du tambour de tête remplacés, alignement contrôlé",
                        90, 150, "HIGH", List.of(new Use("ROU-UCP-208", "2"))),
                new Failure("Bande déportée", "La bande frotte sur le châssis",
                        "STOP", "MISALIGN", "ADJUST", "Bande recentrée, réglage des rouleaux de guidage",
                        30, 60, "MEDIUM", List.of()),
                new Failure("Courroies d'entraînement qui patinent", "Convoyeur qui ralentit en charge",
                        "NOISE", "WEAR", "REPLACE", "Jeu de courroies trapézoïdales remplacé et retendu",
                        45, 90, "MEDIUM", List.of(new Use("CRR-SPA-1250", "3"))),
                new Failure("Bande transporteuse déchirée", "Bande déchirée sur 1 m, convoyeur arrêté",
                        "STOP", "WEAR", "REPLACE", "Tronçon de bande remplacé et vulcanisé, tension réglée",
                        180, 300, "CRITICAL", List.of(new Use("BND-CNV-800", "4"))),
                new Failure("Rouleau porteur bloqué", "Rouleau qui ne tourne plus, bruit de frottement",
                        "NOISE", "WEAR", "REPLACE", "Rouleaux porteurs remplacés",
                        30, 60, "LOW", List.of(new Use("RLX-CNV-50", "2"))));

        // Machines à problème : CAS-PRS-02 et TNG-CNV-02 se dégradent (pannes de plus en plus rapprochées).
        breakdowns("CAS-PRS-02", casa, press, 8, true);
        breakdowns("TNG-CNV-02", tanger, conveyor, 7, true);
        breakdowns("CAS-TRN-03", casa, lathe, 5, false);

        Object[][] others = {
                {"CAS-PRS-01", new Failure("Fuite au raccord de la centrale de graissage", "Fuite de graisse sous la presse",
                        "LEAK", "SEAL", "TIGHTEN", "Joints toriques remplacés, raccords resserrés", 30, 60, "MEDIUM",
                        List.of(new Use("JNT-TOR-NBR", "1")))},
                {"CAS-CMP-01", new Failure("Compresseur en défaut haute température", "Compresseur arrêté en alarme",
                        "OVERHEAT", "CLOG", "CLEAN", "Filtre à air remplacé, radiateur soufflé, essais en charge OK", 60,
                        120, "HIGH", List.of(new Use("FLT-AIR-GA22", "1")))},
                {"CAS-CMP-01", new Failure("Huile dans le réseau d'air", "Traces d'huile aux points d'utilisation",
                        "LEAK", "WEAR", "REPLACE", "Filtre séparateur remplacé, purge du réseau", 90, 120, "MEDIUM",
                        List.of(new Use("FLT-SEP-GA22", "1")))},
                {"CAS-LAS-01", new Failure("Qualité de coupe dégradée", "Bavures sur les pièces, découpe arrêtée",
                        "STOP", "CLOG", "REPLACE", "Verre de protection et buse remplacés, centrage du faisceau", 30, 60,
                        "HIGH", List.of(new Use("LEN-LAS-PRT", "1"), new Use("BUS-LAS-15", "2")))},
                {"CAS-ROB-01", new Failure("Électrovanne du préhenseur bloquée", "Le robot ne lâche plus les pièces",
                        "STOP", "WEAR", "REPLACE", "Électrovanne 5/2 remplacée, essais de cycle OK", 45, 90, "HIGH",
                        List.of(new Use("ELV-PNE-52", "1")))},
                {"CAS-CNV-01", new Failure("Roulement de rouleau de renvoi bruyant", "Bruit métallique en sortie presses",
                        "NOISE", "WEAR", "REPLACE", "Roulements du rouleau de renvoi remplacés", 45, 90, "LOW",
                        List.of(new Use("ROU-6205-2RS", "2")))},
                {"CAS-PRS-03", new Failure("Contacteur du moteur principal grillé", "Presse qui ne démarre plus",
                        "STOP", "ELEC", "REPLACE", "Contacteur et fusibles remplacés, contrôle de l'isolement moteur", 30,
                        60, "HIGH", List.of(new Use("CTC-25A", "1"), new Use("FUS-GG-32", "1")))},
                {"TNG-CMP-02", new Failure("Courroie du compresseur cassée", "Compresseur arrêté, odeur de caoutchouc",
                        "STOP", "WEAR", "REPLACE", "Courroies remplacées et tendues, essais en charge OK", 45, 90, "HIGH",
                        List.of(new Use("CRR-SPA-1250", "2")))},
                {"TNG-INJ-01", new Failure("Zone de chauffe du fourreau hors tolérance", "Alarme température fourreau",
                        "OVERHEAT", "ELEC", "REPLACE", "Collier chauffant et sonde PT100 de la zone 3 remplacés", 120, 180,
                        "HIGH", List.of(new Use("COL-CHF-INJ", "1"), new Use("SND-PT100", "1")))},
                {"TNG-CNV-03", new Failure("Motoréducteur bruyant", "Bruit fort au démarrage du convoyeur",
                        "NOISE", "WEAR", "REPLACE", "Motoréducteur remplacé, accouplement aligné", 120, 180, "MEDIUM",
                        List.of(new Use("MOT-RED-075", "1")))},
                {"TNG-PKG-01", new Failure("Courroie d'entraînement du plateau usée", "Plateau qui tourne par à-coups",
                        "NOISE", "WEAR", "REPLACE", "Courroie du plateau tournant remplacée", 45, 90, "LOW",
                        List.of(new Use("CRR-PKG-HLX", "1")))}};
        for (Object[] other : others) {
            String code = (String) other[0];
            breakdowns(code, code.startsWith("CAS") ? casa : tanger, List.of((Failure) other[1]), 1, false);
        }
    }

    private void breakdowns(String equipmentCode, Site site, List<Failure> failures, int count, boolean drifting) {
        UUID equipment = equipment(equipmentCode);
        boolean critical = "A".equals(jdbc.queryForObject("SELECT criticality FROM equipment WHERE id = ?",
                String.class, equipment));
        List<Instant> stops = new ArrayList<>();
        while (stops.size() < count) {
            double u = random.nextDouble();
            // Dérive : u^1,6 rapproche les pannes de la date de chargement.
            double position = drifting ? Math.pow(u, 1.6) : u;
            long daysAgo = NEWEST_DAYS_AGO + Math.round(position * (OLDEST_DAYS_AGO - NEWEST_DAYS_AGO));
            Instant stop = now.minus(daysAgo, ChronoUnit.DAYS).truncatedTo(ChronoUnit.DAYS)
                    .plus(6 + random.nextInt(13), ChronoUnit.HOURS).plus(random.nextInt(60), ChronoUnit.MINUTES);
            if (stops.stream().allMatch(s -> Duration.between(s, stop).abs().toDays() >= 6)) {
                stops.add(stop);
            }
        }
        stops.sort(Comparator.naturalOrder());
        for (Instant stop : stops) {
            Failure failure = failures.get(random.nextInt(failures.size()));
            jobs.add(new Job(stop, () -> corrective(equipment, critical, site, failure, stop)));
        }
    }

    private void corrective(UUID equipment, boolean critical, Site site, Failure f, Instant stop) {
        UUID lead = site.technicians().get(random.nextInt(site.technicians().size()));
        Instant start = stop.plus(15 + random.nextInt(31), ChronoUnit.MINUTES);
        int repair = f.minMinutes() + random.nextInt(f.maxMinutes() - f.minMinutes() + 1);
        Instant end = start.plus(repair, ChronoUnit.MINUTES);
        Instant restart = end.plus(5 + random.nextInt(16), ChronoUnit.MINUTES);
        Instant closed = end.plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.DAYS).plus(9, ChronoUnit.HOURS);

        UUID request = UuidV7.generate();
        jdbc.update("""
                INSERT INTO work_requests (id, number, equipment_id, requested_by, description, urgency,
                    equipment_stopped, observed_at, symptom_code_id, source, status, reviewed_by, reviewed_at,
                    created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, true, ?, ?, 'QR', 'CONVERTED', ?, ?, ?, ?)
                """, request, numbers.nextWorkRequestNumber(stop.plus(2, ChronoUnit.MINUTES)), equipment, site.operator(), f.request(), f.urgency(),
                ts(stop), code("SYMPTOM", f.symptom()), site.manager(), ts(stop.plus(10, ChronoUnit.MINUTES)),
                ts(stop.plus(2, ChronoUnit.MINUTES)), ts(stop.plus(10, ChronoUnit.MINUTES)));

        UUID wo = UuidV7.generate();
        Instant created = stop.plus(10, ChronoUnit.MINUTES);
        jdbc.update("""
                INSERT INTO work_orders (id, number, equipment_id, work_request_id, type, priority, status, title,
                    planned_start, estimated_minutes, downtime_start, downtime_end, actual_start, actual_end,
                    symptom_code_id, cause_code_id, remedy_code_id, action_report, loto_required, loto_completed_at,
                    loto_completed_by, created_by, closed_by, closed_at, created_at, updated_at)
                VALUES (?, ?, ?, ?, 'CORRECTIVE', ?, 'CLOSED', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, wo, numbers.nextWorkOrderNumber(created), equipment, request, f.urgency(), f.title(),
                ts(stop.plus(15, ChronoUnit.MINUTES)), (f.minMinutes() + f.maxMinutes()) / 2, ts(stop), ts(restart),
                ts(start), ts(end), code("SYMPTOM", f.symptom()), code("CAUSE", f.cause()), code("REMEDY", f.remedy()),
                f.report(), critical, critical ? ts(start) : null, critical ? lead : null, site.manager(),
                site.manager(), ts(closed), ts(created), ts(closed));
        assign(wo, lead, true);
        history(wo, null, "NEW", site.manager(), created);
        history(wo, "NEW", "PLANNED", site.manager(), created.plus(2, ChronoUnit.MINUTES));
        history(wo, "PLANNED", "IN_PROGRESS", lead, start);
        history(wo, "IN_PROGRESS", "DONE", lead, end);
        history(wo, "DONE", "CLOSED", site.manager(), closed);
        labor(wo, lead, start, end);
        // Longue intervention : un second technicien vient aider une partie du temps.
        if (repair >= 180 && random.nextBoolean()) {
            UUID helper = site.technicians().stream().filter(t -> !t.equals(lead)).toList()
                    .get(random.nextInt(site.technicians().size() - 1));
            assign(wo, helper, false);
            labor(wo, helper, start.plus(30, ChronoUnit.MINUTES), end.minus(30, ChronoUnit.MINUTES));
        }
        Instant issued = start.plus(10, ChronoUnit.MINUTES);
        for (Use use : f.parts()) {
            BigDecimal quantity = new BigDecimal(use.quantity());
            // Une fois sur cinq, une pièce sortie en trop est rendue au magasin à la fin de l'intervention.
            boolean giveBack = quantity.compareTo(BigDecimal.ONE) > 0 && random.nextInt(5) == 0;
            consumptions.add(new Consumption(wo, use.reference(), quantity, issued, lead,
                    giveBack ? BigDecimal.ONE : null, giveBack ? end : null));
        }
    }

    // ---- préventifs ----

    private record PlanRef(UUID id, UUID equipment, String name, UUID technician, Integer estimated, UUID meter) {
    }

    private void preventives(Site casa, Site tanger) {
        Map<String, PlanRef> plans = new HashMap<>();
        jdbc.query("""
                SELECT p.id, p.equipment_id, p.name, p.default_technician_id, p.estimated_minutes, p.meter_id, e.code
                FROM preventive_plans p JOIN equipment e ON e.id = p.equipment_id WHERE p.deleted_at IS NULL
                """, rs -> {
                    plans.put(rs.getString("code"), new PlanRef(rs.getObject("id", UUID.class),
                            rs.getObject("equipment_id", UUID.class), rs.getString("name"),
                            rs.getObject("default_technician_id", UUID.class),
                            (Integer) rs.getObject("estimated_minutes"), rs.getObject("meter_id", UUID.class)));
                });

        // Les réalisations déjà présentes (DemoPreventiveSeeder) consomment les mêmes pièces que leur gamme.
        // Lues avant d'insérer les réalisations plus anciennes ci-dessous.
        Map<String, List<Use>> partsByPlan = Map.of(
                "CAS-PRS-01", List.of(new Use("GRS-EP2-400", "3")),
                "TNG-OVN-01", List.of(new Use("ELC-ALL-OVN", "1")),
                "CAS-CMP-01", List.of(new Use("HUI-CMP", "13"), new Use("FLT-HUI-GA22", "1")),
                "TNG-CMP-01", List.of(new Use("FLT-AIR-GA75", "1"), new Use("FLT-SEP-GA75", "1")),
                "TNG-ROB-01", List.of(new Use("TUB-CNT-12", "20"), new Use("BUS-TOR-MIG", "2")));
        partsByPlan.forEach((code, uses) -> jdbc.query("""
                SELECT wo.id, wo.actual_start, a.technician_id FROM work_orders wo
                LEFT JOIN work_order_assignments a ON a.work_order_id = wo.id AND a.lead
                WHERE wo.preventive_plan_id = ? AND wo.status = 'CLOSED'
                """, rs -> {
                    UUID by = rs.getObject("technician_id", UUID.class);
                    Instant at = rs.getTimestamp("actual_start").toInstant().plus(5, ChronoUnit.MINUTES);
                    for (Use use : uses) {
                        consumptions.add(Consumption.of(rs.getObject("id", UUID.class), use.reference(),
                                use.quantity(), at, by == null ? storekeeper() : by));
                    }
                }, plans.get(code).id()));

        // Gammes et pièces par plan, réalisations antérieures à celles du DemoPreventiveSeeder.
        // Jours avant chargement ; pour un plan à compteur : écart de la dernière réalisation existante et pas.
        preventive(plans.get("CAS-PRS-01"), casa, new int[] {38, 52, 66, 80, 94}, null, null,
                partsByPlan.get("CAS-PRS-01"));
        preventive(plans.get("CAS-PRS-02"), casa, new int[] {66, 96, 127}, null, null, List.of());
        preventive(plans.get("TNG-OVN-01"), tanger, new int[] {85, 115, 146}, null, null,
                partsByPlan.get("TNG-OVN-01"));
        preventive(plans.get("CAS-CMP-01"), casa, new int[] {95, 145}, "452", "500", partsByPlan.get("CAS-CMP-01"));
        preventive(plans.get("TNG-CMP-01"), tanger, new int[] {131, 222}, "700", "1900",
                partsByPlan.get("TNG-CMP-01"));
        preventive(plans.get("TNG-ROB-01"), tanger, new int[] {80, 140}, "32000", "50000",
                partsByPlan.get("TNG-ROB-01"));
        preventive(plans.get("TNG-GEN-01"), tanger, new int[] {42, 72, 102}, "30", "240", List.of());
    }

    /**
     * Réalisations passées d'un plan. Pour un plan à compteur, la valeur relevée recule d'un pas à
     * chaque réalisation plus ancienne, à partir de l'écart de la dernière réalisation existante.
     */
    private void preventive(PlanRef plan, Site site, int[] daysAgo, String latestGap, String step, List<Use> uses) {
        BigDecimal current = plan.meter() == null ? null
                : jdbc.queryForObject("SELECT current_value FROM meters WHERE id = ?", BigDecimal.class, plan.meter());
        UUID technician = plan.technician() != null ? plan.technician() : site.technicians().get(0);
        int minutes = plan.estimated() == null ? 60 : plan.estimated();
        for (int i = 0; i < daysAgo.length; i++) {
            Instant day = now.minus(daysAgo[i], ChronoUnit.DAYS).truncatedTo(ChronoUnit.DAYS);
            BigDecimal meterValue = current == null ? null
                    : current.subtract(new BigDecimal(latestGap)).subtract(new BigDecimal(step).multiply(BigDecimal.valueOf(i + 1L)));
            jobs.add(new Job(day.plus(7, ChronoUnit.HOURS),
                    () -> preventiveDone(plan, site, technician, minutes, day, meterValue, uses)));
        }
    }

    private void preventiveDone(PlanRef plan, Site site, UUID technician, int minutes, Instant day,
            BigDecimal meterValue, List<Use> uses) {
        Instant start = day.plus(7 + random.nextInt(4), ChronoUnit.HOURS);
        int spent = minutes - 10 + random.nextInt(31);
        Instant end = start.plus(spent, ChronoUnit.MINUTES);
        Instant created = start.minus(3, ChronoUnit.DAYS);
        Instant closed = end.plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.DAYS).plus(9, ChronoUnit.HOURS);
        UUID wo = UuidV7.generate();
        jdbc.update("""
                INSERT INTO work_orders (id, number, equipment_id, type, priority, status, title, preventive_plan_id,
                    planned_start, estimated_minutes, actual_start, actual_end, meter_value_at_completion,
                    action_report, created_by, closed_by, closed_at, created_at, updated_at)
                VALUES (?, ?, ?, 'PREVENTIVE', 'MEDIUM', 'CLOSED', ?, ?, ?, ?, ?, ?, ?, ?, NULL, ?, ?, ?, ?)
                """, wo, numbers.nextWorkOrderNumber(created), plan.equipment(), plan.name(), plan.id(), ts(start), minutes,
                ts(start), ts(end), meterValue, "Gamme réalisée sans anomalie.", site.manager(), ts(closed),
                ts(created), ts(closed));
        assign(wo, technician, true);
        history(wo, null, "NEW", null, created);
        history(wo, "NEW", "PLANNED", null, created);
        history(wo, "PLANNED", "IN_PROGRESS", technician, start);
        history(wo, "IN_PROGRESS", "DONE", technician, end);
        history(wo, "DONE", "CLOSED", site.manager(), closed);
        labor(wo, technician, start, end);
        for (Use use : uses) {
            consumptions.add(Consumption.of(wo, use.reference(), use.quantity(), start.plus(5, ChronoUnit.MINUTES),
                    technician));
        }
    }

    // ---- OT de démo du moment (DemoInterventionsSeeder) ----

    private void currentWorkOrders() {
        // Roulements de broche déjà sortis sur l'OT en cours du tour bi-broche.
        addFor("CAS-TRN-03", "IN_PROGRESS", "ROU-7014", "2", 10);
        // Câble codeur remplacé sur le robot (OT terminé), vidange du compresseur de Tanger (OT clôturé).
        addFor("CAS-ROB-01", "DONE", "CBL-COD-ROB", "1", 15);
        addFor("TNG-CMP-02", "CLOSED", "HUI-CMP", "10", 30);
        addFor("TNG-CMP-02", "CLOSED", "KIT-NET-RAD", "1", 20);
    }

    private void addFor(String equipmentCode, String status, String reference, String quantity, int minutesAfterStart) {
        jdbc.query("""
                SELECT wo.id, wo.actual_start, a.technician_id FROM work_orders wo
                JOIN equipment e ON e.id = wo.equipment_id
                JOIN work_order_assignments a ON a.work_order_id = wo.id AND a.lead
                WHERE e.code = ? AND wo.status = ? AND wo.actual_start > ?
                """, rs -> {
                    consumptions.add(Consumption.of(rs.getObject("id", UUID.class), reference, quantity,
                            rs.getTimestamp("actual_start").toInstant().plus(minutesAfterStart, ChronoUnit.MINUTES),
                            rs.getObject("technician_id", UUID.class)));
                }, equipmentCode, status, ts(now.minus(NEWEST_DAYS_AGO - 1, ChronoUnit.DAYS)));
    }

    // ---- SQL ----

    private void addCauseCodes() {
        Object[][] rows = {
                {"LUBR", "Défaut de lubrification", "نقص التشحيم"},
                {"MISALIGN", "Désalignement", "عدم المحاذاة"}};
        for (Object[] row : rows) {
            jdbc.update("INSERT INTO failure_codes (id, type, code, label_fr, label_ar) VALUES (?, 'CAUSE', ?, ?, ?)",
                    UuidV7.generate(), row[0], row[1], row[2]);
        }
    }

    private void assign(UUID workOrder, UUID technician, boolean lead) {
        jdbc.update("INSERT INTO work_order_assignments (id, work_order_id, technician_id, lead) VALUES (?, ?, ?, ?)",
                UuidV7.generate(), workOrder, technician, lead);
    }

    private void history(UUID workOrder, String from, String to, UUID by, Instant at) {
        jdbc.update("""
                INSERT INTO work_order_status_history (id, work_order_id, from_status, to_status, changed_by, changed_at)
                VALUES (?, ?, ?, ?, ?, ?)""", UuidV7.generate(), workOrder, from, to, by, ts(at));
    }

    private void labor(UUID workOrder, UUID technician, Instant start, Instant end) {
        jdbc.update("""
                INSERT INTO work_order_labor (id, work_order_id, technician_id, started_at, finished_at, hourly_rate)
                VALUES (?, ?, ?, ?, ?, ?)""", UuidV7.generate(), workOrder, technician, ts(start), ts(end),
                new BigDecimal(rates.getOrDefault(technician, "90")));
    }

    private UUID code(String type, String code) {
        UUID id = codes.get(type + ":" + code);
        if (id == null) {
            throw new IllegalStateException("Unknown failure code " + type + ":" + code);
        }
        return id;
    }

    private UUID storekeeper() {
        return user("nadia.fassi");
    }

    private UUID user(String localPart) {
        return jdbc.queryForObject("SELECT id FROM users WHERE email = ?", UUID.class, localPart + DOMAIN);
    }

    private UUID equipment(String code) {
        return jdbc.queryForObject("SELECT id FROM equipment WHERE code = ?", UUID.class, code);
    }

    private static Timestamp ts(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }
}

package ma.emsi.tbiblmakina.demo;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.intervention.InterventionNumbers;
import ma.emsi.tbiblmakina.preventive.PreventivePlanRepository;
import ma.emsi.tbiblmakina.preventive.PreventivePlanService;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Préventif et télémétrie de la démo (phase 4, EF-20 à EF-24, EI-15), appelé par
 * {@link DemoDataSeeder} dans sa transaction : 8 plans réalistes avec des réalisations passées (un
 * plan en retard, une vidange due dans 48 h de marche pour le scénario du simulateur accéléré),
 * compteurs reliés aux mesures MQTT et seuils de température.
 */
@Component
@Profile("demo")
@RequiredArgsConstructor
class DemoPreventiveSeeder {

    private static final String DOMAIN = "@atlas-demo.test";

    private final JdbcTemplate jdbc;
    private final InterventionNumbers numbers;
    private final PreventivePlanRepository planRepository;
    private final PreventivePlanService planService;
    private final Clock clock;

    private record Step(String type, String label, String unit, String min, String max) {

        static Step check(String label) {
            return new Step("CHECK", label, null, null, null);
        }

        static Step photo(String label) {
            return new Step("PHOTO", label, null, null, null);
        }

        static Step measure(String label, String unit, String min, String max) {
            return new Step("MEASURE", label, unit, min, max);
        }
    }

    /** Renvoie le nombre de plans créés. */
    int seed() {
        linkTelemetry();
        ZoneId zone = ZoneId.of(jdbc.queryForObject("SELECT timezone FROM organization LIMIT 1", String.class));
        LocalDate today = LocalDate.now(clock.withZone(zone));
        Instant now = clock.instant();
        UUID khadija = user("khadija.benjelloun");
        UUID rachid = user("rachid.tazi");
        List<UUID> plans = new ArrayList<>();

        // 1. Vidange compresseur toutes les 500 h : due dans 48 h de marche (simulateur accéléré : ~2 min).
        UUID cmpHours = meter("CAS-CMP-01", "Heures de marche");
        BigDecimal cmpNow = currentValue(cmpHours);
        UUID p1 = plan("CAS-CMP-01", "Vidange et remplacement du filtre à huile",
                "Huile Roto-Inject Fluid, 13 L. Filtre réf. 1613610590.", "METER", null, null, cmpHours, "500", 0,
                "HIGH", 90, "{mécanique,hydraulique}", user("hamza.ouazzani"), today.minusMonths(8), null,
                List.of(Step.check("Consigner le compresseur et purger le circuit d'air"),
                        Step.check("Vidanger l'huile et remplacer le filtre"),
                        Step.measure("Pression d'huile après redémarrage", "bar", "2", "4"),
                        Step.photo("Photo du filtre remplacé"),
                        Step.check("Vérifier l'absence de fuite")));
        completed(p1, "CAS-CMP-01", now.minus(45, ChronoUnit.DAYS), 90, cmpNow.subtract(new BigDecimal("452")),
                khadija);
        plans.add(p1);

        // 2. Graissage presse toutes les 2 semaines : fait il y a 10 jours.
        UUID p2 = plan("CAS-PRS-01", "Graissage des colonnes et glissières", null, "CALENDAR", 2, "WEEK", null, null,
                1, "MEDIUM", 45, "{mécanique}", user("soufiane.alaoui"), today.minusMonths(6), null,
                List.of(Step.check("Graisser les quatre colonnes"),
                        Step.check("Contrôler le niveau de la centrale de graissage"),
                        Step.photo("Photo des glissières après graissage")));
        completed(p2, "CAS-PRS-01", now.minus(24, ChronoUnit.DAYS), 45, null, khadija);
        completed(p2, "CAS-PRS-01", now.minus(10, ChronoUnit.DAYS), 40, null, khadija);
        plans.add(p2);

        // 3. Contrôle sécurité mensuel, presse de criticité A : en retard de quelques jours.
        UUID p3 = plan("CAS-PRS-02", "Contrôle sécurité mensuel (arrêt d'urgence, barrages immatériels)",
                "Contrôle réglementaire : à consigner (EI-07).", "CALENDAR", 1, "MONTH", null, null, 0, "HIGH", 60,
                "{électricité,sécurité}", user("imane.berrada"), today.minusMonths(10), null,
                List.of(Step.check("Tester chaque arrêt d'urgence"),
                        Step.check("Tester les barrages immatériels avant et arrière"),
                        Step.measure("Temps d'arrêt de la coulisse", "ms", "0", "200"),
                        Step.photo("Photo de l'étiquette de contrôle datée")));
        completed(p3, "CAS-PRS-02", now.minus(36, ChronoUnit.DAYS), 60, null, khadija);
        plans.add(p3);

        // 4. Filtres du compresseur de Tanger : 2 000 h ou 3 mois, le premier atteint.
        UUID tngHours = meter("TNG-CMP-01", "Heures de marche");
        UUID p4 = plan("TNG-CMP-01", "Remplacement des filtres à air et du séparateur d'huile", null, "MIXED", 3,
                "MONTH", tngHours, "2000", 7, "MEDIUM", 120, "{mécanique}", user("mehdi.chraibi"),
                today.minusYears(1), null,
                List.of(Step.check("Remplacer le filtre à air"),
                        Step.check("Remplacer le séparateur d'huile"),
                        Step.measure("Perte de charge du séparateur", "bar", "0", "0.6")));
        completed(p4, "TNG-CMP-01", now.minus(40, ChronoUnit.DAYS), 120,
                currentValue(tngHours).subtract(new BigDecimal("700")), rachid);
        plans.add(p4);

        // 5. Étalonnage semestriel du tour : jamais réalisé, référence = date de début.
        UUID p5 = plan("CAS-TRN-01", "Étalonnage et contrôle géométrique", "Prestataire : Maroc Industrie Services.",
                "CALENDAR", 6, "MONTH", null, null, 14, "MEDIUM", 240, "{métrologie}", null, today.minusMonths(2),
                null,
                List.of(Step.measure("Faux-rond de la broche", "mm", "0", "0.01"),
                        Step.measure("Parallélisme axe Z", "mm", "0", "0.02"),
                        Step.photo("Photo du rapport d'étalonnage")));
        plans.add(p5);

        // 6. Torche du robot de soudure tous les 50 000 cycles.
        UUID robCycles = meter("TNG-ROB-01", "Cycles");
        UUID p6 = plan("TNG-ROB-01", "Remplacement du tube contact et de la buse de torche", null, "METER", null, null,
                robCycles, "50000", 0, "LOW", 30, "{soudure}", user("ayoub.lahlou"), today.minusMonths(6), null,
                List.of(Step.check("Remplacer le tube contact"),
                        Step.check("Nettoyer ou remplacer la buse"),
                        Step.check("Lancer un cordon d'essai")));
        completed(p6, "TNG-ROB-01", now.minus(20, ChronoUnit.DAYS), 30,
                currentValue(robCycles).subtract(new BigDecimal("32000")), rachid);
        plans.add(p6);

        // 7. Brûleurs du four de cuisson : mensuel.
        UUID p7 = plan("TNG-OVN-01", "Contrôle des brûleurs et de la combustion", null, "CALENDAR", 1, "MONTH", null,
                null, 3, "HIGH", 90, "{thermique,gaz}", user("mehdi.chraibi"), today.minusYears(1), null,
                List.of(Step.check("Nettoyer les électrodes d'allumage"),
                        Step.measure("Taux de CO dans les fumées", "ppm", "0", "100"),
                        Step.measure("Température de consigne atteinte", "°C", "175", "185")));
        completed(p7, "TNG-OVN-01", now.minus(55, ChronoUnit.DAYS), 90, null, rachid);
        completed(p7, "TNG-OVN-01", now.minus(25, ChronoUnit.DAYS), 80, null, rachid);
        plans.add(p7);

        // 8. Groupe électrogène : 250 h ou 1 mois.
        UUID genHours = meter("TNG-GEN-01", "Heures de marche");
        UUID p8 = plan("TNG-GEN-01", "Essai en charge du groupe électrogène", null, "MIXED", 1, "MONTH", genHours,
                "250", 2, "HIGH", 60, "{électricité}", user("ayoub.lahlou"), today.minusMonths(9), null,
                List.of(Step.check("Contrôler les niveaux (huile, liquide de refroidissement, gazole)"),
                        Step.measure("Tension en charge", "V", "380", "420"),
                        Step.measure("Fréquence en charge", "Hz", "49.5", "50.5")));
        completed(p8, "TNG-GEN-01", now.minus(12, ChronoUnit.DAYS), 60,
                currentValue(genHours).subtract(new BigDecimal("30")), rachid);
        plans.add(p8);

        planRepository.flush();
        plans.forEach(id -> planService.refreshSchedule(planRepository.findById(id).orElseThrow()));
        planRepository.flush();
        return plans.size();
    }

    /** Relie les compteurs aux mesures MQTT du simulateur et règle les seuils de température (ADR 0011, 0012). */
    private void linkTelemetry() {
        jdbc.update("UPDATE meters SET telemetry_key = 'runHours' WHERE name = 'Heures de marche'");
        jdbc.update("UPDATE meters SET telemetry_key = 'cycles' WHERE name = 'Cycles'");
        jdbc.update("UPDATE meters SET telemetry_key = 'temperature' WHERE name = 'Température'");
        Object[][] thresholds = {
                {"PRESS", null, "60"}, {"COMPRESSOR", null, "95"}, {"INJECTION_MOLDING", null, "70"},
                {"OVEN", null, "200"}, {"BOILER", null, "180"}, {"CHILLER", "3", "12"}};
        for (Object[] t : thresholds) {
            jdbc.update("""
                    UPDATE meters m SET alert_low = ?::numeric, alert_high = ?::numeric
                    FROM equipment e WHERE e.id = m.equipment_id AND e.family = ? AND m.name = 'Température'
                    """, t[1], t[2], t[0]);
        }
    }

    private UUID plan(String equipmentCode, String name, String description, String trigger, Integer intervalValue,
            String intervalUnit, UUID meterId, String meterInterval, int leadTimeDays, String priority,
            int estimatedMinutes, String skills, UUID technician, LocalDate startDate, BigDecimal meterStartValue,
            List<Step> steps) {
        UUID id = UuidV7.generate();
        jdbc.update("""
                INSERT INTO preventive_plans (id, equipment_id, name, description, trigger_type, interval_value,
                    interval_unit, meter_id, meter_interval, lead_time_days, default_priority, estimated_minutes,
                    required_skills, default_technician_id, start_date, meter_start_value, active)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?::numeric, ?, ?, ?, ?::text[], ?, ?, ?, true)
                """, id, equipment(equipmentCode), name, description, trigger, intervalValue, intervalUnit, meterId,
                meterInterval, leadTimeDays, priority, estimatedMinutes, skills, technician, Date.valueOf(startDate),
                meterStartValue);
        for (int i = 0; i < steps.size(); i++) {
            Step s = steps.get(i);
            jdbc.update("""
                    INSERT INTO plan_tasks (id, plan_id, position, label, task_type, unit, min_value, max_value)
                    VALUES (?, ?, ?, ?, ?, ?, ?::numeric, ?::numeric)
                    """, UuidV7.generate(), id, i, s.label(), s.type(), s.unit(), s.min(), s.max());
        }
        return id;
    }

    /** OT préventif réalisé et clôturé dans le passé (historique du plan, référence de l'échéance). */
    private void completed(UUID planId, String equipmentCode, Instant end, int minutes, BigDecimal meterValue,
            UUID manager) {
        UUID id = UuidV7.generate();
        Instant start = end.minus(minutes, ChronoUnit.MINUTES);
        Instant created = start.minus(2, ChronoUnit.DAYS);
        Instant closed = end.plus(1, ChronoUnit.DAYS);
        String title = jdbc.queryForObject("SELECT name FROM preventive_plans WHERE id = ?", String.class, planId);
        UUID technician = jdbc.queryForObject("SELECT default_technician_id FROM preventive_plans WHERE id = ?",
                UUID.class, planId);
        jdbc.update("""
                INSERT INTO work_orders (id, number, equipment_id, type, priority, status, title, preventive_plan_id,
                    planned_start, estimated_minutes, actual_start, actual_end, meter_value_at_completion,
                    action_report, created_by, closed_by, closed_at, created_at, updated_at)
                VALUES (?, ?, ?, 'PREVENTIVE', 'MEDIUM', 'CLOSED', ?, ?, ?, ?, ?, ?, ?, ?, NULL, ?, ?, ?, ?)
                """, id, numbers.nextWorkOrderNumber(created), equipment(equipmentCode), title, planId, ts(start), minutes,
                ts(start), ts(end), meterValue, "Gamme réalisée sans anomalie.", manager, ts(closed), ts(created),
                ts(closed));
        if (technician != null) {
            jdbc.update("""
                    INSERT INTO work_order_assignments (id, work_order_id, technician_id, lead)
                    VALUES (?, ?, ?, true)
                    """, UuidV7.generate(), id, technician);
        }
        jdbc.update("""
                INSERT INTO work_order_status_history (id, work_order_id, from_status, to_status, changed_by, changed_at)
                VALUES (?, ?, NULL, 'NEW', NULL, ?), (?, ?, 'DONE', 'CLOSED', ?, ?)
                """, UuidV7.generate(), id, ts(created), UuidV7.generate(), id, manager, ts(closed));
    }

    private UUID equipment(String code) {
        return jdbc.queryForObject("SELECT id FROM equipment WHERE code = ?", UUID.class, code);
    }

    private UUID meter(String equipmentCode, String name) {
        return jdbc.queryForObject("""
                SELECT m.id FROM meters m JOIN equipment e ON e.id = m.equipment_id WHERE e.code = ? AND m.name = ?
                """, UUID.class, equipmentCode, name);
    }

    private BigDecimal currentValue(UUID meterId) {
        return jdbc.queryForObject("SELECT current_value FROM meters WHERE id = ?", BigDecimal.class, meterId);
    }

    private UUID user(String localPart) {
        return jdbc.queryForObject("SELECT id FROM users WHERE email = ?", UUID.class, localPart + DOMAIN);
    }

    private static Timestamp ts(Instant instant) {
        return Timestamp.from(instant);
    }
}

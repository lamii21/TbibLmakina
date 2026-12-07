package ma.emsi.tbiblmakina.demo;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.intervention.InterventionNumbers;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Données de démo du module Interventions (phase 3), cohérentes avec l'état des équipements du
 * seeder : chaque équipement « en panne » ou « en maintenance » a une DI ou un OT ouvert.
 *
 * <ul>
 *   <li>7 DI : NEW (presse à injecter arrêtée, dans la boîte du responsable de Tanger), ACCEPTED,
 *       REJECTED (avec motif), 4 CONVERTED ;</li>
 *   <li>8 OT couvrant tous les statuts, dont 2 PLANNED sur des équipements de criticité A
 *       (check-list de consignation copiée, à faire en démo) ;</li>
 *   <li>12 codes de panne, quelques notifications.</li>
 * </ul>
 * Insertion en SQL (horodatages relatifs à maintenant), appelée par {@link DemoDataSeeder}.
 */
@Component
@Profile("demo")
@RequiredArgsConstructor
public class DemoInterventionsSeeder {

    private static final String DOMAIN = "@atlas-demo.test";

    private final JdbcTemplate jdbc;
    private final InterventionNumbers numbers;
    private final Clock clock;

    private final Map<String, UUID> codes = new HashMap<>();
    private Instant now;

    /** @return nombre d'OT insérés */
    public int seed() {
        now = clock.instant().truncatedTo(ChronoUnit.MINUTES);
        insertFailureCodes();

        UUID khadija = user("khadija.benjelloun");
        UUID rachid = user("rachid.tazi");
        UUID hamza = user("hamza.ouazzani");
        UUID soufiane = user("soufiane.alaoui");
        UUID imane = user("imane.berrada");
        UUID mehdi = user("mehdi.chraibi");
        UUID fatima = user("fatimazahra.idrissi");
        UUID omar = user("omar.bennani");

        // CAS-PRS-02 (A, DOWN) : DI transformée en OT planifié ; consignation à faire.
        Instant prs02Stop = ago(2, ChronoUnit.HOURS);
        UUID di1 = workRequest("CAS-PRS-02", fatima, "Fuite d'huile importante sous le vérin, presse arrêtée",
                "CRITICAL", true, prs02Stop, "LEAK", "CONVERTED", khadija, null);
        UUID ot1 = workOrder("CAS-PRS-02", di1, "CORRECTIVE", "CRITICAL", "Fuite d'huile vérin presse 250 t", "PLANNED",
                khadija, in(1, ChronoUnit.HOURS), 120, prs02Stop, null, null, null);
        assign(ot1, hamza, true);
        history(ot1, khadija, prs02Stop.plus(10, ChronoUnit.MINUTES), "NEW", "PLANNED");
        copyLockout(ot1);
        notify(hamza, "WORK_ORDER_ASSIGNED", "WorkOrder", ot1, "CAS-PRS-02", "Presse hydraulique 250 t");

        // TNG-INJ-01 (A, DOWN) : DI nouvelle, dans la boîte du responsable de Tanger.
        UUID di2 = workRequest("TNG-INJ-01", omar, "Alarme température moule, la presse s'est arrêtée",
                "HIGH", true, ago(40, ChronoUnit.MINUTES), "OVERHEAT", "NEW", null, null);
        notify(rachid, "WORK_REQUEST_CREATED", "WorkRequest", di2, "TNG-INJ-01", "Presse à injecter 350 t");

        // CAS-TRN-03 (UNDER_MAINTENANCE) : OT en cours sur machine arrêtée.
        Instant trnStop = ago(5, ChronoUnit.HOURS);
        UUID di3 = workRequest("CAS-TRN-03", fatima, "Broche bruyante, vibrations sur les pièces", "HIGH", true,
                trnStop, "NOISE", "CONVERTED", khadija, null);
        UUID ot3 = workOrder("CAS-TRN-03", di3, "CORRECTIVE", "HIGH", "Roulements de broche tour bi-broche",
                "IN_PROGRESS", khadija, trnStop.plus(1, ChronoUnit.HOURS), 240, trnStop, null,
                trnStop.plus(90, ChronoUnit.MINUTES), null);
        assign(ot3, imane, true);
        history(ot3, khadija, trnStop.plus(20, ChronoUnit.MINUTES), "NEW", "PLANNED");
        history(ot3, imane, trnStop.plus(90, ChronoUnit.MINUTES), "PLANNED", "IN_PROGRESS");
        labor(ot3, imane, trnStop.plus(90, ChronoUnit.MINUTES), trnStop.plus(210, ChronoUnit.MINUTES), "95");

        // CAS-CMP-01 : OT en attente de pièce, machine en marche.
        UUID ot4 = workOrder("CAS-CMP-01", null, "CORRECTIVE", "MEDIUM", "Remplacement du filtre séparateur",
                "WAITING_PARTS", khadija, ago(1, ChronoUnit.DAYS), 60, null, null, ago(22, ChronoUnit.HOURS), null);
        assign(ot4, soufiane, true);
        history(ot4, khadija, ago(26, ChronoUnit.HOURS), "NEW", "PLANNED");
        history(ot4, soufiane, ago(22, ChronoUnit.HOURS), "PLANNED", "IN_PROGRESS");
        history(ot4, soufiane, ago(21, ChronoUnit.HOURS), "IN_PROGRESS", "WAITING_PARTS", "Filtre commandé chez le fournisseur");

        // CAS-PRS-03 : DI acceptée, pas encore transformée.
        workRequest("CAS-PRS-03", fatima, "Graissage insuffisant sur la glissière", "LOW", false,
                ago(3, ChronoUnit.HOURS), null, "ACCEPTED", khadija, null);

        // TNG-CNV-03 : DI rejetée avec motif.
        UUID di6 = workRequest("TNG-CNV-03", omar, "Rouleau qui grince", "LOW", false, ago(2, ChronoUnit.DAYS), "NOISE",
                "REJECTED", rachid, "Doublon : intervention déjà prévue au préventif de la semaine");
        notify(omar, "WORK_REQUEST_REJECTED", "WorkRequest", di6, "TNG-CNV-03", "Convoyeur à rouleaux motorisés");

        // CAS-ROB-01 : OT terminé hier (arrêt de 95 min), en attente de clôture.
        Instant robStop = ago(1, ChronoUnit.DAYS).minus(3, ChronoUnit.HOURS);
        UUID di7 = workRequest("CAS-ROB-01", fatima, "Robot en défaut codeur axe 2", "HIGH", true, robStop, "STOP",
                "CONVERTED", khadija, null);
        UUID ot7 = workOrder("CAS-ROB-01", di7, "CORRECTIVE", "HIGH", "Défaut codeur axe 2 robot de transfert", "DONE",
                khadija, robStop.plus(15, ChronoUnit.MINUTES), 90, robStop, robStop.plus(95, ChronoUnit.MINUTES),
                robStop.plus(20, ChronoUnit.MINUTES), robStop.plus(90, ChronoUnit.MINUTES));
        report(ot7, "STOP", "WEAR", "REPLACE", "Câble codeur axe 2 remplacé, recalage du robot, cycle d'essai OK");
        assign(ot7, hamza, true);
        history(ot7, khadija, robStop.plus(10, ChronoUnit.MINUTES), "NEW", "PLANNED");
        history(ot7, hamza, robStop.plus(20, ChronoUnit.MINUTES), "PLANNED", "IN_PROGRESS");
        history(ot7, hamza, robStop.plus(95, ChronoUnit.MINUTES), "IN_PROGRESS", "DONE");
        labor(ot7, hamza, robStop.plus(20, ChronoUnit.MINUTES), robStop.plus(90, ChronoUnit.MINUTES), "95");

        // TNG-CMP-02 : OT clôturé la semaine dernière (arrêt de 3 h).
        Instant cmpStop = ago(7, ChronoUnit.DAYS);
        UUID di8 = workRequest("TNG-CMP-02", omar, "Compresseur en défaut haute température", "HIGH", true, cmpStop,
                "OVERHEAT", "CONVERTED", rachid, null);
        UUID ot8 = workOrder("TNG-CMP-02", di8, "CORRECTIVE", "HIGH", "Défaut haute température compresseur 37 kW",
                "DONE", rachid, cmpStop.plus(30, ChronoUnit.MINUTES), 150, cmpStop, cmpStop.plus(3, ChronoUnit.HOURS),
                cmpStop.plus(40, ChronoUnit.MINUTES), cmpStop.plus(170, ChronoUnit.MINUTES));
        report(ot8, "OVERHEAT", "CLOG", "CLEAN", "Radiateur encrassé nettoyé, huile vidangée, essais en charge OK");
        assign(ot8, mehdi, true);
        history(ot8, rachid, cmpStop.plus(15, ChronoUnit.MINUTES), "NEW", "PLANNED");
        history(ot8, mehdi, cmpStop.plus(40, ChronoUnit.MINUTES), "PLANNED", "IN_PROGRESS");
        history(ot8, mehdi, cmpStop.plus(3, ChronoUnit.HOURS), "IN_PROGRESS", "DONE");
        history(ot8, rachid, cmpStop.plus(1, ChronoUnit.DAYS), "DONE", "CLOSED");
        labor(ot8, mehdi, cmpStop.plus(40, ChronoUnit.MINUTES), cmpStop.plus(170, ChronoUnit.MINUTES), "90");
        jdbc.update("UPDATE work_orders SET status = 'CLOSED', closed_by = ?, closed_at = ? WHERE id = ?", rachid,
                ts(cmpStop.plus(1, ChronoUnit.DAYS)), ot8);

        // TNG-PKG-01 : OT d'amélioration non planifié.
        UUID ot9 = workOrder("TNG-PKG-01", null, "IMPROVEMENT", "LOW", "Ajout d'un capteur de fin de film", "NEW",
                rachid, null, 180, null, null, null, null);

        // CAS-CNV-01 : OT annulé.
        UUID ot10 = workOrder("CAS-CNV-01", null, "INSPECTION", "LOW", "Contrôle de la tension de bande", "CANCELLED",
                khadija, null, 30, null, null, null, null);
        history(ot10, khadija, ago(3, ChronoUnit.DAYS), "NEW", "CANCELLED", "Fait lors de la ronde préventive");

        // TNG-ROB-01 (A) : inspection planifiée demain ; consignation à faire.
        UUID ot11 = workOrder("TNG-ROB-01", null, "INSPECTION", "MEDIUM", "Inspection torche et faisceau robot cellule 1",
                "PLANNED", rachid, in(1, ChronoUnit.DAYS), 60, null, null, null, null);
        assign(ot11, mehdi, true);
        history(ot11, rachid, ago(1, ChronoUnit.HOURS), "NEW", "PLANNED");
        copyLockout(ot11);
        notify(mehdi, "WORK_ORDER_ASSIGNED", "WorkOrder", ot11, "TNG-ROB-01", "Robot de soudure MIG cellule 1");

        return java.util.List.of(ot1, ot3, ot4, ot7, ot8, ot9, ot10, ot11).size();
    }

    private void insertFailureCodes() {
        Object[][] rows = {
                {"SYMPTOM", "LEAK", "Fuite", "تسرب"}, {"SYMPTOM", "NOISE", "Bruit ou vibration anormale", "ضجيج أو اهتزاز غير عادي"},
                {"SYMPTOM", "OVERHEAT", "Surchauffe", "ارتفاع الحرارة"}, {"SYMPTOM", "STOP", "Arrêt en défaut", "توقف بسبب عطل"},
                {"CAUSE", "WEAR", "Usure", "تآكل"}, {"CAUSE", "CLOG", "Encrassement", "انسداد"},
                {"CAUSE", "SEAL", "Joint défectueux", "حشوة معيبة"}, {"CAUSE", "ELEC", "Défaut électrique", "عطل كهربائي"},
                {"REMEDY", "REPLACE", "Remplacement de la pièce", "استبدال القطعة"}, {"REMEDY", "CLEAN", "Nettoyage", "تنظيف"},
                {"REMEDY", "ADJUST", "Réglage", "ضبط"}, {"REMEDY", "TIGHTEN", "Resserrage", "إعادة الشد"}};
        for (Object[] row : rows) {
            UUID id = UuidV7.generate();
            codes.put(row[0] + ":" + row[1], id);
            jdbc.update("INSERT INTO failure_codes (id, type, code, label_fr, label_ar) VALUES (?, ?, ?, ?, ?)",
                    id, row[0], row[1], row[2], row[3]);
        }
    }

    private UUID workRequest(String equipmentCode, UUID requester, String description, String urgency, boolean stopped,
            Instant observedAt, String symptom, String status, UUID reviewer, String rejectionReason) {
        UUID id = UuidV7.generate();
        jdbc.update("""
                        INSERT INTO work_requests (id, number, equipment_id, requested_by, description, urgency,
                            equipment_stopped, observed_at, symptom_code_id, source, status, reviewed_by, reviewed_at,
                            rejection_reason, created_at, updated_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'QR', ?, ?, ?, ?, ?, ?)
                        """, id, numbers.nextWorkRequestNumber(observedAt.plus(2, ChronoUnit.MINUTES)), equipment(equipmentCode), requester, description,
                urgency, stopped, ts(observedAt), symptom == null ? null : codes.get("SYMPTOM:" + symptom), status,
                reviewer, reviewer == null ? null : ts(observedAt.plus(10, ChronoUnit.MINUTES)), rejectionReason,
                ts(observedAt.plus(2, ChronoUnit.MINUTES)), ts(observedAt.plus(10, ChronoUnit.MINUTES)));
        return id;
    }

    private UUID workOrder(String equipmentCode, UUID workRequest, String type, String priority, String title,
            String status, UUID createdBy, Instant plannedStart, int estimatedMinutes, Instant downtimeStart,
            Instant downtimeEnd, Instant actualStart, Instant actualEnd) {
        UUID id = UuidV7.generate();
        UUID equipment = equipment(equipmentCode);
        boolean critical = "A".equals(jdbc.queryForObject("SELECT criticality FROM equipment WHERE id = ?",
                String.class, equipment));
        Instant created = (downtimeStart != null ? downtimeStart.plus(5, ChronoUnit.MINUTES)
                : plannedStart != null ? plannedStart.minus(1, ChronoUnit.DAYS) : now.minus(Duration.ofDays(4)));
        jdbc.update("""
                        INSERT INTO work_orders (id, number, equipment_id, work_request_id, type, priority, status, title,
                            planned_start, estimated_minutes, downtime_start, downtime_end, actual_start, actual_end,
                            loto_required, created_by, created_at, updated_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """, id, numbers.nextWorkOrderNumber(created), equipment, workRequest, type, priority, status, title,
                ts(plannedStart), estimatedMinutes, ts(downtimeStart), ts(downtimeEnd), ts(actualStart), ts(actualEnd),
                critical, createdBy, ts(created), ts(now));
        jdbc.update("""
                INSERT INTO work_order_status_history (id, work_order_id, from_status, to_status, changed_by, changed_at)
                VALUES (?, ?, NULL, 'NEW', ?, ?)""", UuidV7.generate(), id, createdBy, ts(created));
        return id;
    }

    private void report(UUID workOrder, String symptom, String cause, String remedy, String action) {
        jdbc.update("""
                UPDATE work_orders SET symptom_code_id = ?, cause_code_id = ?, remedy_code_id = ?, action_report = ?
                WHERE id = ?""", codes.get("SYMPTOM:" + symptom), codes.get("CAUSE:" + cause),
                codes.get("REMEDY:" + remedy), action, workOrder);
    }

    private void assign(UUID workOrder, UUID technician, boolean lead) {
        jdbc.update("INSERT INTO work_order_assignments (id, work_order_id, technician_id, lead) VALUES (?, ?, ?, ?)",
                UuidV7.generate(), workOrder, technician, lead);
    }

    private void history(UUID workOrder, UUID by, Instant at, String from, String to) {
        history(workOrder, by, at, from, to, null);
    }

    private void history(UUID workOrder, UUID by, Instant at, String from, String to, String comment) {
        jdbc.update("""
                        INSERT INTO work_order_status_history (id, work_order_id, from_status, to_status, changed_by,
                            changed_at, comment) VALUES (?, ?, ?, ?, ?, ?, ?)""",
                UuidV7.generate(), workOrder, from, to, by, ts(at), comment);
    }

    private void labor(UUID workOrder, UUID technician, Instant start, Instant end, String rate) {
        jdbc.update("""
                        INSERT INTO work_order_labor (id, work_order_id, technician_id, started_at, finished_at, hourly_rate)
                        VALUES (?, ?, ?, ?, ?, ?)""",
                UuidV7.generate(), workOrder, technician, ts(start), ts(end), new BigDecimal(rate));
    }

    /** Copie la check-list de consignation standard sur l'OT (équipement de criticité A). */
    private void copyLockout(UUID workOrder) {
        jdbc.query("""
                SELECT id, position, label_fr, label_ar FROM lockout_checklist_items
                WHERE active AND deleted_at IS NULL AND equipment_family IS NULL ORDER BY position
                """, rs -> {
                    jdbc.update("""
                            INSERT INTO work_order_lockout_steps (id, work_order_id, item_id, position, label_fr, label_ar)
                            VALUES (?, ?, ?, ?, ?, ?)""", UuidV7.generate(), workOrder, rs.getObject("id", UUID.class),
                            rs.getInt("position"), rs.getString("label_fr"), rs.getString("label_ar"));
                });
    }

    private void notify(UUID recipient, String type, String entityType, UUID entityId, String equipmentCode,
            String equipmentName) {
        String number = jdbc.queryForObject("WorkOrder".equals(entityType)
                ? "SELECT number FROM work_orders WHERE id = ?" : "SELECT number FROM work_requests WHERE id = ?",
                String.class, entityId);
        jdbc.update("""
                        INSERT INTO notifications (id, recipient_id, type, entity_type, entity_id, payload)
                        VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb))""",
                UuidV7.generate(), recipient, type, entityType, entityId,
                "{\"number\":\"" + number + "\",\"equipmentCode\":\"" + equipmentCode + "\",\"equipmentName\":\""
                        + equipmentName.replace("\"", "") + "\"}");
    }

    private UUID user(String localPart) {
        return jdbc.queryForObject("SELECT id FROM users WHERE email = ?", UUID.class, localPart + DOMAIN);
    }

    private UUID equipment(String code) {
        return jdbc.queryForObject("SELECT id FROM equipment WHERE code = ?", UUID.class, code);
    }

    private Instant ago(long amount, ChronoUnit unit) {
        return now.minus(amount, unit);
    }

    private Instant in(long amount, ChronoUnit unit) {
        return now.plus(amount, unit);
    }

    private static Timestamp ts(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }
}

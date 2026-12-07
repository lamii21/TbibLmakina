package ma.emsi.tbiblmakina.demo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.domain.UuidV7;
import ma.emsi.tbiblmakina.demo.DemoHistorySeeder.Consumption;
import ma.emsi.tbiblmakina.intervention.InterventionNumbers;
import ma.emsi.tbiblmakina.stock.StockAnalyticsService;
import ma.emsi.tbiblmakina.stock.WeightedAverageCost;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Stock de la démo (phase 5, EF-30 à EF-34) : 40 pièces rattachées aux équipements, leurs
 * fournisseurs, et 12 mois de mouvements cohérents avec l'historique de référence
 * ({@link DemoHistorySeeder}) : stock initial, sorties sur les OT, retours, réapprovisionnements
 * par demandes d'achat reçues et inventaires tournants.
 *
 * <p>Les mouvements sont rejoués dans l'ordre chronologique avec les règles du module (PMP recalculé
 * à chaque entrée, sortie valorisée au PMP, retour au coût des sorties de l'OT, stock jamais négatif) ;
 * le cache des pièces est ensuite égal à la somme du journal.
 *
 * <p>État final : 3 pièces sous le seuil (le filtre séparateur attendu par l'OT en attente de pièce,
 * avec une demande d'achat envoyée, et deux pièces avec un brouillon automatique), des réservations
 * sur l'OT planifié de la presse 250 t, et la graisse de broche du scénario Playwright (4 en stock,
 * seuil 3, aucune réservation) : en sortir 2 sur l'OT en cours du tour bi-broche déclenche l'alerte.
 */
@Component
@Profile("demo")
@RequiredArgsConstructor
class DemoStockSeeder {

    private static final String DOMAIN = "@atlas-demo.test";
    private static final String CAS = "MAG-CAS";
    private static final String TNG = "MAG-TNG";
    /** Début de la fenêtre des inventaires tournants des pièces dont l'état final est fixé. */
    private static final int PIN_DAYS_AGO = 30;

    private final JdbcTemplate jdbc;
    private final InterventionNumbers numbers;
    private final StockAnalyticsService analytics;
    private final Clock clock;

    /**
     * Pièce de démo. {@code target} : stock physique final imposé (pièces des scénarios), atteint par
     * un inventaire tournant ou une réception il y a {@value #PIN_DAYS_AGO} jours.
     */
    private record P(String reference, String name, String category, String unit, String warehouse, String aisle,
            String bin, String price, String min, String safety, String reorder, String criticality, String supplier,
            int leadDays, String target, List<String> equipment) {
    }

    private record Movement(UUID id, UUID partId, String type, BigDecimal quantity, BigDecimal unitCost,
            UUID workOrderId, PurchaseRequest request, UUID performedBy, Instant at, String reason) {
    }

    /** Demande d'achat ; le numéro est attribué après tri chronologique de toutes les demandes. */
    private static final class PurchaseRequest {
        final UUID id = UuidV7.generate();
        final UUID partId;
        final UUID supplierId;
        final BigDecimal quantity;
        final BigDecimal unitPrice;
        final Instant createdAt;
        String status = "RECEIVED";
        boolean automatic = true;
        UUID requestedBy;
        Instant sentAt;
        Instant receivedAt;
        String notes;

        PurchaseRequest(UUID partId, UUID supplierId, BigDecimal quantity, BigDecimal unitPrice, Instant createdAt) {
            this.partId = partId;
            this.supplierId = supplierId;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
            this.createdAt = createdAt;
        }
    }

    private static List<P> catalogue() {
        return List.of(
                // Magasin de Casablanca
                new P("ROU-6205-2RS", "Roulement à billes 6205-2RS", "BEARING", "u", CAS, "A", "01", "45", "4", "2", "10", "C", "RDM", 7, null,
                        List.of("CAS-CNV-01", "CAS-CNV-02")),
                new P("ROU-6308-ZZ", "Roulement à billes 6308-ZZ", "BEARING", "u", CAS, "A", "02", "180", "2", "1", "4", "B", "RDM", 7, null,
                        List.of("CAS-PRS-03", "CAS-ALM-01")),
                new P("ROU-7014", "Roulement de broche à contact oblique 7014", "BEARING", "u", CAS, "A", "03", "1850", "2", "1", "4", "A", "RDM", 21, "2",
                        List.of("CAS-TRN-03", "CAS-TRN-01")),
                new P("GRS-BRO-400", "Graisse de broche haute vitesse, cartouche 400 g", "LUBRICANT", "u", CAS, "B", "01", "165", "3", "1", "6", "B", "LUB", 4, "4",
                        List.of("CAS-TRN-03", "CAS-TRN-01", "CAS-TRN-02")),
                new P("GRS-EP2-400", "Graisse EP2, cartouche 400 g", "LUBRICANT", "u", CAS, "B", "02", "38", "10", "5", "24", "C", "LUB", 4, null,
                        List.of("CAS-PRS-01", "CAS-PRS-02", "CAS-PRS-03", "CAS-ALM-01")),
                new P("HUI-HM46", "Huile hydraulique HM 46", "LUBRICANT", "L", CAS, "B", "03", "32", "60", "20", "200", "B", "LUB", 4, "140",
                        List.of("CAS-PRS-01", "CAS-PRS-02", "CAS-PMP-01")),
                new P("HUI-CMP", "Huile pour compresseur à vis", "LUBRICANT", "L", CAS, "B", "04", "95", "20", "10", "60", "B", "LUB", 4, null,
                        List.of("CAS-CMP-01", "TNG-CMP-01", "TNG-CMP-02")),
                new P("FLC-COUPE", "Fluide de coupe soluble", "CONSUMABLE", "L", CAS, "B", "05", "48", "40", "20", "100", "C", "LUB", 4, null,
                        List.of("CAS-TRN-01", "CAS-TRN-02", "CAS-TRN-03", "CAS-FRS-01", "CAS-FRS-02", "CAS-CHL-01")),
                new P("JNT-VER-250", "Kit de joints du vérin principal, presse 250 t", "SEAL", "kit", CAS, "C", "01", "3200", "1", "1", "2", "A", "AHY", 15, "2",
                        List.of("CAS-PRS-02")),
                new P("JNT-TOR-NBR", "Coffret de joints toriques NBR", "SEAL", "u", CAS, "C", "02", "260", "2", "1", "3", "C", "AHY", 10, null,
                        List.of("CAS-PRS-01", "CAS-PRS-02", "CAS-PMP-01")),
                new P("FLX-HP-DN12", "Flexible hydraulique haute pression DN12, 1 m", "HYDRAULIC", "u", CAS, "C", "03", "420", "2", "1", "4", "B", "AHY", 10, "1",
                        List.of("CAS-PRS-01", "CAS-PRS-02", "CAS-PMP-01")),
                new P("FLT-HYD-10", "Élément filtrant hydraulique 10 µm", "FILTER", "u", CAS, "D", "01", "310", "2", "1", "4", "B", "AHY", 10, null,
                        List.of("CAS-PMP-01", "CAS-PRS-01", "CAS-PRS-02")),
                new P("FLT-SEP-GA22", "Filtre séparateur d'huile, compresseur 22 kW", "FILTER", "u", CAS, "D", "02", "1450", "1", "0", "2", "B", "AHY", 10, "0",
                        List.of("CAS-CMP-01")),
                new P("FLT-HUI-GA22", "Filtre à huile, compresseur 22 kW", "FILTER", "u", CAS, "D", "03", "240", "2", "1", "4", "C", "AHY", 10, null,
                        List.of("CAS-CMP-01")),
                new P("FLT-AIR-GA22", "Filtre à air, compresseur 22 kW", "FILTER", "u", CAS, "D", "04", "280", "1", "1", "3", "C", "AHY", 10, null,
                        List.of("CAS-CMP-01")),
                new P("CBL-COD-ROB", "Câble codeur de robot, 10 m", "ELECTRICAL", "u", CAS, "E", "01", "1650", "1", "0", "1", "B", "MIS", 12, "1",
                        List.of("CAS-ROB-01")),
                new P("CPT-IND-M18", "Détecteur inductif M18 PNP", "SENSOR", "u", CAS, "E", "02", "210", "3", "1", "6", "B", "SED", 12, null,
                        List.of("CAS-PRS-01", "CAS-PRS-02", "CAS-PLI-01", "CAS-POI-01", "CAS-CNV-01")),
                new P("CTC-25A", "Contacteur tripolaire 25 A, bobine 24 V", "ELECTRICAL", "u", CAS, "E", "03", "380", "2", "1", "3", "C", "SED", 12, null,
                        List.of("CAS-PRS-03", "CAS-CIS-01", "CAS-CMP-01")),
                new P("FUS-GG-32", "Fusibles gG 32 A (boîte de 10)", "ELECTRICAL", "boîte", CAS, "E", "04", "120", "2", "1", "4", "C", "SED", 12, null,
                        List.of("CAS-PRS-03", "CAS-CIS-01", "CAS-PLI-01", "CAS-CMP-01")),
                new P("BUS-LAS-15", "Buse de coupe laser 1,5 mm", "CONSUMABLE", "u", CAS, "F", "01", "85", "6", "2", "20", "C", "MIS", 5, null,
                        List.of("CAS-LAS-01")),
                new P("LEN-LAS-PRT", "Verre de protection de tête laser", "CONSUMABLE", "u", CAS, "F", "02", "310", "2", "1", "5", "B", "MIS", 5, null,
                        List.of("CAS-LAS-01")),
                new P("VIS-CHC-M12", "Vis CHC M12×40 classe 12.9 (boîte de 50)", "FASTENER", "boîte", CAS, "F", "03", "140", "2", "1", "4", "C", "MIS", 5, null,
                        List.of("CAS-PRS-01", "CAS-PRS-02", "CAS-PRS-03")),
                new P("ELV-PNE-52", "Électrovanne pneumatique 5/2 G1/4", "PNEUMATIC", "u", CAS, "G", "01", "690", "1", "1", "2", "B", "AHY", 10, null,
                        List.of("CAS-PRS-01", "CAS-ROB-01", "CAS-PLI-01")),
                new P("VER-PNE-50", "Vérin pneumatique Ø50, course 100", "PNEUMATIC", "u", CAS, "G", "02", "980", "1", "0", "1", "C", "AHY", 10, null,
                        List.of("CAS-ROB-01", "CAS-POI-01")),
                new P("CRR-TRN-03", "Courroie crantée de broche, tour bi-broche", "BELT", "u", CAS, "G", "03", "540", "1", "0", "2", "B", "MIS", 12, null,
                        List.of("CAS-TRN-03")),
                // Magasin de Tanger
                new P("ROU-UCP-208", "Palier à semelle UCP 208", "BEARING", "u", TNG, "A", "01", "320", "4", "2", "8", "A", "RDM", 7, null,
                        List.of("TNG-CNV-02", "TNG-CNV-03")),
                new P("BND-CNV-800", "Bande transporteuse PVC, largeur 800 mm", "BELT", "m", TNG, "A", "02", "650", "6", "2", "15", "A", "TAU", 14, null,
                        List.of("TNG-CNV-02")),
                new P("CRR-SPA-1250", "Courroie trapézoïdale SPA 1250", "BELT", "u", TNG, "A", "03", "95", "6", "2", "12", "B", "RDM", 7, "3",
                        List.of("TNG-CNV-02", "TNG-CNV-01", "TNG-CMP-02")),
                new P("RLX-CNV-50", "Rouleau porteur Ø50, longueur 800 mm", "OTHER", "u", TNG, "A", "04", "180", "4", "2", "10", "C", "TAU", 14, null,
                        List.of("TNG-CNV-02", "TNG-CNV-03")),
                new P("MOT-RED-075", "Motoréducteur 0,75 kW", "ELECTRICAL", "u", TNG, "B", "01", "4200", "1", "0", "1", "A", "SED", 21, null,
                        List.of("TNG-CNV-02", "TNG-CNV-03")),
                new P("TUB-CNT-12", "Tube contact M6, fil Ø1,2 mm", "CONSUMABLE", "u", TNG, "C", "01", "6", "60", "20", "200", "C", "TAU", 14, null,
                        List.of("TNG-ROB-01", "TNG-ROB-02")),
                new P("BUS-TOR-MIG", "Buse de torche MIG conique", "CONSUMABLE", "u", TNG, "C", "02", "45", "6", "2", "20", "C", "TAU", 14, null,
                        List.of("TNG-ROB-01", "TNG-ROB-02")),
                new P("ELC-ALL-OVN", "Électrode d'allumage de brûleur", "ELECTRICAL", "u", TNG, "C", "03", "260", "2", "1", "4", "B", "TAU", 14, null,
                        List.of("TNG-OVN-01")),
                new P("FLT-SEP-GA75", "Filtre séparateur d'huile, compresseur 75 kW", "FILTER", "u", TNG, "D", "01", "2900", "1", "0", "1", "B", "AHY", 10, null,
                        List.of("TNG-CMP-01")),
                new P("FLT-AIR-GA75", "Filtre à air, compresseur 75 kW", "FILTER", "u", TNG, "D", "02", "520", "1", "1", "2", "B", "AHY", 10, null,
                        List.of("TNG-CMP-01")),
                new P("FLT-HUI-C15", "Filtre à huile moteur, groupe électrogène", "FILTER", "u", TNG, "D", "03", "310", "2", "0", "2", "C", "MIS", 5, null,
                        List.of("TNG-GEN-01")),
                new P("SND-PT100", "Sonde de température PT100", "SENSOR", "u", TNG, "E", "01", "450", "2", "1", "3", "B", "SED", 12, null,
                        List.of("TNG-INJ-01", "TNG-OVN-01", "TNG-CMP-01", "TNG-CMP-02")),
                new P("COL-CHF-INJ", "Collier chauffant de fourreau, presse à injecter", "ELECTRICAL", "u", TNG, "E", "02", "1300", "1", "0", "1", "B", "TAU", 14, null,
                        List.of("TNG-INJ-01")),
                new P("KIT-NET-RAD", "Kit de nettoyage de radiateur (dégraissant)", "CONSUMABLE", "u", TNG, "E", "03", "150", "1", "1", "3", "C", "LUB", 4, null,
                        List.of("TNG-CMP-01", "TNG-CMP-02")),
                new P("CRR-PKG-HLX", "Courroie d'entraînement du plateau, banderoleuse", "BELT", "u", TNG, "E", "04", "380", "1", "0", "1", "C", "TAU", 14, null,
                        List.of("TNG-PKG-01")));
    }

    /** Pièces dont la chute sous le seuil a ouvert un brouillon automatique de demande d'achat. */
    private static final Set<String> DRAFT_PARTS = Set.of("FLX-HP-DN12", "CRR-SPA-1250");
    /** Filtre attendu par l'OT en attente de pièce du compresseur : demande envoyée au fournisseur. */
    private static final String SENT_PART = "FLT-SEP-GA22";

    private final Map<String, UUID> partIds = new HashMap<>();
    private final Map<String, P> parts = new LinkedHashMap<>();
    private final List<Movement> movements = new ArrayList<>();
    private final List<PurchaseRequest> requests = new ArrayList<>();
    private Random random;
    private Instant now;
    private UUID storekeeper;

    /** Renvoie le nombre de pièces créées. */
    int seed(Map<String, UUID> suppliers, List<Consumption> consumptions) {
        now = clock.instant().truncatedTo(ChronoUnit.MINUTES);
        random = new Random(DemoHistorySeeder.SEED);
        storekeeper = user("nadia.fassi");
        insertCatalogue(suppliers);

        Map<String, List<Consumption>> byPart = new HashMap<>();
        for (Consumption c : consumptions) {
            if (!parts.containsKey(c.partReference())) {
                throw new IllegalStateException("Unknown demo part " + c.partReference());
            }
            byPart.computeIfAbsent(c.partReference(), k -> new ArrayList<>()).add(c);
        }
        Map<String, BigDecimal> finalAverage = new HashMap<>();
        Map<String, Instant> crossings = new HashMap<>();
        for (P p : parts.values()) {
            Simulation sim = new Simulation(p, suppliers.get(p.supplier()), byPart.getOrDefault(p.reference(), List.of()));
            sim.run();
            finalAverage.put(p.reference(), sim.average);
            if (sim.crossedAt != null) {
                crossings.put(p.reference(), sim.crossedAt);
            }
        }

        openPurchaseRequests(suppliers, crossings);
        insertPurchaseRequests();
        insertMovements();
        workOrderLines(consumptions);
        // Caches recalculés à partir du journal, pour les seules pièces de la démo (base partagée en test).
        partIds.values().forEach(id -> jdbc.update("""
                UPDATE parts p SET quantity_on_hand = COALESCE((
                    SELECT sum(CASE WHEN m.type = 'ISSUE' THEN -m.quantity ELSE m.quantity END)
                    FROM stock_movements m WHERE m.part_id = p.id AND m.deleted_at IS NULL), 0),
                    quantity_reserved = COALESCE((
                    SELECT sum(l.quantity_reserved) FROM work_order_parts l JOIN work_orders wo ON wo.id = l.work_order_id
                    WHERE l.part_id = p.id AND l.deleted_at IS NULL AND wo.status NOT IN ('CLOSED', 'CANCELLED')), 0)
                WHERE p.id = ?
                """, id));
        finalAverage.forEach((reference, average) -> jdbc.update(
                "UPDATE parts SET average_unit_cost = ? WHERE id = ?", average, partIds.get(reference)));
        notifications(crossings);
        analytics.refreshAbcClasses();
        return parts.size();
    }

    // ---- catalogue ----

    private void insertCatalogue(Map<String, UUID> suppliers) {
        for (P p : catalogue()) {
            UUID id = UuidV7.generate();
            partIds.put(p.reference(), id);
            parts.put(p.reference(), p);
            jdbc.update("""
                    INSERT INTO parts (id, reference, name, category, unit, warehouse, aisle, bin, average_unit_cost,
                        min_stock, safety_stock, reorder_quantity, criticality, preferred_supplier_id)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0, ?, ?, ?, ?, ?)
                    """, id, p.reference(), p.name(), p.category(), p.unit(), p.warehouse(), p.aisle(), p.bin(),
                    new BigDecimal(p.min()), new BigDecimal(p.safety()), new BigDecimal(p.reorder()), p.criticality(),
                    suppliers.get(p.supplier()));
            supplierLink(id, suppliers.get(p.supplier()), p.reference(), new BigDecimal(p.price()), p.leadDays());
            // Pièce critique : une seconde source, plus chère mais disponible chez le distributeur généraliste.
            if (!"C".equals(p.criticality()) && !"MIS".equals(p.supplier())) {
                supplierLink(id, suppliers.get("MIS"), "MIS-" + p.reference(),
                        new BigDecimal(p.price()).multiply(new BigDecimal("1.12")).setScale(2, RoundingMode.HALF_UP), 5);
            }
            for (String code : p.equipment()) {
                jdbc.update("INSERT INTO equipment_parts (equipment_id, part_id) SELECT id, ? FROM equipment WHERE code = ?",
                        id, code);
            }
        }
    }

    private void supplierLink(UUID partId, UUID supplierId, String reference, BigDecimal price, int leadDays) {
        jdbc.update("""
                INSERT INTO part_suppliers (part_id, supplier_id, supplier_reference, unit_price, lead_time_days)
                VALUES (?, ?, ?, ?, ?)""", partId, supplierId, reference, price, leadDays);
    }

    // ---- rejeu du journal ----

    private enum Kind { ISSUE, RETURN }

    private record Event(Instant at, Kind kind, Consumption consumption) {

        BigDecimal quantity() {
            return kind == Kind.ISSUE ? consumption.quantity() : consumption.returned();
        }

        BigDecimal signed() {
            return kind == Kind.ISSUE ? quantity().negate() : quantity();
        }
    }

    /** Rejoue les mouvements d'une pièce dans l'ordre chronologique (mêmes règles que StockLedger). */
    private final class Simulation {
        final P p;
        final UUID partId;
        final UUID supplierId;
        final List<Event> events = new ArrayList<>();
        final BigDecimal min;
        final BigDecimal price;
        final Instant pinStart = now.minus(PIN_DAYS_AGO, ChronoUnit.DAYS);
        final Map<UUID, BigDecimal[]> issuedByWorkOrder = new HashMap<>();
        BigDecimal onHand = BigDecimal.ZERO;
        BigDecimal average = BigDecimal.ZERO;
        PurchaseRequest pending;
        boolean pinned;
        Instant crossedAt;

        Simulation(P p, UUID supplierId, List<Consumption> consumptions) {
            this.p = p;
            this.partId = partIds.get(p.reference());
            this.supplierId = supplierId;
            this.min = new BigDecimal(p.min());
            this.price = new BigDecimal(p.price());
            for (Consumption c : consumptions) {
                events.add(new Event(c.issuedAt(), Kind.ISSUE, c));
                if (c.returned() != null) {
                    events.add(new Event(c.returnedAt(), Kind.RETURN, c));
                }
            }
            events.sort(Comparator.comparing(Event::at));
        }

        void run() {
            // Stock initial : seuil + sécurité + une demi-commande, pour que les réapprovisionnements se succèdent.
            BigDecimal opening = min.add(new BigDecimal(p.safety()))
                    .add(new BigDecimal(p.reorder()).divide(BigDecimal.TWO, 0, RoundingMode.CEILING));
            receipt(now.minus(375, ChronoUnit.DAYS), opening, cost(new BigDecimal("0.96")), null,
                    "Stock initial (reprise de l'inventaire)");
            boolean pinDone = p.target() == null;
            for (Event e : events) {
                if (!pinDone && e.at().isAfter(pinStart)) {
                    pin();
                    pinDone = true;
                }
                arrivals(e.at());
                if (e.kind() == Kind.ISSUE) {
                    issue(e);
                } else {
                    giveBack(e);
                }
            }
            if (!pinDone) {
                pin();
            }
            arrivals(now);
        }

        private void issue(Event e) {
            Consumption c = e.consumption();
            if (onHand.compareTo(c.quantity()) < 0) {
                // Rupture avant la réception attendue : achat de dépannage au comptoir, plus cher.
                BigDecimal missing = c.quantity().subtract(onHand).add(new BigDecimal(p.reorder()));
                receipt(e.at().minus(2, ChronoUnit.HOURS), missing, cost(new BigDecimal("1.08")), null,
                        "Achat de dépannage");
            }
            BigDecimal before = onHand;
            add(new Movement(UuidV7.generate(), partId, "ISSUE", c.quantity(), average, c.workOrderId(), null,
                    c.issuedBy(), c.issuedAt(), null));
            onHand = onHand.subtract(c.quantity());
            BigDecimal[] issued = issuedByWorkOrder.computeIfAbsent(c.workOrderId(),
                    k -> new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO});
            issued[0] = issued[0].add(c.quantity());
            issued[1] = issued[1].add(c.quantity().multiply(average));
            if (pinned) {
                if (before.compareTo(min) >= 0 && onHand.compareTo(min) < 0 && crossedAt == null) {
                    crossedAt = c.issuedAt();
                }
            } else if (onHand.compareTo(min) < 0 && pending == null) {
                reorder(c.issuedAt());
            }
        }

        private void giveBack(Event e) {
            Consumption c = e.consumption();
            BigDecimal[] issued = issuedByWorkOrder.get(c.workOrderId());
            BigDecimal unitCost = issued[1].divide(issued[0], WeightedAverageCost.SCALE, RoundingMode.HALF_UP);
            average = WeightedAverageCost.afterEntry(onHand, average, c.returned(), unitCost);
            onHand = onHand.add(c.returned());
            add(new Movement(UuidV7.generate(), partId, "RETURN", c.returned(), unitCost, c.workOrderId(), null,
                    c.issuedBy(), c.returnedAt(), "Pièce non utilisée"));
        }

        /** Seuil franchi : demande automatique, envoyée le lendemain, reçue après le délai du fournisseur. */
        private void reorder(Instant at) {
            Instant arrival = at.plus(p.leadDays() + 1L, ChronoUnit.DAYS);
            Instant latest = now.minus(1, ChronoUnit.DAYS);
            if (arrival.isAfter(latest)) {
                arrival = latest.isAfter(at.plus(2, ChronoUnit.HOURS)) ? latest : at.plus(2, ChronoUnit.HOURS);
            }
            PurchaseRequest pr = new PurchaseRequest(partId, supplierId, new BigDecimal(p.reorder()),
                    cost(variation()), at);
            pr.sentAt = at.plus(1, ChronoUnit.DAYS).isBefore(arrival) ? at.plus(1, ChronoUnit.DAYS) : at.plus(1, ChronoUnit.HOURS);
            pr.receivedAt = arrival;
            requests.add(pr);
            pending = pr;
        }

        private void arrivals(Instant until) {
            if (pending != null && !pending.receivedAt.isAfter(until)) {
                PurchaseRequest pr = pending;
                pending = null;
                receipt(pr.receivedAt, pr.quantity, pr.unitPrice, pr, null);
            }
        }

        /**
         * Inventaire tournant d'une pièce de scénario : le stock est ramené à la valeur qui donnera
         * l'état final voulu après les sorties des 30 derniers jours (écart négatif = ajustement,
         * positif = réception d'une demande d'achat).
         */
        private void pin() {
            arrivals(pinStart);
            if (pending != null) {
                // Commande devenue inutile : l'inventaire fixe désormais le stock.
                requests.remove(pending);
                pending = null;
            }
            BigDecimal later = events.stream().filter(e -> e.at().isAfter(pinStart)).map(Event::signed)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal desired = new BigDecimal(p.target()).subtract(later);
            BigDecimal gap = desired.subtract(onHand);
            if (gap.signum() > 0) {
                PurchaseRequest pr = new PurchaseRequest(partId, supplierId, gap, cost(variation()),
                        pinStart.minus(p.leadDays() + 1L, ChronoUnit.DAYS));
                pr.sentAt = pr.createdAt.plus(1, ChronoUnit.DAYS);
                pr.receivedAt = pinStart;
                requests.add(pr);
                receipt(pinStart, gap, pr.unitPrice, pr, null);
            } else if (gap.signum() < 0) {
                add(new Movement(UuidV7.generate(), partId, "ADJUSTMENT", gap, average, null, null, storekeeper,
                        pinStart, "Inventaire tournant : écart de comptage"));
                onHand = desired;
            }
            pinned = true;
            if (onHand.compareTo(min) < 0) {
                crossedAt = pinStart;
            }
        }

        private void receipt(Instant at, BigDecimal quantity, BigDecimal unitCost, PurchaseRequest pr, String reason) {
            average = WeightedAverageCost.afterEntry(onHand, average, quantity, unitCost);
            onHand = onHand.add(quantity);
            add(new Movement(UuidV7.generate(), partId, "RECEIPT", quantity, unitCost, null, pr, storekeeper, at,
                    reason));
        }

        private BigDecimal cost(BigDecimal factor) {
            return price.multiply(factor).setScale(2, RoundingMode.HALF_UP);
        }

        /** Prix d'achat de -3 % à +6 % autour du prix catalogue : le PMP bouge réellement. */
        private BigDecimal variation() {
            return BigDecimal.valueOf(97 + random.nextInt(10)).movePointLeft(2);
        }

        private void add(Movement m) {
            movements.add(m);
        }
    }

    // ---- état final ----

    /** Demande envoyée pour le filtre attendu par l'OT en attente, brouillons automatiques pour les deux autres. */
    private void openPurchaseRequests(Map<String, UUID> suppliers, Map<String, Instant> crossings) {
        P sent = parts.get(SENT_PART);
        PurchaseRequest pr = new PurchaseRequest(partIds.get(SENT_PART), suppliers.get(sent.supplier()),
                new BigDecimal(sent.reorder()), new BigDecimal(sent.price()), now.minus(22, ChronoUnit.HOURS));
        pr.status = "SENT";
        pr.automatic = false;
        pr.requestedBy = storekeeper;
        pr.sentAt = now.minus(21, ChronoUnit.HOURS);
        pr.notes = "Urgent : OT du compresseur CAS-CMP-01 en attente de ce filtre.";
        requests.add(pr);
        for (String reference : DRAFT_PARTS) {
            P p = parts.get(reference);
            PurchaseRequest draft = new PurchaseRequest(partIds.get(reference), suppliers.get(p.supplier()),
                    new BigDecimal(p.reorder()), new BigDecimal(p.price()), crossings.get(reference));
            draft.status = "DRAFT";
            requests.add(draft);
        }
    }

    private void insertPurchaseRequests() {
        requests.sort(Comparator.comparing(r -> r.createdAt));
        for (PurchaseRequest r : requests) {
            boolean received = "RECEIVED".equals(r.status);
            Instant updated = received ? r.receivedAt : r.sentAt != null ? r.sentAt : r.createdAt;
            jdbc.update("""
                    INSERT INTO purchase_requests (id, number, part_id, supplier_id, quantity, status, auto_generated,
                        requested_by, sent_by, sent_at, unit_price, received_by, received_at, received_quantity, notes,
                        created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, r.id, numbers.nextPurchaseRequestNumber(r.createdAt), r.partId, r.supplierId, r.quantity, r.status,
                    r.automatic, r.requestedBy, r.sentAt == null ? null : storekeeper, ts(r.sentAt), r.unitPrice,
                    received ? storekeeper : null, ts(received ? r.receivedAt : null), received ? r.quantity : null,
                    r.notes, ts(r.createdAt), ts(updated));
        }
    }

    private void insertMovements() {
        movements.sort(Comparator.comparing(Movement::at));
        Map<UUID, String> numbersById = new HashMap<>();
        jdbc.query("SELECT id, number FROM purchase_requests", rs -> {
            numbersById.put(rs.getObject("id", UUID.class), rs.getString("number"));
        });
        for (Movement m : movements) {
            String reason = m.request() == null ? m.reason() : "Réception " + numbersById.get(m.request().id);
            jdbc.update("""
                    INSERT INTO stock_movements (id, part_id, type, quantity, unit_cost, work_order_id,
                        purchase_request_id, performed_by, occurred_at, reason, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, m.id(), m.partId(), m.type(), m.quantity(), m.unitCost(), m.workOrderId(),
                    m.request() == null ? null : m.request().id, m.performedBy(), ts(m.at()), reason, ts(m.at()),
                    ts(m.at()));
        }
    }

    /** Une ligne par OT et par pièce (sorties nettes), plus les réservations de l'OT planifié de la presse 250 t. */
    private void workOrderLines(List<Consumption> consumptions) {
        Map<String, BigDecimal> consumed = new LinkedHashMap<>();
        for (Consumption c : consumptions) {
            BigDecimal net = c.returned() == null ? c.quantity() : c.quantity().subtract(c.returned());
            consumed.merge(c.workOrderId() + "|" + c.partReference(), net, BigDecimal::add);
        }
        consumed.forEach((key, quantity) -> {
            String[] k = key.split("\\|");
            jdbc.update("""
                    INSERT INTO work_order_parts (id, work_order_id, part_id, quantity_reserved, quantity_consumed)
                    VALUES (?, ?, ?, 0, ?)""", UuidV7.generate(), UUID.fromString(k[0]), partIds.get(k[1]), quantity);
        });
        UUID pressOrder = jdbc.queryForObject("""
                SELECT wo.id FROM work_orders wo JOIN equipment e ON e.id = wo.equipment_id
                WHERE e.code = 'CAS-PRS-02' AND wo.status = 'PLANNED'""", UUID.class);
        reserve(pressOrder, "JNT-VER-250", "1");
        reserve(pressOrder, "HUI-HM46", "20");
    }

    private void reserve(UUID workOrderId, String reference, String quantity) {
        jdbc.update("""
                INSERT INTO work_order_parts (id, work_order_id, part_id, quantity_reserved, quantity_consumed)
                VALUES (?, ?, ?, ?, 0)""", UuidV7.generate(), workOrderId, partIds.get(reference), new BigDecimal(quantity));
    }

    /** Alertes de seuil reçues par la magasinière (la plus ancienne, traitée, est lue). */
    private void notifications(Map<String, Instant> crossings) {
        jdbc.query("""
                SELECT p.id, p.reference, p.name, p.unit, p.quantity_on_hand - p.quantity_reserved AS available,
                    p.min_stock, r.number FROM parts p
                JOIN purchase_requests r ON r.part_id = p.id AND r.status IN ('DRAFT', 'SENT')
                WHERE p.reference IN (?, ?, ?) ORDER BY p.reference
                """, rs -> {
                    String reference = rs.getString("reference");
                    boolean sent = SENT_PART.equals(reference);
                    Instant at = sent ? now.minus(23, ChronoUnit.HOURS) : crossings.get(reference);
                    String payload = String.format(java.util.Locale.ROOT,
                            "{\"partReference\":\"%s\",\"partName\":\"%s\",\"unit\":\"%s\",\"quantityAvailable\":%s,"
                                    + "\"minStock\":%s,\"purchaseRequestNumber\":\"%s\"}",
                            reference, rs.getString("name").replace("\"", ""), rs.getString("unit"),
                            rs.getBigDecimal("available").stripTrailingZeros().toPlainString(),
                            rs.getBigDecimal("min_stock").stripTrailingZeros().toPlainString(), rs.getString("number"));
                    jdbc.update("""
                            INSERT INTO notifications (id, recipient_id, type, entity_type, entity_id, payload, read_at,
                                created_at, updated_at)
                            VALUES (?, ?, 'STOCK_BELOW_MINIMUM', 'Part', ?, CAST(? AS jsonb), ?, ?, ?)""",
                            UuidV7.generate(), storekeeper, rs.getObject("id", UUID.class), payload,
                            sent ? ts(now.minus(22, ChronoUnit.HOURS)) : null, ts(at), ts(at));
                }, java.util.stream.Stream.concat(DRAFT_PARTS.stream(), java.util.stream.Stream.of(SENT_PART))
                        .toArray());
    }

    private UUID user(String localPart) {
        return jdbc.queryForObject("SELECT id FROM users WHERE email = ?", UUID.class, localPart + DOMAIN);
    }

    private static Timestamp ts(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }
}

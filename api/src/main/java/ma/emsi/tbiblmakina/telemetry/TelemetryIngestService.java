package ma.emsi.tbiblmakina.telemetry;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.emsi.tbiblmakina.alert.AlertService;
import ma.emsi.tbiblmakina.meter.Meter;
import ma.emsi.tbiblmakina.meter.MeterKind;
import ma.emsi.tbiblmakina.meter.MeterReadingRule;
import ma.emsi.tbiblmakina.meter.MeterRepository;
import ma.emsi.tbiblmakina.telemetry.MinuteAggregator.Sample;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Traitement d'un message de télémétrie, dans une transaction (ADR 0012) : idempotence par
 * {@code messageId}, valeur courante des compteurs mise à jour sous verrou, alertes de seuil. Les
 * relevés persistés (un par minute) sont produits ensuite par {@link TelemetryPipeline}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TelemetryIngestService {

    /** Précision de {@code meters.current_value}. */
    private static final int SCALE = 3;

    private final MeterRepository meterRepository;
    private final AlertService alertService;
    private final NamedParameterJdbcTemplate jdbc;
    private final Clock clock;

    /**
     * Reliquat sous le millième par compteur : un incrément de 5 s d'heures de marche (0,00139 h)
     * arrondi à 3 décimales perdrait 28 % du temps. Perdu au redémarrage (moins de 0,001).
     */
    private final Map<UUID, BigDecimal> remainders = new ConcurrentHashMap<>();

    public enum Status { ACCEPTED, DUPLICATE, UNKNOWN_EQUIPMENT, REJECTED }

    public record Result(Status status, String reason, List<Sample> samples) {
        static Result of(Status status, String reason) {
            return new Result(status, reason, List.of());
        }
    }

    private record TelemetryMeter(UUID id, String key) {
    }

    /**
     * @param deviceKey code de l'équipement ou son {@code qr_token} (segment du topic)
     */
    @Transactional
    public Result ingest(String deviceKey, TelemetryMessage message) {
        if (message == null || message.messageId() == null || message.ts() == null) {
            return Result.of(Status.REJECTED, "messageId and ts are required");
        }
        Instant now = clock.instant();
        if (message.ts().isAfter(now.plus(MeterReadingRule.CLOCK_SKEW_TOLERANCE))) {
            return Result.of(Status.REJECTED, "ts is in the future");
        }
        if (message.deltas().values().stream().anyMatch(d -> d.signum() < 0)) {
            return Result.of(Status.REJECTED, "a counter delta is negative");
        }
        List<UUID> equipment = jdbc.queryForList("""
                SELECT id FROM equipment WHERE deleted_at IS NULL AND (code = :key OR qr_token = :key)
                ORDER BY (code = :key) DESC LIMIT 1
                """, new MapSqlParameterSource("key", deviceKey), UUID.class);
        if (equipment.isEmpty()) {
            return Result.of(Status.UNKNOWN_EQUIPMENT, "no equipment " + deviceKey);
        }
        int inserted = jdbc.update("""
                INSERT INTO telemetry_inbox (message_id, received_at) VALUES (:id, :now) ON CONFLICT DO NOTHING
                """, new MapSqlParameterSource("id", message.messageId()).addValue("now", java.sql.Timestamp.from(now)));
        if (inserted == 0) {
            return Result.of(Status.DUPLICATE, "message already processed");
        }

        List<TelemetryMeter> meters = jdbc.query("""
                SELECT id, telemetry_key FROM meters
                WHERE equipment_id = :equipmentId AND telemetry_key IS NOT NULL AND deleted_at IS NULL
                """, new MapSqlParameterSource("equipmentId", equipment.get(0)),
                (rs, i) -> new TelemetryMeter(rs.getObject("id", UUID.class), rs.getString("telemetry_key")));
        // Verrous toujours pris dans le même ordre : pas d'interblocage avec une autre transaction.
        meters = meters.stream().sorted(Comparator.comparing(TelemetryMeter::id)).toList();

        Map<String, BigDecimal> deltas = message.deltas();
        Map<String, BigDecimal> values = message.values();
        List<Sample> samples = new ArrayList<>();
        for (TelemetryMeter tm : meters) {
            BigDecimal delta = deltas.get(tm.key());
            BigDecimal absolute = values.get(tm.key());
            if (delta == null && absolute == null) {
                continue;
            }
            Meter meter = meterRepository.findByIdForUpdate(tm.id()).orElseThrow();
            BigDecimal value;
            if (delta != null) {
                if (meter.getKind() != MeterKind.COUNTER) {
                    log.warn("Telemetry {} is an increment but meter {} is not a counter: ignored", tm.key(), tm.id());
                    continue;
                }
                value = increment(meter, delta);
            } else {
                value = absolute.setScale(SCALE, RoundingMode.HALF_UP);
                if (meter.getKind() == MeterKind.COUNTER && meter.getCurrentValue() != null
                        && value.compareTo(meter.getCurrentValue()) < 0) {
                    log.warn("Telemetry {} would make counter {} decrease: ignored", tm.key(), tm.id());
                    continue;
                }
            }
            meter.applyTelemetry(value, message.ts());
            if (meter.getKind() == MeterKind.GAUGE) {
                alertService.evaluate(meter, value, message.ts());
            }
            samples.add(new Sample(meter.getId(), meter.getKind(), value, message.ts()));
        }
        meterRepository.flush();
        return new Result(Status.ACCEPTED, null, samples);
    }

    private BigDecimal increment(Meter meter, BigDecimal delta) {
        BigDecimal current = meter.getCurrentValue() == null ? BigDecimal.ZERO : meter.getCurrentValue();
        BigDecimal exact = current.add(delta).add(remainders.getOrDefault(meter.getId(), BigDecimal.ZERO));
        BigDecimal stored = exact.setScale(SCALE, RoundingMode.DOWN);
        remainders.put(meter.getId(), exact.subtract(stored));
        return stored;
    }
}

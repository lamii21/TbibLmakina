package ma.emsi.tbiblmakina.meter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.common.web.Pagination;
import ma.emsi.tbiblmakina.equipment.EquipmentRepository;
import ma.emsi.tbiblmakina.meter.CsvReadingParser.LineError;
import ma.emsi.tbiblmakina.meter.CsvReadingParser.Row;
import ma.emsi.tbiblmakina.meter.dto.MeterReadingRequest;
import ma.emsi.tbiblmakina.meter.dto.MeterReadingResponse;
import ma.emsi.tbiblmakina.meter.dto.MeterRequest;
import ma.emsi.tbiblmakina.meter.dto.MeterResponse;
import ma.emsi.tbiblmakina.meter.dto.MeterTelemetryRequest;
import ma.emsi.tbiblmakina.meter.dto.ReadingImportResponse;
import ma.emsi.tbiblmakina.organization.Organization;
import ma.emsi.tbiblmakina.organization.OrganizationRepository;
import ma.emsi.tbiblmakina.security.CurrentUser;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Compteurs et relevés (EF-06). */
@Service
@RequiredArgsConstructor
public class MeterService {

    private static final Set<String> READING_SORTABLE = Set.of("readAt", "value", "createdAt");
    private static final Sort READING_DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "readAt");
    private static final ZoneId DEFAULT_ZONE = ZoneId.of("Africa/Casablanca");

    private final MeterRepository meterRepository;
    private final MeterReadingRepository readingRepository;
    private final EquipmentRepository equipmentRepository;
    private final OrganizationRepository organizationRepository;
    private final AuditService auditService;
    private final NamedParameterJdbcTemplate jdbc;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<MeterResponse> listForEquipment(UUID equipmentId) {
        requireEquipment(equipmentId);
        return meterRepository.findByEquipmentIdOrderByNameAsc(equipmentId).stream().map(MeterResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public MeterResponse get(UUID id) {
        return MeterResponse.from(find(id));
    }

    @Transactional
    public MeterResponse create(UUID equipmentId, MeterRequest request) {
        requireEquipment(equipmentId);
        String name = request.name().trim();
        if (meterRepository.existsByEquipmentIdAndNameIgnoreCase(equipmentId, name)) {
            throw ApiException.conflict(ErrorCodes.CODE_ALREADY_USED, "This equipment already has a meter named " + name);
        }
        Meter meter = new Meter(equipmentId, name, request.kind(), request.unit().trim());
        if (request.id() != null) {
            meter.assignId(request.id());
        }
        Meter saved = meterRepository.saveAndFlush(meter);
        auditService.record("Meter", saved.getId(), AuditAction.CREATE,
                Map.of("equipmentId", equipmentId, "name", name, "kind", request.kind()));
        return MeterResponse.from(saved);
    }

    @Transactional
    public MeterResponse update(UUID id, MeterRequest request) {
        Meter meter = find(id);
        if (request.version() == null) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "version is required for an update");
        }
        ApiException.checkVersion(request.version(), meter.getVersion());
        String name = request.name().trim();
        if (meterRepository.existsByEquipmentIdAndNameIgnoreCaseAndIdNot(meter.getEquipmentId(), name, id)) {
            throw ApiException.conflict(ErrorCodes.CODE_ALREADY_USED, "This equipment already has a meter named " + name);
        }
        // Changer de nature après des relevés rendrait l'historique incohérent (règle COUNTER).
        if (meter.getKind() != request.kind() && readingRepository.existsByMeterId(id)) {
            throw ApiException.conflict(ErrorCodes.RESOURCE_IN_USE, "The kind of a meter with readings cannot change");
        }
        if (request.kind() != MeterKind.GAUGE && (meter.getAlertLow() != null || meter.getAlertHigh() != null)) {
            throw invalid("kind", "Remove the alert thresholds before turning a gauge into a counter", "AlertThresholds");
        }
        meter.setName(name);
        meter.setKind(request.kind());
        meter.setUnit(request.unit().trim());
        meterRepository.flush();
        auditService.record("Meter", id, AuditAction.UPDATE, Map.of("name", name, "kind", request.kind()));
        return MeterResponse.from(meter);
    }

    /** Mesure MQTT reliée et seuils d'alerte d'une jauge (ADR 0011, 0012). */
    @Transactional
    public MeterResponse updateTelemetry(UUID id, MeterTelemetryRequest request) {
        Meter meter = find(id);
        ApiException.checkVersion(request.version(), meter.getVersion());
        String key = request.telemetryKey() == null || request.telemetryKey().isBlank() ? null
                : request.telemetryKey().trim();
        if (key != null && meterRepository.existsOtherWithTelemetryKey(meter.getEquipmentId(), key, id)) {
            throw ApiException.conflict(ErrorCodes.CODE_ALREADY_USED,
                    "Another meter of this equipment already receives " + key);
        }
        if (meter.getKind() != MeterKind.GAUGE && (request.alertLow() != null || request.alertHigh() != null)) {
            throw invalid("alertHigh", "Only a gauge has alert thresholds", "GaugeOnly");
        }
        if (request.alertLow() != null && request.alertHigh() != null
                && request.alertLow().compareTo(request.alertHigh()) >= 0) {
            throw invalid("alertHigh", "The high threshold must be above the low threshold", "LowerThanHigh");
        }
        meter.setTelemetryKey(key);
        meter.setAlertLow(request.alertLow());
        meter.setAlertHigh(request.alertHigh());
        meterRepository.flush();
        Map<String, Object> details = new HashMap<>();
        details.put("telemetryKey", key);
        details.put("alertLow", request.alertLow());
        details.put("alertHigh", request.alertHigh());
        auditService.record("Meter", id, AuditAction.UPDATE, details);
        return MeterResponse.from(meter);
    }

    /** Point d'une courbe de relevés agrégée (ADR 0012). */
    public record SeriesPoint(Instant t, BigDecimal value, BigDecimal min, BigDecimal max, long count) {
    }

    public record SeriesResponse(UUID meterId, MeterKind kind, String unit, Instant from, Instant to,
            int bucketMinutes, List<SeriesPoint> points) {
    }

    /** Pas possibles d'une courbe, en minutes. */
    static final int[] BUCKETS = {1, 5, 15, 30, 60, 180, 360, 720, 1440};
    static final int MAX_POINTS = 500;
    static final Duration MAX_SERIES_RANGE = Duration.ofDays(366);

    /**
     * Courbe des relevés agrégée par pas de temps ({@code date_bin}) : moyenne pour une jauge
     * (minimum et maximum, y compris le maximum de la minute des relevés IoT), dernière valeur
     * (le maximum) pour un compteur. Pas choisi pour rester sous 500 points s'il n'est pas donné.
     */
    @Transactional(readOnly = true)
    public SeriesResponse series(UUID meterId, Instant fromParam, Instant toParam, Integer bucketParam) {
        Meter meter = find(meterId);
        Instant to = toParam == null ? clock.instant() : toParam;
        Instant from = fromParam == null ? to.minus(Duration.ofDays(7)) : fromParam;
        if (!from.isBefore(to) || Duration.between(from, to).compareTo(MAX_SERIES_RANGE) > 0) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "from < to, 366 days at most");
        }
        long minutes = Math.max(1, Duration.between(from, to).toMinutes());
        int bucket = bucketParam != null ? bucketParam : chooseBucket(minutes);
        if (bucket < 1 || bucket > 1440 || minutes / bucket > 5 * MAX_POINTS) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "bucketMinutes is out of range");
        }
        boolean counter = meter.getKind() == MeterKind.COUNTER;
        List<SeriesPoint> points = jdbc.query("""
                SELECT date_bin(make_interval(mins => :bucket), read_at, TIMESTAMPTZ '2000-01-01 00:00:00+00') AS t,
                       avg(value) AS avg_value, min(value) AS min_value,
                       max(coalesce(max_value, value)) AS max_value, count(*) AS n
                FROM meter_readings
                WHERE meter_id = :meterId AND deleted_at IS NULL AND read_at >= :from AND read_at < :to
                GROUP BY 1 ORDER BY 1
                """, new MapSqlParameterSource().addValue("bucket", bucket).addValue("meterId", meterId)
                        .addValue("from", java.sql.Timestamp.from(from)).addValue("to", java.sql.Timestamp.from(to)),
                (rs, i) -> {
                    BigDecimal max = rs.getBigDecimal("max_value");
                    BigDecimal avg = rs.getBigDecimal("avg_value").setScale(3, RoundingMode.HALF_UP);
                    return new SeriesPoint(rs.getTimestamp("t").toInstant(), counter ? max : avg,
                            rs.getBigDecimal("min_value"), max, rs.getLong("n"));
                });
        return new SeriesResponse(meterId, meter.getKind(), meter.getUnit(), from, to, bucket, points);
    }

    static int chooseBucket(long minutes) {
        for (int b : BUCKETS) {
            if (minutes / b <= MAX_POINTS) {
                return b;
            }
        }
        return BUCKETS[BUCKETS.length - 1];
    }

    @Transactional
    public void delete(UUID id) {
        Meter meter = find(id);
        meter.markDeleted(clock.instant());
        auditService.record("Meter", id, AuditAction.DELETE, Map.of("name", meter.getName()));
    }

    @Transactional(readOnly = true)
    public PageResponse<MeterReadingResponse> readings(UUID meterId, Pageable pageable) {
        find(meterId);
        Pageable page = Pagination.sanitize(pageable, READING_SORTABLE, READING_DEFAULT_SORT);
        return PageResponse.from(readingRepository.findByMeterId(meterId, page), MeterReadingResponse::from);
    }

    /** Saisie manuelle (web ou mobile) par l'utilisateur connecté. */
    @Transactional
    public MeterReadingResponse addManualReading(UUID meterId, MeterReadingRequest request) {
        if (request.id() != null) {
            Optional<MeterReading> existing = readingRepository.findById(request.id());
            if (existing.isPresent()) {
                if (!existing.get().getMeterId().equals(meterId)) {
                    throw ApiException.conflict(ErrorCodes.DATA_INTEGRITY_VIOLATION, "Reading id already used");
                }
                return MeterReadingResponse.from(existing.get()); // renvoi idempotent
            }
        }
        Instant readAt = request.readAt() == null ? clock.instant() : request.readAt();
        MeterReading reading = record(meterId, request.id(), request.value(), readAt, ReadingSource.MANUAL,
                CurrentUser.id().orElse(null));
        auditService.record("MeterReading", reading.getId(), AuditAction.CREATE,
                Map.of("meterId", meterId, "value", request.value(), "readAt", readAt));
        return MeterReadingResponse.from(reading);
    }

    /**
     * Point d'entrée commun à toutes les sources : saisie manuelle, import CSV et, en phase 4,
     * simulateur IoT MQTT ({@code source = IOT}, {@code recordedBy = null} : acteur système).
     * Applique {@link MeterReadingRule} sous verrou du compteur.
     */
    @Transactional
    public MeterReading record(UUID meterId, UUID readingId, BigDecimal value, Instant readAt, ReadingSource source,
            UUID recordedBy) {
        return record(meterId, readingId, value, null, readAt, source, recordedBy);
    }

    /** Comme {@link #record(UUID, UUID, BigDecimal, Instant, ReadingSource, UUID)}, avec le maximum agrégé. */
    @Transactional
    public MeterReading record(UUID meterId, UUID readingId, BigDecimal value, BigDecimal maxValue, Instant readAt,
            ReadingSource source, UUID recordedBy) {
        Meter meter = meterRepository.findByIdForUpdate(meterId)
                .orElseThrow(() -> ApiException.notFound("Meter", meterId));
        MeterReading previous = readingRepository
                .findFirstByMeterIdAndReadAtLessThanEqualOrderByReadAtDesc(meterId, readAt).orElse(null);
        MeterReading next = readingRepository
                .findFirstByMeterIdAndReadAtGreaterThanOrderByReadAtAsc(meterId, readAt).orElse(null);
        MeterReadingRule.check(meter.getKind(), value, readAt, clock.instant(), previous, next,
                meter.getCurrentValue(), meter.getLastReadingAt());

        MeterReading reading = new MeterReading(meterId, value, maxValue, readAt, source, recordedBy);
        if (readingId != null) {
            reading.assignId(readingId);
        }
        readingRepository.saveAndFlush(reading);
        meter.applyReading(value, readAt);
        meterRepository.flush();
        return reading;
    }

    /** Valeur d'un compteur figée à un instant, avec le relevé qui la porte. */
    public record Snapshot(BigDecimal value, UUID readingId) {
    }

    /**
     * Fige la valeur courante du compteur (passage DONE d'un OT préventif, ADR 0010) : renvoie le
     * dernier relevé s'il porte cette valeur, sinon enregistre un relevé de la valeur courante (cas
     * de l'IoT, dont la valeur courante avance entre deux relevés persistés, ADR 0012). Nul si le
     * compteur n'a jamais reçu de valeur.
     */
    @Transactional
    public Snapshot snapshot(UUID meterId) {
        Meter meter = meterRepository.findByIdForUpdate(meterId)
                .orElseThrow(() -> ApiException.notFound("Meter", meterId));
        if (meter.getCurrentValue() == null || meter.getLastReadingAt() == null) {
            return null;
        }
        Optional<MeterReading> latest = readingRepository
                .findFirstByMeterIdAndReadAtLessThanEqualOrderByReadAtDesc(meterId, meter.getLastReadingAt());
        if (latest.isPresent() && latest.get().getValue().compareTo(meter.getCurrentValue()) == 0) {
            return new Snapshot(meter.getCurrentValue(), latest.get().getId());
        }
        MeterReading reading = record(meterId, null, meter.getCurrentValue(), meter.getLastReadingAt(),
                ReadingSource.IOT, null);
        return new Snapshot(reading.getValue(), reading.getId());
    }

    /**
     * Import CSV (EF-06), tout ou rien : chaque ligne passe par la même règle que la saisie
     * manuelle, dans l'ordre chronologique par compteur ; à la première erreur collectée, la
     * transaction est annulée et toutes les erreurs sont renvoyées (400 CSV_INVALID).
     */
    @Transactional
    public ReadingImportResponse importCsv(byte[] content) {
        CsvReadingParser.Result parsed = CsvReadingParser.parse(content, organizationZone());
        List<LineError> errors = new ArrayList<>(parsed.errors());

        Map<String, Optional<Meter>> meters = new HashMap<>();
        List<Row> resolved = new ArrayList<>();
        Map<Row, UUID> meterOfRow = new HashMap<>();
        for (Row row : parsed.rows()) {
            String key = row.equipmentCode().toLowerCase() + "\u0000" + row.meterName().toLowerCase();
            Optional<Meter> meter = meters.computeIfAbsent(key,
                    k -> meterRepository.findByEquipmentCodeAndName(row.equipmentCode(), row.meterName()));
            if (meter.isEmpty()) {
                errors.add(new LineError(row.line(), "meter_name",
                        "No meter '" + row.meterName() + "' on equipment '" + row.equipmentCode() + "'", "Exists"));
            } else {
                resolved.add(row);
                meterOfRow.put(row, meter.get().getId());
            }
        }

        resolved.sort(Comparator.comparing(Row::readAt));
        UUID actor = CurrentUser.id().orElse(null);
        Set<UUID> touched = new HashSet<>();
        for (Row row : resolved) {
            try {
                record(meterOfRow.get(row), null, row.value(), row.readAt(), ReadingSource.CSV, actor);
                touched.add(meterOfRow.get(row));
            } catch (ApiException e) {
                errors.add(new LineError(row.line(), "value", e.getMessage(), e.getCode()));
            }
        }

        if (!errors.isEmpty()) {
            errors.sort(Comparator.comparingInt(LineError::line));
            List<Map<String, Object>> details = errors.stream().<Map<String, Object>>map(err -> Map.of(
                    "line", err.line(), "field", err.field(), "message", err.message(),
                    "constraint", err.constraint())).toList();
            throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCodes.CSV_INVALID,
                    "The file contains invalid lines: nothing was imported", Map.of("errors", details));
        }
        auditService.record("MeterReading", null, AuditAction.CREATE,
                Map.of("import", "CSV", "readings", resolved.size(), "meters", touched.size()));
        return new ReadingImportResponse(resolved.size(), touched.size());
    }

    private ZoneId organizationZone() {
        return organizationRepository.findAll().stream().findFirst().map(Organization::getTimezone)
                .map(ZoneId::of).orElse(DEFAULT_ZONE);
    }

    private static ApiException invalid(String field, String message, String constraint) {
        return new ApiException(HttpStatus.BAD_REQUEST, ErrorCodes.VALIDATION_FAILED, message,
                Map.of("errors", List.of(Map.of("field", field, "message", message, "constraint", constraint))));
    }

    private Meter find(UUID id) {
        return meterRepository.findById(id).orElseThrow(() -> ApiException.notFound("Meter", id));
    }

    private void requireEquipment(UUID equipmentId) {
        if (!equipmentRepository.existsById(equipmentId)) {
            throw ApiException.notFound("Equipment", equipmentId);
        }
    }
}

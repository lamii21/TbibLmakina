package ma.emsi.tbiblmakina.alert;

import jakarta.persistence.criteria.Subquery;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.common.web.Pagination;
import ma.emsi.tbiblmakina.equipment.Equipment;
import ma.emsi.tbiblmakina.intervention.Priority;
import ma.emsi.tbiblmakina.intervention.UserDirectory;
import ma.emsi.tbiblmakina.intervention.UserDirectory.PersonRef;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestDtos.WorkRequestCreateRequest;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestDtos.WorkRequestResponse;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestService;
import ma.emsi.tbiblmakina.intervention.request.WorkRequestSource;
import ma.emsi.tbiblmakina.meter.Meter;
import ma.emsi.tbiblmakina.meter.MeterReading;
import ma.emsi.tbiblmakina.meter.MeterService;
import ma.emsi.tbiblmakina.meter.ReadingSource;
import ma.emsi.tbiblmakina.notification.NotificationService;
import ma.emsi.tbiblmakina.notification.NotificationType;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.telemetry.TelemetryProperties;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Alertes de seuil (EI-15, ADR 0011) : évaluation de chaque mesure de jauge reçue par télémétrie,
 * déduplication, résolution avec hystérésis, prise en compte, DI depuis l'alerte (source IOT).
 * Droits : ceux des DI (lecture WORK_REQUEST_READ_ALL, prise en compte WORK_REQUEST_VALIDATE).
 */
@Service
@RequiredArgsConstructor
public class AlertService {

    static final Set<AlertStatus> OPEN = EnumSet.of(AlertStatus.NEW, AlertStatus.ACKNOWLEDGED);
    private static final Set<String> SORTABLE = Set.of("raisedAt", "lastValueAt", "status");
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "raisedAt");

    private final AlertRepository repository;
    private final MeterService meterService;
    private final NotificationService notificationService;
    private final UserDirectory userDirectory;
    private final WorkRequestService workRequestService;
    private final AuditService auditService;
    private final TelemetryProperties properties;
    private final NamedParameterJdbcTemplate jdbc;
    private final Clock clock;

    public record EquipmentRef(UUID id, String code, String name, UUID siteId) {
    }

    public record MeterRef(UUID id, String name, String unit) {
    }

    public record WorkRequestRef(UUID id, String number, String status) {
    }

    public record AlertResponse(UUID id, EquipmentRef equipment, MeterRef meter, AlertType type, AlertStatus status,
            BigDecimal threshold, BigDecimal triggerValue, BigDecimal peakValue, BigDecimal lastValue,
            Instant raisedAt, Instant lastValueAt, PersonRef acknowledgedBy, Instant acknowledgedAt,
            Instant resolvedAt, WorkRequestRef workRequest, Long version) {
    }

    public record AlertSummary(long newCount, long acknowledgedCount) {
    }

    /** DI depuis une alerte : description (par défaut : mesure et seuil), urgence, machine à l'arrêt. */
    public record AlertWorkRequestRequest(UUID id, @Size(max = 2000) String description, Priority urgency,
            boolean equipmentStopped) {
    }

    public record Filter(List<AlertStatus> statuses, UUID equipmentId, UUID siteId) {
    }

    /**
     * Évalue une mesure de jauge reçue par télémétrie, sous le verrou du compteur (appelant) :
     * déclenchement (relevé immédiat, notification), mise à jour du pic, résolution automatique
     * d'une alerte prise en compte quand la valeur revient dans les seuils, hystérésis comprise.
     */
    @Transactional
    public void evaluate(Meter meter, BigDecimal value, Instant at) {
        evaluate(meter, AlertType.THRESHOLD_HIGH, meter.getAlertHigh(), value, at);
        evaluate(meter, AlertType.THRESHOLD_LOW, meter.getAlertLow(), value, at);
    }

    private void evaluate(Meter meter, AlertType type, BigDecimal threshold, BigDecimal value, Instant at) {
        boolean breached = threshold != null && (type == AlertType.THRESHOLD_HIGH ? value.compareTo(threshold) > 0
                : value.compareTo(threshold) < 0);
        Alert open = repository.findByMeterIdAndTypeAndStatusIn(meter.getId(), type, OPEN).orElse(null);
        if (open == null) {
            if (breached) {
                raise(meter, type, threshold, value, at);
            }
            return;
        }
        open.observe(value, at, breached);
        if (!breached && open.getStatus() == AlertStatus.ACKNOWLEDGED
                && open.recovered(value, properties.getAlertHysteresis())) {
            MeterReading reading = immediateReading(meter.getId(), value, at);
            open.resolve(at, reading.getId());
            auditService.record("Alert", open.getId(), AuditAction.UPDATE,
                    Map.of("status", AlertStatus.RESOLVED, "value", value));
        }
        repository.flush();
    }

    private void raise(Meter meter, AlertType type, BigDecimal threshold, BigDecimal value, Instant at) {
        MeterReading reading = immediateReading(meter.getId(), value, at);
        Alert alert = new Alert(meter.getEquipmentId(), meter.getId(), type, threshold, value, at);
        alert.setRaisedReadingId(reading.getId());
        repository.saveAndFlush(alert);
        EquipmentRef equipment = equipment(List.of(meter.getEquipmentId())).get(meter.getEquipmentId());
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("equipmentCode", equipment.code());
        payload.put("equipmentName", equipment.name());
        payload.put("meterName", meter.getName());
        payload.put("unit", meter.getUnit());
        payload.put("type", type.name());
        payload.put("value", value);
        payload.put("threshold", threshold);
        notificationService.notify(userDirectory.managersOfSite(equipment.siteId()), NotificationType.ALERT_RAISED,
                "Alert", alert.getId(), payload);
        auditService.record("Alert", alert.getId(), AuditAction.CREATE, Map.of("meterId", meter.getId(),
                "type", type, "value", value, "threshold", threshold));
    }

    /** Relevé de la valeur instantanée au déclenchement ou à la résolution (exclu de la purge, ADR 0012). */
    private MeterReading immediateReading(UUID meterId, BigDecimal value, Instant at) {
        return meterService.record(meterId, null, value, at, ReadingSource.IOT, null);
    }

    @Transactional(readOnly = true)
    public PageResponse<AlertResponse> search(Filter filter, Pageable pageable) {
        Pageable page = Pagination.sanitize(pageable, SORTABLE, DEFAULT_SORT);
        Page<Alert> result = repository.findAll(specification(filter), page);
        List<AlertResponse> content = responses(result.getContent());
        Map<UUID, AlertResponse> byId = new HashMap<>();
        content.forEach(r -> byId.put(r.id(), r));
        return PageResponse.from(result, a -> byId.get(a.getId()));
    }

    @Transactional(readOnly = true)
    public AlertResponse get(UUID id) {
        return responses(List.of(find(id))).get(0);
    }

    @Transactional(readOnly = true)
    public AlertSummary summary() {
        return new AlertSummary(repository.countByStatus(AlertStatus.NEW),
                repository.countByStatus(AlertStatus.ACKNOWLEDGED));
    }

    /**
     * Prise en compte d'une alerte NEW. Si la valeur est déjà revenue dans les seuils (hystérésis
     * comprise), l'alerte est résolue dans la foulée.
     */
    @Transactional
    public AlertResponse acknowledge(UUID id) {
        Alert alert = repository.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Alert", id));
        if (alert.getStatus() != AlertStatus.NEW) {
            throw ApiException.conflict(ErrorCodes.INVALID_ALERT_STATUS, "Only a new alert can be acknowledged");
        }
        Instant now = clock.instant();
        alert.acknowledge(CurrentUser.requireId(), now);
        if (alert.recovered(alert.getLastValue(), properties.getAlertHysteresis())) {
            MeterReading reading = immediateReading(alert.getMeterId(), alert.getLastValue(), alert.getLastValueAt());
            alert.resolve(now, reading.getId());
        }
        repository.flush();
        auditService.record("Alert", id, AuditAction.UPDATE, Map.of("status", alert.getStatus()));
        return get(id);
    }

    /**
     * DI depuis une alerte (source IOT, heure du constat = début de l'alerte), au plus une. Le droit
     * de créer une DI est vérifié par le contrôleur.
     */
    @Transactional
    public WorkRequestResponse createWorkRequest(UUID id, AlertWorkRequestRequest r) {
        Alert alert = repository.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Alert", id));
        if (alert.getWorkRequestId() != null) {
            throw ApiException.conflict(ErrorCodes.ALERT_ALREADY_HAS_WORK_REQUEST,
                    "A work request was already created from this alert");
        }
        String description = r.description() != null && !r.description().isBlank() ? r.description().trim()
                : defaultDescription(alert);
        WorkRequestResponse created = workRequestService.createFromSignal(new WorkRequestCreateRequest(r.id(),
                alert.getEquipmentId(), null, description, r.urgency() == null ? Priority.HIGH : r.urgency(),
                r.equipmentStopped(), alert.getRaisedAt(), null, WorkRequestSource.IOT));
        alert.setWorkRequestId(created.id());
        repository.flush();
        auditService.record("Alert", id, AuditAction.UPDATE, Map.of("workRequestId", created.id()));
        return created;
    }

    private Alert find(UUID id) {
        return repository.findById(id).orElseThrow(() -> ApiException.notFound("Alert", id));
    }

    private static Specification<Alert> specification(Filter filter) {
        return (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new java.util.ArrayList<>();
            if (filter.statuses() != null && !filter.statuses().isEmpty()) {
                predicates.add(root.get("status").in(filter.statuses()));
            }
            if (filter.equipmentId() != null) {
                predicates.add(cb.equal(root.get("equipmentId"), filter.equipmentId()));
            }
            if (filter.siteId() != null) {
                Subquery<UUID> ofSite = query.subquery(UUID.class);
                var equipment = ofSite.from(Equipment.class);
                ofSite.select(equipment.get("id"))
                        .where(cb.equal(equipment.get("area").get("site").get("id"), filter.siteId()));
                predicates.add(root.get("equipmentId").in(ofSite));
            }
            return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    }

    private List<AlertResponse> responses(List<Alert> alerts) {
        if (alerts.isEmpty()) {
            return List.of();
        }
        Map<UUID, EquipmentRef> equipment = equipment(alerts.stream().map(Alert::getEquipmentId).distinct().toList());
        Map<UUID, MeterRef> meters = new HashMap<>();
        jdbc.query("SELECT id, name, unit FROM meters WHERE id IN (:ids)",
                new MapSqlParameterSource("ids", alerts.stream().map(Alert::getMeterId).distinct().toList()),
                rs -> {
                    UUID meterId = rs.getObject("id", UUID.class);
                    meters.put(meterId, new MeterRef(meterId, rs.getString("name"), rs.getString("unit")));
                });
        List<UUID> requestIds = alerts.stream().map(Alert::getWorkRequestId).filter(Objects::nonNull).toList();
        Map<UUID, WorkRequestRef> requests = new HashMap<>();
        if (!requestIds.isEmpty()) {
            jdbc.query("SELECT id, number, status FROM work_requests WHERE id IN (:ids)",
                    new MapSqlParameterSource("ids", requestIds),
                    rs -> {
                        UUID requestId = rs.getObject("id", UUID.class);
                        requests.put(requestId, new WorkRequestRef(requestId, rs.getString("number"),
                                rs.getString("status")));
                    });
        }
        Map<UUID, PersonRef> people = userDirectory.resolve(alerts.stream().map(Alert::getAcknowledgedBy).toList());
        return alerts.stream().map(a -> new AlertResponse(a.getId(), equipment.get(a.getEquipmentId()),
                meters.get(a.getMeterId()), a.getType(), a.getStatus(), a.getThreshold(), a.getTriggerValue(),
                a.getPeakValue(), a.getLastValue(), a.getRaisedAt(), a.getLastValueAt(),
                UserDirectory.ref(people, a.getAcknowledgedBy()), a.getAcknowledgedAt(), a.getResolvedAt(),
                a.getWorkRequestId() == null ? null : requests.get(a.getWorkRequestId()), a.getVersion())).toList();
    }

    private Map<UUID, EquipmentRef> equipment(List<UUID> ids) {
        Map<UUID, EquipmentRef> result = new HashMap<>();
        jdbc.query("""
                SELECT e.id, e.code, e.name, a.site_id FROM equipment e JOIN areas a ON a.id = e.area_id
                WHERE e.id IN (:ids)
                """, new MapSqlParameterSource("ids", ids), rs -> {
                    UUID equipmentId = rs.getObject("id", UUID.class);
                    result.put(equipmentId, new EquipmentRef(equipmentId, rs.getString("code"), rs.getString("name"),
                            rs.getObject("site_id", UUID.class)));
                });
        return result;
    }

    /** Description par défaut (données, pas texte d'interface) : compteur, pic et seuil. */
    private String defaultDescription(Alert alert) {
        Map<UUID, MeterRef> meter = new HashMap<>();
        jdbc.query("SELECT id, name, unit FROM meters WHERE id = :id", new MapSqlParameterSource("id", alert.getMeterId()),
                rs -> {
                    meter.put(alert.getMeterId(), new MeterRef(alert.getMeterId(), rs.getString("name"),
                            rs.getString("unit")));
                });
        MeterRef ref = meter.get(alert.getMeterId());
        String unit = ref == null ? "" : " " + ref.unit();
        return (ref == null ? "" : ref.name() + " : ") + plain(alert.getPeakValue()) + unit
                + (alert.getType() == AlertType.THRESHOLD_HIGH ? " > " : " < ") + plain(alert.getThreshold()) + unit;
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}

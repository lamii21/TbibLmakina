package ma.emsi.tbiblmakina.preventive;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.organization.OrganizationTime;
import ma.emsi.tbiblmakina.preventive.PlanQueries.EquipmentRef;
import ma.emsi.tbiblmakina.preventive.PlanQueries.MeterRef;
import ma.emsi.tbiblmakina.preventive.PlanQueries.WorkOrderRef;
import ma.emsi.tbiblmakina.preventive.PreventiveSchedule.DueReason;
import ma.emsi.tbiblmakina.preventive.PreventiveSchedule.LastCompletion;
import ma.emsi.tbiblmakina.preventive.PreventiveSchedule.MeterState;
import ma.emsi.tbiblmakina.preventive.PreventiveSchedule.Occurrence;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Charge prévisionnelle du préventif sur 3 mois au plus (EF-24, ADR 0010) : occurrences des plans
 * actifs (calendrier, et compteurs projetés au rythme moyen des 30 derniers jours), un OT déjà
 * ouvert remplaçant la première occurrence de son plan ; charge totale par jour.
 */
@Service
@RequiredArgsConstructor
public class ForecastService {

    /** Horizon maximal : 3 mois (92 jours). */
    static final int MAX_DAYS = 92;

    private final PreventivePlanRepository planRepository;
    private final PlanQueries queries;
    private final OrganizationTime organizationTime;
    private final Clock clock;

    public record ForecastItem(UUID planId, String planName, EquipmentRef equipment, LocalDate date, DueReason reason,
            boolean overdue, Integer estimatedMinutes, WorkOrderRef workOrder) {
    }

    public record ForecastDay(LocalDate date, int occurrences, long plannedMinutes) {
    }

    public record ForecastResponse(LocalDate from, LocalDate to, String zone, List<ForecastItem> items,
            List<ForecastDay> days) {
    }

    @Transactional(readOnly = true)
    public ForecastResponse forecast(LocalDate fromParam, LocalDate toParam, UUID siteId, UUID equipmentId) {
        ZoneId zone = organizationTime.zone();
        LocalDate today = organizationTime.today();
        LocalDate from = fromParam == null ? today : fromParam;
        LocalDate to = toParam == null ? from.plusMonths(3) : toParam;
        if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) > MAX_DAYS) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED,
                    "The forecast covers at most " + MAX_DAYS + " days, from <= to");
        }
        Instant now = clock.instant();

        List<PreventivePlan> plans = planRepository.findByActiveTrueOrderByNameAsc().stream()
                .filter(p -> equipmentId == null || p.getEquipmentId().equals(equipmentId)).toList();
        Map<UUID, EquipmentRef> equipment = queries.equipment(plans.stream().map(PreventivePlan::getEquipmentId)
                .distinct().toList());
        if (siteId != null) {
            plans = plans.stream().filter(p -> equipment.get(p.getEquipmentId()) != null
                    && siteId.equals(equipment.get(p.getEquipmentId()).siteId())).toList();
        }
        List<UUID> ids = plans.stream().map(PreventivePlan::getId).toList();
        Map<UUID, LastCompletion> completions = queries.lastCompletions(ids, zone);
        Map<UUID, WorkOrderRef> open = queries.openWorkOrders(ids);
        Map<UUID, MeterRef> meters = queries.meters(plans.stream().map(PreventivePlan::getMeterId)
                .filter(Objects::nonNull).distinct().toList());
        Map<UUID, MeterState> states = new HashMap<>();

        List<ForecastItem> items = new ArrayList<>();
        for (PreventivePlan plan : plans) {
            PreventiveSchedule.Rule rule = plan.rule();
            MeterRef meter = plan.getMeterId() == null ? null : meters.get(plan.getMeterId());
            MeterState state = !rule.trigger().usesMeter() || meter == null ? MeterState.NONE
                    : states.computeIfAbsent(meter.id(), k -> queries.meterState(meter, now));
            EquipmentRef eq = equipment.get(plan.getEquipmentId());
            WorkOrderRef workOrder = open.get(plan.getId());

            LocalDate calendarNext;
            BigDecimal meterNext;
            if (workOrder != null) {
                // L'OT ouvert est la prochaine occurrence ; les suivantes repartent de sa date.
                LocalDate date = workOrderDate(workOrder, zone, today);
                if (!date.isBefore(from) && !date.isAfter(to)) {
                    items.add(new ForecastItem(plan.getId(), plan.getName(), eq, date, null, date.isBefore(today)
                            || isLate(workOrder, now), plan.getEstimatedMinutes(), workOrder));
                }
                LocalDate base = date.isBefore(today) ? today : date;
                calendarNext = rule.trigger().usesCalendar() ? rule.intervalUnit().addTo(base, rule.intervalValue())
                        : null;
                meterNext = rule.trigger().usesMeter() && state.currentValue() != null
                        ? PreventiveSchedule.valueAt(base, today, state.currentValue(), state).add(rule.meterInterval())
                        : null;
            } else {
                PreventiveSchedule.Result result = PreventiveSchedule.compute(rule,
                        completions.getOrDefault(plan.getId(), LastCompletion.NONE), state, today);
                calendarNext = result.nextDueDate();
                meterNext = result.nextDueMeterValue();
            }
            for (Occurrence o : PreventiveSchedule.project(rule, calendarNext, meterNext, state, today, from, to)) {
                items.add(new ForecastItem(plan.getId(), plan.getName(), eq, o.date(), o.reason(), o.overdue(),
                        plan.getEstimatedMinutes(), null));
            }
        }
        items.sort(Comparator.comparing(ForecastItem::date).thenComparing(ForecastItem::planName));

        Map<LocalDate, long[]> perDay = new TreeMap<>();
        for (ForecastItem item : items) {
            long[] day = perDay.computeIfAbsent(item.date(), d -> new long[2]);
            day[0]++;
            day[1] += item.estimatedMinutes() == null ? 0 : item.estimatedMinutes();
        }
        List<ForecastDay> days = perDay.entrySet().stream()
                .map(e -> new ForecastDay(e.getKey(), (int) e.getValue()[0], e.getValue()[1])).toList();
        return new ForecastResponse(from, to, zone.getId(), items, days);
    }

    /** Date de l'OT ouvert : début prévu, sinon veille de l'échéance, sinon aujourd'hui. */
    private static LocalDate workOrderDate(WorkOrderRef wo, ZoneId zone, LocalDate today) {
        if (wo.plannedStart() != null) {
            return LocalDate.ofInstant(wo.plannedStart(), zone);
        }
        if (wo.dueAt() != null) {
            return LocalDate.ofInstant(wo.dueAt().minusSeconds(1), zone);
        }
        return today;
    }

    private static boolean isLate(WorkOrderRef wo, Instant now) {
        return wo.dueAt() != null && wo.dueAt().isBefore(now);
    }
}

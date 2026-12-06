package ma.emsi.tbiblmakina.telemetry;

import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.meter.MeterService;
import ma.emsi.tbiblmakina.meter.ReadingSource;
import ma.emsi.tbiblmakina.telemetry.MinuteAggregator.MinuteReading;
import ma.emsi.tbiblmakina.telemetry.MinuteAggregator.Sample;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Chaîne complète d'un message (ADR 0012) : transaction de traitement ({@link TelemetryIngestService}),
 * puis, après validation, agrégation à la minute et persistance des minutes closes, chacune dans
 * sa propre transaction (une minute refusée n'annule pas le message).
 */
@Slf4j
@Service
public class TelemetryPipeline {

    private final TelemetryIngestService ingestService;
    private final MeterService meterService;
    private final TelemetryProperties properties;
    private final Clock clock;
    private final TransactionTemplate newTransaction;
    private final MinuteAggregator aggregator = new MinuteAggregator();

    public TelemetryPipeline(TelemetryIngestService ingestService, MeterService meterService,
            TelemetryProperties properties, Clock clock, PlatformTransactionManager transactionManager) {
        this.ingestService = ingestService;
        this.meterService = meterService;
        this.properties = properties;
        this.clock = clock;
        this.newTransaction = new TransactionTemplate(transactionManager);
        this.newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public TelemetryIngestService.Result handle(String deviceKey, TelemetryMessage message) {
        TelemetryIngestService.Result result = ingestService.ingest(deviceKey, message);
        if (result.status() != TelemetryIngestService.Status.ACCEPTED) {
            log.debug("Telemetry from {} {}: {}", deviceKey, result.status(), result.reason());
        }
        for (Sample sample : result.samples()) {
            persist(aggregator.add(sample));
        }
        return result;
    }

    /** Ferme les minutes des compteurs qui se sont tus (balayage toutes les 30 s). */
    public int sweep() {
        List<MinuteReading> closed = aggregator.sweep(clock.instant(), properties.getSweepGrace());
        persist(closed);
        return closed.size();
    }

    /** Ferme toutes les minutes ouvertes (arrêt de l'API, tests). */
    public int flushAll() {
        List<MinuteReading> closed = aggregator.drain();
        persist(closed);
        return closed.size();
    }

    private void persist(List<MinuteReading> readings) {
        for (MinuteReading r : readings) {
            try {
                newTransaction.executeWithoutResult(status -> meterService.record(r.meterId(), null, r.value(),
                        r.maxValue(), r.readAt(), ReadingSource.IOT, null));
            } catch (ApiException e) {
                log.warn("Minute reading of meter {} at {} refused: {}", r.meterId(), r.minute(), e.getMessage());
            } catch (RuntimeException e) {
                log.warn("Minute reading of meter {} at {} not saved", r.meterId(), r.minute(), e);
            }
        }
    }
}

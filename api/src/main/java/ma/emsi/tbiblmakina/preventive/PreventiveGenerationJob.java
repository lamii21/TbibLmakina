package ma.emsi.tbiblmakina.preventive;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.FixedDelayTask;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.stereotype.Component;

/**
 * Tâche planifiée de génération des OT préventifs (EF-22) : toutes les 15 min par défaut
 * ({@code PREVENTIVE_GENERATION_INTERVAL}), 1 min en profil demo. Enregistrée par programme pour
 * accepter une durée « 15m » ; inactive si la planification est coupée ({@code app.scheduling.enabled}).
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.scheduling.enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(PreventiveProperties.class)
@RequiredArgsConstructor
public class PreventiveGenerationJob implements SchedulingConfigurer {

    private final PreventiveGenerator generator;
    private final PreventiveProperties properties;

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.addFixedDelayTask(new FixedDelayTask(this::run, properties.generationInterval(),
                properties.initialDelay()));
        log.info("Preventive generation scheduled every {}", properties.generationInterval());
    }

    void run() {
        try {
            generator.runAll();
        } catch (RuntimeException e) {
            log.error("Preventive generation run failed", e);
        }
    }
}

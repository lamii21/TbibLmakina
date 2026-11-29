package ma.emsi.tbiblmakina.health;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Clock;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
@Tag(name = "Health", description = "État de l'API")
public class HealthController {

    private final DatabaseHealthChecker databaseHealthChecker;
    private final Clock clock;
    private final String version;

    public HealthController(DatabaseHealthChecker databaseHealthChecker, Clock clock,
            @Value("${app.version:dev}") String version) {
        this.databaseHealthChecker = databaseHealthChecker;
        this.clock = clock;
        this.version = version;
    }

    @GetMapping
    @Operation(summary = "Vérifie que l'API et la base de données répondent")
    public ResponseEntity<HealthResponse> health() {
        boolean dbUp = databaseHealthChecker.isUp();
        HealthResponse body = new HealthResponse(
                dbUp ? "UP" : "DEGRADED",
                dbUp ? "UP" : "DOWN",
                version,
                Instant.now(clock));
        return ResponseEntity.status(dbUp ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE).body(body);
    }
}

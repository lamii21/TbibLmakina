package ma.emsi.tbiblmakina.health;

import java.time.Instant;

/** DTO renvoyé par GET /api/health. */
public record HealthResponse(String status, String database, String version, Instant timestamp) {
}

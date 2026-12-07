package ma.emsi.tbiblmakina.meter.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import ma.emsi.tbiblmakina.meter.MeterReading;
import ma.emsi.tbiblmakina.meter.ReadingSource;

public record MeterReadingResponse(
        UUID id,
        UUID meterId,
        BigDecimal value,
        Instant readAt,
        ReadingSource source,
        UUID recordedBy,
        Instant createdAt,
        /** Maximum de la minute (relevé IoT agrégé d'une jauge), nul sinon. */
        BigDecimal maxValue) {

    public static MeterReadingResponse from(MeterReading r) {
        return new MeterReadingResponse(r.getId(), r.getMeterId(), r.getValue(), r.getReadAt(), r.getSource(),
                r.getRecordedBy(), r.getCreatedAt(), r.getMaxValue());
    }
}

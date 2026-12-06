package ma.emsi.tbiblmakina.meter.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import ma.emsi.tbiblmakina.meter.Meter;
import ma.emsi.tbiblmakina.meter.MeterKind;

public record MeterResponse(
        UUID id,
        UUID equipmentId,
        String name,
        MeterKind kind,
        String unit,
        BigDecimal currentValue,
        Instant lastReadingAt,
        Long version,
        /** Mesure MQTT reliée (ADR 0012) et seuils d'alerte d'une jauge (ADR 0011). */
        String telemetryKey,
        BigDecimal alertLow,
        BigDecimal alertHigh) {

    public static MeterResponse from(Meter m) {
        return new MeterResponse(m.getId(), m.getEquipmentId(), m.getName(), m.getKind(), m.getUnit(),
                m.getCurrentValue(), m.getLastReadingAt(), m.getVersion(), m.getTelemetryKey(), m.getAlertLow(),
                m.getAlertHigh());
    }
}

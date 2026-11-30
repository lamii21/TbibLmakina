package ma.emsi.tbiblmakina.area.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import ma.emsi.tbiblmakina.area.Area;
import ma.emsi.tbiblmakina.area.AreaType;

public record AreaResponse(
        UUID id,
        Ref site,
        Ref parent,
        String code,
        String name,
        AreaType type,
        BigDecimal productionValuePerHour,
        Instant createdAt,
        Instant updatedAt,
        Long version) {

    public record Ref(UUID id, String code, String name) {
    }

    public static AreaResponse from(Area area) {
        Ref site = new Ref(area.getSite().getId(), area.getSite().getCode(), area.getSite().getName());
        Ref parent = area.getParent() == null ? null
                : new Ref(area.getParent().getId(), area.getParent().getCode(), area.getParent().getName());
        return new AreaResponse(area.getId(), site, parent, area.getCode(), area.getName(), area.getType(),
                area.getProductionValuePerHour(), area.getCreatedAt(), area.getUpdatedAt(), area.getVersion());
    }
}

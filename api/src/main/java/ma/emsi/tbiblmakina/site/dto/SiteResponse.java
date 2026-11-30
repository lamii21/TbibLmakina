package ma.emsi.tbiblmakina.site.dto;

import java.time.Instant;
import java.util.UUID;
import ma.emsi.tbiblmakina.site.Site;

public record SiteResponse(
        UUID id, String code, String name, String city, String address,
        Instant createdAt, Instant updatedAt, Long version) {

    public static SiteResponse from(Site site) {
        return new SiteResponse(site.getId(), site.getCode(), site.getName(), site.getCity(), site.getAddress(),
                site.getCreatedAt(), site.getUpdatedAt(), site.getVersion());
    }
}

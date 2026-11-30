package ma.emsi.tbiblmakina.site;

import java.time.Clock;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.area.AreaRepository;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.common.web.Pagination;
import ma.emsi.tbiblmakina.site.dto.SiteRequest;
import ma.emsi.tbiblmakina.site.dto.SiteResponse;
import ma.emsi.tbiblmakina.user.UserRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SiteService {

    private static final Set<String> SORTABLE = Set.of("code", "name", "city", "createdAt");
    private static final Sort DEFAULT_SORT = Sort.by("name");

    private final SiteRepository siteRepository;
    private final AreaRepository areaRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<SiteResponse> search(String q, Pageable pageable) {
        Pageable page = Pagination.sanitize(pageable, SORTABLE, DEFAULT_SORT);
        return PageResponse.from(siteRepository.search(blankToNull(q), page), SiteResponse::from);
    }

    @Transactional(readOnly = true)
    public SiteResponse get(UUID id) {
        return SiteResponse.from(find(id));
    }

    @Transactional
    public SiteResponse create(SiteRequest request) {
        String code = normalizeCode(request.code());
        if (siteRepository.existsByCodeIgnoreCase(code)) {
            throw ApiException.conflict(ErrorCodes.CODE_ALREADY_USED, "Site code already used: " + code);
        }
        Site site = new Site(code, request.name().trim(), blankToNull(request.city()), blankToNull(request.address()));
        if (request.id() != null) {
            site.assignId(request.id());
        }
        Site saved = siteRepository.saveAndFlush(site);
        auditService.record("Site", saved.getId(), AuditAction.CREATE, Map.of("code", code));
        return SiteResponse.from(saved);
    }

    @Transactional
    public SiteResponse update(UUID id, SiteRequest request) {
        Site site = find(id);
        if (request.version() == null) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "version is required for an update");
        }
        ApiException.checkVersion(request.version(), site.getVersion());
        String code = normalizeCode(request.code());
        if (siteRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw ApiException.conflict(ErrorCodes.CODE_ALREADY_USED, "Site code already used: " + code);
        }
        site.setCode(code);
        site.setName(request.name().trim());
        site.setCity(blankToNull(request.city()));
        site.setAddress(blankToNull(request.address()));
        siteRepository.flush();
        auditService.record("Site", id, AuditAction.UPDATE, Map.of("code", code));
        return SiteResponse.from(site);
    }

    @Transactional
    public void delete(UUID id) {
        Site site = find(id);
        if (areaRepository.existsBySiteId(id) || userRepository.existsBySiteId(id)) {
            throw ApiException.conflict(ErrorCodes.RESOURCE_IN_USE,
                    "The site still has workshops/lines or users attached");
        }
        site.markDeleted(clock.instant());
        auditService.record("Site", id, AuditAction.DELETE, Map.of("code", site.getCode()));
    }

    private Site find(UUID id) {
        return siteRepository.findById(id).orElseThrow(() -> ApiException.notFound("Site", id));
    }

    private static String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

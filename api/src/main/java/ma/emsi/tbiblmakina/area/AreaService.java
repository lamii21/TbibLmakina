package ma.emsi.tbiblmakina.area;

import java.time.Clock;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.area.dto.AreaRequest;
import ma.emsi.tbiblmakina.area.dto.AreaResponse;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.common.web.Pagination;
import ma.emsi.tbiblmakina.site.Site;
import ma.emsi.tbiblmakina.site.SiteRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ateliers et lignes. Hiérarchie sur deux niveaux : un atelier n'a pas de parent ;
 * une ligne peut appartenir à un atelier du même site.
 */
@Service
@RequiredArgsConstructor
public class AreaService {

    private static final Set<String> SORTABLE = Set.of("code", "name", "type", "createdAt");
    private static final Sort DEFAULT_SORT = Sort.by("code");

    private final AreaRepository areaRepository;
    private final SiteRepository siteRepository;
    private final AuditService auditService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<AreaResponse> search(UUID siteId, AreaType type, UUID parentId, String q, Pageable pageable) {
        Pageable page = Pagination.sanitize(pageable, SORTABLE, DEFAULT_SORT);
        return PageResponse.from(areaRepository.search(siteId, type, parentId, blankToNull(q), page),
                AreaResponse::from);
    }

    @Transactional(readOnly = true)
    public AreaResponse get(UUID id) {
        return AreaResponse.from(find(id));
    }

    @Transactional
    public AreaResponse create(AreaRequest request) {
        Site site = findSite(request.siteId());
        String code = normalizeCode(request.code());
        if (areaRepository.existsBySiteIdAndCodeIgnoreCase(site.getId(), code)) {
            throw ApiException.conflict(ErrorCodes.CODE_ALREADY_USED, "Code already used on this site: " + code);
        }
        Area parent = resolveParent(request, site, null);
        Area area = new Area(site, parent, code, request.name().trim(), request.type(),
                request.productionValuePerHour());
        if (request.id() != null) {
            area.assignId(request.id());
        }
        Area saved = areaRepository.saveAndFlush(area);
        auditService.record("Area", saved.getId(), AuditAction.CREATE, Map.of("code", code, "siteId", site.getId()));
        return AreaResponse.from(saved);
    }

    @Transactional
    public AreaResponse update(UUID id, AreaRequest request) {
        Area area = find(id);
        if (request.version() == null) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "version is required for an update");
        }
        ApiException.checkVersion(request.version(), area.getVersion());
        Site site = findSite(request.siteId());
        String code = normalizeCode(request.code());
        if (areaRepository.existsBySiteIdAndCodeIgnoreCaseAndIdNot(site.getId(), code, id)) {
            throw ApiException.conflict(ErrorCodes.CODE_ALREADY_USED, "Code already used on this site: " + code);
        }
        boolean hasChildren = areaRepository.existsByParentId(id);
        if (hasChildren && (request.type() != AreaType.WORKSHOP || !site.getId().equals(area.getSite().getId()))) {
            throw ApiException.conflict(ErrorCodes.INVALID_HIERARCHY,
                    "A workshop that contains lines cannot change type or site");
        }
        area.setSite(site);
        area.setParent(resolveParent(request, site, id));
        area.setCode(code);
        area.setName(request.name().trim());
        area.setType(request.type());
        area.setProductionValuePerHour(request.productionValuePerHour());
        areaRepository.flush();
        auditService.record("Area", id, AuditAction.UPDATE, Map.of("code", code));
        return AreaResponse.from(area);
    }

    @Transactional
    public void delete(UUID id) {
        Area area = find(id);
        if (areaRepository.existsByParentId(id) || areaRepository.hasEquipment(id)) {
            throw ApiException.conflict(ErrorCodes.RESOURCE_IN_USE,
                    "The workshop/line still contains lines or equipment");
        }
        area.markDeleted(clock.instant());
        auditService.record("Area", id, AuditAction.DELETE, Map.of("code", area.getCode()));
    }

    private Area resolveParent(AreaRequest request, Site site, UUID selfId) {
        if (request.parentId() == null) {
            return null;
        }
        if (request.type() != AreaType.LINE) {
            throw ApiException.badRequest(ErrorCodes.INVALID_HIERARCHY, "Only a line can belong to a workshop");
        }
        if (request.parentId().equals(selfId)) {
            throw ApiException.badRequest(ErrorCodes.INVALID_HIERARCHY, "An area cannot be its own parent");
        }
        Area parent = find(request.parentId());
        if (parent.getType() != AreaType.WORKSHOP || !parent.getSite().getId().equals(site.getId())) {
            throw ApiException.badRequest(ErrorCodes.INVALID_HIERARCHY,
                    "The parent must be a workshop of the same site");
        }
        return parent;
    }

    private Area find(UUID id) {
        return areaRepository.findById(id).orElseThrow(() -> ApiException.notFound("Area", id));
    }

    private Site findSite(UUID id) {
        return siteRepository.findById(id).orElseThrow(() -> ApiException.notFound("Site", id));
    }

    private static String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

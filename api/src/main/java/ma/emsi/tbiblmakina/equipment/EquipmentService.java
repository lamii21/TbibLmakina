package ma.emsi.tbiblmakina.equipment;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.area.Area;
import ma.emsi.tbiblmakina.area.AreaRepository;
import ma.emsi.tbiblmakina.area.AreaType;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.common.web.Pagination;
import ma.emsi.tbiblmakina.equipment.EquipmentSpecifications.Filter;
import ma.emsi.tbiblmakina.equipment.dto.EquipmentRequest;
import ma.emsi.tbiblmakina.equipment.dto.EquipmentResponse;
import ma.emsi.tbiblmakina.equipment.dto.EquipmentTreeNode;
import ma.emsi.tbiblmakina.equipment.dto.EquipmentTreeNode.NodeType;
import ma.emsi.tbiblmakina.equipment.qr.QrCodeService;
import ma.emsi.tbiblmakina.site.Site;
import ma.emsi.tbiblmakina.site.SiteRepository;
import ma.emsi.tbiblmakina.supplier.Supplier;
import ma.emsi.tbiblmakina.supplier.SupplierRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Équipements : CRUD, recherche, arborescence (EF-01, EF-02, EF-07). */
@Service
@RequiredArgsConstructor
public class EquipmentService {

    private static final Set<String> SORTABLE = Set.of("code", "name", "criticality", "status", "family", "createdAt");
    private static final Sort DEFAULT_SORT = Sort.by("code");
    private static final Comparator<EquipmentTreeNode> BY_CODE =
            Comparator.comparing(EquipmentTreeNode::code, String.CASE_INSENSITIVE_ORDER);

    private final EquipmentRepository equipmentRepository;
    private final AreaRepository areaRepository;
    private final SiteRepository siteRepository;
    private final SupplierRepository supplierRepository;
    private final QrCodeService qrCodeService;
    private final AuditService auditService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<EquipmentResponse> search(UUID siteId, UUID areaId, Criticality criticality,
            EquipmentStatus status, EquipmentFamily family, UUID parentId, String q, Pageable pageable) {
        Pageable page = Pagination.sanitize(pageable, SORTABLE, DEFAULT_SORT);
        Filter filter = new Filter(siteId, areaId, criticality, status, family, parentId, q);
        return PageResponse.from(equipmentRepository.findAll(EquipmentSpecifications.matches(filter), page),
                this::toResponse);
    }

    @Transactional(readOnly = true)
    public EquipmentResponse get(UUID id) {
        return toResponse(find(id));
    }

    /** Résolution d'un scan de QR code (portail opérateur, application mobile). */
    @Transactional(readOnly = true)
    public EquipmentResponse getByQrToken(String token) {
        return equipmentRepository.findByQrToken(token).map(this::toResponse)
                .orElseThrow(() -> ApiException.notFound("Equipment", "qr:" + token));
    }

    /**
     * Arbre site > atelier > ligne > machine > sous-ensembles, construit en mémoire à partir de
     * trois requêtes plates (pas de N+1). Profondeur illimitée.
     */
    @Transactional(readOnly = true)
    public List<EquipmentTreeNode> tree(UUID siteId) {
        List<Site> sites = siteId == null ? siteRepository.findAll()
                : siteRepository.findById(siteId).map(List::of).orElseThrow(() -> ApiException.notFound("Site", siteId));
        Map<UUID, EquipmentTreeNode> siteNodes = new LinkedHashMap<>();
        sites.forEach(s -> siteNodes.put(s.getId(), EquipmentTreeNode.of(s.getId(), NodeType.SITE, s.getCode(),
                s.getName(), null, null)));

        List<Area> areas = areaRepository.findAll().stream()
                .filter(a -> siteNodes.containsKey(a.getSite().getId())).toList();
        Map<UUID, EquipmentTreeNode> areaNodes = new HashMap<>();
        areas.forEach(a -> areaNodes.put(a.getId(), EquipmentTreeNode.of(a.getId(),
                a.getType() == AreaType.LINE ? NodeType.LINE : NodeType.WORKSHOP, a.getCode(), a.getName(), null, null)));
        for (Area a : areas) {
            EquipmentTreeNode parent = a.getParent() != null ? areaNodes.get(a.getParent().getId()) : null;
            (parent != null ? parent : siteNodes.get(a.getSite().getId())).children().add(areaNodes.get(a.getId()));
        }

        List<Equipment> equipment = equipmentRepository.findForTree(siteId);
        Map<UUID, EquipmentTreeNode> equipmentNodes = new HashMap<>();
        equipment.forEach(e -> equipmentNodes.put(e.getId(), EquipmentTreeNode.of(e.getId(), NodeType.EQUIPMENT,
                e.getCode(), e.getName(), e.getStatus(), e.getCriticality())));
        for (Equipment e : equipment) {
            EquipmentTreeNode parent = e.getParent() != null ? equipmentNodes.get(e.getParent().getId()) : null;
            if (parent == null) {
                parent = areaNodes.get(e.getArea().getId());
            }
            if (parent != null) {
                parent.children().add(equipmentNodes.get(e.getId()));
            }
        }
        List<EquipmentTreeNode> roots = new ArrayList<>(siteNodes.values());
        roots.sort(BY_CODE);
        roots.forEach(EquipmentService::sortRecursively);
        return roots;
    }

    @Transactional
    public EquipmentResponse create(EquipmentRequest request) {
        String code = normalizeCode(request.code());
        if (equipmentRepository.existsByCodeIgnoreCase(code)) {
            throw ApiException.conflict(ErrorCodes.CODE_ALREADY_USED, "Equipment code already used: " + code);
        }
        Area area = findArea(request.areaId());
        Equipment equipment = new Equipment(area, code, request.name().trim(), request.family(), QrTokens.generate());
        if (request.id() != null) {
            if (equipmentRepository.existsById(request.id())) {
                throw ApiException.conflict(ErrorCodes.DATA_INTEGRITY_VIOLATION, "Equipment id already used");
            }
            equipment.assignId(request.id());
        }
        equipment.setParent(resolveParent(request.parentId(), area, request.id()));
        apply(equipment, request);
        Equipment saved = equipmentRepository.saveAndFlush(equipment);
        auditService.record("Equipment", saved.getId(), AuditAction.CREATE, Map.of("code", code));
        return toResponse(saved);
    }

    @Transactional
    public EquipmentResponse update(UUID id, EquipmentRequest request) {
        Equipment equipment = find(id);
        if (request.version() == null) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "version is required for an update");
        }
        ApiException.checkVersion(request.version(), equipment.getVersion());
        String code = normalizeCode(request.code());
        if (equipmentRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw ApiException.conflict(ErrorCodes.CODE_ALREADY_USED, "Equipment code already used: " + code);
        }
        Area area = findArea(request.areaId());
        Equipment parent = resolveParent(request.parentId(), area, id);
        boolean areaChanged = !area.getId().equals(equipment.getArea().getId());
        EquipmentStatus previousStatus = equipment.getStatus();

        equipment.setCode(code);
        equipment.setName(request.name().trim());
        equipment.setFamily(request.family());
        equipment.setArea(area);
        equipment.setParent(parent);
        apply(equipment, request);
        equipmentRepository.flush();

        Map<String, Object> changes = new HashMap<>();
        changes.put("code", code);
        if (areaChanged) {
            // Les sous-ensembles suivent leur machine (même zone que le parent).
            List<UUID> descendants = equipmentRepository.findDescendantIds(id);
            if (!descendants.isEmpty()) {
                equipmentRepository.moveToArea(descendants, area.getId(), clock.instant());
            }
            changes.put("areaId", area.getId());
            changes.put("movedSubAssemblies", descendants.size());
        }
        if (previousStatus != request.status()) {
            changes.put("status", request.status());
            auditService.record("Equipment", id, AuditAction.STATUS_CHANGE,
                    Map.of("from", previousStatus, "to", request.status()));
        }
        auditService.record("Equipment", id, AuditAction.UPDATE, changes);
        return toResponse(find(id));
    }

    /**
     * Suppression logique. Refusée si l'équipement a des sous-ensembles actifs ou un historique
     * de maintenance (DI, OT, plans préventifs) ; ses compteurs et documents sont supprimés avec lui.
     */
    @Transactional
    public void delete(UUID id) {
        Equipment equipment = find(id);
        if (equipmentRepository.existsByParentId(id)) {
            throw ApiException.conflict(ErrorCodes.RESOURCE_IN_USE, "The equipment still has sub-assemblies");
        }
        if (equipmentRepository.hasMaintenanceRecords(id)) {
            throw ApiException.conflict(ErrorCodes.RESOURCE_IN_USE,
                    "The equipment has work requests, work orders or preventive plans");
        }
        Instant now = clock.instant();
        equipment.markDeleted(now);
        equipmentRepository.flush();
        equipmentRepository.softDeleteMeters(id, now);
        equipmentRepository.softDeleteDocuments(id, now);
        auditService.record("Equipment", id, AuditAction.DELETE, Map.of("code", equipment.getCode()));
    }

    Equipment find(UUID id) {
        return equipmentRepository.findWithDetailsById(id).orElseThrow(() -> ApiException.notFound("Equipment", id));
    }

    /** Équipements par identifiants (flux de synchronisation du mobile, ADR 0015). */
    @Transactional(readOnly = true)
    public List<EquipmentResponse> responses(java.util.Collection<UUID> ids) {
        return ids.isEmpty() ? List.of() : equipmentRepository.findAllById(ids).stream().map(this::toResponse).toList();
    }

    EquipmentResponse toResponse(Equipment equipment) {
        return EquipmentResponse.from(equipment, qrCodeService.urlFor(equipment.getQrToken()));
    }

    private void apply(Equipment equipment, EquipmentRequest request) {
        equipment.setBrand(blankToNull(request.brand()));
        equipment.setModel(blankToNull(request.model()));
        equipment.setSerialNumber(blankToNull(request.serialNumber()));
        equipment.setCommissioningDate(request.commissioningDate());
        equipment.setCriticality(request.criticality());
        equipment.setStatus(request.status());
        equipment.setProductionValuePerHour(request.productionValuePerHour());
        equipment.setWarrantyEndDate(request.warrantyEndDate());
        equipment.setSupplier(request.supplierId() == null ? null : findSupplier(request.supplierId()));
    }

    /**
     * Règles de l'arborescence : le parent existe, il est dans la même zone, et il n'est ni
     * l'équipement lui-même ni l'un de ses descendants (pas de cycle).
     */
    private Equipment resolveParent(UUID parentId, Area area, UUID selfId) {
        if (parentId == null) {
            return null;
        }
        if (parentId.equals(selfId)) {
            throw ApiException.badRequest(ErrorCodes.INVALID_HIERARCHY, "An equipment cannot be its own parent");
        }
        Equipment parent = equipmentRepository.findById(parentId)
                .orElseThrow(() -> ApiException.badRequest(ErrorCodes.INVALID_HIERARCHY,
                        "Parent equipment not found: " + parentId));
        if (!parent.getArea().getId().equals(area.getId())) {
            throw ApiException.badRequest(ErrorCodes.INVALID_HIERARCHY,
                    "A sub-assembly must be in the same workshop/line as its parent");
        }
        if (selfId != null) {
            Set<UUID> visited = new HashSet<>();
            for (Equipment cursor = parent; cursor != null; cursor = cursor.getParent()) {
                if (cursor.getId().equals(selfId) || !visited.add(cursor.getId())) {
                    throw ApiException.badRequest(ErrorCodes.INVALID_HIERARCHY,
                            "The parent cannot be one of the equipment's own sub-assemblies");
                }
            }
        }
        return parent;
    }

    private Area findArea(UUID areaId) {
        return areaRepository.findById(areaId)
                .orElseThrow(() -> ApiException.badRequest(ErrorCodes.INVALID_HIERARCHY, "Area not found: " + areaId));
    }

    private Supplier findSupplier(UUID supplierId) {
        return supplierRepository.findById(supplierId)
                .orElseThrow(() -> ApiException.badRequest(ErrorCodes.VALIDATION_FAILED,
                        "Supplier not found: " + supplierId));
    }

    private static void sortRecursively(EquipmentTreeNode node) {
        node.children().sort(BY_CODE);
        node.children().forEach(EquipmentService::sortRecursively);
    }

    private static String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

package ma.emsi.tbiblmakina.stock;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.attachment.Attachment;
import ma.emsi.tbiblmakina.attachment.AttachmentRepository;
import ma.emsi.tbiblmakina.attachment.AttachmentUploadService;
import ma.emsi.tbiblmakina.attachment.AttachmentUploadService.SignedUrl;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.common.web.Pagination;
import ma.emsi.tbiblmakina.equipment.Criticality;
import ma.emsi.tbiblmakina.equipment.EquipmentRepository;
import ma.emsi.tbiblmakina.stock.PartDtos.CompatibleEquipment;
import ma.emsi.tbiblmakina.stock.PartDtos.EquipmentPartResponse;
import ma.emsi.tbiblmakina.stock.PartDtos.OpenPurchaseRequestRef;
import ma.emsi.tbiblmakina.stock.PartDtos.PartRequest;
import ma.emsi.tbiblmakina.stock.PartDtos.PartResponse;
import ma.emsi.tbiblmakina.stock.PartDtos.PartSupplierRequest;
import ma.emsi.tbiblmakina.stock.PartDtos.PartSupplierResponse;
import ma.emsi.tbiblmakina.stock.PartDtos.Ref;
import ma.emsi.tbiblmakina.supplier.Supplier;
import ma.emsi.tbiblmakina.supplier.SupplierRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Catalogue de pièces (EF-30) : fiche, fournisseurs avec prix et délai, équipements compatibles,
 * photo. Les quantités et le PMP sont en lecture seule ici (voir {@link StockLedger}).
 */
@Service
@RequiredArgsConstructor
public class PartService {

    static final Set<String> SORTABLE = Set.of("reference", "name", "category", "warehouse", "quantityOnHand",
            "averageUnitCost", "criticality", "abcClass", "createdAt");
    private static final Sort DEFAULT_SORT = Sort.by("reference");

    private final PartRepository partRepository;
    private final EquipmentPartRepository equipmentPartRepository;
    private final EquipmentRepository equipmentRepository;
    private final SupplierRepository supplierRepository;
    private final AttachmentRepository attachmentRepository;
    private final AttachmentUploadService attachmentUploadService;
    private final AuditService auditService;
    private final NamedParameterJdbcTemplate jdbc;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<PartResponse> search(PartSpecifications.Filter filter, Pageable pageable) {
        Pageable page = Pagination.sanitize(pageable, SORTABLE, DEFAULT_SORT);
        Page<Part> parts = partRepository.findAll(PartSpecifications.matches(filter), page);
        Map<UUID, OpenPurchaseRequestRef> open = openPurchaseRequests(parts.map(Part::getId).getContent());
        Map<UUID, String> suppliers = supplierNames(parts.getContent());
        return PageResponse.from(parts, p -> toResponse(p, open.get(p.getId()), suppliers));
    }

    @Transactional(readOnly = true)
    public List<String> warehouses() {
        return partRepository.findWarehouses();
    }

    @Transactional(readOnly = true)
    public PartResponse get(UUID id) {
        return toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public PartResponse getByReference(String reference) {
        return toResponse(partRepository.findByReferenceIgnoreCase(reference.trim())
                .orElseThrow(() -> ApiException.notFound("Part", reference)));
    }

    @Transactional
    public PartResponse create(PartRequest request) {
        String reference = request.reference().trim();
        if (partRepository.existsByReferenceIgnoreCase(reference)) {
            throw ApiException.conflict(ErrorCodes.CODE_ALREADY_USED, "Part reference already used: " + reference);
        }
        Part part = new Part(reference, request.name().trim(), request.category(), request.unit().trim());
        if (request.id() != null) {
            if (partRepository.existsById(request.id())) {
                throw ApiException.conflict(ErrorCodes.DATA_INTEGRITY_VIOLATION, "Part id already used");
            }
            part.assignId(request.id());
        }
        apply(part, request);
        Part saved = partRepository.saveAndFlush(part);
        auditService.record("Part", saved.getId(), AuditAction.CREATE, Map.of("reference", reference));
        return toResponse(saved);
    }

    @Transactional
    public PartResponse update(UUID id, PartRequest request) {
        Part part = find(id);
        if (request.version() == null) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "version is required for an update");
        }
        ApiException.checkVersion(request.version(), part.getVersion());
        String reference = request.reference().trim();
        if (partRepository.existsByReferenceIgnoreCaseAndIdNot(reference, id)) {
            throw ApiException.conflict(ErrorCodes.CODE_ALREADY_USED, "Part reference already used: " + reference);
        }
        part.setReference(reference);
        part.setName(request.name().trim());
        part.setCategory(request.category());
        part.setUnit(request.unit().trim());
        apply(part, request);
        partRepository.flush();
        auditService.record("Part", id, AuditAction.UPDATE, auditMap(part));
        return toResponse(part);
    }

    /** Suppression logique, refusée tant qu'il reste du stock, une réservation ou une demande d'achat ouverte. */
    @Transactional
    public void delete(UUID id) {
        Part part = partRepository.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Part", id));
        if (part.getQuantityOnHand().signum() != 0 || part.getQuantityReserved().signum() != 0
                || !openPurchaseRequests(List.of(id)).isEmpty()) {
            throw ApiException.conflict(ErrorCodes.RESOURCE_IN_USE,
                    "The part still has stock, reservations or an open purchase request");
        }
        part.markDeleted(clock.instant());
        auditService.record("Part", id, AuditAction.DELETE, Map.of("reference", part.getReference()));
    }

    // ---- Fournisseurs de la pièce ----

    @Transactional(readOnly = true)
    public List<PartSupplierResponse> suppliers(UUID partId) {
        Part part = find(partId);
        return jdbc.query("""
                SELECT s.id, s.name, ps.supplier_reference, ps.unit_price,
                       COALESCE(ps.lead_time_days, s.lead_time_days) AS lead_time_days
                FROM part_suppliers ps JOIN suppliers s ON s.id = ps.supplier_id
                WHERE ps.part_id = :partId AND s.deleted_at IS NULL
                ORDER BY s.name
                """, new MapSqlParameterSource("partId", partId), (rs, i) -> {
                    UUID supplierId = rs.getObject("id", UUID.class);
                    Integer lead = (Integer) rs.getObject("lead_time_days");
                    return new PartSupplierResponse(supplierId, rs.getString("name"),
                            rs.getString("supplier_reference"), rs.getBigDecimal("unit_price"), lead,
                            supplierId.equals(part.getPreferredSupplierId()));
                });
    }

    @Transactional
    public List<PartSupplierResponse> putSupplier(UUID partId, UUID supplierId, PartSupplierRequest request) {
        find(partId);
        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> ApiException.notFound("Supplier", supplierId));
        jdbc.update("""
                INSERT INTO part_suppliers (part_id, supplier_id, supplier_reference, unit_price, lead_time_days)
                VALUES (:partId, :supplierId, :reference, :price, :lead)
                ON CONFLICT (part_id, supplier_id) DO UPDATE SET supplier_reference = EXCLUDED.supplier_reference,
                    unit_price = EXCLUDED.unit_price, lead_time_days = EXCLUDED.lead_time_days
                """, new MapSqlParameterSource().addValue("partId", partId).addValue("supplierId", supplierId)
                .addValue("reference", blankToNull(request.supplierReference()))
                .addValue("price", request.unitPrice()).addValue("lead", request.leadTimeDays()));
        Map<String, Object> details = new HashMap<>();
        details.put("supplier", supplier.getName());
        details.put("unitPrice", request.unitPrice());
        details.put("leadTimeDays", request.leadTimeDays());
        auditService.record("Part", partId, AuditAction.UPDATE, details);
        return suppliers(partId);
    }

    @Transactional
    public void removeSupplier(UUID partId, UUID supplierId) {
        Part part = find(partId);
        if (supplierId.equals(part.getPreferredSupplierId())) {
            throw ApiException.conflict(ErrorCodes.RESOURCE_IN_USE, "Choose another preferred supplier first");
        }
        jdbc.update("DELETE FROM part_suppliers WHERE part_id = :partId AND supplier_id = :supplierId",
                new MapSqlParameterSource().addValue("partId", partId).addValue("supplierId", supplierId));
        auditService.record("Part", partId, AuditAction.UPDATE, Map.of("removedSupplierId", supplierId));
    }

    // ---- Équipements compatibles ----

    /** OT ouverts qui réservent la pièce, les plus proches d'abord. */
    @Transactional(readOnly = true)
    public List<PartDtos.PartReservation> reservations(UUID partId) {
        find(partId);
        return jdbc.query("""
                SELECT wo.id, wo.number, wo.status, wo.title, wo.planned_start, e.code, e.name, l.quantity_reserved
                FROM work_order_parts l
                JOIN work_orders wo ON wo.id = l.work_order_id
                JOIN equipment e ON e.id = wo.equipment_id
                WHERE l.part_id = :part AND l.deleted_at IS NULL AND l.quantity_reserved > 0
                  AND wo.deleted_at IS NULL AND wo.status NOT IN ('CLOSED', 'CANCELLED')
                ORDER BY wo.planned_start NULLS LAST, wo.number
                """, new org.springframework.jdbc.core.namedparam.MapSqlParameterSource("part", partId),
                (rs, i) -> new PartDtos.PartReservation(rs.getObject("id", UUID.class), rs.getString("number"),
                        rs.getString("status"), rs.getString("title"),
                        rs.getTimestamp("planned_start") == null ? null : rs.getTimestamp("planned_start").toInstant(),
                        rs.getString("code"), rs.getString("name"), rs.getBigDecimal("quantity_reserved")));
    }

    @Transactional(readOnly = true)
    public List<CompatibleEquipment> equipment(UUID partId) {
        find(partId);
        return jdbc.query("""
                SELECT e.id, e.code, e.name, e.family FROM equipment_parts ep JOIN equipment e ON e.id = ep.equipment_id
                WHERE ep.part_id = :partId AND e.deleted_at IS NULL ORDER BY e.code
                """, new MapSqlParameterSource("partId", partId), (rs, i) -> new CompatibleEquipment(
                        rs.getObject("id", UUID.class), rs.getString("code"), rs.getString("name"),
                        rs.getString("family")));
    }

    @Transactional
    public List<CompatibleEquipment> addEquipment(UUID partId, UUID equipmentId) {
        find(partId);
        if (!equipmentRepository.existsById(equipmentId)) {
            throw ApiException.notFound("Equipment", equipmentId);
        }
        EquipmentPart.Key key = new EquipmentPart.Key(equipmentId, partId);
        if (!equipmentPartRepository.existsById(key)) {
            equipmentPartRepository.saveAndFlush(new EquipmentPart(equipmentId, partId));
            auditService.record("Part", partId, AuditAction.UPDATE, Map.of("compatibleEquipmentId", equipmentId));
        }
        return equipment(partId);
    }

    @Transactional
    public void removeEquipment(UUID partId, UUID equipmentId) {
        find(partId);
        equipmentPartRepository.deleteById(new EquipmentPart.Key(equipmentId, partId));
        auditService.record("Part", partId, AuditAction.UPDATE, Map.of("removedEquipmentId", equipmentId));
    }

    /** Pièces compatibles avec un équipement (onglet de la fiche équipement). */
    @Transactional(readOnly = true)
    public List<EquipmentPartResponse> partsOfEquipment(UUID equipmentId) {
        if (!equipmentRepository.existsById(equipmentId)) {
            throw ApiException.notFound("Equipment", equipmentId);
        }
        return jdbc.query("""
                SELECT p.id, p.reference, p.name, p.category, p.unit, p.quantity_on_hand, p.quantity_reserved, p.min_stock
                FROM equipment_parts ep JOIN parts p ON p.id = ep.part_id
                WHERE ep.equipment_id = :equipmentId AND p.deleted_at IS NULL ORDER BY p.reference
                """, new MapSqlParameterSource("equipmentId", equipmentId), (rs, i) -> {
                    BigDecimal available = rs.getBigDecimal("quantity_on_hand").subtract(rs.getBigDecimal("quantity_reserved"));
                    BigDecimal min = rs.getBigDecimal("min_stock");
                    return new EquipmentPartResponse(rs.getObject("id", UUID.class), rs.getString("reference"),
                            rs.getString("name"), PartCategory.valueOf(rs.getString("category")), rs.getString("unit"),
                            available, min.signum() > 0 && available.compareTo(min) < 0);
                });
    }

    // ---- Photo ----

    @Transactional
    public PartResponse uploadPhoto(UUID partId, MultipartFile file) {
        Part part = find(partId);
        Attachment attachment = attachmentUploadService.storeForPart(partId, file);
        part.setPhotoAttachmentId(attachment.getId());
        partRepository.flush();
        auditService.record("Part", partId, AuditAction.UPDATE, Map.of("photoAttachmentId", attachment.getId()));
        return toResponse(part);
    }

    @Transactional(readOnly = true)
    public SignedUrl photoUrl(UUID partId) {
        Part part = find(partId);
        Attachment attachment = part.getPhotoAttachmentId() == null ? null
                : attachmentRepository.findById(part.getPhotoAttachmentId()).orElse(null);
        if (attachment == null) {
            throw ApiException.notFound("PartPhoto", partId);
        }
        return attachmentUploadService.signedUrl(attachment);
    }

    // ---- Lecture commune ----

    Part find(UUID id) {
        return partRepository.findById(id).orElseThrow(() -> ApiException.notFound("Part", id));
    }

    PartResponse toResponse(Part part) {
        return toResponse(part, openPurchaseRequests(List.of(part.getId())).get(part.getId()),
                supplierNames(List.of(part)));
    }

    private PartResponse toResponse(Part p, OpenPurchaseRequestRef open, Map<UUID, String> suppliers) {
        UUID supplierId = p.getPreferredSupplierId();
        return new PartResponse(p.getId(), p.getReference(), p.getName(), p.getDescription(), p.getCategory(),
                p.getUnit(), p.getWarehouse(), p.getAisle(), p.getBin(), p.getAverageUnitCost(), p.getMinStock(),
                p.getSafetyStock(), p.getReorderQuantity(), p.getQuantityOnHand(), p.getQuantityReserved(),
                p.getQuantityAvailable(), p.isBelowMinimum(),
                p.getQuantityOnHand().multiply(p.getAverageUnitCost()).setScale(2, RoundingMode.HALF_UP),
                p.getAbcClass(), p.getCriticality(),
                supplierId == null ? null : new Ref(supplierId, suppliers.get(supplierId)),
                p.getPhotoAttachmentId() != null, open, p.getCreatedAt(), p.getUpdatedAt(), p.getVersion());
    }

    private Map<UUID, OpenPurchaseRequestRef> openPurchaseRequests(Collection<UUID> partIds) {
        Map<UUID, OpenPurchaseRequestRef> result = new HashMap<>();
        if (partIds.isEmpty()) {
            return result;
        }
        jdbc.query("""
                SELECT id, number, status, part_id FROM purchase_requests
                WHERE part_id IN (:ids) AND status IN ('DRAFT', 'SENT') AND deleted_at IS NULL
                """, new MapSqlParameterSource("ids", partIds), rs -> {
                    result.put(rs.getObject("part_id", UUID.class), new OpenPurchaseRequestRef(
                            rs.getObject("id", UUID.class), rs.getString("number"), rs.getString("status")));
                });
        return result;
    }

    private Map<UUID, String> supplierNames(Collection<Part> parts) {
        Map<UUID, String> names = new HashMap<>();
        List<UUID> ids = parts.stream().map(Part::getPreferredSupplierId).filter(java.util.Objects::nonNull)
                .distinct().toList();
        if (!ids.isEmpty()) {
            supplierRepository.findAllById(ids).forEach(s -> names.put(s.getId(), s.getName()));
        }
        return names;
    }

    private void apply(Part part, PartRequest r) {
        part.setDescription(blankToNull(r.description()));
        part.setWarehouse(blankToNull(r.warehouse()));
        part.setAisle(blankToNull(r.aisle()));
        part.setBin(blankToNull(r.bin()));
        part.setMinStock(r.minStock());
        part.setSafetyStock(r.safetyStock());
        part.setReorderQuantity(r.reorderQuantity());
        part.setCriticality(r.criticality() == null ? Criticality.C : r.criticality());
        if (r.preferredSupplierId() != null && !supplierRepository.existsById(r.preferredSupplierId())) {
            throw ApiException.notFound("Supplier", r.preferredSupplierId());
        }
        part.setPreferredSupplierId(r.preferredSupplierId());
    }

    private static Map<String, Object> auditMap(Part p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("reference", p.getReference());
        m.put("minStock", p.getMinStock());
        m.put("safetyStock", p.getSafetyStock());
        m.put("preferredSupplierId", p.getPreferredSupplierId());
        return m;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}

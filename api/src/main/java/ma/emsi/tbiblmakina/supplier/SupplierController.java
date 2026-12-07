package ma.emsi.tbiblmakina.supplier;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.common.web.Pagination;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Fournisseurs : lecture pour la fiche équipement et le stock, création et modification par le
 * magasinier (STOCK_WRITE, « C L M » de la matrice §3.1 sur le stock).
 */
@RestController
@RequestMapping("/api/suppliers")
@RequiredArgsConstructor
@Tag(name = "Fournisseurs")
public class SupplierController {

    private static final Set<String> SORTABLE = Set.of("name", "createdAt", "leadTimeDays");

    private final SupplierRepository supplierRepository;
    private final AuditService auditService;

    public record SupplierResponse(UUID id, String name, String ice, String contactName, String phone,
            String email, String address, Integer leadTimeDays, Long version) {

        static SupplierResponse from(Supplier s) {
            return new SupplierResponse(s.getId(), s.getName(), s.getIce(), s.getContactName(), s.getPhone(),
                    s.getEmail(), s.getAddress(), s.getLeadTimeDays(), s.getVersion());
        }
    }

    /** Création (id facultatif) ou mise à jour complète (version obligatoire). */
    public record SupplierRequest(
            UUID id,
            @NotBlank @Size(max = 200) String name,
            @Pattern(regexp = "^\\d{15}$") String ice,
            @Size(max = 150) String contactName,
            @Size(max = 30) String phone,
            @Email @Size(max = 254) String email,
            @Size(max = 500) String address,
            @Min(0) Integer leadTimeDays,
            Long version) {
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('EQUIPMENT_READ', 'STOCK_READ')")
    @Operation(summary = "Liste paginée (tri : name, createdAt, leadTimeDays)")
    @Transactional(readOnly = true)
    public PageResponse<SupplierResponse> search(@RequestParam(required = false) String q,
            @ParameterObject Pageable pageable) {
        Pageable page = Pagination.sanitize(pageable, SORTABLE, Sort.by("name"));
        String text = q == null || q.isBlank() ? null : q.trim();
        return PageResponse.from(supplierRepository.search(text, page), SupplierResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('EQUIPMENT_READ', 'STOCK_READ')")
    @Transactional(readOnly = true)
    public SupplierResponse get(@PathVariable UUID id) {
        return SupplierResponse.from(find(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('STOCK_WRITE')")
    @Transactional
    public ResponseEntity<SupplierResponse> create(@Valid @RequestBody SupplierRequest request) {
        String name = request.name().trim();
        if (supplierRepository.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict(ErrorCodes.CODE_ALREADY_USED, "Supplier name already used: " + name);
        }
        Supplier supplier = new Supplier(name);
        if (request.id() != null) {
            if (supplierRepository.existsById(request.id())) {
                throw ApiException.conflict(ErrorCodes.DATA_INTEGRITY_VIOLATION, "Supplier id already used");
            }
            supplier.assignId(request.id());
        }
        apply(supplier, request);
        Supplier saved = supplierRepository.saveAndFlush(supplier);
        auditService.record("Supplier", saved.getId(), AuditAction.CREATE, Map.of("name", name));
        return ResponseEntity.created(URI.create("/api/suppliers/" + saved.getId())).body(SupplierResponse.from(saved));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('STOCK_WRITE')")
    @Transactional
    public SupplierResponse update(@PathVariable UUID id, @Valid @RequestBody SupplierRequest request) {
        Supplier supplier = find(id);
        if (request.version() == null) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "version is required for an update");
        }
        ApiException.checkVersion(request.version(), supplier.getVersion());
        String name = request.name().trim();
        if (supplierRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw ApiException.conflict(ErrorCodes.CODE_ALREADY_USED, "Supplier name already used: " + name);
        }
        supplier.setName(name);
        apply(supplier, request);
        supplierRepository.flush();
        auditService.record("Supplier", id, AuditAction.UPDATE, Map.of("name", name));
        return SupplierResponse.from(supplier);
    }

    private Supplier find(UUID id) {
        return supplierRepository.findById(id).orElseThrow(() -> ApiException.notFound("Supplier", id));
    }

    private static void apply(Supplier s, SupplierRequest r) {
        s.setIce(blankToNull(r.ice()));
        s.setContactName(blankToNull(r.contactName()));
        s.setPhone(blankToNull(r.phone()));
        s.setEmail(blankToNull(r.email()));
        s.setAddress(blankToNull(r.address()));
        s.setLeadTimeDays(r.leadTimeDays());
    }

    private static String blankToNull(String v) {
        return v == null || v.isBlank() ? null : v.trim();
    }
}

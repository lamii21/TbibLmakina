package ma.emsi.tbiblmakina.supplier;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.common.web.Pagination;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Fournisseurs, en lecture (listes déroulantes de la fiche équipement et, plus tard, du stock). */
@RestController
@RequestMapping("/api/suppliers")
@RequiredArgsConstructor
@Tag(name = "Fournisseurs")
public class SupplierController {

    private static final Set<String> SORTABLE = Set.of("name", "createdAt");

    private final SupplierRepository supplierRepository;

    public record SupplierResponse(UUID id, String name, String ice, String contactName, String phone,
            String email, Integer leadTimeDays) {

        static SupplierResponse from(Supplier s) {
            return new SupplierResponse(s.getId(), s.getName(), s.getIce(), s.getContactName(), s.getPhone(),
                    s.getEmail(), s.getLeadTimeDays());
        }
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('EQUIPMENT_READ', 'STOCK_READ')")
    @Operation(summary = "Liste paginée (tri : name, createdAt)")
    @Transactional(readOnly = true)
    public PageResponse<SupplierResponse> search(@RequestParam(required = false) String q,
            @ParameterObject Pageable pageable) {
        Pageable page = Pagination.sanitize(pageable, SORTABLE, Sort.by("name"));
        String text = q == null || q.isBlank() ? null : q.trim();
        return PageResponse.from(supplierRepository.search(text, page), SupplierResponse::from);
    }
}

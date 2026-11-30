package ma.emsi.tbiblmakina.area;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.area.dto.AreaRequest;
import ma.emsi.tbiblmakina.area.dto.AreaResponse;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Ateliers et lignes. Lecture : tout utilisateur authentifié.
 * Création / modification / suppression : ADMIN (REFERENTIAL_MANAGE), matrice §3.1.
 */
@RestController
@RequestMapping("/api/areas")
@RequiredArgsConstructor
@Tag(name = "Référentiel — ateliers et lignes")
public class AreaController {

    private final AreaService areaService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Liste paginée, filtrable par site, type et atelier parent (tri : code, name, type, createdAt)")
    public PageResponse<AreaResponse> search(
            @RequestParam(required = false) UUID siteId,
            @RequestParam(required = false) AreaType type,
            @RequestParam(required = false) UUID parentId,
            @RequestParam(required = false) String q,
            @ParameterObject Pageable pageable) {
        return areaService.search(siteId, type, parentId, q, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public AreaResponse get(@PathVariable UUID id) {
        return areaService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('REFERENTIAL_MANAGE')")
    public ResponseEntity<AreaResponse> create(@Valid @RequestBody AreaRequest request) {
        AreaResponse created = areaService.create(request);
        return ResponseEntity.created(URI.create("/api/areas/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('REFERENTIAL_MANAGE')")
    public AreaResponse update(@PathVariable UUID id, @Valid @RequestBody AreaRequest request) {
        return areaService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('REFERENTIAL_MANAGE')")
    @Operation(summary = "Suppression logique (refusée si des lignes ou équipements y sont rattachés)")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        areaService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

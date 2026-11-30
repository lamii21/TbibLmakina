package ma.emsi.tbiblmakina.site;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.site.dto.SiteRequest;
import ma.emsi.tbiblmakina.site.dto.SiteResponse;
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
 * Sites. Lecture : tout utilisateur authentifié (listes déroulantes des autres modules).
 * Création / modification / suppression : ADMIN (REFERENTIAL_MANAGE), matrice §3.1.
 */
@RestController
@RequestMapping("/api/sites")
@RequiredArgsConstructor
@Tag(name = "Référentiel — sites")
public class SiteController {

    private final SiteService siteService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Liste paginée (tri : code, name, city, createdAt)")
    public PageResponse<SiteResponse> search(@RequestParam(required = false) String q,
            @ParameterObject Pageable pageable) {
        return siteService.search(q, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public SiteResponse get(@PathVariable UUID id) {
        return siteService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('REFERENTIAL_MANAGE')")
    public ResponseEntity<SiteResponse> create(@Valid @RequestBody SiteRequest request) {
        SiteResponse created = siteService.create(request);
        return ResponseEntity.created(URI.create("/api/sites/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('REFERENTIAL_MANAGE')")
    public SiteResponse update(@PathVariable UUID id, @Valid @RequestBody SiteRequest request) {
        return siteService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('REFERENTIAL_MANAGE')")
    @Operation(summary = "Suppression logique (refusée si des ateliers/lignes ou utilisateurs y sont rattachés)")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        siteService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

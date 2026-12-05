package ma.emsi.tbiblmakina.failurecode;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.equipment.EquipmentFamily;
import ma.emsi.tbiblmakina.failurecode.FailureCodeDtos.FailureCodeRequest;
import ma.emsi.tbiblmakina.failurecode.FailureCodeDtos.FailureCodeResponse;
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
 * Codes de panne symptôme / cause / remède (EF-18). Lecture : tout utilisateur authentifié
 * (listes déroulantes du rapport). Écriture : ADMIN (REFERENTIAL_MANAGE), comme les autres référentiels.
 */
@RestController
@RequestMapping("/api/failure-codes")
@RequiredArgsConstructor
@Tag(name = "Référentiel — codes de panne")
public class FailureCodeController {

    private final FailureCodeService service;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Liste complète triée par type puis code (référentiel court, non paginé)",
            description = "family : codes de cette famille d'équipements et codes génériques.")
    public List<FailureCodeResponse> search(@RequestParam(required = false) FailureCodeType type,
            @RequestParam(required = false) EquipmentFamily family) {
        return service.search(type, family);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public FailureCodeResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('REFERENTIAL_MANAGE')")
    public ResponseEntity<FailureCodeResponse> create(@Valid @RequestBody FailureCodeRequest request) {
        FailureCodeResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/failure-codes/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('REFERENTIAL_MANAGE')")
    public FailureCodeResponse update(@PathVariable UUID id, @Valid @RequestBody FailureCodeRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('REFERENTIAL_MANAGE')")
    @Operation(summary = "Suppression logique (refusée si le code est utilisé par une DI ou un OT)")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}

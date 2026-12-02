package ma.emsi.tbiblmakina.lockout;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.lockout.LockoutChecklistService.ChecklistRequest;
import ma.emsi.tbiblmakina.lockout.LockoutChecklistService.ItemResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Modèle de check-list de consignation LOTO (EI-07), géré par l'administrateur. */
@RestController
@RequestMapping("/api/admin/lockout-checklist")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('REFERENTIAL_MANAGE')")
@Tag(name = "Administration — consignation")
public class LockoutChecklistController {

    private final LockoutChecklistService service;

    @GetMapping
    @Operation(summary = "Étapes du modèle, dans l'ordre")
    public List<ItemResponse> list() {
        return service.list();
    }

    @PutMapping
    @Operation(summary = "Remplace la liste entière (ordre = position)",
            description = "Une étape absente de la liste est supprimée logiquement. Les OT existants gardent leur copie.")
    public List<ItemResponse> replace(@Valid @RequestBody ChecklistRequest request) {
        return service.replace(request);
    }
}

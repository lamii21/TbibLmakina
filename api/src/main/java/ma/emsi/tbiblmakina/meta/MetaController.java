package ma.emsi.tbiblmakina.meta;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Règles métier publiées pour les clients hors ligne (ADR 0014). */
@RestController
@RequestMapping("/api/meta")
@Tag(name = "Méta — règles publiées")
public class MetaController {

    private static final WorkOrderTransitionsContract TRANSITIONS = WorkOrderTransitionsContract.current();

    @GetMapping("/work-order-transitions")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Machine à états des OT : transitions, droits exigés, conditions et rangs (ADR 0009)",
            description = "Même contenu que docs/contracts/work-order-transitions.json. Le mobile le met en cache "
                    + "pour décider des transitions hors ligne ; l'API reste l'autorité.")
    public WorkOrderTransitionsContract workOrderTransitions() {
        return TRANSITIONS;
    }
}

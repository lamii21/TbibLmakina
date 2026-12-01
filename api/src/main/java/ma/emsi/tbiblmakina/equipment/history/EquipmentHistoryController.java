package ma.emsi.tbiblmakina.equipment.history;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "Équipements")
public class EquipmentHistoryController {

    private final EquipmentHistoryService historyService;

    @GetMapping("/api/equipment/{id}/history")
    @PreAuthorize("hasAuthority('EQUIPMENT_READ')")
    @Operation(summary = "Historique : DI, OT, pièces consommées et coûts (EF-05)",
            description = "Filtré selon les droits : DI/OT « les siens » pour l'opérateur et le technicien, "
                    + "coûts visibles avec KPI_READ_ALL. Période facultative [from, to[.")
    public EquipmentHistoryResponse history(@PathVariable UUID id,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        return historyService.history(id, from, to);
    }
}

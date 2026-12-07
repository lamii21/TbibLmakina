package ma.emsi.tbiblmakina.preventive;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.preventive.ForecastService.ForecastResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Calendrier prévisionnel de charge (EF-24). */
@RestController
@RequiredArgsConstructor
@Tag(name = "Préventif — charge prévisionnelle")
public class ForecastController {

    private final ForecastService forecastService;

    @GetMapping("/api/preventive/forecast")
    @PreAuthorize("hasAuthority('PREVENTIVE_READ')")
    @Operation(summary = "Occurrences du préventif et charge par jour, 92 jours au plus (défaut : 3 mois)",
            description = "Dates dans le fuseau de l'organisation ; compteurs projetés au rythme des 30 derniers jours.")
    public ForecastResponse forecast(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) UUID siteId, @RequestParam(required = false) UUID equipmentId) {
        return forecastService.forecast(from, to, siteId, equipmentId);
    }
}

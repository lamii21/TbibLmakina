package ma.emsi.tbiblmakina.meter;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.meter.dto.MeterReadingRequest;
import ma.emsi.tbiblmakina.meter.dto.MeterReadingResponse;
import ma.emsi.tbiblmakina.meter.dto.MeterRequest;
import ma.emsi.tbiblmakina.meter.dto.MeterResponse;
import ma.emsi.tbiblmakina.meter.dto.ReadingImportResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Compteurs (EF-06). Gestion des compteurs : EQUIPMENT_WRITE. Saisie et import de relevés :
 * METER_READING_CREATE (technicien, responsable, admin — ADR 0005).
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "Équipements — compteurs")
public class MeterController {

    private static final long MAX_CSV_BYTES = 2L * 1024 * 1024;

    private final MeterService meterService;

    @GetMapping("/api/equipment/{equipmentId}/meters")
    @PreAuthorize("hasAuthority('EQUIPMENT_READ')")
    public List<MeterResponse> list(@PathVariable UUID equipmentId) {
        return meterService.listForEquipment(equipmentId);
    }

    @PostMapping("/api/equipment/{equipmentId}/meters")
    @PreAuthorize("hasAuthority('EQUIPMENT_WRITE')")
    public ResponseEntity<MeterResponse> create(@PathVariable UUID equipmentId,
            @Valid @RequestBody MeterRequest request) {
        MeterResponse created = meterService.create(equipmentId, request);
        return ResponseEntity.created(URI.create("/api/meters/" + created.id())).body(created);
    }

    @GetMapping("/api/meters/{id}")
    @PreAuthorize("hasAuthority('EQUIPMENT_READ')")
    public MeterResponse get(@PathVariable UUID id) {
        return meterService.get(id);
    }

    @PutMapping("/api/meters/{id}")
    @PreAuthorize("hasAuthority('EQUIPMENT_WRITE')")
    public MeterResponse update(@PathVariable UUID id, @Valid @RequestBody MeterRequest request) {
        return meterService.update(id, request);
    }

    @DeleteMapping("/api/meters/{id}")
    @PreAuthorize("hasAuthority('EQUIPMENT_WRITE')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        meterService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/meters/{id}/readings")
    @PreAuthorize("hasAuthority('EQUIPMENT_READ')")
    @Operation(summary = "Relevés paginés (tri : readAt, value, createdAt ; défaut readAt,desc)")
    public PageResponse<MeterReadingResponse> readings(@PathVariable UUID id, @ParameterObject Pageable pageable) {
        return meterService.readings(id, pageable);
    }

    @PostMapping("/api/meters/{id}/readings")
    @PreAuthorize("hasAuthority('METER_READING_CREATE')")
    @Operation(summary = "Saisie d'un relevé (idempotente si l'id est fourni)",
            description = "Un compteur cumulatif ne peut pas reculer : 422 METER_READING_DECREASING.")
    public ResponseEntity<MeterReadingResponse> addReading(@PathVariable UUID id,
            @Valid @RequestBody MeterReadingRequest request) {
        MeterReadingResponse created = meterService.addManualReading(id, request);
        return ResponseEntity.created(URI.create("/api/meters/" + id + "/readings/" + created.id())).body(created);
    }

    @PostMapping(value = "/api/meters/readings/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('METER_READING_CREATE')")
    @Operation(summary = "Import CSV de relevés, tout ou rien (EF-06)",
            description = "Colonnes : equipment_code;meter_name;value;read_at. 5 000 lignes et 2 Mo au plus.")
    public ReadingImportResponse importCsv(@RequestPart("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw ApiException.badRequest(ErrorCodes.CSV_INVALID, "The file is empty");
        }
        if (file.getSize() > MAX_CSV_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, ErrorCodes.FILE_TOO_LARGE,
                    "The CSV file exceeds 2 MB");
        }
        return meterService.importCsv(file.getBytes());
    }
}

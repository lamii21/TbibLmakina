package ma.emsi.tbiblmakina.sync;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.sync.SyncDtos.ConflictResponse;
import ma.emsi.tbiblmakina.sync.SyncDtos.ResolveRequest;
import ma.emsi.tbiblmakina.sync.SyncDtos.SyncChanges;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Synchronisation hors ligne du mobile et conflits à trancher (ENF-04, §7.1, ADR 0015). */
@RestController
@RequiredArgsConstructor
@Tag(name = "Synchronisation hors ligne")
public class SyncController {

    private final SyncChangesService changesService;
    private final SyncConflictService conflictService;

    @GetMapping("/api/sync/changes")
    @PreAuthorize("hasAuthority('WORK_ORDER_READ_ASSIGNED')")
    @Operation(summary = "Ce qui a changé dans le périmètre du technicien depuis le curseur (sans curseur : tout). "
            + "410 SYNC_CURSOR_EXPIRED au-delà de 30 jours : tout retélécharger.")
    public SyncChanges changes(@RequestParam(required = false) String cursor) {
        return changesService.changes(cursor);
    }

    @GetMapping("/api/sync-conflicts")
    @PreAuthorize("hasAuthority('WORK_ORDER_VALIDATE')")
    @Operation(summary = "Conflits de synchronisation (les plus récents d'abord), filtrables par statut et par OT")
    public PageResponse<ConflictResponse> list(@RequestParam(required = false) SyncConflict.Status status,
            @RequestParam(required = false) UUID workOrderId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return conflictService.list(status, workOrderId, page, size);
    }

    @GetMapping("/api/sync-conflicts/{id}")
    @PreAuthorize("hasAuthority('WORK_ORDER_VALIDATE')")
    public ConflictResponse get(@PathVariable UUID id) {
        return conflictService.get(id);
    }

    @PostMapping("/api/sync-conflicts/{id}/resolve")
    @PreAuthorize("hasAuthority('WORK_ORDER_VALIDATE')")
    @Operation(summary = "Trancher : KEEP_SERVER (garder le bureau) ou TAKE_MOBILE (appliquer la saisie du technicien)")
    public ConflictResponse resolve(@PathVariable UUID id, @Valid @RequestBody ResolveRequest request) {
        return conflictService.resolve(id, request);
    }
}

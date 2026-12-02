package ma.emsi.tbiblmakina.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.web.PageResponse;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.user.dto.PinRequest;
import ma.emsi.tbiblmakina.user.dto.RoleResponse;
import ma.emsi.tbiblmakina.user.dto.UserCreateRequest;
import ma.emsi.tbiblmakina.user.dto.UserResponse;
import ma.emsi.tbiblmakina.user.dto.UserUpdateRequest;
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

/** Gestion des utilisateurs — matrice §3.1 : « Utilisateurs et référentiels », ADMIN uniquement (C L M). */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('USER_MANAGE')")
@Tag(name = "Administration — utilisateurs")
public class UserAdminController {

    private final UserService userService;

    @GetMapping("/users")
    @Operation(summary = "Liste paginée (tri : lastName, firstName, email, createdAt, lastLoginAt, active)")
    public PageResponse<UserResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) RoleCode role,
            @RequestParam(required = false) UUID siteId,
            @RequestParam(required = false) Boolean active,
            @ParameterObject Pageable pageable) {
        return userService.search(q, role, siteId, active, pageable);
    }

    @GetMapping("/users/{id}")
    public UserResponse get(@PathVariable UUID id) {
        return userService.get(id);
    }

    @PostMapping("/users")
    public ResponseEntity<UserResponse> create(@Valid @RequestBody UserCreateRequest request) {
        UserResponse created = userService.create(request);
        return ResponseEntity.created(URI.create("/api/admin/users/" + created.id())).body(created);
    }

    @PutMapping("/users/{id}")
    public UserResponse update(@PathVariable UUID id, @Valid @RequestBody UserUpdateRequest request) {
        return userService.update(id, request);
    }

    @DeleteMapping("/users/{id}")
    @Operation(summary = "Suppression logique (révoque aussi les sessions)")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/users/{id}/revoke-sessions")
    @Operation(summary = "Déconnexion à distance de tous les appareils (mobile perdu)")
    public Map<String, Integer> revokeSessions(@PathVariable UUID id) {
        return Map.of("revoked", userService.revokeSessions(id));
    }

    @PostMapping("/users/{id}/unlock")
    @Operation(summary = "Déverrouille un compte bloqué après trop d'échecs de connexion")
    public UserResponse unlock(@PathVariable UUID id) {
        return userService.unlock(id);
    }

    @PutMapping("/users/{id}/pin")
    @Operation(summary = "Définit ou réinitialise le PIN d'un opérateur (ADR 0008)",
            description = "4 chiffres, PIN triviaux refusés (PIN_TOO_WEAK). Le compte doit avoir le rôle OPERATOR et "
                    + "un matricule. Les sessions PIN ouvertes sont révoquées. Le PIN n'est jamais renvoyé.")
    public UserResponse setPin(@PathVariable UUID id, @Valid @RequestBody PinRequest request) {
        return userService.setPin(id, request.pin());
    }

    @DeleteMapping("/users/{id}/pin")
    @Operation(summary = "Supprime le PIN d'un opérateur (révoque ses sessions PIN)")
    public UserResponse clearPin(@PathVariable UUID id) {
        return userService.clearPin(id);
    }

    @GetMapping("/roles")
    @Operation(summary = "Les 6 rôles et leurs permissions")
    public List<RoleResponse> roles() {
        return userService.roles();
    }
}

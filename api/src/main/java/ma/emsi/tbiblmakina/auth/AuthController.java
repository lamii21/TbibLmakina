package ma.emsi.tbiblmakina.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.Comparator;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.auth.AuthService.AuthResult;
import ma.emsi.tbiblmakina.auth.dto.LoginRequest;
import ma.emsi.tbiblmakina.auth.dto.MeResponse;
import ma.emsi.tbiblmakina.auth.dto.PinLoginRequest;
import ma.emsi.tbiblmakina.auth.dto.RefreshRequest;
import ma.emsi.tbiblmakina.auth.dto.TokenResponse;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.security.AuthMethod;
import ma.emsi.tbiblmakina.security.CurrentUser;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.security.RolePermissions;
import ma.emsi.tbiblmakina.security.SecurityProperties;
import ma.emsi.tbiblmakina.user.User;
import ma.emsi.tbiblmakina.user.UserRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authentification (ENF-20).
 * <ul>
 *   <li>Web (par défaut) : refresh token dans un cookie HttpOnly, Secure, SameSite=Strict,
 *       limité à /api/auth ; durée 7 jours.</li>
 *   <li>Mobile ({@code X-Client: mobile}) : refresh token dans le corps de la réponse
 *       (stocké dans flutter_secure_storage) ; durée 30 jours.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentification")
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final SecurityProperties properties;

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Connexion par e-mail et mot de passe",
            description = "Ajouter l'en-tête `X-Client: mobile` pour recevoir le refresh token dans le corps.")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request,
            @Parameter(description = "`mobile` pour l'application Flutter") @RequestHeader(value = ClientType.HEADER, required = false) String client,
            HttpServletRequest http) {
        ClientType clientType = ClientType.fromHeader(client);
        AuthResult result = authService.login(request.email(), request.password(), clientType,
                request.deviceLabel(), http.getRemoteAddr());
        return respond(result, clientType);
    }

    @PostMapping("/pin-login")
    @SecurityRequirements
    @Operation(summary = "Connexion au portail opérateur par matricule + PIN (ADR 0008)",
            description = "Réponse identique que le matricule existe ou non. Verrouillage après 5 échecs (423), "
                    + "limitation par adresse IP (429 + Retry-After). Le jeton ne porte que le rôle OPERATOR ; "
                    + "session de 30 jours.")
    public ResponseEntity<TokenResponse> pinLogin(@Valid @RequestBody PinLoginRequest request,
            @RequestHeader(value = ClientType.HEADER, required = false) String client,
            HttpServletRequest http) {
        ClientType clientType = ClientType.fromHeader(client);
        AuthResult result = authService.pinLogin(request.employeeNumber(), request.pin(), clientType,
                request.deviceLabel(), http.getRemoteAddr());
        return respond(result, clientType);
    }

    @PostMapping("/refresh")
    @SecurityRequirements
    @Operation(summary = "Renouvelle l'access token (rotation du refresh token)")
    public ResponseEntity<TokenResponse> refresh(
            @RequestBody(required = false) @Valid RefreshRequest body,
            @CookieValue(name = "${app.security.refresh.cookie-name}", required = false) String cookieToken,
            @RequestHeader(value = ClientType.HEADER, required = false) String client,
            HttpServletRequest http) {
        ClientType clientType = ClientType.fromHeader(client);
        String raw = extractRefreshToken(clientType, body, cookieToken);
        if (raw == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, ErrorCodes.REFRESH_TOKEN_MISSING, "Refresh token missing");
        }
        return respond(authService.refresh(raw, http.getRemoteAddr()), clientType);
    }

    @PostMapping("/logout")
    @SecurityRequirements
    @Operation(summary = "Déconnexion : révoque le refresh token et efface le cookie")
    public ResponseEntity<Void> logout(
            @RequestBody(required = false) @Valid RefreshRequest body,
            @CookieValue(name = "${app.security.refresh.cookie-name}", required = false) String cookieToken,
            @RequestHeader(value = ClientType.HEADER, required = false) String client,
            HttpServletRequest http) {
        ClientType clientType = ClientType.fromHeader(client);
        UUID actorId = CurrentUser.id().orElse(null);
        authService.logout(extractRefreshToken(clientType, body, cookieToken), actorId, http.getRemoteAddr());
        ResponseEntity.BodyBuilder response = ResponseEntity.status(HttpStatus.NO_CONTENT);
        if (clientType == ClientType.WEB) {
            response.header(HttpHeaders.SET_COOKIE, refreshCookie("", Duration.ZERO).toString());
        }
        return response.build();
    }

    @GetMapping("/me")
    @Transactional(readOnly = true)
    @Operation(summary = "Profil, rôles et permissions de l'utilisateur connecté")
    public MeResponse me() {
        UUID id = CurrentUser.requireId();
        User user = userRepository.findById(id).orElseThrow(() -> ApiException.notFound("User", id));
        MeResponse.SiteRef site = user.getSite() == null ? null
                : new MeResponse.SiteRef(user.getSite().getId(), user.getSite().getCode(), user.getSite().getName());
        // Session PIN : rôles et permissions réduits à OPERATOR, comme dans le jeton (ADR 0008).
        AuthMethod method = CurrentUser.authMethod();
        Set<RoleCode> roles = method.effectiveRoles(user.roleCodes());
        return new MeResponse(
                user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(), user.getPreferredLanguage(),
                site,
                roles.stream().map(Enum::name).sorted(Comparator.naturalOrder()).toList(),
                RolePermissions.of(roles).stream().map(Enum::name).sorted().toList(),
                method.name(),
                user.getEmployeeNumber());
    }

    private ResponseEntity<TokenResponse> respond(AuthResult result, ClientType clientType) {
        long expiresIn = properties.jwt().accessTokenTtl().toSeconds();
        if (clientType == ClientType.MOBILE) {
            return ResponseEntity.ok(new TokenResponse(result.accessToken().value(), "Bearer", expiresIn,
                    result.accessToken().expiresAt(), result.refreshToken().rawValue(),
                    result.refreshToken().expiresAt()));
        }
        Duration cookieAge = result.refreshTokenTtl();
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(result.refreshToken().rawValue(), cookieAge).toString())
                .body(new TokenResponse(result.accessToken().value(), "Bearer", expiresIn,
                        result.accessToken().expiresAt(), null, null));
    }

    private static String extractRefreshToken(ClientType clientType, RefreshRequest body, String cookieToken) {
        String raw = clientType == ClientType.MOBILE
                ? (body == null ? null : body.refreshToken())
                : cookieToken;
        return raw == null || raw.isBlank() ? null : raw;
    }

    private ResponseCookie refreshCookie(String value, Duration maxAge) {
        SecurityProperties.Refresh refresh = properties.refresh();
        return ResponseCookie.from(refresh.cookieName(), value)
                .httpOnly(true)
                .secure(!refresh.allowInsecureCookie())
                .sameSite("Strict")
                .path(refresh.cookiePath())
                .maxAge(maxAge)
                .build();
    }
}

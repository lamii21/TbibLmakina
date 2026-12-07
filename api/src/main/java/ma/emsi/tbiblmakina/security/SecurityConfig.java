package ma.emsi.tbiblmakina.security;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * API sans état : access token JWT dans l'en-tête Authorization (ENF-20).
 * RBAC appliqué côté API (ENF-21) : règles d'URL ci-dessous + {@code @PreAuthorize} sur
 * chaque endpoint protégé (défense en profondeur).
 *
 * <p>CSRF désactivé : l'API n'utilise pas de cookie de session. Le seul cookie (refresh token)
 * est HttpOnly, SameSite=Strict et limité à /api/auth.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ProblemResponseWriter problemWriter)
            throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/health").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/pin-login", "/api/auth/refresh",
                                "/api/auth/logout")
                        .permitAll()
                        .requestMatchers("/actuator/health/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui",
                                "/swagger-ui.html").permitAll()
                        .requestMatchers("/api/admin/**").hasRole(RoleCode.ADMIN.name())
                        // Référentiels (sites, ateliers/lignes, codes de panne) : lecture pour tout utilisateur
                        // authentifié, écriture ADMIN.
                        .requestMatchers(HttpMethod.POST, "/api/sites/**", "/api/areas/**", "/api/failure-codes/**")
                        .hasAuthority(Permission.REFERENTIAL_MANAGE.name())
                        .requestMatchers(HttpMethod.PUT, "/api/sites/**", "/api/areas/**", "/api/failure-codes/**")
                        .hasAuthority(Permission.REFERENTIAL_MANAGE.name())
                        .requestMatchers(HttpMethod.DELETE, "/api/sites/**", "/api/areas/**", "/api/failure-codes/**")
                        .hasAuthority(Permission.REFERENTIAL_MANAGE.name())
                        // Stock (EF-30) : catalogue et fournisseurs en écriture pour le magasinier.
                        .requestMatchers(HttpMethod.POST, "/api/parts/**", "/api/suppliers/**")
                        .hasAuthority(Permission.STOCK_WRITE.name())
                        .requestMatchers(HttpMethod.PUT, "/api/parts/**", "/api/suppliers/**")
                        .hasAuthority(Permission.STOCK_WRITE.name())
                        .requestMatchers(HttpMethod.DELETE, "/api/parts/**", "/api/suppliers/**")
                        .hasAuthority(Permission.STOCK_WRITE.name())
                        // Mouvements (EF-31) : entrée STOCK_WRITE, inventaire STOCK_VALIDATE, sortie et retour STOCK_ISSUE.
                        .requestMatchers(HttpMethod.POST, "/api/stock/receipts").hasAuthority(Permission.STOCK_WRITE.name())
                        .requestMatchers(HttpMethod.POST, "/api/stock/adjustments")
                        .hasAuthority(Permission.STOCK_VALIDATE.name())
                        .requestMatchers(HttpMethod.POST, "/api/work-orders/*/parts/issues", "/api/work-orders/*/parts/returns")
                        .hasAuthority(Permission.STOCK_ISSUE.name())
                        // Demandes d'achat (EF-32) : brouillon STOCK_WRITE, envoi / réception / annulation STOCK_VALIDATE.
                        .requestMatchers(HttpMethod.POST, "/api/purchase-requests/*/send", "/api/purchase-requests/*/receive",
                                "/api/purchase-requests/*/cancel")
                        .hasAuthority(Permission.STOCK_VALIDATE.name())
                        .requestMatchers(HttpMethod.POST, "/api/purchase-requests").hasAuthority(Permission.STOCK_WRITE.name())
                        .requestMatchers(HttpMethod.PUT, "/api/purchase-requests/**").hasAuthority(Permission.STOCK_WRITE.name())
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint(problemWriter.authenticationEntryPoint())
                        .accessDeniedHandler(problemWriter.accessDeniedHandler()))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(problemWriter.authenticationEntryPoint())
                        .accessDeniedHandler(problemWriter.accessDeniedHandler()))
                .build();
    }

    /**
     * Autorités = permissions (claim "perms") + rôles préfixés ROLE_ (claim "roles").
     *
     * <p>Jeton issu d'une connexion par PIN ({@code auth_method=pin}, ADR 0008) : les autorités sont
     * en plus intersectées avec celles du rôle OPERATOR. Un jeton PIN mal émis ou forgé avec la clé
     * ne peut donc jamais obtenir davantage que le portail opérateur.
     */
    static Converter<Jwt, AbstractAuthenticationToken> jwtAuthenticationConverter() {
        Set<String> operatorPermissions = RolePermissions.of(RoleCode.OPERATOR).stream()
                .map(Enum::name).collect(Collectors.toUnmodifiableSet());
        return jwt -> {
            boolean pin = AuthMethod.fromClaim(jwt.getClaimAsString(JwtTokenService.CLAIM_AUTH_METHOD)) == AuthMethod.PIN;
            Stream<String> permissions = claimAsList(jwt, JwtTokenService.CLAIM_PERMISSIONS).stream();
            Stream<String> roles = claimAsList(jwt, JwtTokenService.CLAIM_ROLES).stream();
            if (pin) {
                permissions = permissions.filter(operatorPermissions::contains);
                roles = roles.filter(RoleCode.OPERATOR.name()::equals);
            }
            Collection<GrantedAuthority> authorities = Stream.concat(permissions, roles.map(role -> "ROLE_" + role))
                    .<GrantedAuthority>map(SimpleGrantedAuthority::new)
                    .toList();
            return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
        };
    }

    private static List<String> claimAsList(Jwt jwt, String claim) {
        List<String> values = jwt.getClaimAsStringList(claim);
        return values == null ? List.of() : values;
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(SecurityProperties properties) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(properties.corsAllowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Client", "X-Request-Id"));
        config.setExposedHeaders(List.of("X-Request-Id"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}

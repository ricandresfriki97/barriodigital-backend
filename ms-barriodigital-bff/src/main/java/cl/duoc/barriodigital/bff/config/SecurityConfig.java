package cl.duoc.barriodigital.bff.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    /** Modo demo (DEMO_MODE=true): permite elegir el rol desde el frontend sin Entra ID. Ver DemoAuthFilter. */
    @Value("${app.demo.enabled:false}")
    private boolean demoEnabled;

    /** Emisor de los tokens (IDaaS). Entra ID externo: https://<tenant-id>.ciamlogin.com/<tenant-id>/v2.0 */
    @Value("${app.security.issuer-uri}")
    private String issuerUri;

    /** Claves públicas (JWKS) para verificar la firma. Entra: https://<sub>.ciamlogin.com/<tenant-id>/discovery/v2.0/keys */
    @Value("${app.security.jwk-set-uri:}")
    private String jwkSetUri;

    /** Audiencias aceptadas: client id de la app registrada (y api://<client-id>). */
    @Value("${app.security.audiences}")
    private String audiencesCsv;

    /** Claim que trae los roles (Entra ID: "roles", con los App Roles asignados). */
    @Value("${app.security.roles-claim:roles}")
    private String rolesClaim;

    @Value("${app.cors.allowed-origins}")
    private String allowedOriginsCsv;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable()) // stateless con Bearer token (sin cookies): CSRF no aplica
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/error").permitAll()   // respuesta de error de Spring (no expone datos)

                // Catálogo: lectura para cualquier rol autenticado, escritura solo ADMIN
                .requestMatchers(HttpMethod.GET, "/api/catalog/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/catalog/**").hasAuthority("ROLE_ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/catalog/**").hasAuthority("ROLE_ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/catalog/**").hasAuthority("ROLE_ADMIN")

                // Trámites
                .requestMatchers(HttpMethod.POST, "/api/requests").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/requests/mine").authenticated()
                .requestMatchers(HttpMethod.PATCH, "/api/requests/*/estado").hasAnyAuthority("ROLE_ADMIN", "ROLE_FUNCIONARIO")
                .requestMatchers(HttpMethod.GET, "/api/requests/*").authenticated() // dueño o gestor: se valida en el controller
                .requestMatchers(HttpMethod.GET, "/api/requests").hasAnyAuthority("ROLE_ADMIN", "ROLE_FUNCIONARIO")

                // EP3: reportería (alimentada por Kafka) y auditoría
                .requestMatchers(HttpMethod.GET, "/api/reports/**").hasAnyAuthority("ROLE_ADMIN", "ROLE_FUNCIONARIO")
                .requestMatchers(HttpMethod.GET, "/api/audit/**").hasAuthority("ROLE_ADMIN")

                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt
                    .decoder(jwtDecoder())
                    .jwtAuthenticationConverter(jwtAuthenticationConverter())
                )
            );
        if (demoEnabled) {
            log.warn("=== MODO DEMO ACTIVO: se acepta el header X-Demo-Role sin token de Entra ID. No usar en producción. ===");
            http.addFilterBefore(new DemoAuthFilter(), BearerTokenAuthenticationFilter.class);
        }
        return http.build();
    }

    /**
     * Validación del JWT emitido por el IDaaS: FIRMA (claves públicas JWKS), VIGENCIA (exp/nbf),
     * EMISOR (iss) y DESTINATARIO (aud o client_id). Las claves se descargan la primera vez que se usan.
     */
    @Bean
    public JwtDecoder jwtDecoder() {
        String issuer = issuerUri.replaceAll("/+$", "");
        String jwks = (jwkSetUri == null || jwkSetUri.isBlank()) ? issuer + "/.well-known/jwks.json" : jwkSetUri;
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwks).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<Jwt>(
                new JwtTimestampValidator(),
                new AllowedIssuersValidator(Set.of(issuer)),
                new AudienceValidator(csv(audiencesCsv))));
        return decoder;
    }

    /** Roles desde el claim configurado (App Roles ADMIN, FUNCIONARIO, VECINO). Siempre quedan como ROLE_xxx. */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            List<GrantedAuthority> autoridades = new ArrayList<>();
            List<String> roles = jwt.getClaimAsStringList(rolesClaim);
            if (roles != null) {
                for (String rol : roles) {
                    String r = rol.toUpperCase();
                    autoridades.add(new SimpleGrantedAuthority(r.startsWith("ROLE_") ? r : "ROLE_" + r));
                }
            }
            return autoridades;
        });
        return converter;
    }

    private CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        // Patrones: permite comodines, ej. https://*.amplifyapp.com (frontend en AWS Amplify)
        configuration.setAllowedOriginPatterns(csv(allowedOriginsCsv));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Correlation-Id", "X-Demo-Role"));
        configuration.setMaxAge(300L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    private static List<String> csv(String valor) {
        return Arrays.stream(valor.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}

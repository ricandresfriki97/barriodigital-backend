package cl.duoc.barriodigital.bff.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * MODO DEMO (solo si DEMO_MODE=true, para pruebas locales sin IDaaS). El frontend envía el rol elegido en el
 * header "X-Demo-Role" y este filtro arma una identidad equivalente a la de un JWT real.
 * En la nube se usa DEMO_MODE=false: solo se aceptan JWT del IDaaS.
 * Si la petición trae "Authorization: Bearer ...", se ignora el modo demo y se valida el JWT real.
 */
public class DemoAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(DemoAuthFilter.class);
    private static final Set<String> ROLES_VALIDOS = Set.of("ROLE_ADMIN", "ROLE_FUNCIONARIO", "ROLE_VECINO");

    /** También en el "error dispatch" (/error): si un microservicio falla, se responde el error real y no un 401. */
    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String rolHeader = request.getHeader("X-Demo-Role");
        if (rolHeader != null && request.getHeader(HttpHeaders.AUTHORIZATION) == null) {
            String rol = rolHeader.trim().toUpperCase(Locale.ROOT);
            if (!rol.startsWith("ROLE_")) {
                rol = "ROLE_" + rol;
            }
            if (ROLES_VALIDOS.contains(rol)) {
                String corto = rol.substring(5).toLowerCase(Locale.ROOT);           // admin | funcionario | vecino
                String usuario = "demo." + corto;
                Instant ahora = Instant.now();
                Jwt jwt = Jwt.withTokenValue("demo")
                        .header("alg", "none")
                        .subject("demo-" + corto)
                        .claim("name", "Usuario demo (" + corto + ")")
                        .claim("preferred_username", usuario + "@barriodigital.demo")
                        .claim("email", usuario + "@barriodigital.demo")
                        .claim("roles", List.of(rol))
                        .issuedAt(ahora)
                        .expiresAt(ahora.plusSeconds(3600))
                        .build();
                JwtAuthenticationToken auth = new JwtAuthenticationToken(
                        jwt, List.of(new SimpleGrantedAuthority(rol)), usuario);
                SecurityContext ctx = SecurityContextHolder.createEmptyContext();
                ctx.setAuthentication(auth);
                SecurityContextHolder.setContext(ctx);
                log.debug("Modo demo: {} {} como {}", request.getMethod(), request.getRequestURI(), rol);
            }
        }
        chain.doFilter(request, response);
    }
}

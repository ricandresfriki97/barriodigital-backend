package cl.duoc.barriodigital.bff.support;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.UUID;

/** Quién llama (datos del JWT ya validado) + correlationId. Se reenvía a los microservicios como headers; el token NO se reenvía. */
public record CallerContext(String sub, String name, String roles, String correlationId) {

    public static CallerContext from(Jwt jwt, String correlationId) {
        // Cognito (access token) trae "username"; Entra ID "preferred_username"; el modo demo "email".
        String nombre = firstNonBlank(jwt.getClaimAsString("username"), jwt.getClaimAsString("preferred_username"),
                jwt.getClaimAsString("email"), jwt.getClaimAsString("name"), jwt.getSubject());
        // Roles ya validados por Spring Security (vienen del claim configurado: roles en Entra ID, cognito:groups en Cognito)
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        List<String> roles = auth == null ? List.of()
                : auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        return new CallerContext(
                jwt.getSubject(),
                nombre,
                String.join(",", roles),
                (correlationId == null || correlationId.isBlank()) ? UUID.randomUUID().toString() : correlationId);
    }

    public boolean tieneRol(String rol) {
        return List.of(roles.split(",")).stream().anyMatch(r -> r.equals(rol) || r.equals("ROLE_" + rol));
    }

    private static String firstNonBlank(String... valores) {
        for (String v : valores) {
            if (v != null && !v.isBlank()) return v;
        }
        return "";
    }
}

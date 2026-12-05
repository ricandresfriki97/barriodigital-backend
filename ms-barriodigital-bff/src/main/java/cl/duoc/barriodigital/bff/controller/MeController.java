package cl.duoc.barriodigital.bff.controller;

import cl.duoc.barriodigital.bff.support.CallerContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Perfil del usuario autenticado: el frontend usa los roles de aquí (ya validados) para decidir qué pantallas mostrar. */
@RestController
@RequestMapping("/api/me")
public class MeController {

    @GetMapping
    public Map<String, Object> me(@AuthenticationPrincipal Jwt jwt, Authentication authentication) {
        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).sorted().toList();
        String email = jwt.getClaimAsString("email");
        if (email == null || email.isBlank()) {
            email = jwt.getClaimAsString("preferred_username");
        }
        if (email == null || email.isBlank()) {
            email = jwt.getClaimAsString("username");   // Cognito access token
        }
        Map<String, Object> perfil = new LinkedHashMap<>();
        perfil.put("sub", jwt.getSubject());
        perfil.put("name", CallerContext.from(jwt, null).name());
        perfil.put("email", email);
        perfil.put("roles", roles);
        return perfil;
    }
}

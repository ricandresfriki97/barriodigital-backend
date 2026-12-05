package cl.duoc.barriodigital.bff.config;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Set;

/** Valida el emisor (iss): solo se aceptan tokens emitidos por nuestro tenant del IDaaS. */
public class AllowedIssuersValidator implements OAuth2TokenValidator<Jwt> {

    private final Set<String> permitidos;

    public AllowedIssuersValidator(Set<String> permitidos) {
        this.permitidos = Set.copyOf(permitidos);
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        String iss = jwt.getClaimAsString("iss");
        if (iss != null && permitidos.contains(iss)) {
            return OAuth2TokenValidatorResult.success();
        }
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Emisor (iss) no permitido", null));
    }
}

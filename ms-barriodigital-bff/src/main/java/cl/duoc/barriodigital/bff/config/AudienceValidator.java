package cl.duoc.barriodigital.bff.config;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.Set;

/**
 * Spring no valida el destinatario del token por defecto. Aquí se exige que el token sea para esta aplicación:
 *  - Cognito (access token): claim "client_id" = App client id.
 *  - Otros IDaaS (ej. Entra ID) o ID token: claim "aud".
 */
public class AudienceValidator implements OAuth2TokenValidator<Jwt> {

    private final Set<String> esperadas;

    public AudienceValidator(Collection<String> esperadas) {
        this.esperadas = Set.copyOf(esperadas);
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        String clientId = jwt.getClaimAsString("client_id");
        boolean porClientId = clientId != null && esperadas.contains(clientId);
        boolean porAud = jwt.getAudience() != null && jwt.getAudience().stream().anyMatch(esperadas::contains);
        if (porClientId || porAud) {
            return OAuth2TokenValidatorResult.success();
        }
        return OAuth2TokenValidatorResult.failure(
                new OAuth2Error("invalid_token", "El token no fue emitido para esta aplicación", null));
    }
}

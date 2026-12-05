package cl.duoc.barriodigital.bff.client;

import cl.duoc.barriodigital.bff.dto.TipoTramiteRequest;
import cl.duoc.barriodigital.bff.dto.TipoTramiteResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;

@Component
public class CatalogServiceClient {

    private final WebClient webClient;

    public CatalogServiceClient(@Qualifier("catalogWebClient") WebClient webClient) {
        this.webClient = webClient;
    }

    public List<TipoTramiteResponse> listar() {
        return webClient.get().uri("/tipos-tramite")
            .retrieve().bodyToMono(new ParameterizedTypeReference<List<TipoTramiteResponse>>() {}).block();
    }

    public TipoTramiteResponse obtenerPorId(Long id) {
        return webClient.get().uri("/tipos-tramite/{id}", id)
            .retrieve().bodyToMono(TipoTramiteResponse.class).block();
    }

    public TipoTramiteResponse crear(TipoTramiteRequest request) {
        return webClient.post().uri("/tipos-tramite").bodyValue(request)
            .retrieve().bodyToMono(TipoTramiteResponse.class).block();
    }

    public TipoTramiteResponse actualizar(Long id, TipoTramiteRequest request) {
        return webClient.put().uri("/tipos-tramite/{id}", id).bodyValue(request)
            .retrieve().bodyToMono(TipoTramiteResponse.class).block();
    }

    public void eliminar(Long id) {
        webClient.delete().uri("/tipos-tramite/{id}", id)
            .retrieve().toBodilessEntity().block();
    }

    public TipoTramiteResponse decrementarCupo(Long id) {
        return webClient.patch().uri("/tipos-tramite/{id}/decrementar-cupo", id)
            .retrieve().bodyToMono(TipoTramiteResponse.class).block();
    }
}

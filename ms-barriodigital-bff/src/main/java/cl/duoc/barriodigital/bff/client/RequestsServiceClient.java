package cl.duoc.barriodigital.bff.client;

import cl.duoc.barriodigital.bff.dto.CambiarEstadoRequest;
import cl.duoc.barriodigital.bff.dto.CrearTramiteRequest;
import cl.duoc.barriodigital.bff.dto.TramiteResponse;
import cl.duoc.barriodigital.bff.support.CallerContext;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.function.Consumer;

// Nota: se usa .block() porque el BFF es una app Servlet clásica (spring-boot-starter-web).
@Component
public class RequestsServiceClient {

    private final WebClient webClient;

    public RequestsServiceClient(@Qualifier("requestsWebClient") WebClient webClient) {
        this.webClient = webClient;
    }

    private static Consumer<HttpHeaders> headers(CallerContext c) {
        return h -> {
            h.add("X-User-Sub", c.sub());
            h.add("X-User-Name", c.name());
            h.add("X-User-Roles", c.roles());
            h.add("X-Correlation-Id", c.correlationId());
        };
    }

    public TramiteResponse crear(CrearTramiteRequest request, CallerContext ctx) {
        return webClient.post().uri("/tramites")
            .headers(headers(ctx))
            .bodyValue(request)
            .retrieve().bodyToMono(TramiteResponse.class).block();
    }

    public List<TramiteResponse> listarTodos() {
        return webClient.get().uri("/tramites")
            .retrieve().bodyToMono(new ParameterizedTypeReference<List<TramiteResponse>>() {}).block();
    }

    public List<TramiteResponse> listarPorVecino(String vecinoSub) {
        return webClient.get()
            .uri(b -> b.path("/tramites").queryParam("vecinoSub", vecinoSub).build())
            .retrieve().bodyToMono(new ParameterizedTypeReference<List<TramiteResponse>>() {}).block();
    }

    public TramiteResponse obtenerPorId(Long id) {
        return webClient.get().uri("/tramites/{id}", id)
            .retrieve().bodyToMono(TramiteResponse.class).block();
    }

    public TramiteResponse cambiarEstado(Long id, String nuevoEstado, CallerContext ctx) {
        return webClient.patch().uri("/tramites/{id}/estado", id)
            .headers(headers(ctx))
            .bodyValue(new CambiarEstadoRequest(nuevoEstado))
            .retrieve().bodyToMono(TramiteResponse.class).block();
    }
}

package cl.duoc.barriodigital.bff.client;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

/** Cliente del consumidor Kafka (reportería y auditoría). Devuelve el JSON tal cual, sin re-mapearlo. */
@Component
public class ConsumerServiceClient {

    private final WebClient webClient;

    public ConsumerServiceClient(@Qualifier("consumerWebClient") WebClient webClient) {
        this.webClient = webClient;
    }

    public Object kpis() {
        return webClient.get().uri("/api/reports/kpis").retrieve().bodyToMono(Object.class).block();
    }

    public Object eventos(int limit) {
        return webClient.get().uri(b -> b.path("/api/reports/events").queryParam("limit", limit).build())
            .retrieve().bodyToMono(Object.class).block();
    }

    public Object auditoria(int limit, String entityId) {
        return webClient.get().uri(b -> {
                b.path("/api/audit").queryParam("limit", limit);
                if (entityId != null && !entityId.isBlank()) b.queryParam("entityId", entityId);
                return b.build();
            }).retrieve().bodyToMono(Object.class).block();
    }

    public Object fallidos(int limit) {
        return webClient.get().uri(b -> b.path("/api/audit/failed").queryParam("limit", limit).build())
            .retrieve().bodyToMono(Object.class).block();
    }
}

package cl.duoc.barriodigital.requests.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.amqp.RabbitTemplateCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Confirmaciones del broker al productor (publisher confirms / returns). Solo lo usa el productor. */
@Slf4j
@Configuration
public class PublisherCallbacksConfig {

    @Bean
    public RabbitTemplateCustomizer rabbitTemplateCustomizer() {
        return template -> {
            template.setConfirmCallback((correlation, ack, cause) ->
                    log.info("Confirmacion del broker (publisher confirm): eventId={} ack={} {}",
                            correlation != null ? correlation.getId() : "-", ack, cause != null ? cause : ""));
            template.setReturnsCallback(returned ->
                    log.error("Mensaje NO ruteable: exchange={} routingKey={} motivo={}",
                            returned.getExchange(), returned.getRoutingKey(), returned.getReplyText()));
        };
    }
}

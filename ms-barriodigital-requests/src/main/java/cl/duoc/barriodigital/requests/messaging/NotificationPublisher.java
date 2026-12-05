package cl.duoc.barriodigital.requests.messaging;

import cl.duoc.barriodigital.requests.model.EstadoTramite;
import cl.duoc.barriodigital.requests.model.Tramite;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

import static cl.duoc.barriodigital.requests.messaging.RabbitTopology.*;

/** Productor: publica comandos (email/sms) y eventos cada vez que una operación del trámite es válida. */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void tramiteCreado(Tramite t, String correlationId) {
        notificar(t, "Tramite ingresado",
                "Su tramite #" + t.getId() + " fue ingresado correctamente (estado INGRESADO).", correlationId);
        evento("tramite.creado", t, null, correlationId);
    }

    public void estadoCambiado(Tramite t, EstadoTramite anterior, String correlationId) {
        notificar(t, "Tramite actualizado",
                "Su tramite #" + t.getId() + " cambio de " + anterior + " a " + t.getEstado() + ".", correlationId);
        evento("tramite.estado." + t.getEstado().name().toLowerCase(), t, anterior, correlationId);
    }

    private void notificar(Tramite t, String asunto, String cuerpo, String correlationId) {
        if (hay(t.getVecinoEmail())) {
            String eventId = UUID.randomUUID().toString();
            publicar(EX_CMD, RK_EMAIL, eventId, correlationId,
                    new NotificationCommand(eventId, correlationId, "EMAIL", t.getVecinoEmail(), asunto, cuerpo, t.getId(), ahora()));
        }
        if (hay(t.getVecinoTelefono())) {
            String eventId = UUID.randomUUID().toString();
            publicar(EX_CMD, RK_SMS, eventId, correlationId,
                    new NotificationCommand(eventId, correlationId, "SMS", t.getVecinoTelefono(), asunto, cuerpo, t.getId(), ahora()));
        }
    }

    private void evento(String routingKey, Tramite t, EstadoTramite anterior, String correlationId) {
        String eventId = UUID.randomUUID().toString();
        publicar(EX_EVT, routingKey, eventId, correlationId,
                new TramiteEvent(eventId, correlationId, routingKey, t.getId(),
                        anterior != null ? anterior.name() : null, t.getEstado().name(), ahora()));
    }

    private void publicar(String exchange, String routingKey, String eventId, String correlationId, Object payload) {
        log.info("Publicando mensaje\n  Exchange: {}\n  Routing Key: {}\n  eventId: {}\n  correlationId: {}",
                exchange, routingKey, eventId, correlationId);
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, payload, msg -> {
                msg.getMessageProperties().setMessageId(eventId);
                msg.getMessageProperties().setCorrelationId(correlationId);
                msg.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                return msg;
            }, new CorrelationData(eventId));
        } catch (Exception e) {
            // Una notificación caída no debe tumbar la operación del trámite (ya quedó guardada en la BD).
            log.error("No se pudo publicar el mensaje {} en {}/{}: {}", eventId, exchange, routingKey, e.getMessage());
        }
    }

    private static boolean hay(String s) {
        return s != null && !s.isBlank();
    }

    private static String ahora() {
        return Instant.now().toString();
    }
}

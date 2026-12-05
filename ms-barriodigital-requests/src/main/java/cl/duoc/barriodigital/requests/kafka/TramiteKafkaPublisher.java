package cl.duoc.barriodigital.requests.kafka;

import cl.duoc.barriodigital.requests.model.EstadoTramite;
import cl.duoc.barriodigital.requests.model.Tramite;
import cl.duoc.barriodigital.requests.support.ActorContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * ÚNICO productor Kafka del caso BarrioDigital (microservicio principal de trámites).
 * Cada operación válida publica 2 mensajes:
 *   - tramites-eventos   : hecho de negocio (trámite ingresado / cambió de estado)
 *   - tramites-auditoria : registro de trazabilidad (quién, qué, cuándo, correlationId)
 * La clave del registro es el id del trámite: todos los eventos de un mismo trámite caen en la
 * misma partición, así que se consumen en orden.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TramiteKafkaPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topic-eventos}")
    private String topicEventos;

    @Value("${app.kafka.topic-auditoria}")
    private String topicAuditoria;

    public void tramiteIngresado(Tramite t, ActorContext ctx) {
        publicar(TramiteEventDto.INGRESADO, AuditEventDto.CREAR_TRAMITE, t, null, ctx);
    }

    public void estadoCambiado(Tramite t, EstadoTramite anterior, ActorContext ctx) {
        publicar(TramiteEventDto.ESTADO_CAMBIADO, AuditEventDto.CAMBIAR_ESTADO, t, anterior, ctx);
    }

    private void publicar(String eventType, String action, Tramite t, EstadoTramite anterior, ActorContext ctx) {
        String key = String.valueOf(t.getId());
        String ahora = Instant.now().toString();
        String estadoAnterior = (anterior != null) ? anterior.name() : null;

        // 1) evento de negocio
        String eventId = "evt-" + UUID.randomUUID();
        TramiteEventDto evento = new TramiteEventDto(eventId, eventType, ahora,
                new TramiteEventDto.Data(t.getId(), t.getTipoTramiteId(), t.getVecinoSub(),
                        estadoAnterior, t.getEstado().name()));
        enviar(topicEventos, key, evento, eventId, eventType, ctx.correlationId());

        // 2) evento de auditoría
        String auditId = "aud-" + UUID.randomUUID();
        Map<String, Object> contexto = new HashMap<>();
        contexto.put("estadoAnterior", estadoAnterior);
        contexto.put("estadoNuevo", t.getEstado().name());
        contexto.put("tipoTramiteId", t.getTipoTramiteId());
        contexto.put("eventoNegocioId", eventId);
        AuditEventDto auditoria = new AuditEventDto(auditId, AuditEventDto.TYPE, ahora, ctx.correlationId(),
                ctx.name(), ctx.roles(), action, "TRAMITE", key, contexto);
        enviar(topicAuditoria, key, auditoria, auditId, AuditEventDto.TYPE + "/" + action, ctx.correlationId());
    }

    private void enviar(String topic, String key, Object payload, String eventId, String eventType, String correlationId) {
        try {
            kafkaTemplate.send(topic, key, payload).whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Kafka FALLO al publicar topic={} key={} eventId={} eventType={} correlationId={}: {}",
                            topic, key, eventId, eventType, correlationId, ex.getMessage());
                } else {
                    log.info("Kafka publicado topic={} partition={} offset={} key={} eventId={} eventType={} correlationId={}",
                            topic, result.getRecordMetadata().partition(), result.getRecordMetadata().offset(),
                            key, eventId, eventType, correlationId);
                }
            });
        } catch (Exception e) {
            // La operación del trámite ya quedó guardada en la base de datos: un Kafka caído no debe tumbarla.
            log.error("Kafka no disponible. No se publicó topic={} eventId={} eventType={}: {}",
                    topic, eventId, eventType, e.getMessage());
        }
    }
}

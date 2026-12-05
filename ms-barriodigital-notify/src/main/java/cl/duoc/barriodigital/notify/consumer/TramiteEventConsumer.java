package cl.duoc.barriodigital.notify.consumer;

import cl.duoc.barriodigital.notify.messaging.RabbitTopology;
import cl.duoc.barriodigital.notify.messaging.TramiteEvent;
import cl.duoc.barriodigital.notify.support.MessageProcessor;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** Consume q.evt.tramite (exchange evt.topic, binding tramite.#): bitácora de auditoría. */
@Slf4j
@Component
@RequiredArgsConstructor
public class TramiteEventConsumer {

    private final MessageProcessor processor;

    @RabbitListener(queues = RabbitTopology.Q_EVT_TRAMITE)
    public void onMessage(TramiteEvent evt, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long tag,
                          @Header(AmqpHeaders.RECEIVED_ROUTING_KEY) String routingKey) throws IOException {
        processor.process(channel, tag, RabbitTopology.Q_EVT_TRAMITE, routingKey, evt.eventId(), evt.correlationId(), () ->
            log.info("AUDITORIA trámite #{}: {} -> {} ({})", evt.tramiteId(), evt.estadoAnterior(), evt.estadoNuevo(), evt.type()));
    }
}

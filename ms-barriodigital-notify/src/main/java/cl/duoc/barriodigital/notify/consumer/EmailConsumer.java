package cl.duoc.barriodigital.notify.consumer;

import cl.duoc.barriodigital.notify.messaging.NotificationCommand;
import cl.duoc.barriodigital.notify.messaging.RabbitTopology;
import cl.duoc.barriodigital.notify.support.MessageProcessor;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** Consume q.cmd.email (exchange cmd.direct, routing key email.send). */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailConsumer {

    private final MessageProcessor processor;

    @Value("${notify.simulated-failure-recipient:error@barriodigital.test}")
    private String failureRecipient;

    @RabbitListener(queues = RabbitTopology.Q_EMAIL)
    public void onMessage(NotificationCommand cmd, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long tag,
                          @Header(AmqpHeaders.RECEIVED_ROUTING_KEY) String routingKey) throws IOException {
        processor.process(channel, tag, RabbitTopology.Q_EMAIL, routingKey, cmd.eventId(), cmd.correlationId(), () -> {
            if (failureRecipient.equalsIgnoreCase(cmd.to())) {
                throw new IllegalStateException("Fallo simulado al enviar correo a " + cmd.to() + " (dato de prueba)");
            }
            // Aquí iría el envío real (SMTP / SES). Para la demo se simula.
            log.info("Correo enviado a {} | asunto: {} | trámite #{}", cmd.to(), cmd.subject(), cmd.tramiteId());
        });
    }
}

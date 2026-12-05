package cl.duoc.barriodigital.notify.consumer;

import cl.duoc.barriodigital.notify.support.DeadLetterRegistry;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Lee las 3 DLQ y deja registro en el log de cada mensaje no entregado:
 * cola de origen, motivo (x-death), cantidad de veces y el contenido.
 * También lo guarda en DeadLetterRegistry (GET /api/dlq). Después confirma (ACK) para no reprocesarlo en un ciclo infinito.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeadLetterConsumer {

    private final DeadLetterRegistry registry;

    @RabbitListener(queues = {"q.cmd.email.dlq", "q.cmd.sms.dlq", "q.evt.tramite.dlq"},
            containerFactory = "dlqListenerFactory")
    public void onDeadLetter(Message message, Channel channel) throws IOException {
        MessageProperties props = message.getMessageProperties();
        String colaOrigen = "?";
        String motivo = "?";
        Object veces = "?";
        List<Map<String, ?>> xDeath = props.getXDeathHeader();
        if (xDeath != null && !xDeath.isEmpty()) {
            Map<String, ?> primero = xDeath.get(0);
            colaOrigen = String.valueOf(primero.get("queue"));
            motivo = String.valueOf(primero.get("reason"));
            veces = primero.get("count");
        }
        String contenido = new String(message.getBody(), StandardCharsets.UTF_8);
        registry.registrar(props.getConsumerQueue(), colaOrigen, motivo, veces, props.getMessageId(), contenido);
        log.warn("MENSAJE NO ENTREGADO (DLQ)\n  DLQ: {}\n  Cola de origen: {}\n  Motivo: {}\n  Veces: {}\n  messageId: {}\n  Contenido: {}",
                props.getConsumerQueue(), colaOrigen, motivo, veces, props.getMessageId(), contenido);
        channel.basicAck(props.getDeliveryTag(), false);
    }
}

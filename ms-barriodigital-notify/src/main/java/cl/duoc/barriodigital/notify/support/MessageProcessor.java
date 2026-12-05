package cl.duoc.barriodigital.notify.support;

import cl.duoc.barriodigital.notify.messaging.RabbitTopology;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lógica común de ACK / NACK / reintentos para todos los consumidores (ack-mode MANUAL).
 *
 *  - OK            -> basicAck                         ("ACK enviado")
 *  - Error, quedan -> basicNack(requeue=true)          (reintento: el broker reentrega el mensaje)
 *  - Error, agotado-> basicNack(requeue=false)         (RabbitMQ lo manda al DLX -> <cola>.dlq)
 */
@Slf4j
@Component
public class MessageProcessor {

    @FunctionalInterface
    public interface Work {
        void run() throws Exception;
    }

    @Value("${notify.retry.max-attempts:3}")
    private int maxAttempts;

    @Value("${notify.retry.backoff-ms:1500}")
    private long backoffMs;

    // intentos fallidos por eventId (en memoria; suficiente para la demo)
    private final Map<String, Integer> fallos = new ConcurrentHashMap<>();

    public void process(Channel channel, long deliveryTag, String queue, String routingKey,
                        String eventId, String correlationId, Work work) throws IOException {
        String id = (eventId != null) ? eventId : "sin-eventId-" + deliveryTag;

        log.info("Mensaje recibido\n  Queue: {}\n  Routing Key: {}\n  eventId: {}\n  correlationId: {}",
                queue, routingKey, id, correlationId);
        try {
            work.run();
            fallos.remove(id);
            log.info("Procesamiento exitoso");
            channel.basicAck(deliveryTag, false);
            log.info("ACK enviado");
        } catch (Exception e) {
            int intento = fallos.merge(id, 1, Integer::sum);
            log.error("ERROR: {}", e.getMessage());
            if (intento < maxAttempts) {
                log.warn("NACK enviado (requeue=true) - reintento {}/{} en {} ms", intento, maxAttempts, backoffMs);
                pausa();
                channel.basicNack(deliveryTag, false, true);
            } else {
                fallos.remove(id);
                log.warn("NACK enviado (requeue=false) - reintentos agotados ({}/{}) -> DLQ {}",
                        intento, maxAttempts, RabbitTopology.dlq(queue));
                channel.basicNack(deliveryTag, false, false);
            }
        }
    }

    private void pausa() {
        try {
            Thread.sleep(backoffMs);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}

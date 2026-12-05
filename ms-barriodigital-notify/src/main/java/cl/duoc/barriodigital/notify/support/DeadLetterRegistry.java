package cl.duoc.barriodigital.notify.support;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedDeque;

/** Últimos mensajes no entregados leídos desde las DLQ (además del log). Se consultan en GET /api/dlq. */
@Component
public class DeadLetterRegistry {

    private static final int MAXIMO = 100;
    private final Deque<Map<String, Object>> registros = new ConcurrentLinkedDeque<>();

    public void registrar(String dlq, String colaOrigen, String motivo, Object veces, String messageId, String contenido) {
        registros.addFirst(Map.of(
                "registradoEn", Instant.now().toString(),
                "dlq", dlq,
                "colaOrigen", colaOrigen,
                "motivo", motivo,
                "veces", String.valueOf(veces),
                "messageId", String.valueOf(messageId),
                "contenido", contenido));
        while (registros.size() > MAXIMO) {
            registros.pollLast();
        }
    }

    public List<Map<String, Object>> listar() {
        return new ArrayList<>(registros);
    }
}

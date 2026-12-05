package cl.duoc.barriodigital.consumer.support;

import cl.duoc.barriodigital.consumer.model.EventoFallido;
import cl.duoc.barriodigital.consumer.repository.EventoFallidoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.listener.ConsumerRecordRecoverer;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * Se ejecuta cuando un mensaje agotó sus reintentos o es no-reintentable (inválido).
 * Registra el error con tópico/partición/offset y guarda el mensaje en EVENTOS_FALLIDOS,
 * de modo que un mensaje defectuoso NUNCA bloquea la partición ni se pierde en silencio.
 * (No se usa un tercer tópico "DLT" porque la guía fija exactamente 2 tópicos por caso.)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FailedEventRecoverer implements ConsumerRecordRecoverer {

    private final EventoFallidoRepository repository;

    @Override
    public void accept(ConsumerRecord<?, ?> record, Exception exception) {
        Throwable causa = (exception.getCause() != null) ? exception.getCause() : exception;
        String payload = (causa instanceof DeserializationException de && de.getData() != null)
                ? new String(de.getData(), StandardCharsets.UTF_8)
                : String.valueOf(record.value());

        log.error("EVENTO DESCARTADO topic={} partition={} offset={} key={} causa={}: {}",
                record.topic(), record.partition(), record.offset(), record.key(),
                causa.getClass().getSimpleName(), causa.getMessage());
        try {
            repository.save(EventoFallido.builder()
                    .topic(record.topic())
                    .kafkaPartition(record.partition())
                    .kafkaOffset(record.offset())
                    .recordKey(record.key() != null ? cortar(String.valueOf(record.key()), 200) : null)
                    .payload(cortar(payload, 3900))
                    .error(cortar(causa.getClass().getSimpleName() + ": " + causa.getMessage(), 1000))
                    .fecha(LocalDateTime.now())
                    .build());
        } catch (Exception e) {
            log.error("No se pudo guardar el evento fallido (topic={} offset={}): {}",
                    record.topic(), record.offset(), e.getMessage());
        }
    }

    private static String cortar(String s, int max) {
        return (s == null || s.length() <= max) ? s : s.substring(0, max);
    }
}

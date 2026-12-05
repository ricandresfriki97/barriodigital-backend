package cl.duoc.barriodigital.consumer.listener;

import cl.duoc.barriodigital.consumer.dto.TramiteEventDto;
import cl.duoc.barriodigital.consumer.service.ReportService;
import cl.duoc.barriodigital.consumer.support.EventValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Consume tramites-eventos (group barriodigital-reportes) y alimenta la reportería (KPIs). */
@Slf4j
@Component
@RequiredArgsConstructor
public class EventosListener {

    private final EventValidator validator;
    private final ReportService reportService;

    @KafkaListener(id = "reportes",
            topics = "${app.kafka.topic-eventos}",
            groupId = "${app.kafka.group-eventos}",
            clientIdPrefix = "reportes-${HOSTNAME:local}",
            containerFactory = "eventosListenerFactory")
    public void onEvento(ConsumerRecord<String, TramiteEventDto> record) {
        TramiteEventDto evento = record.value();
        log.info("Evento recibido topic={} partition={} offset={} key={} eventType={}",
                record.topic(), record.partition(), record.offset(), record.key(),
                evento != null ? evento.eventType() : "null");

        validator.validate(evento);   // si es inválido -> EventValidationException (no se reintenta)
        boolean nuevo = reportService.registrar(evento, record.topic(), record.partition(), record.offset());

        log.info("Evento procesado eventId={} tramiteId={} estado={} nuevo={}",
                evento.eventId(), evento.data().tramiteId(), evento.data().estado(), nuevo);
    }
}

package cl.duoc.barriodigital.consumer.listener;

import cl.duoc.barriodigital.consumer.dto.AuditEventDto;
import cl.duoc.barriodigital.consumer.service.AuditService;
import cl.duoc.barriodigital.consumer.support.EventValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Consume tramites-auditoria (group barriodigital-auditoria) y mantiene la bitácora de trazabilidad. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditoriaListener {

    private final EventValidator validator;
    private final AuditService auditService;

    @KafkaListener(id = "auditoria",
            topics = "${app.kafka.topic-auditoria}",
            groupId = "${app.kafka.group-auditoria}",
            clientIdPrefix = "auditoria-${HOSTNAME:local}",
            containerFactory = "auditoriaListenerFactory")
    public void onAuditoria(ConsumerRecord<String, AuditEventDto> record) {
        AuditEventDto evento = record.value();
        log.info("Auditoria recibida topic={} partition={} offset={} key={} action={}",
                record.topic(), record.partition(), record.offset(), record.key(),
                evento != null ? evento.action() : "null");

        validator.validate(evento);
        boolean nuevo = auditService.registrar(evento, record.topic(), record.partition(), record.offset());

        log.info("Auditoria procesada eventId={} actor={} action={} entityId={} nuevo={}",
                evento.eventId(), evento.actor(), evento.action(), evento.entityId(), nuevo);
    }
}

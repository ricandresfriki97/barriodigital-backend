package cl.duoc.barriodigital.consumer.service;

import cl.duoc.barriodigital.consumer.dto.AuditEventDto;
import cl.duoc.barriodigital.consumer.model.AuditoriaRegistro;
import cl.duoc.barriodigital.consumer.model.EventoFallido;
import cl.duoc.barriodigital.consumer.repository.AuditoriaRegistroRepository;
import cl.duoc.barriodigital.consumer.repository.EventoFallidoRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Lógica de auditoría / trazabilidad: independiente de Kafka. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditoriaRegistroRepository repository;
    private final EventoFallidoRepository fallidoRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public boolean registrar(AuditEventDto evt, String topic, int partition, long offset) {
        if (repository.existsById(evt.eventId())) {
            log.warn("Auditoria duplicada ignorada eventId={} topic={} partition={} offset={}",
                    evt.eventId(), topic, partition, offset);
            return false;
        }
        repository.save(AuditoriaRegistro.builder()
                .eventId(evt.eventId())
                .occurredAt(evt.occurredAt())
                .actor(evt.actor())
                .actorRoles(evt.actorRoles())
                .action(evt.action())
                .entity(evt.entity())
                .entityId(evt.entityId())
                .correlationId(evt.correlationId())
                .detalle(aTexto(evt.data()))
                .topic(topic)
                .kafkaPartition(partition)
                .kafkaOffset(offset)
                .recibidoEn(LocalDateTime.now())
                .build());
        return true;
    }

    @Transactional(readOnly = true)
    public List<AuditoriaRegistro> ultimos(int limit, String entityId) {
        PageRequest page = PageRequest.of(0, clamp(limit), Sort.by(Sort.Direction.DESC, "recibidoEn"));
        return (entityId != null && !entityId.isBlank())
                ? repository.findByEntityId(entityId, page)
                : repository.findAll(page).getContent();
    }

    @Transactional(readOnly = true)
    public List<EventoFallido> fallidos(int limit) {
        return fallidoRepository.findAll(PageRequest.of(0, clamp(limit), Sort.by(Sort.Direction.DESC, "fecha"))).getContent();
    }

    private String aTexto(Object data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (JsonProcessingException e) {
            return String.valueOf(data);
        }
    }

    private static int clamp(int limit) {
        return Math.max(1, Math.min(limit, 200));
    }
}

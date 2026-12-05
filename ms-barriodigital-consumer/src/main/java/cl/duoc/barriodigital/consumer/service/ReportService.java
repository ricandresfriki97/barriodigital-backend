package cl.duoc.barriodigital.consumer.service;

import cl.duoc.barriodigital.consumer.dto.TramiteEventDto;
import cl.duoc.barriodigital.consumer.model.EventoNegocio;
import cl.duoc.barriodigital.consumer.repository.EventoNegocioRepository;
import cl.duoc.barriodigital.consumer.web.KpiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lógica de reportería: independiente de Kafka (no conoce topics, consumers ni serializers). */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReportService {

    private final EventoNegocioRepository repository;

    /** Idempotente: Kafka entrega "al menos una vez"; si el eventId ya existe, se ignora. */
    @Transactional
    public boolean registrar(TramiteEventDto evt, String topic, int partition, long offset) {
        if (repository.existsById(evt.eventId())) {
            log.warn("Evento duplicado ignorado eventId={} topic={} partition={} offset={}",
                    evt.eventId(), topic, partition, offset);
            return false;
        }
        TramiteEventDto.Data d = evt.data();
        repository.save(EventoNegocio.builder()
                .eventId(evt.eventId())
                .eventType(evt.eventType())
                .occurredAt(evt.occurredAt())
                .tramiteId(d.tramiteId())
                .tipoTramiteId(d.tipoTramiteId())
                .estado(d.estado())
                .estadoAnterior(d.estadoAnterior())
                .vecinoSub(d.vecinoSub())
                .topic(topic)
                .kafkaPartition(partition)
                .kafkaOffset(offset)
                .recibidoEn(LocalDateTime.now())
                .build());
        return true;
    }

    @Transactional(readOnly = true)
    public KpiResponse kpis() {
        Map<String, Long> porEstado = new LinkedHashMap<>();
        repository.contarPorEstado().forEach(f -> porEstado.put(String.valueOf(f[0]), ((Number) f[1]).longValue()));

        Map<String, Long> porTipo = new LinkedHashMap<>();
        repository.ingresadosPorTipo().forEach(f -> porTipo.put(String.valueOf(f[0]), ((Number) f[1]).longValue()));

        return new KpiResponse(
                repository.count(),
                repository.countByEventType("TRAMITE_INGRESADO"),
                porEstado,
                porTipo,
                repository.ultimoEvento(),
                Instant.now().toString());
    }

    @Transactional(readOnly = true)
    public List<EventoNegocio> ultimos(int limit) {
        int n = Math.max(1, Math.min(limit, 200));
        return repository.findAll(PageRequest.of(0, n, Sort.by(Sort.Direction.DESC, "recibidoEn"))).getContent();
    }
}

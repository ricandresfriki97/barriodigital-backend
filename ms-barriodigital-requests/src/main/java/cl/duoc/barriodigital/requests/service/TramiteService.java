package cl.duoc.barriodigital.requests.service;

import cl.duoc.barriodigital.requests.exception.EstadoInvalidoException;
import cl.duoc.barriodigital.requests.exception.TramiteNotFoundException;
import cl.duoc.barriodigital.requests.kafka.TramiteKafkaPublisher;
import cl.duoc.barriodigital.requests.messaging.NotificationPublisher;
import cl.duoc.barriodigital.requests.model.EstadoTramite;
import cl.duoc.barriodigital.requests.model.Tramite;
import cl.duoc.barriodigital.requests.repository.TramiteRepository;
import cl.duoc.barriodigital.requests.support.ActorContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TramiteService {

    private final TramiteRepository repository;
    private final NotificationPublisher rabbitPublisher;     // EP2: notificaciones email/sms por RabbitMQ
    private final TramiteKafkaPublisher kafkaPublisher;      // EP3: eventos de negocio y auditoría por Kafka

    // INGRESADO -> ADMITIDO -> EN_GESTION -> EN_TERRENO -> RESUELTO. RECHAZADO desde cualquier estado no final.
    private static final Map<EstadoTramite, Set<EstadoTramite>> TRANSICIONES_VALIDAS = Map.of(
        EstadoTramite.INGRESADO, Set.of(EstadoTramite.ADMITIDO, EstadoTramite.RECHAZADO),
        EstadoTramite.ADMITIDO, Set.of(EstadoTramite.EN_GESTION, EstadoTramite.RECHAZADO),
        EstadoTramite.EN_GESTION, Set.of(EstadoTramite.EN_TERRENO, EstadoTramite.RECHAZADO),
        EstadoTramite.EN_TERRENO, Set.of(EstadoTramite.RESUELTO, EstadoTramite.RECHAZADO),
        EstadoTramite.RESUELTO, Set.of(),
        EstadoTramite.RECHAZADO, Set.of()
    );

    public Tramite crear(Long tipoTramiteId, String descripcion, String direccion,
                         String email, String telefono, ActorContext ctx) {
        Tramite guardado = repository.save(Tramite.builder()
            .tipoTramiteId(tipoTramiteId)
            .vecinoSub(ctx.sub())
            .vecinoEmail(email)
            .vecinoTelefono(telefono)
            .descripcion(descripcion)
            .direccion(direccion)
            .estado(EstadoTramite.INGRESADO)
            .build());
        rabbitPublisher.tramiteCreado(guardado, ctx.correlationId());
        kafkaPublisher.tramiteIngresado(guardado, ctx);
        return guardado;
    }

    public List<Tramite> listarTodos() {
        return repository.findAll();
    }

    public List<Tramite> listarPorVecino(String vecinoSub) {
        return repository.findByVecinoSub(vecinoSub);
    }

    public Tramite obtenerPorId(Long id) {
        return repository.findById(id).orElseThrow(() -> new TramiteNotFoundException(id));
    }

    public Tramite cambiarEstado(Long id, EstadoTramite nuevoEstado, ActorContext ctx) {
        Tramite tramite = obtenerPorId(id);
        Set<EstadoTramite> siguientesValidos = TRANSICIONES_VALIDAS.get(tramite.getEstado());

        if (siguientesValidos == null || !siguientesValidos.contains(nuevoEstado)) {
            throw new EstadoInvalidoException(tramite.getEstado(), nuevoEstado);   // regla inválida: no se publica nada
        }

        EstadoTramite anterior = tramite.getEstado();
        tramite.setEstado(nuevoEstado);
        Tramite guardado = repository.save(tramite);
        rabbitPublisher.estadoCambiado(guardado, anterior, ctx.correlationId());
        kafkaPublisher.estadoCambiado(guardado, anterior, ctx);
        return guardado;
    }
}

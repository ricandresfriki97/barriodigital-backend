package cl.duoc.barriodigital.consumer.repository;

import cl.duoc.barriodigital.consumer.model.EventoNegocio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface EventoNegocioRepository extends JpaRepository<EventoNegocio, String> {

    long countByEventType(String eventType);

    @Query("select e.estado, count(e) from EventoNegocio e group by e.estado")
    List<Object[]> contarPorEstado();

    @Query("select e.tipoTramiteId, count(e) from EventoNegocio e where e.eventType = 'TRAMITE_INGRESADO' group by e.tipoTramiteId")
    List<Object[]> ingresadosPorTipo();

    @Query("select max(e.occurredAt) from EventoNegocio e")
    String ultimoEvento();
}

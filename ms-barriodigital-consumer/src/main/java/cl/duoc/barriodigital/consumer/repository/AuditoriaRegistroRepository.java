package cl.duoc.barriodigital.consumer.repository;

import cl.duoc.barriodigital.consumer.model.AuditoriaRegistro;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditoriaRegistroRepository extends JpaRepository<AuditoriaRegistro, String> {
    List<AuditoriaRegistro> findByEntityId(String entityId, Pageable pageable);
}

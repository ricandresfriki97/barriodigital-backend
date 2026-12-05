package cl.duoc.barriodigital.requests.repository;

import cl.duoc.barriodigital.requests.model.Tramite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TramiteRepository extends JpaRepository<Tramite, Long> {
    List<Tramite> findByVecinoSub(String vecinoSub);
}

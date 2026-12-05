package cl.duoc.barriodigital.catalog.service;

import cl.duoc.barriodigital.catalog.exception.CupoAgotadoException;
import cl.duoc.barriodigital.catalog.exception.TipoTramiteNotFoundException;
import cl.duoc.barriodigital.catalog.model.TipoTramite;
import cl.duoc.barriodigital.catalog.repository.TipoTramiteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TipoTramiteService {

    private final TipoTramiteRepository repository;

    public TipoTramite crear(String nombre, String descripcion, Integer cupoDiario) {
        TipoTramite tipo = TipoTramite.builder()
            .nombre(nombre).descripcion(descripcion)
            .cupoDiario(cupoDiario).cupoDisponible(cupoDiario)
            .build();
        return repository.save(tipo);
    }

    public List<TipoTramite> listar() {
        return repository.findAll();
    }

    public TipoTramite obtenerPorId(Long id) {
        return repository.findById(id).orElseThrow(() -> new TipoTramiteNotFoundException(id));
    }

    public TipoTramite actualizar(Long id, String nombre, String descripcion, Integer cupoDiario) {
        TipoTramite tipo = obtenerPorId(id);
        tipo.setNombre(nombre);
        tipo.setDescripcion(descripcion);
        tipo.setCupoDiario(cupoDiario);
        return repository.save(tipo);
    }

    public void eliminar(Long id) {
        repository.delete(obtenerPorId(id));
    }

    @Transactional
    public TipoTramite decrementarCupo(Long id) {
        TipoTramite tipo = obtenerPorId(id);
        if (tipo.getCupoDisponible() == null || tipo.getCupoDisponible() <= 0) {
            throw new CupoAgotadoException(tipo.getNombre());
        }
        tipo.setCupoDisponible(tipo.getCupoDisponible() - 1);
        return repository.save(tipo);
    }

    // Reinicia el cupo disponible de todos los tipos de trámite todos los días a medianoche (hora Chile).
    @Scheduled(cron = "0 0 0 * * *", zone = "America/Santiago")
    @Transactional
    public void reiniciarCuposDiarios() {
        List<TipoTramite> tipos = repository.findAll();
        tipos.forEach(t -> t.setCupoDisponible(t.getCupoDiario()));
        repository.saveAll(tipos);
    }
}

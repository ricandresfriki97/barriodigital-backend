package cl.duoc.barriodigital.catalog.controller;

import cl.duoc.barriodigital.catalog.dto.TipoTramiteRequest;
import cl.duoc.barriodigital.catalog.dto.TipoTramiteResponse;
import cl.duoc.barriodigital.catalog.model.TipoTramite;
import cl.duoc.barriodigital.catalog.service.TipoTramiteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tipos-tramite")
@RequiredArgsConstructor
public class TipoTramiteController {

    private final TipoTramiteService service;

    @GetMapping
    public List<TipoTramiteResponse> listar() {
        return service.listar().stream().map(TipoTramiteResponse::from).toList();
    }

    @GetMapping("/{id}")
    public TipoTramiteResponse obtener(@PathVariable Long id) {
        return TipoTramiteResponse.from(service.obtenerPorId(id));
    }

    @PostMapping
    public ResponseEntity<TipoTramiteResponse> crear(@Valid @RequestBody TipoTramiteRequest request) {
        TipoTramite creado = service.crear(request.nombre(), request.descripcion(), request.cupoDiario());
        return ResponseEntity.status(HttpStatus.CREATED).body(TipoTramiteResponse.from(creado));
    }

    @PutMapping("/{id}")
    public TipoTramiteResponse actualizar(@PathVariable Long id, @Valid @RequestBody TipoTramiteRequest request) {
        TipoTramite actualizado = service.actualizar(id, request.nombre(), request.descripcion(), request.cupoDiario());
        return TipoTramiteResponse.from(actualizado);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/decrementar-cupo")
    public TipoTramiteResponse decrementarCupo(@PathVariable Long id) {
        return TipoTramiteResponse.from(service.decrementarCupo(id));
    }
}

package cl.duoc.barriodigital.bff.controller;

import cl.duoc.barriodigital.bff.client.CatalogServiceClient;
import cl.duoc.barriodigital.bff.dto.TipoTramiteRequest;
import cl.duoc.barriodigital.bff.dto.TipoTramiteResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/catalog")
@RequiredArgsConstructor
public class CatalogController {

    private final CatalogServiceClient catalogClient;

    @GetMapping
    public List<TipoTramiteResponse> listar() {
        return catalogClient.listar();
    }

    @GetMapping("/{id}")
    public TipoTramiteResponse obtener(@PathVariable Long id) {
        return catalogClient.obtenerPorId(id);
    }

    @PostMapping
    public ResponseEntity<TipoTramiteResponse> crear(@Valid @RequestBody TipoTramiteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogClient.crear(request));
    }

    @PutMapping("/{id}")
    public TipoTramiteResponse actualizar(@PathVariable Long id, @Valid @RequestBody TipoTramiteRequest request) {
        return catalogClient.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        catalogClient.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}

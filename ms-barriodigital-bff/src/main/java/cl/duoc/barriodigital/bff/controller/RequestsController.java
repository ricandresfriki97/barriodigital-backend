package cl.duoc.barriodigital.bff.controller;

import cl.duoc.barriodigital.bff.client.CatalogServiceClient;
import cl.duoc.barriodigital.bff.client.RequestsServiceClient;
import cl.duoc.barriodigital.bff.dto.CambiarEstadoRequest;
import cl.duoc.barriodigital.bff.dto.CrearTramiteRequest;
import cl.duoc.barriodigital.bff.dto.TramiteResponse;
import cl.duoc.barriodigital.bff.support.CallerContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/requests")
@RequiredArgsConstructor
public class RequestsController {

    private final RequestsServiceClient requestsClient;
    private final CatalogServiceClient catalogClient;

    @PostMapping
    public ResponseEntity<TramiteResponse> crear(@Valid @RequestBody CrearTramiteRequest request,
                                                  @AuthenticationPrincipal Jwt jwt,
                                                  @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId) {
        TramiteResponse creado = requestsClient.crear(request, CallerContext.from(jwt, correlationId));
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @GetMapping
    public List<TramiteResponse> listarTodos() {
        return requestsClient.listarTodos();
    }

    @GetMapping("/mine")
    public List<TramiteResponse> listarPropios(@AuthenticationPrincipal Jwt jwt) {
        return requestsClient.listarPorVecino(jwt.getSubject());
    }

    @GetMapping("/{id}")
    public TramiteResponse obtener(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        TramiteResponse tramite = requestsClient.obtenerPorId(id);
        CallerContext ctx = CallerContext.from(jwt, null);
        boolean esGestor = ctx.tieneRol("ADMIN") || ctx.tieneRol("FUNCIONARIO");
        boolean esPropio = tramite.vecinoSub().equals(jwt.getSubject());
        if (!esGestor && !esPropio) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puede consultar trámites de otro vecino");
        }
        return tramite;
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<TramiteResponse> cambiarEstado(@PathVariable Long id,
                                                          @Valid @RequestBody CambiarEstadoRequest body,
                                                          @AuthenticationPrincipal Jwt jwt,
                                                          @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId) {
        CallerContext ctx = CallerContext.from(jwt, correlationId);
        // Regla de negocio: admitir exige cupo diario. El BFF coordina catálogo -> requests:
        // si no hay cupo (409), el estado NO se toca.
        if ("ADMITIDO".equalsIgnoreCase(body.nuevoEstado())) {
            TramiteResponse actual = requestsClient.obtenerPorId(id);
            catalogClient.decrementarCupo(actual.tipoTramiteId());
        }
        return ResponseEntity.ok(requestsClient.cambiarEstado(id, body.nuevoEstado(), ctx));
    }
}

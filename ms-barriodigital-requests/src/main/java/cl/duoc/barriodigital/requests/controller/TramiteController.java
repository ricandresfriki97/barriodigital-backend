package cl.duoc.barriodigital.requests.controller;

import cl.duoc.barriodigital.requests.dto.CambiarEstadoRequest;
import cl.duoc.barriodigital.requests.dto.CrearTramiteRequest;
import cl.duoc.barriodigital.requests.dto.TramiteResponse;
import cl.duoc.barriodigital.requests.model.EstadoTramite;
import cl.duoc.barriodigital.requests.model.Tramite;
import cl.duoc.barriodigital.requests.service.TramiteService;
import cl.duoc.barriodigital.requests.support.ActorContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

// Solo lo alcanza el BFF (o Postman directo en la demo); no se expone a internet en producción.
@RestController
@RequestMapping({"/tramites", "/api/requests"})
@RequiredArgsConstructor
public class TramiteController {

    private final TramiteService service;

    @PostMapping
    public ResponseEntity<TramiteResponse> crear(
            @Valid @RequestBody CrearTramiteRequest request,
            @RequestHeader(value = "X-User-Sub", required = false) String sub,
            @RequestHeader(value = "X-User-Name", required = false) String name,
            @RequestHeader(value = "X-User-Roles", required = false) String roles,
            @RequestHeader(value = "X-User-Email", required = false) String headerEmail,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId) {
        String email = (request.emailNotificacion() != null) ? request.emailNotificacion() : headerEmail;
        Tramite creado = service.crear(request.tipoTramiteId(), request.descripcion(), request.direccion(),
                email, request.telefonoNotificacion(), ActorContext.of(sub, name, roles, correlationId));
        return ResponseEntity.status(HttpStatus.CREATED).body(TramiteResponse.from(creado));
    }

    @GetMapping
    public List<TramiteResponse> listar(@RequestParam(required = false) String vecinoSub) {
        List<Tramite> tramites = (vecinoSub != null) ? service.listarPorVecino(vecinoSub) : service.listarTodos();
        return tramites.stream().map(TramiteResponse::from).toList();
    }

    @GetMapping("/{id}")
    public TramiteResponse obtener(@PathVariable Long id) {
        return TramiteResponse.from(service.obtenerPorId(id));
    }

    @PatchMapping("/{id}/estado")
    public TramiteResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambiarEstadoRequest body,
            @RequestHeader(value = "X-User-Sub", required = false) String sub,
            @RequestHeader(value = "X-User-Name", required = false) String name,
            @RequestHeader(value = "X-User-Roles", required = false) String roles,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId) {
        EstadoTramite nuevo = EstadoTramite.valueOf(body.nuevoEstado().toUpperCase());
        return TramiteResponse.from(service.cambiarEstado(id, nuevo, ActorContext.of(sub, name, roles, correlationId)));
    }

    // Alias de compatibilidad (PUT /{id}/status), misma lógica.
    @PutMapping("/{id}/status")
    public TramiteResponse cambiarEstadoCompat(@PathVariable Long id, @RequestBody Map<String, String> body,
            @RequestHeader(value = "X-User-Sub", required = false) String sub,
            @RequestHeader(value = "X-User-Name", required = false) String name,
            @RequestHeader(value = "X-User-Roles", required = false) String roles,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId) {
        String valor = body.getOrDefault("status", body.get("estado"));
        if (valor == null) {
            throw new IllegalArgumentException("el body debe incluir \"status\" (o \"estado\")");
        }
        return TramiteResponse.from(service.cambiarEstado(id, EstadoTramite.valueOf(valor.toUpperCase()),
                ActorContext.of(sub, name, roles, correlationId)));
    }
}

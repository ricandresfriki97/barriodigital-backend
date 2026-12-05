package cl.duoc.barriodigital.rabbitadmin.web;

import cl.duoc.barriodigital.rabbitadmin.dto.Requests;
import cl.duoc.barriodigital.rabbitadmin.service.RabbitAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** API REST del administrador RabbitMQ (puerto 8086). */
@RestController
@RequestMapping("/api/rabbitmq")
@RequiredArgsConstructor
public class RabbitAdminController {

    private final RabbitAdminService service;

    @GetMapping("/cluster")
    public Map<String, Object> cluster() {
        return service.cluster();
    }

    // ---- Colas ----
    @GetMapping("/queues")
    public List<Map<String, Object>> colas() {
        return service.listarColas();
    }

    @PostMapping("/queues")
    public ResponseEntity<Map<String, Object>> crearCola(@Valid @RequestBody Requests.CreateQueue req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.crearCola(req.name(), req.type(), Boolean.TRUE.equals(req.withDlq())));
    }

    @DeleteMapping("/queues/{name}")
    public ResponseEntity<Void> eliminarCola(@PathVariable String name) {
        service.eliminarCola(name);
        return ResponseEntity.noContent().build();
    }

    // ---- Exchanges ----
    @GetMapping("/exchanges")
    public List<Map<String, Object>> exchanges() {
        return service.listarExchanges();
    }

    @PostMapping("/exchanges")
    public ResponseEntity<Map<String, Object>> crearExchange(@Valid @RequestBody Requests.CreateExchange req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crearExchange(req.name(), req.type()));
    }

    @DeleteMapping("/exchanges/{name}")
    public ResponseEntity<Void> eliminarExchange(@PathVariable String name) {
        service.eliminarExchange(name);
        return ResponseEntity.noContent().build();
    }

    // ---- Bindings ----
    @GetMapping("/bindings")
    public List<Map<String, Object>> bindings() {
        return service.listarBindings();
    }

    @PostMapping("/bindings")
    public ResponseEntity<Map<String, Object>> crearBinding(@Valid @RequestBody Requests.CreateBinding req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.crearBinding(req.exchange(), req.queue(), req.routingKey()));
    }

    @DeleteMapping("/bindings")
    public ResponseEntity<Void> eliminarBinding(@RequestParam String exchange, @RequestParam String queue,
                                                @RequestParam String routingKey) {
        service.eliminarBinding(exchange, queue, routingKey);
        return ResponseEntity.noContent().build();
    }
}

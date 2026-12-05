package cl.duoc.barriodigital.notify.web;

import cl.duoc.barriodigital.notify.support.DeadLetterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Evidencia de los mensajes no entregados que llegaron a las DLQ (puerto 8083). */
@RestController
@RequestMapping("/api/dlq")
@RequiredArgsConstructor
public class DeadLetterController {

    private final DeadLetterRegistry registry;

    @GetMapping
    public List<Map<String, Object>> mensajesNoEntregados() {
        return registry.listar();
    }
}

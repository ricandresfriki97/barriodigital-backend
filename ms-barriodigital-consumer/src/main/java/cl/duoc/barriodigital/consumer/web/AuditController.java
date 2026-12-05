package cl.duoc.barriodigital.consumer.web;

import cl.duoc.barriodigital.consumer.model.AuditoriaRegistro;
import cl.duoc.barriodigital.consumer.model.EventoFallido;
import cl.duoc.barriodigital.consumer.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Consulta de la bitácora de auditoría y de los mensajes descartados. */
@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    @GetMapping
    public List<AuditoriaRegistro> auditoria(@RequestParam(defaultValue = "50") int limit,
                                             @RequestParam(required = false) String entityId) {
        return auditService.ultimos(limit, entityId);
    }

    @GetMapping("/failed")
    public List<EventoFallido> fallidos(@RequestParam(defaultValue = "50") int limit) {
        return auditService.fallidos(limit);
    }
}

package cl.duoc.barriodigital.bff.controller;

import cl.duoc.barriodigital.bff.client.ConsumerServiceClient;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Bitácora de auditoría y mensajes descartados (solo ADMIN, ver SecurityConfig). */
@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class AuditController {

    private final ConsumerServiceClient consumerClient;

    @GetMapping
    public Object auditoria(@RequestParam(defaultValue = "50") int limit,
                            @RequestParam(required = false) String entityId) {
        return consumerClient.auditoria(limit, entityId);
    }

    @GetMapping("/failed")
    public Object fallidos(@RequestParam(defaultValue = "50") int limit) {
        return consumerClient.fallidos(limit);
    }
}

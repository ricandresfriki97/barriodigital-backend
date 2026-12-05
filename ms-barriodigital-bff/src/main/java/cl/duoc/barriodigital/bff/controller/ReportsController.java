package cl.duoc.barriodigital.bff.controller;

import cl.duoc.barriodigital.bff.client.ConsumerServiceClient;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Reportería calculada por el consumidor Kafka (ADMIN / FUNCIONARIO, ver SecurityConfig). */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportsController {

    private final ConsumerServiceClient consumerClient;

    @GetMapping("/kpis")
    public Object kpis() {
        return consumerClient.kpis();
    }

    @GetMapping("/events")
    public Object eventos(@RequestParam(defaultValue = "20") int limit) {
        return consumerClient.eventos(limit);
    }
}

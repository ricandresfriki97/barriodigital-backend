package cl.duoc.barriodigital.consumer.web;

import cl.duoc.barriodigital.consumer.model.EventoNegocio;
import cl.duoc.barriodigital.consumer.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Reportería (KPIs) calculada a partir de los eventos consumidos de Kafka. */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/kpis")
    public KpiResponse kpis() {
        return reportService.kpis();
    }

    @GetMapping("/events")
    public List<EventoNegocio> eventos(@RequestParam(defaultValue = "50") int limit) {
        return reportService.ultimos(limit);
    }
}

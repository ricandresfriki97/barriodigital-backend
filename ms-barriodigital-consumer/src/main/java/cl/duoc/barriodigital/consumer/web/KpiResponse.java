package cl.duoc.barriodigital.consumer.web;

import java.util.Map;

public record KpiResponse(
        long totalEventos,
        long tramitesIngresados,
        Map<String, Long> eventosPorEstado,
        Map<String, Long> ingresadosPorTipoTramite,
        String ultimoEvento,
        String generadoEn) {}

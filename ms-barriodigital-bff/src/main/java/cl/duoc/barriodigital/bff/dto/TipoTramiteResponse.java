package cl.duoc.barriodigital.bff.dto;

public record TipoTramiteResponse(
    Long id,
    String nombre,
    String descripcion,
    Integer cupoDiario,
    Integer cupoDisponible
) {}

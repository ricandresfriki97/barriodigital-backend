package cl.duoc.barriodigital.catalog.dto;

import cl.duoc.barriodigital.catalog.model.TipoTramite;

public record TipoTramiteResponse(
    Long id,
    String nombre,
    String descripcion,
    Integer cupoDiario,
    Integer cupoDisponible
) {
    public static TipoTramiteResponse from(TipoTramite t) {
        return new TipoTramiteResponse(t.getId(), t.getNombre(), t.getDescripcion(), t.getCupoDiario(), t.getCupoDisponible());
    }
}

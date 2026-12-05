package cl.duoc.barriodigital.requests.dto;

import cl.duoc.barriodigital.requests.model.Tramite;

public record TramiteResponse(
    Long id,
    Long tipoTramiteId,
    String vecinoSub,
    String vecinoEmail,
    String vecinoTelefono,
    String descripcion,
    String direccion,
    String estado,
    String fechaCreacion,
    String fechaActualizacion
) {
    public static TramiteResponse from(Tramite t) {
        return new TramiteResponse(
            t.getId(), t.getTipoTramiteId(), t.getVecinoSub(), t.getVecinoEmail(), t.getVecinoTelefono(),
            t.getDescripcion(), t.getDireccion(), t.getEstado().name(),
            t.getFechaCreacion().toString(), t.getFechaActualizacion().toString()
        );
    }
}

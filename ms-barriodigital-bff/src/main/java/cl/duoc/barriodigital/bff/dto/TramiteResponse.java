package cl.duoc.barriodigital.bff.dto;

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
) {}

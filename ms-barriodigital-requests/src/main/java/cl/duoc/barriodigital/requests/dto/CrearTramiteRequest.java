package cl.duoc.barriodigital.requests.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CrearTramiteRequest(
    @NotNull(message = "tipoTramiteId es obligatorio") Long tipoTramiteId,
    @NotBlank(message = "descripcion es obligatoria") String descripcion,
    String direccion,
    @Email(message = "emailNotificacion no es un correo valido") String emailNotificacion,
    String telefonoNotificacion
) {}

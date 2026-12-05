package cl.duoc.barriodigital.requests.dto;

import jakarta.validation.constraints.NotBlank;

public record CambiarEstadoRequest(
    @NotBlank(message = "nuevoEstado es obligatorio") String nuevoEstado
) {}

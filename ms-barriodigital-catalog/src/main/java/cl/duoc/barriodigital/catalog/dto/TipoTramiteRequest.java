package cl.duoc.barriodigital.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record TipoTramiteRequest(
    @NotBlank(message = "nombre es obligatorio") String nombre,
    String descripcion,
    @NotNull(message = "cupoDiario es obligatorio") @Positive(message = "cupoDiario debe ser mayor a 0") Integer cupoDiario
) {}

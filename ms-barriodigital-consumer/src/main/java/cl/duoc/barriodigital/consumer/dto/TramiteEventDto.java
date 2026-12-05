package cl.duoc.barriodigital.consumer.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Evento de negocio recibido desde tramites-eventos. */
public record TramiteEventDto(
        @NotBlank(message = "eventId es obligatorio") String eventId,
        @NotBlank(message = "eventType es obligatorio") String eventType,
        @NotBlank(message = "occurredAt es obligatorio") String occurredAt,
        @NotNull(message = "data es obligatorio") @Valid Data data) {

    public record Data(
            @NotNull(message = "tramiteId es obligatorio") Long tramiteId,
            Long tipoTramiteId,
            String vecinoSub,
            String estadoAnterior,
            @NotBlank(message = "estado es obligatorio") String estado) {}
}

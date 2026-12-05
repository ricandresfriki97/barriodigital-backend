package cl.duoc.barriodigital.consumer.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

/** Evento de auditoría recibido desde tramites-auditoria. */
public record AuditEventDto(
        @NotBlank(message = "eventId es obligatorio") String eventId,
        @NotBlank(message = "eventType es obligatorio") String eventType,
        @NotBlank(message = "occurredAt es obligatorio") String occurredAt,
        String correlationId,
        @NotBlank(message = "actor es obligatorio") String actor,
        String actorRoles,
        @NotBlank(message = "action es obligatorio") String action,
        @NotBlank(message = "entity es obligatorio") String entity,
        @NotBlank(message = "entityId es obligatorio") String entityId,
        Map<String, Object> data) {}

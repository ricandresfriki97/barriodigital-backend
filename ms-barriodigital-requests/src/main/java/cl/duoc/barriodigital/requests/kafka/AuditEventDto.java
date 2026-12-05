package cl.duoc.barriodigital.requests.kafka;

import java.util.Map;

/** Evento de AUDITORÍA -> tópico tramites-auditoria (quién hizo qué, cuándo y con qué contexto). */
public record AuditEventDto(String eventId, String eventType, String occurredAt, String correlationId,
                            String actor, String actorRoles, String action,
                            String entity, String entityId, Map<String, Object> data) {

    public static final String TYPE = "AUDITORIA_TRAMITE";
    public static final String CREAR_TRAMITE = "CREAR_TRAMITE";
    public static final String CAMBIAR_ESTADO = "CAMBIAR_ESTADO";
}

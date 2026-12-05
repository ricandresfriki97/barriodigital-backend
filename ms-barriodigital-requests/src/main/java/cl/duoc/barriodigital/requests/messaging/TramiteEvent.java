package cl.duoc.barriodigital.requests.messaging;

/** Evento de dominio sobre un trámite. Va por evt.topic (tramite.creado, tramite.estado.admitido, ...). */
public record TramiteEvent(String eventId, String correlationId, String type, Long tramiteId,
                           String estadoAnterior, String estadoNuevo, String occurredAt) {}

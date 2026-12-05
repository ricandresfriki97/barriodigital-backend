package cl.duoc.barriodigital.requests.messaging;

/** Comando "enviar notificación" (canal EMAIL o SMS). Va por cmd.direct. */
public record NotificationCommand(String eventId, String correlationId, String channel, String to,
                                  String subject, String body, Long tramiteId, String occurredAt) {}

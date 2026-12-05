package cl.duoc.barriodigital.requests.kafka;

/** Evento de NEGOCIO -> tópico tramites-eventos. */
public record TramiteEventDto(String eventId, String eventType, String occurredAt, Data data) {

    public static final String INGRESADO = "TRAMITE_INGRESADO";
    public static final String ESTADO_CAMBIADO = "TRAMITE_ESTADO_CAMBIADO";

    public record Data(Long tramiteId, Long tipoTramiteId, String vecinoSub,
                       String estadoAnterior, String estado) {}
}

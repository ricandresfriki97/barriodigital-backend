package cl.duoc.barriodigital.requests.messaging;

/** Nombres de la topología RabbitMQ. IDÉNTICO en requests y notify (si cambias uno, cambia el otro). */
public final class RabbitTopology {
    private RabbitTopology() {}

    // Exchanges
    public static final String EX_CMD = "cmd.direct";   // comandos (direct)
    public static final String EX_EVT = "evt.topic";    // eventos de dominio (topic)
    public static final String EX_DLX = "dlx.direct";   // dead letter exchange

    // Colas principales (cada una tiene su DLQ: <nombre>.dlq)
    public static final String Q_EMAIL = "q.cmd.email";
    public static final String Q_SMS = "q.cmd.sms";
    public static final String Q_EVT_TRAMITE = "q.evt.tramite";

    // Routing keys / bindings
    public static final String RK_EMAIL = "email.send";
    public static final String RK_SMS = "sms.send";
    public static final String RK_EVT_TRAMITE = "tramite.#";

    public static String dlq(String queue) {
        return queue + ".dlq";
    }
}

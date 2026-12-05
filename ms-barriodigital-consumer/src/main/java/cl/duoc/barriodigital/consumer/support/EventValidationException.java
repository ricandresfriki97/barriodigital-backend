package cl.duoc.barriodigital.consumer.support;

/** El mensaje llegó bien formado como JSON pero incumple el contrato del evento. No se reintenta: se descarta y se registra. */
public class EventValidationException extends RuntimeException {
    public EventValidationException(String message) {
        super(message);
    }
}

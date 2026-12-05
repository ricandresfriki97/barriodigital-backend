package cl.duoc.barriodigital.rabbitadmin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Cuerpos de las peticiones de administración. */
public final class Requests {
    private Requests() {}

    static final String NOMBRE = "^[A-Za-z0-9._-]{1,200}$";
    static final String MSG = "use letras, números, '.', '_' o '-' (máx. 200)";

    /** type: quorum (replicada en los 2 nodos) o classic. withDlq=true crea además <nombre>.dlq enlazada a dlx.direct. */
    public record CreateQueue(
            @NotBlank @Pattern(regexp = NOMBRE, message = MSG) String name,
            @Pattern(regexp = "quorum|classic", message = "debe ser quorum o classic") String type,
            Boolean withDlq) {}

    public record CreateExchange(
            @NotBlank @Pattern(regexp = NOMBRE, message = MSG) String name,
            @NotBlank @Pattern(regexp = "direct|topic|fanout|headers", message = "debe ser direct, topic, fanout o headers") String type) {}

    public record CreateBinding(
            @NotBlank @Pattern(regexp = NOMBRE, message = MSG) String exchange,
            @NotBlank @Pattern(regexp = NOMBRE, message = MSG) String queue,
            @NotBlank(message = "routingKey es obligatoria") String routingKey) {}
}

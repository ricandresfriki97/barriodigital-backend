package cl.duoc.barriodigital.requests.support;

import java.util.UUID;

/** Quién ejecuta la acción y con qué correlationId (lo reenvía el BFF desde el JWT; nunca se guarda el token). */
public record ActorContext(String sub, String name, String roles, String correlationId) {

    public static ActorContext of(String sub, String name, String roles, String correlationId) {
        return new ActorContext(
                blank(sub) ? "desconocido" : sub,
                blank(name) ? "desconocido" : name,
                blank(roles) ? "" : roles,
                blank(correlationId) ? UUID.randomUUID().toString() : correlationId);
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}

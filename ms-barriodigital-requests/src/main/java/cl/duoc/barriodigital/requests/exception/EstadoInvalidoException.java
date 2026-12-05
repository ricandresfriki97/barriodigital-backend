package cl.duoc.barriodigital.requests.exception;

import cl.duoc.barriodigital.requests.model.EstadoTramite;

public class EstadoInvalidoException extends RuntimeException {
    public EstadoInvalidoException(EstadoTramite actual, EstadoTramite intentado) {
        super("No se puede cambiar el trámite de %s a %s".formatted(actual, intentado));
    }
}

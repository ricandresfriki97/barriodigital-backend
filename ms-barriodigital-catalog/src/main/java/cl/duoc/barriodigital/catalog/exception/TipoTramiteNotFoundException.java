package cl.duoc.barriodigital.catalog.exception;

public class TipoTramiteNotFoundException extends RuntimeException {
    public TipoTramiteNotFoundException(Long id) {
        super("No existe un tipo de trámite con id " + id);
    }
}

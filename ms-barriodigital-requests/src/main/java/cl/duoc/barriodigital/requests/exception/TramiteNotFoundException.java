package cl.duoc.barriodigital.requests.exception;

public class TramiteNotFoundException extends RuntimeException {
    public TramiteNotFoundException(Long id) {
        super("No existe un trámite con id " + id);
    }
}

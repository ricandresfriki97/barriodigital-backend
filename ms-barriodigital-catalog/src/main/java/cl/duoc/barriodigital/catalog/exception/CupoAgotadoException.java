package cl.duoc.barriodigital.catalog.exception;

public class CupoAgotadoException extends RuntimeException {
    public CupoAgotadoException(String nombreTipoTramite) {
        super("Cupo diario agotado para el tipo de trámite: " + nombreTipoTramite);
    }
}

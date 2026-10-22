package es.ua.si12.mantenimiento.comun.error;

import java.util.Map;

import org.springframework.http.HttpStatus;

/** Base de las excepciones de negocio que se traducen a un {@link ApiError}. */
public abstract class ExcepcionApi extends RuntimeException {

    private final HttpStatus estado;
    private final String codigo;
    private final Map<String, String> campos;

    protected ExcepcionApi(HttpStatus estado, String codigo, String mensaje, Map<String, String> campos) {
        super(mensaje);
        this.estado = estado;
        this.codigo = codigo;
        this.campos = campos;
    }

    public HttpStatus getEstado() {
        return estado;
    }

    public String getCodigo() {
        return codigo;
    }

    public Map<String, String> getCampos() {
        return campos;
    }
}

package es.ua.si12.mantenimiento.comun.error;

import org.springframework.http.HttpStatus;

/** El recurso pedido no existe → 404 NO_ENCONTRADO. */
public class NoEncontradoException extends ExcepcionApi {

    public NoEncontradoException(String mensaje) {
        super(HttpStatus.NOT_FOUND, "NO_ENCONTRADO", mensaje, null);
    }
}

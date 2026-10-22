package es.ua.si12.mantenimiento.comun.error;

import java.util.Map;

import org.springframework.http.HttpStatus;

/** Entrada inválida o regla de validación incumplida → 400 VALIDACION. */
public class EntradaInvalidaException extends ExcepcionApi {

    public EntradaInvalidaException(String mensaje) {
        this(mensaje, null);
    }

    public EntradaInvalidaException(String mensaje, Map<String, String> campos) {
        super(HttpStatus.BAD_REQUEST, "VALIDACION", mensaje, campos);
    }
}

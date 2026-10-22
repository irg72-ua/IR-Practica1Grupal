package es.ua.si12.mantenimiento.comun.error;

import org.springframework.http.HttpStatus;

/** Operación válida que el usuario debe confirmar antes de repetirla → 400 CONFIRMACION_REQUERIDA. */
public class ConfirmacionRequeridaException extends ExcepcionApi {

    public ConfirmacionRequeridaException(String mensaje) {
        super(HttpStatus.BAD_REQUEST, "CONFIRMACION_REQUERIDA", mensaje, null);
    }
}

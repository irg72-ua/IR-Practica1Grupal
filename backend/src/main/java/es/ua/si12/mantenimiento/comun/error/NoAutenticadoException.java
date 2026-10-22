package es.ua.si12.mantenimiento.comun.error;

import org.springframework.http.HttpStatus;

/** Sin sesión o credenciales incorrectas → 401 NO_AUTENTICADO. */
public class NoAutenticadoException extends ExcepcionApi {

    public NoAutenticadoException(String mensaje) {
        super(HttpStatus.UNAUTHORIZED, "NO_AUTENTICADO", mensaje, null);
    }
}

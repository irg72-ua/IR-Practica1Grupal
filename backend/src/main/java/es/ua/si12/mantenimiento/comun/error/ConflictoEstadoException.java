package es.ua.si12.mantenimiento.comun.error;

import org.springframework.http.HttpStatus;

/** Conflicto de estado o de unicidad → 409 CONFLICTO. */
public class ConflictoEstadoException extends ExcepcionApi {

    public ConflictoEstadoException(String mensaje) {
        super(HttpStatus.CONFLICT, "CONFLICTO", mensaje, null);
    }
}

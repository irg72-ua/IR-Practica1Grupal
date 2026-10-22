package es.ua.si12.mantenimiento.comun.error;

import org.springframework.http.HttpStatus;

/** Recurso de otro usuario o rol sin permiso, detectado en un servicio → 403 ACCESO_DENEGADO. */
public class AccesoDenegadoException extends ExcepcionApi {

    public AccesoDenegadoException(String mensaje) {
        super(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", mensaje, null);
    }
}

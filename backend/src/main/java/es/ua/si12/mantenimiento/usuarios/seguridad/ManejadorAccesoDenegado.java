package es.ua.si12.mantenimiento.usuarios.seguridad;

import java.io.IOException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Acceso denegado detectado por los filtros de seguridad → 403 ACCESO_DENEGADO (principio VI). */
@Component
public class ManejadorAccesoDenegado implements AccessDeniedHandler {

    @Override
    public void handle(HttpServletRequest peticion, HttpServletResponse respuesta, AccessDeniedException e)
            throws IOException {
        RespuestaErrorJson.escribir(respuesta, HttpServletResponse.SC_FORBIDDEN, "ACCESO_DENEGADO",
                "No tiene permiso para esta operación.");
    }
}

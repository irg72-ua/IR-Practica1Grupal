package es.ua.si12.mantenimiento.usuarios.seguridad;

import java.io.IOException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Petición sin sesión a un recurso protegido → 401 NO_AUTENTICADO (principio VI). */
@Component
public class PuntoEntradaNoAutenticado implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest peticion, HttpServletResponse respuesta, AuthenticationException e)
            throws IOException {
        RespuestaErrorJson.escribir(respuesta, HttpServletResponse.SC_UNAUTHORIZED, "NO_AUTENTICADO",
                "Debe iniciar sesión.");
    }
}

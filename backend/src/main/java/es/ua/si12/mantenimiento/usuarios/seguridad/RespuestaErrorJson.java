package es.ua.si12.mantenimiento.usuarios.seguridad;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.MediaType;

import jakarta.servlet.http.HttpServletResponse;

/** Escribe el cuerpo de error común desde los filtros de seguridad (fuera de los controladores). */
final class RespuestaErrorJson {

    private RespuestaErrorJson() {
    }

    static void escribir(HttpServletResponse respuesta, int estado, String codigo, String mensaje) throws IOException {
        respuesta.setStatus(estado);
        respuesta.setCharacterEncoding(StandardCharsets.UTF_8.name());
        respuesta.setContentType(MediaType.APPLICATION_JSON_VALUE);
        respuesta.getWriter().write(
                "{\"estado\":" + estado + ",\"codigo\":\"" + codigo + "\",\"mensaje\":\"" + mensaje + "\"}");
    }
}

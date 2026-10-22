package es.ua.si12.mantenimiento.comun.error;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Cuerpo de error común de todos los 4xx (contracts/00-convenciones-api.md §4). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(int estado, String codigo, String mensaje, Map<String, String> campos) {

    public ApiError(int estado, String codigo, String mensaje) {
        this(estado, codigo, mensaje, null);
    }
}

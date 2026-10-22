package es.ua.si12.mantenimiento.comun.error;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduce las excepciones al cuerpo de error común, con mensajes en español (research R14). */
@RestControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler(ExcepcionApi.class)
    public ResponseEntity<ApiError> negocio(ExcepcionApi e) {
        return respuesta(e.getEstado(), e.getCodigo(), e.getMessage(), e.getCampos());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validacion(MethodArgumentNotValidException e) {
        Map<String, String> campos = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(error -> campos.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return respuesta(HttpStatus.BAD_REQUEST, "VALIDACION",
                "Hay campos con errores; revíselos e inténtelo de nuevo.", campos);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> cuerpoIlegible(HttpMessageNotReadableException e) {
        return respuesta(HttpStatus.BAD_REQUEST, "VALIDACION",
                "La petición no tiene un formato válido.", null);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ApiError> edicionConcurrente(ObjectOptimisticLockingFailureException e) {
        return respuesta(HttpStatus.CONFLICT, "CONFLICTO",
                "Otro usuario ha modificado el dato; recargue y vuelva a intentarlo.", null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> accesoDenegado(AccessDeniedException e) {
        return respuesta(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO",
                "No tiene permiso para esta operación.", null);
    }

    private ResponseEntity<ApiError> respuesta(HttpStatus estado, String codigo, String mensaje,
            Map<String, String> campos) {
        return ResponseEntity.status(estado).body(new ApiError(estado.value(), codigo, mensaje, campos));
    }
}

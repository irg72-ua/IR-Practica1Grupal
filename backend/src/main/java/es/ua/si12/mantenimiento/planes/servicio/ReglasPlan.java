package es.ua.si12.mantenimiento.planes.servicio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.comun.error.EntradaInvalidaException;
import es.ua.si12.mantenimiento.planes.dominio.TipoPeriodicidad;

/**
 * Reglas de validación de un plan (HU-02-CA2, CA17; clarify Q3; data-model.md §PlanPreventivo):
 * intervalo entero de 1 a 3.650 días o de 1 a 100.000 horas; duración mayor que 0 y como
 * máximo 40 h con 2 decimales; prioridad solo ALTA, MEDIA o BAJA; fecha de inicio obligatoria
 * si la periodicidad es por tiempo.
 */
public final class ReglasPlan {

    public static final int MAX_DIAS = 3650;
    public static final int MAX_HORAS = 100_000;
    public static final BigDecimal MAX_DURACION = new BigDecimal("40");

    /** Datos de un plan ya validados. */
    public record DatosPlan(String descripcion, TipoPeriodicidad tipoPeriodicidad, int intervalo,
            LocalDate fechaInicio, BigDecimal duracionEstimadaHoras, Prioridad prioridad) {
    }

    private ReglasPlan() {
    }

    /** Valida la entrada y lanza 400 VALIDACION con un mensaje por campo si algo falla. */
    public static DatosPlan validar(String descripcion, TipoPeriodicidad tipo, BigDecimal intervalo,
            LocalDate fechaInicio, BigDecimal duracion, Prioridad prioridad) {
        Map<String, String> campos = new LinkedHashMap<>();
        String texto = descripcion == null ? "" : descripcion.trim();
        if (texto.isEmpty()) {
            campos.put("descripcion", "Es obligatoria");
        } else if (texto.length() > 255) {
            campos.put("descripcion", "Como máximo 255 caracteres");
        }
        if (tipo == null) {
            campos.put("tipoPeriodicidad", "Es obligatorio (tiempo u horas de uso)");
        }
        Integer dias = validarIntervalo(tipo, intervalo, campos);
        if (tipo == TipoPeriodicidad.TIEMPO && fechaInicio == null) {
            campos.put("fechaInicio", "Es obligatoria en los planes por tiempo");
        }
        validarDuracion(duracion, campos);
        if (prioridad == null) {
            campos.put("prioridad", "Es obligatoria");
        } else if (prioridad == Prioridad.CRITICA) {
            campos.put("prioridad", "Un plan solo puede tener prioridad alta, media o baja");
        }
        if (!campos.isEmpty()) {
            throw new EntradaInvalidaException("Hay campos con errores; revíselos e inténtelo de nuevo.", campos);
        }
        return new DatosPlan(texto, tipo, dias, tipo == TipoPeriodicidad.TIEMPO ? fechaInicio : null, duracion,
                prioridad);
    }

    private static Integer validarIntervalo(TipoPeriodicidad tipo, BigDecimal intervalo, Map<String, String> campos) {
        if (intervalo == null) {
            campos.put("intervalo", "Es obligatorio");
            return null;
        }
        if (intervalo.stripTrailingZeros().scale() > 0) {
            campos.put("intervalo", "Debe ser un número entero");
            return null;
        }
        if (intervalo.signum() <= 0) {
            campos.put("intervalo", "Debe ser mayor que 0");
            return null;
        }
        if (tipo == TipoPeriodicidad.TIEMPO && intervalo.compareTo(BigDecimal.valueOf(MAX_DIAS)) > 0) {
            campos.put("intervalo", "El máximo es 3.650 días");
            return null;
        }
        if (tipo == TipoPeriodicidad.HORAS && intervalo.compareTo(BigDecimal.valueOf(MAX_HORAS)) > 0) {
            campos.put("intervalo", "El máximo es 100.000 horas");
            return null;
        }
        return intervalo.intValueExact();
    }

    private static void validarDuracion(BigDecimal duracion, Map<String, String> campos) {
        if (duracion == null) {
            campos.put("duracionEstimadaHoras", "Es obligatoria");
        } else if (duracion.signum() <= 0) {
            campos.put("duracionEstimadaHoras", "Debe ser mayor que 0");
        } else if (duracion.compareTo(MAX_DURACION) > 0) {
            campos.put("duracionEstimadaHoras", "El máximo es 40 horas");
        } else if (duracion.stripTrailingZeros().scale() > 2) {
            campos.put("duracionEstimadaHoras", "Como máximo 2 decimales");
        }
    }
}

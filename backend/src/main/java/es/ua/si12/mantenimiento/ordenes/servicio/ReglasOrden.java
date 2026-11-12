package es.ua.si12.mantenimiento.ordenes.servicio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import es.ua.si12.mantenimiento.comun.error.EntradaInvalidaException;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;

/**
 * Límites del reajuste de una orden (spec-003, clarify Q3; HU-03-CA10, CA18; B6). El técnico lo
 * valida GestionOrdenesService contra los técnicos activos.
 */
public final class ReglasOrden {

    public static final int DIAS_MAXIMOS = 365;
    public static final BigDecimal DURACION_MAXIMA = new BigDecimal("40");

    private ReglasOrden() {
    }

    /** Cambios pedidos en un reajuste; los nulos significan «no cambiar». */
    public record Cambios(LocalDate fechaProgramada, Long tecnicoId, BigDecimal duracionEstimadaHoras) {
    }

    /** Lanza un único 400 con los campos erróneos, o «no hay cambios» si no cambia nada. */
    public static void validar(Cambios cambios, OrdenTrabajo orden, LocalDate hoy) {
        Map<String, String> campos = new LinkedHashMap<>();
        LocalDate fecha = cambios.fechaProgramada();
        if (fecha != null && (fecha.isBefore(hoy) || fecha.isAfter(hoy.plusDays(DIAS_MAXIMOS)))) {
            campos.put("fechaProgramada", "La fecha debe estar entre hoy y dentro de 365 días.");
        }
        BigDecimal duracion = cambios.duracionEstimadaHoras();
        if (duracion != null && (duracion.signum() <= 0 || duracion.compareTo(DURACION_MAXIMA) > 0
                || duracion.stripTrailingZeros().scale() > 2)) {
            campos.put("duracionEstimadaHoras",
                    "La duración debe ser mayor que 0 y como máximo 40 h, con 2 decimales como máximo.");
        }
        if (!campos.isEmpty()) {
            throw new EntradaInvalidaException("Hay campos con errores; revíselos e inténtelo de nuevo.", campos);
        }
        if (!hayCambios(cambios, orden)) {
            throw new EntradaInvalidaException("No hay cambios que guardar.");
        }
    }

    private static boolean hayCambios(Cambios cambios, OrdenTrabajo orden) {
        boolean fecha = cambios.fechaProgramada() != null
                && !cambios.fechaProgramada().equals(orden.getFechaProgramada());
        Long actual = orden.getTecnico() == null ? null : orden.getTecnico().getId();
        boolean tecnico = cambios.tecnicoId() != null && !cambios.tecnicoId().equals(actual);
        boolean duracion = cambios.duracionEstimadaHoras() != null
                && cambios.duracionEstimadaHoras().compareTo(orden.getDuracionEstimadaHoras()) != 0;
        return fecha || tecnico || duracion;
    }
}

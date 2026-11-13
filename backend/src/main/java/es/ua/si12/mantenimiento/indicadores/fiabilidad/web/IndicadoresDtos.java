package es.ua.si12.mantenimiento.indicadores.fiabilidad.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;

/** Respuestas de contracts/08-indicadores.md. */
public final class IndicadoresDtos {

    private IndicadoresDtos() {
    }

    public record Periodo(LocalDate desde, LocalDate hasta) {
    }

    public record Ref(Long id, String nombre) {
    }

    public record ActivoRef(Long id, String codigo, String nombre, EstadoActivo estado) {
    }

    /** `IndicadorActivo` (HU-08-CA1–CA5). Los nulos llevan su texto explicativo (CA3). */
    public record IndicadorActivo(ActivoRef activo, Ref linea, Ref planta, BigDecimal horasAlta, int fallos,
            int averiasAbiertas, BigDecimal mtbfHoras, BigDecimal mttrHoras, String mtbfTexto, String mttrTexto) {
    }

    /** `IndicadorLinea` (HU-08-CA6). */
    public record IndicadorLinea(Ref linea, Ref planta, int numActivos, BigDecimal horasAlta, int fallos,
            int averiasAbiertas, BigDecimal mtbfHoras, BigDecimal mttrHoras, String mtbfTexto, String mttrTexto) {
    }

    /** `{periodo, filas}`. */
    public record Indicadores<T>(Periodo periodo, List<T> filas) {
    }
}

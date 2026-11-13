package es.ua.si12.mantenimiento.ordenes.servicio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import es.ua.si12.mantenimiento.ordenes.repositorio.CargaFila;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;

/**
 * Asignación automática por ocupación durante UNA ejecución de la generación (spec-003,
 * clarify Q2; HU-03-CA5, CA15–CA17; plan, decisión 3). Guarda un acumulado por semana para que
 * las órdenes que se reparten en la misma ejecución cuenten en las siguientes.
 */
class AsignacionTecnicos {

    static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final List<Usuario> tecnicos;
    private final Function<LocalDate, List<CargaFila>> cargaDeSemana;
    private final Map<LocalDate, Map<Long, Acumulado>> semanas = new HashMap<>();

    /** Horas y número de órdenes de un técnico en una semana. */
    private static final class Acumulado {
        BigDecimal horas = BigDecimal.ZERO;
        long ordenes;
    }

    /** Técnico elegido (vacío si no hay técnicos activos) y su ocupación tras sumar la orden. */
    record Eleccion(Optional<Usuario> tecnico, LocalDate lunes, BigDecimal duracion, BigDecimal ocupacionResultante) {

        boolean sobrecarga() {
            return ocupacionResultante != null && ocupacionResultante.compareTo(BigDecimal.ONE) > 0;
        }
    }

    AsignacionTecnicos(List<Usuario> tecnicos, Function<LocalDate, List<CargaFila>> cargaDeSemana) {
        this.tecnicos = tecnicos;
        this.cargaDeSemana = cargaDeSemana;
    }

    static LocalDate lunesDe(LocalDate fecha) {
        return fecha.with(DayOfWeek.MONDAY);
    }

    static BigDecimal ocupacion(BigDecimal horas, BigDecimal capacidad) {
        if (capacidad == null || capacidad.signum() <= 0) {
            return horas.signum() > 0 ? BigDecimal.valueOf(Long.MAX_VALUE) : BigDecimal.ZERO;
        }
        return horas.divide(capacidad, 4, RoundingMode.HALF_UP);
    }

    static int porcentaje(BigDecimal ocupacion) {
        return ocupacion.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).intValue();
    }

    /** Elige sin registrar todavía: la orden puede no llegar a insertarse (concurrencia). */
    Eleccion elegir(LocalDate fechaProgramada, BigDecimal duracion) {
        LocalDate lunes = lunesDe(fechaProgramada);
        if (tecnicos.isEmpty()) {
            return new Eleccion(Optional.empty(), lunes, duracion, null);
        }
        Map<Long, Acumulado> semana = semana(lunes);
        Usuario elegido = tecnicos.stream()
                .min(Comparator.<Usuario, BigDecimal>comparing(
                                t -> ocupacion(semana.get(t.getId()).horas, t.getCapacidadSemanalHoras()))
                        .thenComparingLong(t -> semana.get(t.getId()).ordenes)
                        .thenComparing(Usuario::getNombreCompleto))
                .orElseThrow();
        BigDecimal resultante = ocupacion(semana.get(elegido.getId()).horas.add(duracion),
                elegido.getCapacidadSemanalHoras());
        return new Eleccion(Optional.of(elegido), lunes, duracion, resultante);
    }

    /** Suma la orden ya insertada al acumulado de la ejecución (HU-03-CA17). */
    void registrar(Eleccion eleccion) {
        eleccion.tecnico().ifPresent(t -> {
            Acumulado acumulado = semana(eleccion.lunes()).get(t.getId());
            acumulado.horas = acumulado.horas.add(eleccion.duracion());
            acumulado.ordenes++;
        });
    }

    private Map<Long, Acumulado> semana(LocalDate lunes) {
        return semanas.computeIfAbsent(lunes, l -> {
            Map<Long, Acumulado> mapa = new HashMap<>();
            tecnicos.forEach(t -> mapa.put(t.getId(), new Acumulado()));
            for (CargaFila fila : cargaDeSemana.apply(l)) {
                Acumulado acumulado = mapa.get(fila.tecnicoId());
                if (acumulado != null) {
                    acumulado.horas = fila.horas();
                    acumulado.ordenes = fila.numOrdenes();
                }
            }
            return mapa;
        });
    }
}

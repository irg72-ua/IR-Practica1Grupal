package es.ua.si12.mantenimiento.indicadores.fiabilidad.servicio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.Linea;
import es.ua.si12.mantenimiento.activos.servicio.ActivosService;
import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.averias.dominio.EstadoAveria;
import es.ua.si12.mantenimiento.averias.servicio.AveriasService;
import es.ua.si12.mantenimiento.comun.error.EntradaInvalidaException;
import es.ua.si12.mantenimiento.indicadores.fiabilidad.web.IndicadoresDtos.ActivoRef;
import es.ua.si12.mantenimiento.indicadores.fiabilidad.web.IndicadoresDtos.IndicadorActivo;
import es.ua.si12.mantenimiento.indicadores.fiabilidad.web.IndicadoresDtos.IndicadorLinea;
import es.ua.si12.mantenimiento.indicadores.fiabilidad.web.IndicadoresDtos.Indicadores;
import es.ua.si12.mantenimiento.indicadores.fiabilidad.web.IndicadoresDtos.Periodo;
import es.ua.si12.mantenimiento.indicadores.fiabilidad.web.IndicadoresDtos.Ref;

/**
 * Indicadores de fiabilidad MTBF y MTTR (spec-008, contracts/08-indicadores.md, data-model.md
 * §«Módulo indicadores»). Solo lectura: se calculan al consultar con los servicios públicos de
 * {@code activos} y {@code averias} (principio II); no se guardan.
 */
@Service
@Transactional(readOnly = true)
public class IndicadoresService {

    static final String SIN_FALLOS = "Sin fallos en el periodo";
    static final String SIN_DATOS = "Sin datos";
    private static final BigDecimal SEGUNDOS_HORA = BigDecimal.valueOf(3600);

    private final ActivosService activos;
    private final AveriasService averias;
    private final Clock reloj;

    public IndicadoresService(ActivosService activos, AveriasService averias, Clock reloj) {
        this.activos = activos;
        this.averias = averias;
        this.reloj = reloj;
    }

    /** `GET /api/indicadores/activos` (HU-08-CA1–CA5, CA7, CA8, CA10). */
    public Indicadores<IndicadorActivo> porActivo(LocalDate desde, LocalDate hasta, Long plantaId, Long lineaId) {
        Periodo periodo = periodo(desde, hasta);
        List<Calculo> calculos = calcular(periodo, plantaId, lineaId);
        return new Indicadores<>(periodo, calculos.stream().map(Calculo::fila).toList());
    }

    /** `GET /api/indicadores/lineas` (HU-08-CA6, CA8, CA10): sin líneas vacías. */
    public Indicadores<IndicadorLinea> porLinea(LocalDate desde, LocalDate hasta, Long plantaId) {
        Periodo periodo = periodo(desde, hasta);
        Map<Linea, List<Calculo>> porLinea = calcular(periodo, plantaId, null).stream()
                .collect(Collectors.groupingBy(c -> c.activo().getLinea(), LinkedHashMap::new, Collectors.toList()));
        List<IndicadorLinea> filas = new ArrayList<>();
        porLinea.forEach((linea, calculos) -> {
            BigDecimal horas = calculos.stream().map(Calculo::horasAlta).reduce(BigDecimal.ZERO, BigDecimal::add);
            int fallos = calculos.stream().mapToInt(c -> c.averias().size()).sum();
            int abiertas = calculos.stream().mapToInt(Calculo::abiertas).sum();
            List<BigDecimal> reparaciones = calculos.stream().flatMap(c -> c.reparaciones().stream()).toList();
            BigDecimal mtbf = fallos == 0 ? null : redondear(horas.divide(BigDecimal.valueOf(fallos), 6, RoundingMode.HALF_UP));
            BigDecimal mttr = media(reparaciones);
            filas.add(new IndicadorLinea(new Ref(linea.getId(), linea.getNombre()),
                    new Ref(linea.getPlanta().getId(), linea.getPlanta().getNombre()), calculos.size(),
                    redondear(horas), fallos, abiertas, mtbf, mttr, texto(mtbf, SIN_FALLOS), texto(mttr, SIN_DATOS)));
        });
        return new Indicadores<>(periodo, filas);
    }

    // ---------------------------------------------------------------- cálculo

    /** Fila calculada de un activo: horas de alta y averías del periodo. */
    private record Calculo(Activo activo, BigDecimal horasAlta, List<Averia> averias) {

        int abiertas() {
            return (int) averias.stream().filter(a -> a.getEstado() == EstadoAveria.ABIERTA).count();
        }

        /** Horas de cada reparación resuelta: `fechaResolucion − fechaDeteccion` (HU-08-CA2, Q4). */
        List<BigDecimal> reparaciones() {
            return averias.stream()
                    .filter(a -> a.getEstado() == EstadoAveria.RESUELTA && a.getFechaResolucion() != null)
                    .map(a -> horas(a.getFechaDeteccion(), a.getFechaResolucion()))
                    .toList();
        }

        IndicadorActivo fila() {
            int fallos = averias.size();
            BigDecimal mtbf = fallos == 0 ? null
                    : redondear(horasAlta.divide(BigDecimal.valueOf(fallos), 6, RoundingMode.HALF_UP));
            BigDecimal mttr = media(reparaciones());
            Linea linea = activo.getLinea();
            return new IndicadorActivo(
                    new ActivoRef(activo.getId(), activo.getCodigo(), activo.getNombre(), activo.getEstado()),
                    new Ref(linea.getId(), linea.getNombre()),
                    new Ref(linea.getPlanta().getId(), linea.getPlanta().getNombre()),
                    redondear(horasAlta), fallos, abiertas(), mtbf, mttr, texto(mtbf, SIN_FALLOS), texto(mttr, SIN_DATOS));
        }
    }

    /**
     * Ventana `[desde 00:00, min(hasta + 1 día, ahora))`; horas de alta = intersección con
     * `[fechaAlta, fechaBaja ?? fin)`. Los activos sin ninguna hora de alta no aparecen
     * (clarify del 2026-11-13). Dos consultas en total (SC-003).
     */
    private List<Calculo> calcular(Periodo periodo, Long plantaId, Long lineaId) {
        LocalDateTime inicio = periodo.desde().atStartOfDay();
        LocalDateTime ahora = LocalDateTime.now(reloj);
        LocalDateTime finPeriodo = periodo.hasta().plusDays(1).atStartOfDay();
        LocalDateTime fin = finPeriodo.isBefore(ahora) ? finPeriodo : ahora;

        Map<Long, List<Averia>> averiasPorActivo = averias.averiasEnPeriodo(periodo.desde(), periodo.hasta(), plantaId)
                .stream()
                .collect(Collectors.groupingBy(a -> a.getActivo().getId()));

        List<Calculo> calculos = new ArrayList<>();
        for (Activo activo : activos.activosConUbicacion(plantaId, lineaId)) {
            LocalDateTime alta = activo.getFechaAlta().isAfter(inicio) ? activo.getFechaAlta() : inicio;
            LocalDateTime baja = activo.getFechaBaja() != null && activo.getFechaBaja().isBefore(fin)
                    ? activo.getFechaBaja() : fin;
            if (!baja.isAfter(alta)) {
                continue;
            }
            calculos.add(new Calculo(activo, horas(alta, baja), averiasPorActivo.getOrDefault(activo.getId(), List.of())));
        }
        calculos.sort(Comparator.comparing((Calculo c) -> c.activo().getLinea().getPlanta().getNombre())
                .thenComparing(c -> c.activo().getLinea().getNombre())
                .thenComparing(c -> c.activo().getCodigo()));
        return calculos;
    }

    /** HU-08-CA8/CA9 (clarify Q3): por defecto los últimos 12 meses; nunca futura ni invertida. */
    Periodo periodo(LocalDate desde, LocalDate hasta) {
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate fin = hasta != null ? hasta : hoy;
        LocalDate inicio = desde != null ? desde : fin.minusMonths(12);
        Map<String, String> campos = new LinkedHashMap<>();
        if (fin.isAfter(hoy)) {
            campos.put("hasta", "La fecha de fin no puede ser futura.");
        }
        if (inicio.isAfter(fin)) {
            campos.put("desde", "La fecha de inicio no puede ser posterior a la de fin.");
        }
        if (!campos.isEmpty()) {
            throw new EntradaInvalidaException("El periodo no es válido.", campos);
        }
        return new Periodo(inicio, fin);
    }

    private static BigDecimal horas(LocalDateTime desde, LocalDateTime hasta) {
        return BigDecimal.valueOf(Duration.between(desde, hasta).toSeconds()).divide(SEGUNDOS_HORA, 6, RoundingMode.HALF_UP);
    }

    private static BigDecimal media(List<BigDecimal> valores) {
        if (valores.isEmpty()) {
            return null;
        }
        BigDecimal suma = valores.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return redondear(suma.divide(BigDecimal.valueOf(valores.size()), 6, RoundingMode.HALF_UP));
    }

    /** Un decimal (data-model: «resultado redondeado a 1 decimal»). */
    private static BigDecimal redondear(BigDecimal valor) {
        return valor.setScale(1, RoundingMode.HALF_UP);
    }

    /** «240,0 h» o el texto explicativo del nulo (HU-08-CA3). */
    private static String texto(BigDecimal valor, String siNulo) {
        if (valor == null) {
            return siNulo;
        }
        DecimalFormat formato = new DecimalFormat("#,##0.0", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("es-ES")));
        formato.setGroupingUsed(true);
        return formato.format(valor) + " h";
    }
}

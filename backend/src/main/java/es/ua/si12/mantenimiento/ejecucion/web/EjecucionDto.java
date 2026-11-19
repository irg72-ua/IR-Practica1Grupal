package es.ua.si12.mantenimiento.ejecucion.web;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import es.ua.si12.mantenimiento.ejecucion.dominio.ConsumoRepuesto;
import es.ua.si12.mantenimiento.ejecucion.dominio.RegistroEjecucion;
import es.ua.si12.mantenimiento.ejecucion.dominio.ResultadoChecklist;
import es.ua.si12.mantenimiento.ejecucion.dominio.ResultadoPunto;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;
import es.ua.si12.mantenimiento.planes.dominio.TipoPeriodicidad;

/**
 * `EjecucionDto` de contracts/05-ejecucion.md. Los puntos salen del checklist copiado en la
 * orden, con el resultado marcado (o nulo) enlazado por su posición (research R10).
 */
public record EjecucionDto(
        Long ordenId,
        EstadoOrden estadoOrden,
        LocalDateTime inicio,
        LocalDateTime fin,
        Integer minutosEmpleados,
        String observaciones,
        String tecnicoNombre,
        boolean planPorHoras,
        List<Punto> puntos,
        List<ConsumoDto> consumos) {

    public record Punto(int posicion, String texto, boolean critico, ResultadoChecklist resultado,
            String observacion) {
    }

    public static EjecucionDto de(RegistroEjecucion registro, List<ConsumoRepuesto> consumos) {
        OrdenTrabajo orden = registro.getOrden();
        Map<Integer, ResultadoPunto> marcados = registro.getResultados().stream()
                .collect(Collectors.toMap(ResultadoPunto::getPosicion, Function.identity()));
        List<Punto> puntos = orden.getChecklist().stream()
                .map(punto -> {
                    ResultadoPunto marca = marcados.get(punto.getPosicion());
                    return new Punto(punto.getPosicion(), punto.getTexto(), punto.isCritico(),
                            marca == null ? null : marca.getResultado(),
                            marca == null ? null : marca.getObservacion());
                })
                .toList();
        return new EjecucionDto(orden.getId(), orden.getEstado(), registro.getInicio(), registro.getFin(),
                registro.getMinutosEmpleados(), registro.getObservaciones(), registro.getTecnicoNombre(),
                porHoras(orden), puntos,
                consumos.stream().map(ConsumoDto::de).toList());
    }

    /** Contrato 05 (R4): preventiva cuyo plan es por horas; solo entonces el cierre admite lectura. */
    private static boolean porHoras(OrdenTrabajo orden) {
        return orden.getTipo() == TipoOrden.PREVENTIVA && orden.getPlan() != null
                && orden.getPlan().getTipoPeriodicidad() == TipoPeriodicidad.HORAS;
    }
}

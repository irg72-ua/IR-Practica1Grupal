package es.ua.si12.mantenimiento.indicadores.historico.servicio;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.activos.dominio.Repuesto;
import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.averias.dominio.EstadoAveria;
import es.ua.si12.mantenimiento.comun.Gravedad;
import es.ua.si12.mantenimiento.comun.PaginaDto;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.ejecucion.dominio.ResultadoChecklist;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;

/**
 * Respuestas del histórico (contracts/07-historico.md, más B4 y B5 de spec-007). Se montan dentro
 * de la transacción del servicio porque `open-in-view` está desactivado. Nunca se serializan
 * entidades (contracts/00 §2).
 */
public final class HistoricoDtos {

    private HistoricoDtos() {
    }

    public record Ref(Long id, String nombre) {
    }

    /** `ActivoResumen` + `fechaBaja`, `linea` y `planta` (B5). */
    public record ActivoHistoricoDto(Long id, String codigo, String nombre, Ref tipo, EstadoActivo estado,
            String ubicacion, LocalDateTime fechaBaja, Ref linea, Ref planta) {

        static ActivoHistoricoDto de(Activo a) {
            return new ActivoHistoricoDto(a.getId(), a.getCodigo(), a.getNombre(),
                    new Ref(a.getTipo().getId(), a.getTipo().getNombre()), a.getEstado(), a.getUbicacion(),
                    a.getFechaBaja(), new Ref(a.getLinea().getId(), a.getLinea().getNombre()),
                    new Ref(a.getLinea().getPlanta().getId(), a.getLinea().getPlanta().getNombre()));
        }
    }

    public record ActivoResumenDto(Long id, String codigo, String nombre, Ref tipo, EstadoActivo estado,
            String ubicacion) {
    }

    public record UsuarioRef(Long id, String nombreCompleto) {
    }

    public record OrdenRef(Long id, EstadoOrden estado, Prioridad prioridad) {
    }

    /** Forma de `AveriaDto` (contracts/06-averias.md). */
    public record AveriaAbiertaDto(Long id, ActivoResumenDto activo, String descripcion, Gravedad gravedad,
            LocalDateTime fechaDeteccion, EstadoAveria estado, LocalDateTime fechaResolucion,
            UsuarioRef reportadaPor, OrdenRef ordenCorrectiva) {

        static AveriaAbiertaDto de(Averia av) {
            Activo a = av.getActivo();
            var orden = av.getOrdenCorrectiva();
            return new AveriaAbiertaDto(av.getId(),
                    new ActivoResumenDto(a.getId(), a.getCodigo(), a.getNombre(),
                            new Ref(a.getTipo().getId(), a.getTipo().getNombre()), a.getEstado(), a.getUbicacion()),
                    av.getDescripcion(), av.getGravedad(), av.getFechaDeteccion(), av.getEstado(),
                    av.getFechaResolucion(),
                    new UsuarioRef(av.getReportadaPor().getId(), av.getReportadaPor().getNombreCompleto()),
                    orden == null ? null : new OrdenRef(orden.getId(), orden.getEstado(), orden.getPrioridad()));
        }
    }

    /** `{planId, descripcionPlan}` en preventivas o `{averiaId, gravedad}` en correctivas. */
    public record OrigenDto(Long planId, String descripcionPlan, Long averiaId, Gravedad gravedad) {
    }

    public record IntervencionResumenDto(Long ordenId, TipoOrden tipo, EstadoOrden estado,
            LocalDateTime fechaIntervencion, String tecnicoNombre, Integer minutosEmpleados, OrigenDto origen,
            String motivoCancelacion) {
    }

    public record PuntoDto(int posicion, String texto, boolean critico, ResultadoChecklist resultado,
            String observacion) {
    }

    public record RepuestoDto(Long id, String codigo, String nombre, String unidadMedida) {

        static RepuestoDto de(Repuesto r) {
            return new RepuestoDto(r.getId(), r.getCodigo(), r.getNombre(), r.getUnidadMedida());
        }
    }

    /** `ConsumoDto` de contracts/05-ejecucion.md. */
    public record ConsumoDto(Long id, RepuestoDto repuesto, BigDecimal cantidad) {
    }

    public record AveriaOrigenDto(String descripcion, Gravedad gravedad, LocalDateTime fechaDeteccion,
            LocalDateTime fechaResolucion) {
    }

    /** `IntervencionResumen` + detalle (B4: en una cancelada, sin puntos ni consumos y sin horas). */
    public record IntervencionDetalleDto(Long ordenId, TipoOrden tipo, EstadoOrden estado,
            LocalDateTime fechaIntervencion, String tecnicoNombre, Integer minutosEmpleados, OrigenDto origen,
            String motivoCancelacion, String descripcion, LocalDateTime inicio, LocalDateTime fin,
            String observaciones, List<PuntoDto> puntos, List<ConsumoDto> consumos, AveriaOrigenDto averia) {
    }

    public record HistoricoActivoDto(ActivoHistoricoDto activo, List<AveriaAbiertaDto> averiasAbiertas,
            PaginaDto<IntervencionResumenDto> intervenciones) {
    }

    public record RepuestoConsumidoDto(RepuestoDto repuesto, BigDecimal cantidadTotal) {
    }

    /** Resumen de las intervenciones COMPLETADAS del filtro (B2). */
    public record ResumenHistoricoDto(long numPreventivas, long numCorrectivas, Map<Gravedad, Long> averiasPorGravedad,
            List<RepuestoConsumidoDto> repuestosMasConsumidos) {
    }
}

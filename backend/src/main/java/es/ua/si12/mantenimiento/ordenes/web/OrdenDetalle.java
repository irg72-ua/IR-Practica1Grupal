package es.ua.si12.mantenimiento.ordenes.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.averias.dominio.EstadoAveria;
import es.ua.si12.mantenimiento.comun.Gravedad;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.dominio.PuntoChecklistOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;

/**
 * Detalle de una orden asignada al técnico (contracts/03-ordenes.md): `OrdenResumen` + plan,
 * motivo de cancelación, checklist, repuestos del activo y avería (nula si preventiva).
 */
public record OrdenDetalle(
        Long id,
        TipoOrden tipo,
        String descripcion,
        Prioridad prioridad,
        EstadoOrden estado,
        LocalDate fechaProgramada,
        BigDecimal duracionEstimadaHoras,
        boolean retrasada,
        boolean activoDeBaja,
        OrdenResumen.TecnicoRef tecnico,
        OrdenResumen.ActivoRef activo,
        Long planId,
        String motivoCancelacion,
        List<PuntoChecklistDto> checklist,
        List<RepuestoDto> repuestosActivo,
        AveriaRef averia) {

    public record PuntoChecklistDto(int posicion, String texto, boolean critico) {
    }

    public record RepuestoDto(Long id, String codigo, String nombre, String unidadMedida) {
    }

    public record AveriaRef(Long id, String descripcion, Gravedad gravedad, LocalDateTime fechaDeteccion,
            EstadoAveria estado) {
    }

    /** Reutiliza el mapeo de `OrdenResumen` y añade los campos propios del detalle. */
    public static OrdenDetalle de(OrdenTrabajo orden, boolean retrasada, List<RepuestoDto> repuestos) {
        var resumen = OrdenResumen.de(orden, retrasada);
        var averia = orden.getAveria();
        return new OrdenDetalle(
                resumen.id(),
                resumen.tipo(),
                resumen.descripcion(),
                resumen.prioridad(),
                resumen.estado(),
                resumen.fechaProgramada(),
                resumen.duracionEstimadaHoras(),
                resumen.retrasada(),
                resumen.activoDeBaja(),
                resumen.tecnico(),
                resumen.activo(),
                orden.getPlan() == null ? null : orden.getPlan().getId(),
                orden.getMotivoCancelacion(),
                orden.getChecklist().stream().map(OrdenDetalle::de).toList(),
                List.copyOf(repuestos),
                averia == null ? null : de(averia));
    }

    private static PuntoChecklistDto de(PuntoChecklistOrden punto) {
        return new PuntoChecklistDto(punto.getPosicion(), punto.getTexto(), punto.isCritico());
    }

    private static AveriaRef de(Averia averia) {
        return new AveriaRef(averia.getId(), averia.getDescripcion(), averia.getGravedad(),
                averia.getFechaDeteccion(), averia.getEstado());
    }
}

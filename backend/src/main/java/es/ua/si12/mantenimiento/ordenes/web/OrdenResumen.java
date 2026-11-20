package es.ua.si12.mantenimiento.ordenes.web;

import java.math.BigDecimal;
import java.time.LocalDate;

import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;

/**
 * Fila de la lista de «mis órdenes» (contracts/03-ordenes.md). La marca `retrasada` se calcula
 * en el servicio, nunca se persiste (data-model.md); `activoDeBaja` se calcula del estado del
 * activo (B3 de spec-003).
 */
public record OrdenResumen(
        Long id,
        TipoOrden tipo,
        String descripcion,
        Prioridad prioridad,
        EstadoOrden estado,
        LocalDate fechaProgramada,
        BigDecimal duracionEstimadaHoras,
        boolean retrasada,
        boolean activoDeBaja,
        TecnicoRef tecnico,
        ActivoRef activo) {

    public record TecnicoRef(Long id, String nombreCompleto) {
    }

    public record ActivoRef(Long id, String codigo, String nombre, String ubicacion, LineaRef linea,
            PlantaRef planta) {
    }

    public record LineaRef(Long id, String nombre) {
    }

    public record PlantaRef(Long id, String nombre) {
    }

    /** Mapea la orden ya cargada con su activo, línea y planta (fetch join). */
    public static OrdenResumen de(OrdenTrabajo orden, boolean retrasada) {
        var activo = orden.getActivo();
        var tecnico = orden.getTecnico();
        return new OrdenResumen(
                orden.getId(),
                orden.getTipo(),
                orden.getDescripcion(),
                orden.getPrioridad(),
                orden.getEstado(),
                orden.getFechaProgramada(),
                orden.getDuracionEstimadaHoras(),
                retrasada,
                activo.getEstado() == EstadoActivo.DE_BAJA, // contrato 03: campo calculado (B3)
                tecnico == null ? null : new TecnicoRef(tecnico.getId(), tecnico.getNombreCompleto()),
                new ActivoRef(
                        activo.getId(),
                        activo.getCodigo(),
                        activo.getNombre(),
                        activo.getUbicacion(),
                        new LineaRef(activo.getLinea().getId(), activo.getLinea().getNombre()),
                        new PlantaRef(activo.getLinea().getPlanta().getId(),
                                activo.getLinea().getPlanta().getNombre())));
    }
}

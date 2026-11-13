package es.ua.si12.mantenimiento.ordenes.servicio;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.servicio.OrdenesAbiertasDeActivo;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.repositorio.GestionOrdenesRepository;

/** ¿Cuántas órdenes abiertas (PENDIENTE o EN_CURSO) tiene el activo? Aviso de HU-01-CA6 (spec-003). */
@Component
@Transactional(readOnly = true)
public class OrdenesAbiertasActivoOrdenes implements OrdenesAbiertasDeActivo {

    private final GestionOrdenesRepository ordenes;

    public OrdenesAbiertasActivoOrdenes(GestionOrdenesRepository ordenes) {
        this.ordenes = ordenes;
    }

    @Override
    public long contar(Long activoId) {
        return ordenes.countByActivoIdAndEstadoIn(activoId, List.of(EstadoOrden.PENDIENTE, EstadoOrden.EN_CURSO));
    }
}

package es.ua.si12.mantenimiento.ordenes.servicio;

import org.springframework.stereotype.Component;

import es.ua.si12.mantenimiento.activos.servicio.OrdenesAbiertasDeActivo;

/** ¿Cuántas órdenes abiertas tiene el activo? Provisional: 0 (sin aviso) hasta spec-003. */
@Component
public class OrdenesAbiertasActivoOrdenes implements OrdenesAbiertasDeActivo {

    @Override
    public long contar(Long activoId) {
        return 0;
    }
}

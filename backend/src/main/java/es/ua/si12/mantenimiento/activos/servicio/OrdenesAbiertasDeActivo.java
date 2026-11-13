package es.ua.si12.mantenimiento.activos.servicio;

/**
 * Inversión de dependencia (research R9): ordenes cuenta las órdenes pendientes o en curso de
 * un activo para avisar al darlo de baja (HU-01-CA6) sin que activos dependa de ordenes.
 */
public interface OrdenesAbiertasDeActivo {

    long contar(Long activoId);
}

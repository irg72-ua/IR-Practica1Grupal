package es.ua.si12.mantenimiento.activos.servicio;

/**
 * Inversión de dependencia (research R9): planes cuenta los planes activos de un activo para
 * avisar al cambiarle el tipo (HU-01-CA4) sin que activos dependa de planes.
 */
public interface PlanesActivosDeActivo {

    long contar(Long activoId);
}

package es.ua.si12.mantenimiento.activos.servicio;

/**
 * Inversión de dependencia (research R9): planes, ordenes y averias publican una implementación
 * para que ActivosService decida si retirar un activo es borrarlo o darlo de baja
 * (HU-01-CA6, HU-01-CA7) sin depender de esos módulos.
 */
public interface UsoActivoVerificador {

    boolean tieneDatosAsociados(Long activoId);
}

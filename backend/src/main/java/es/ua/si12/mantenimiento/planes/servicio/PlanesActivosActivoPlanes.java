package es.ua.si12.mantenimiento.planes.servicio;

import org.springframework.stereotype.Component;

import es.ua.si12.mantenimiento.activos.servicio.PlanesActivosDeActivo;

/** ¿Cuántos planes activos tiene el activo? Provisional: 0 (sin aviso) hasta spec-002. */
@Component
public class PlanesActivosActivoPlanes implements PlanesActivosDeActivo {

    @Override
    public long contar(Long activoId) {
        return 0;
    }
}

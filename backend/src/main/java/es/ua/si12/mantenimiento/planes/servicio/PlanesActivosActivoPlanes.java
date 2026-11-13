package es.ua.si12.mantenimiento.planes.servicio;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.servicio.PlanesActivosDeActivo;
import es.ua.si12.mantenimiento.planes.dominio.EstadoPlan;
import es.ua.si12.mantenimiento.planes.repositorio.PlanPreventivoRepository;

/**
 * ¿Cuántos planes ACTIVO tiene el activo (suspendidos o no)? Lo usa el aviso de HU-01-CA4 al
 * cambiar el tipo de un activo. Implementación real de spec-002.
 */
@Component
public class PlanesActivosActivoPlanes implements PlanesActivosDeActivo {

    private final PlanPreventivoRepository planes;

    public PlanesActivosActivoPlanes(PlanPreventivoRepository planes) {
        this.planes = planes;
    }

    @Override
    @Transactional(readOnly = true)
    public long contar(Long activoId) {
        return planes.countByActivoIdAndEstado(activoId, EstadoPlan.ACTIVO);
    }
}

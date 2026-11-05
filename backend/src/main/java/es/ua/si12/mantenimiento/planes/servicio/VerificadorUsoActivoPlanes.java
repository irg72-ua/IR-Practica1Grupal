package es.ua.si12.mantenimiento.planes.servicio;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.servicio.UsoActivoVerificador;
import es.ua.si12.mantenimiento.planes.repositorio.PlanPreventivoRepository;

/**
 * ¿Tiene el activo algún plan (ACTIVO o INACTIVO)? Un plan es historial: retirar el activo lo
 * da de baja en lugar de borrarlo (HU-01-CA6/CA7). Implementación real de spec-002.
 */
@Component
public class VerificadorUsoActivoPlanes implements UsoActivoVerificador {

    private final PlanPreventivoRepository planes;

    public VerificadorUsoActivoPlanes(PlanPreventivoRepository planes) {
        this.planes = planes;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean tieneDatosAsociados(Long activoId) {
        return planes.existsByActivoId(activoId);
    }
}

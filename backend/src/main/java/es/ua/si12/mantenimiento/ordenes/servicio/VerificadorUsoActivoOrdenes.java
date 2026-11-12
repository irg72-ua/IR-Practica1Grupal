package es.ua.si12.mantenimiento.ordenes.servicio;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.servicio.UsoActivoVerificador;
import es.ua.si12.mantenimiento.ordenes.repositorio.GestionOrdenesRepository;

/** ¿Tiene el activo alguna orden (de cualquier estado)? Si la tiene, se da de baja y no se borra (HU-01-CA6/CA7). */
@Component
@Transactional(readOnly = true)
public class VerificadorUsoActivoOrdenes implements UsoActivoVerificador {

    private final GestionOrdenesRepository ordenes;

    public VerificadorUsoActivoOrdenes(GestionOrdenesRepository ordenes) {
        this.ordenes = ordenes;
    }

    @Override
    public boolean tieneDatosAsociados(Long activoId) {
        return ordenes.existsByActivoId(activoId);
    }
}

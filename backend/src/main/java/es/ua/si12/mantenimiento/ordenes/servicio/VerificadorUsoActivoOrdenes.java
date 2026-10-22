package es.ua.si12.mantenimiento.ordenes.servicio;

import org.springframework.stereotype.Component;

import es.ua.si12.mantenimiento.activos.servicio.UsoActivoVerificador;

/** ¿Tiene el activo órdenes? Provisional: siempre true (dar de baja en lugar de borrar) hasta spec-003. */
@Component
public class VerificadorUsoActivoOrdenes implements UsoActivoVerificador {

    @Override
    public boolean tieneDatosAsociados(Long activoId) {
        return true;
    }
}

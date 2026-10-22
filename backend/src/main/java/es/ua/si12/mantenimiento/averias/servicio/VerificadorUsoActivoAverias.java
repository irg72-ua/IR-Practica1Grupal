package es.ua.si12.mantenimiento.averias.servicio;

import org.springframework.stereotype.Component;

import es.ua.si12.mantenimiento.activos.servicio.UsoActivoVerificador;

/** ¿Tiene el activo averías? Provisional: siempre true (dar de baja en lugar de borrar) hasta spec-006. */
@Component
public class VerificadorUsoActivoAverias implements UsoActivoVerificador {

    @Override
    public boolean tieneDatosAsociados(Long activoId) {
        return true;
    }
}

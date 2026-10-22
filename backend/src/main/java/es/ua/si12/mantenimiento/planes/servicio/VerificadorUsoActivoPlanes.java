package es.ua.si12.mantenimiento.planes.servicio;

import org.springframework.stereotype.Component;

import es.ua.si12.mantenimiento.activos.servicio.UsoActivoVerificador;

/** ¿Tiene el activo planes? Provisional: siempre true (dar de baja en lugar de borrar) hasta spec-002. */
@Component
public class VerificadorUsoActivoPlanes implements UsoActivoVerificador {

    @Override
    public boolean tieneDatosAsociados(Long activoId) {
        return true;
    }
}

package es.ua.si12.mantenimiento.ejecucion.servicio;

import org.springframework.stereotype.Component;

import es.ua.si12.mantenimiento.activos.servicio.UsoRepuestoVerificador;

/** ¿Tiene el repuesto consumos? Provisional: siempre true (no se borra) hasta spec-005. */
@Component
public class VerificadorUsoRepuestoEjecucion implements UsoRepuestoVerificador {

    @Override
    public boolean tieneConsumos(Long repuestoId) {
        return true;
    }
}

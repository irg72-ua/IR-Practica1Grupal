package es.ua.si12.mantenimiento.ejecucion.servicio;

import org.springframework.stereotype.Component;

import es.ua.si12.mantenimiento.activos.servicio.UsoRepuestoVerificador;
import es.ua.si12.mantenimiento.ejecucion.repositorio.ConsumoRepuestoRepository;

/** ¿Tiene el repuesto consumos registrados? Impide borrarlo (HU-01-CA17; servicios-entre-modulos). */
@Component
public class VerificadorUsoRepuestoEjecucion implements UsoRepuestoVerificador {

    private final ConsumoRepuestoRepository consumos;

    public VerificadorUsoRepuestoEjecucion(ConsumoRepuestoRepository consumos) {
        this.consumos = consumos;
    }

    @Override
    public boolean tieneConsumos(Long repuestoId) {
        return consumos.existsByRepuestoId(repuestoId);
    }
}

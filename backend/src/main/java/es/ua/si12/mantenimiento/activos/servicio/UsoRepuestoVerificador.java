package es.ua.si12.mantenimiento.activos.servicio;

/** Lo implementa ejecucion para impedir borrar un repuesto con consumos (research R9). */
public interface UsoRepuestoVerificador {

    boolean tieneConsumos(Long repuestoId);
}

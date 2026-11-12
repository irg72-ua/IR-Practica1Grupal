package es.ua.si12.mantenimiento.ejecucion.web;

import java.math.BigDecimal;

import es.ua.si12.mantenimiento.activos.dominio.Repuesto;
import es.ua.si12.mantenimiento.ejecucion.dominio.ConsumoRepuesto;

/** `ConsumoDto` de contracts/05-ejecucion.md: `{id, repuesto: RepuestoDto, cantidad}`. */
public record ConsumoDto(Long id, RepuestoRef repuesto, BigDecimal cantidad) {

    /** `RepuestoDto` de contracts/01-activos.md. */
    public record RepuestoRef(Long id, String codigo, String nombre, String unidadMedida) {

        static RepuestoRef de(Repuesto repuesto) {
            return new RepuestoRef(repuesto.getId(), repuesto.getCodigo(), repuesto.getNombre(),
                    repuesto.getUnidadMedida());
        }
    }

    public static ConsumoDto de(ConsumoRepuesto consumo) {
        return new ConsumoDto(consumo.getId(), RepuestoRef.de(consumo.getRepuesto()), consumo.getCantidad());
    }
}

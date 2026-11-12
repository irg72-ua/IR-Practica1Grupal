package es.ua.si12.mantenimiento.activos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.activos.dominio.Linea;
import es.ua.si12.mantenimiento.activos.dominio.Planta;
import es.ua.si12.mantenimiento.activos.dominio.Repuesto;
import es.ua.si12.mantenimiento.activos.servicio.ActivosService;
import es.ua.si12.mantenimiento.comun.error.ConflictoEstadoException;
import es.ua.si12.mantenimiento.comun.error.NoEncontradoException;

/** Métodos públicos de ActivosService que usan spec-002…008 (servicios-entre-modulos.md). */
class ActivosServiceTest extends PruebaActivos {

    @Autowired
    private ActivosService servicio;

    @Test
    @DisplayName("obtener: devuelve el activo y 404 si no existe")
    void obtener() {
        Activo activo = activo("SRV-01");
        assertThat(servicio.obtener(activo.getId()).getCodigo()).isEqualTo("SRV-01");
        assertThatThrownBy(() -> servicio.obtener(-1L)).isInstanceOf(NoEncontradoException.class);
    }

    @Test
    @DisplayName("exigirNoDeBaja: 409 con un activo de baja (HU-02-CA3, HU-06-CA5)")
    void exigirNoDeBaja() {
        assertThat(servicio.exigirNoDeBaja(activo("SRV-02").getId())).isNotNull();
        Long deBaja = activoDeBaja("SRV-03").getId();
        assertThatThrownBy(() -> servicio.exigirNoDeBaja(deBaja)).isInstanceOf(ConflictoEstadoException.class);
    }

    @Test
    @DisplayName("cambiarEstado: OPERATIVO ↔ EN_AVERIA, pero no modifica un activo de baja (acuerdo del 2026-10-29)")
    void cambiarEstado() {
        Activo activo = activo("SRV-04");
        servicio.cambiarEstado(activo.getId(), EstadoActivo.EN_AVERIA);
        assertThat(activo.getEstado()).isEqualTo(EstadoActivo.EN_AVERIA);
        servicio.cambiarEstado(activo.getId(), EstadoActivo.OPERATIVO);
        assertThat(activo.getEstado()).isEqualTo(EstadoActivo.OPERATIVO);

        Activo deBaja = activoDeBaja("SRV-05");
        servicio.cambiarEstado(deBaja.getId(), EstadoActivo.OPERATIVO);
        assertThat(deBaja.getEstado()).isEqualTo(EstadoActivo.DE_BAJA);
        assertThat(deBaja.getFechaBaja()).isNotNull();
    }

    @Test
    @DisplayName("repuestoVinculado y repuestosDe: solo los repuestos vinculados al activo (HU-05-CA8)")
    void repuestosVinculados() {
        Activo activo = activo("SRV-06");
        Repuesto vinculado = repuesto("R-B");
        Repuesto otroVinculado = repuesto("R-A");
        Repuesto suelto = repuesto("R-C");
        activo.getRepuestos().add(vinculado);
        activo.getRepuestos().add(otroVinculado);
        assertThat(servicio.repuestoVinculado(activo.getId(), vinculado.getId())).isTrue();
        assertThat(servicio.repuestoVinculado(activo.getId(), suelto.getId())).isFalse();
        assertThat(servicio.repuestosDe(activo.getId())).extracting(Repuesto::getCodigo).containsExactly("R-A", "R-B");
    }

    @Test
    @DisplayName("activosConUbicacion: filtra por planta y línea e incluye los de baja (spec-008)")
    void activosConUbicacion() {
        Planta otraPlanta = plantas.save(new Planta("Otra planta"));
        Linea otraLinea = lineas.save(new Linea(otraPlanta, "Otra línea"));
        activo("SRV-07");
        activoDeBaja("SRV-08");
        activo("SRV-09", otraLinea, tipo);
        assertThat(servicio.activosConUbicacion(planta.getId(), null)).extracting(Activo::getCodigo)
                .containsExactly("SRV-07", "SRV-08");
        assertThat(servicio.activosConUbicacion(null, otraLinea.getId())).extracting(Activo::getCodigo)
                .containsExactly("SRV-09");
    }
}

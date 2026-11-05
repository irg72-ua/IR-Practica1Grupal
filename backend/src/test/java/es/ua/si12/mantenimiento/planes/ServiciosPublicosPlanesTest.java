package es.ua.si12.mantenimiento.planes;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.activos.dominio.TipoActivo;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.planes.servicio.ChecklistService;
import es.ua.si12.mantenimiento.planes.servicio.PlanesActivosActivoPlanes;
import es.ua.si12.mantenimiento.planes.servicio.PlanesService;
import es.ua.si12.mantenimiento.planes.servicio.ProximaIntervencion;
import es.ua.si12.mantenimiento.planes.servicio.VerificadorUsoActivoPlanes;

/** Servicios públicos de planes que usan spec-003 y spec-005, y las interfaces de spec-001. */
class ServiciosPublicosPlanesTest extends PruebaPlanes {

    @Autowired
    private PlanesService planesService;

    @Autowired
    private ChecklistService checklistService;

    @Autowired
    private PlanesActivosActivoPlanes contador;

    @Autowired
    private VerificadorUsoActivoPlanes verificador;

    @Test
    @DisplayName("proximaIntervencion: por tiempo sin ejecución = fecha de inicio; con ejecución = última + intervalo")
    void proximaIntervencionPorTiempo() {
        Activo activo = activo("SP-01", "0");
        LocalDate inicio = LocalDate.now().plusDays(1);
        assertThat(planesService.proximaIntervencion(planTiempo(activo, 30, inicio, null)).fecha()).isEqualTo(inicio);
        LocalDate ultima = LocalDate.now().minusDays(27);
        assertThat(planesService.proximaIntervencion(planTiempo(activo, 30, inicio, ultima)).fecha())
                .isEqualTo(ultima.plusDays(30));
    }

    @Test
    @DisplayName("proximaIntervencion: por horas con referencia, con última ejecución y vencido (horas negativas)")
    void proximaIntervencionPorHoras() {
        Activo activo = activo("SP-02", "1450");
        PlanPreventivo plan = planHoras(activo, 500, "1200");
        ProximaIntervencion proxima = planesService.proximaIntervencion(plan);
        assertThat(proxima.horas()).isEqualByComparingTo("1700");
        assertThat(proxima.horasRestantes()).isEqualByComparingTo("250");

        plan.setHorasUltimaEjecucion(new BigDecimal("1000"));
        assertThat(planesService.proximaIntervencion(plan).horasRestantes()).isEqualByComparingTo("50");

        plan.setHorasUltimaEjecucion(new BigDecimal("900"));
        assertThat(planesService.proximaIntervencion(plan).horasRestantes()).isEqualByComparingTo("-50");
    }

    @Test
    @DisplayName("HU-02-CA14: planesActivos excluye inactivos y los de activos de baja, y los recupera al reactivar")
    void hu02_ca14_planesActivos() {
        Activo operativo = activo("SP-03", "0");
        Activo deBaja = activo("SP-04", "0");
        PlanPreventivo activoOk = planTiempo(operativo, 7, LocalDate.now(), null);
        PlanPreventivo inactivo = inactivo(planTiempo(operativo, 7, LocalDate.now(), null));
        PlanPreventivo suspendido = planTiempo(deBaja, 7, LocalDate.now(), null);
        darDeBaja(deBaja);

        assertThat(planesService.planesActivos()).extracting(PlanPreventivo::getId)
                .contains(activoOk.getId()).doesNotContain(inactivo.getId(), suspendido.getId());
        assertThat(planesService.esSuspendido(suspendido)).isTrue();

        deBaja.setEstado(EstadoActivo.OPERATIVO);
        deBaja.setFechaBaja(null);
        activos.saveAndFlush(deBaja);
        assertThat(planesService.planesActivos()).extracting(PlanPreventivo::getId).contains(suspendido.getId());
    }

    @Test
    @DisplayName("HU-02-CA16: registrarEjecucion fija la fecha y la nueva referencia (lectura o horas actuales)")
    void hu02_ca16_registrarEjecucion() {
        Activo activo = activo("SP-05", "1700");
        PlanPreventivo conLectura = planHoras(activo, 500, "1200");
        PlanPreventivo sinLectura = planHoras(activo, 500, "1200");
        PlanPreventivo porTiempo = planTiempo(activo, 30, LocalDate.now(), null);

        planesService.registrarEjecucion(conLectura.getId(), LocalDate.now(), new BigDecimal("1680"));
        planesService.registrarEjecucion(sinLectura.getId(), LocalDate.now(), null);
        planesService.registrarEjecucion(porTiempo.getId(), LocalDate.now(), null);

        assertThat(conLectura.getHorasUltimaEjecucion()).isEqualByComparingTo("1680");
        assertThat(planesService.proximaIntervencion(conLectura).horas()).isEqualByComparingTo("2180");
        assertThat(sinLectura.getHorasUltimaEjecucion()).isEqualByComparingTo("1700");
        assertThat(porTiempo.getFechaUltimaEjecucion()).isEqualTo(LocalDate.now());
        assertThat(porTiempo.getHorasUltimaEjecucion()).isNull();

        // Funciona con el activo de baja: una orden abierta se puede cerrar (HU-01-CA6).
        darDeBaja(activo);
        planesService.registrarEjecucion(sinLectura.getId(), LocalDate.now(), new BigDecimal("1800"));
        assertThat(sinLectura.getHorasUltimaEjecucion()).isEqualByComparingTo("1800");
    }

    @Test
    @DisplayName("PlanesActivosDeActivo cuenta solo los planes ACTIVO; el verificador ve cualquier plan")
    void interfacesDeSpec001() {
        Activo conPlanes = activo("SP-06", "0");
        Activo soloInactivo = activo("SP-07", "0");
        Activo sinPlanes = activo("SP-08", "0");
        planTiempo(conPlanes, 30, LocalDate.now(), null);
        planHoras(conPlanes, 500, "0");
        inactivo(planTiempo(conPlanes, 90, LocalDate.now(), null));
        inactivo(planTiempo(soloInactivo, 30, LocalDate.now(), null));

        assertThat(contador.contar(conPlanes.getId())).isEqualTo(2);
        assertThat(contador.contar(soloInactivo.getId())).isZero();
        assertThat(verificador.tieneDatosAsociados(conPlanes.getId())).isTrue();
        assertThat(verificador.tieneDatosAsociados(soloInactivo.getId())).isTrue();
        assertThat(verificador.tieneDatosAsociados(sinPlanes.getId())).isFalse();
    }

    @Test
    @DisplayName("checklistVigente: puntos vigentes por posición; vacío si el tipo no tiene checklist")
    void checklistVigente() {
        punto(tipo, "Segundo", 2, false);
        punto(tipo, "Primero", 1, true);
        var retirado = punto(tipo, "Retirado", 3, false);
        retirado.setVigente(false);
        puntos.saveAndFlush(retirado);
        TipoActivo sinChecklist = tipos.saveAndFlush(new TipoActivo("Sin checklist"));

        assertThat(checklistService.checklistVigente(tipo.getId())).extracting(p -> p.getTexto())
                .containsExactly("Primero", "Segundo");
        assertThat(checklistService.checklistVigente(sinChecklist.getId())).isEmpty();
    }
}

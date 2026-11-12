package es.ua.si12.mantenimiento.ordenes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.servicio.LecturasContadorService;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.servicio.GeneracionOrdenesService;
import es.ua.si12.mantenimiento.ordenes.servicio.GeneracionOrdenesService.ResultadoGeneracion;
import es.ua.si12.mantenimiento.planes.dominio.ChecklistItem;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;

/** Escenario 1 de spec-003: generación de órdenes preventivas (hoy = 2026-11-11). */
class GeneracionOrdenesTest extends PruebaOrdenes {

    @Autowired
    private GeneracionOrdenesService generacion;
    @Autowired
    private LecturasContadorService lecturas;

    private List<OrdenTrabajo> ordenesDe(PlanPreventivo plan) {
        return ordenesRepo.findAll().stream().filter(o -> o.getPlan() != null && o.getPlan().getId().equals(plan.getId()))
                .toList();
    }

    @Test
    @DisplayName("HU-03-CA1: un plan por tiempo que vence en 3 días genera una orden pendiente con fecha, activo, prioridad, duración y checklist vigente")
    void hu03_ca1_planPorTiempo() throws Exception {
        tecnico("t_ana", "Ana", "40");
        punto("Comprobar aceite", 1, true);
        punto("Limpiar zona", 2, false);
        ChecklistItem retirado = punto("Manómetro analógico", 3, false);
        retirado.setVigente(false);
        puntos.saveAndFlush(retirado);
        PlanPreventivo plan = planTiempo(activo("G-01", "0"), HOY.plusDays(3), "2.5", Prioridad.ALTA);

        mockMvc.perform(post("/api/ordenes/generacion").session(planificador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordenesCreadas.length()").value(1))
                .andExpect(jsonPath("$.ordenesCreadas[0].estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.ordenesCreadas[0].fechaProgramada").value("2026-11-14"))
                .andExpect(jsonPath("$.ordenesCreadas[0].prioridad").value("ALTA"))
                .andExpect(jsonPath("$.ordenesCreadas[0].activo.codigo").value("G-01"))
                .andExpect(jsonPath("$.ordenesCreadas[0].tecnico.nombreCompleto").value("Ana"))
                .andExpect(jsonPath("$.planesRevisados").value(1));

        OrdenTrabajo orden = ordenesDe(plan).get(0);
        assertThat(orden.getDuracionEstimadaHoras()).isEqualByComparingTo("2.5");
        assertThat(orden.getDescripcion()).isEqualTo(plan.getDescripcion());
        List<String> textos = jdbc.queryForList(
                "select texto from orden_checklist where orden_id = ? order by posicion", String.class, orden.getId());
        assertThat(textos).containsExactly("Comprobar aceite", "Limpiar zona");
        assertThat(jdbc.queryForObject("select critico from orden_checklist where orden_id = ? and posicion = 1",
                Boolean.class, orden.getId())).isTrue();
    }

    @Test
    @DisplayName("HU-03-CA2: un plan por horas al que le faltan 40 h genera la orden para hoy")
    void hu03_ca2_planPorHoras() {
        PlanPreventivo plan = planHoras(activo("G-02", "1000"), "40");

        ResultadoGeneracion r = generacion.generar();

        assertThat(r.ordenesCreadas()).hasSize(1);
        assertThat(ordenesDe(plan).get(0).getFechaProgramada()).isEqualTo(HOY);
    }

    @Test
    @DisplayName("HU-03-CA3: un plan con una orden sin cerrar no genera una segunda")
    void hu03_ca3_sinDuplicados() {
        PlanPreventivo plan = planTiempo(activo("G-03", "0"), HOY.plusDays(2));

        assertThat(generacion.generar().ordenesCreadas()).hasSize(1);
        ResultadoGeneracion segunda = generacion.generar();

        assertThat(segunda.ordenesCreadas()).isEmpty();
        assertThat(segunda.planesConOrdenAbierta()).isEqualTo(1);
        assertThat(ordenesDe(plan)).hasSize(1);
    }

    @Test
    @DisplayName("HU-03-CA3: un plan con una orden en curso tampoco genera otra")
    void hu03_ca3_enCursoNoDuplica() {
        PlanPreventivo plan = planTiempo(activo("G-03B", "0"), HOY);
        orden(plan, EstadoOrden.EN_CURSO, HOY, "2", null);

        assertThat(generacion.generar().ordenesCreadas()).isEmpty();
        assertThat(ordenesDe(plan)).hasSize(1);
    }

    @Test
    @DisplayName("HU-03-CA4: ni un plan que vence en 20 días ni un plan inactivo generan órdenes")
    void hu03_ca4_fueraDeHorizonteEInactivo() {
        planTiempo(activo("G-04", "0"), HOY.plusDays(20));
        inactivo(planTiempo(activo("G-05", "0"), HOY.plusDays(1)));

        ResultadoGeneracion r = generacion.generar();

        assertThat(r.ordenesCreadas()).isEmpty();
        assertThat(r.planesRevisados()).isEqualTo(1);
    }

    @Test
    @DisplayName("HU-03-CA14: cambiar la prioridad del plan no cambia la orden pendiente; la siguiente nace con la nueva")
    void hu03_ca14_prioridadFija() {
        PlanPreventivo plan = planTiempo(activo("G-06", "0"), HOY.plusDays(1), "2", Prioridad.MEDIA);
        generacion.generar();
        OrdenTrabajo primera = ordenesDe(plan).get(0);

        plan.setPrioridad(Prioridad.ALTA);
        planes.saveAndFlush(plan);
        generacion.generar();
        assertThat(ordenesRepo.findById(primera.getId()).orElseThrow().getPrioridad()).isEqualTo(Prioridad.MEDIA);

        primera.setEstado(EstadoOrden.CANCELADA);
        primera.setMotivoCancelacion("Prueba");
        primera.setFechaCancelacion(RelojFijoPruebas.AHORA);
        ordenesRepo.saveAndFlush(primera);
        generacion.generar();
        assertThat(ordenesDe(plan)).filteredOn(o -> o.getEstado() == EstadoOrden.PENDIENTE)
                .singleElement().extracting(OrdenTrabajo::getPrioridad).isEqualTo(Prioridad.ALTA);
    }

    @Test
    @DisplayName("HU-03-CA19: las fronteras entran (hoy + 7 días y 50,00 h) y lo que las pasa no (hoy + 8 y 50,01 h)")
    void hu03_ca19_fronteras() {
        PlanPreventivo siete = planTiempo(activo("G-07", "0"), HOY.plusDays(7));
        PlanPreventivo ocho = planTiempo(activo("G-08", "0"), HOY.plusDays(8));
        PlanPreventivo cincuenta = planHoras(activo("G-09", "1000"), "50.00");
        PlanPreventivo masDeCincuenta = planHoras(activo("G-10", "1000"), "50.01");

        generacion.generar();

        assertThat(ordenesDe(siete)).singleElement().extracting(OrdenTrabajo::getFechaProgramada)
                .isEqualTo(HOY.plusDays(7));
        assertThat(ordenesDe(ocho)).isEmpty();
        assertThat(ordenesDe(cincuenta)).hasSize(1);
        assertThat(ordenesDe(masDeCincuenta)).isEmpty();
    }

    @Test
    @DisplayName("HU-03-CA20: un plan por tiempo vencido o uno por horas con horas restantes ≤ 0 se programan para hoy")
    void hu03_ca20_vencidosHoy() {
        PlanPreventivo tiempo = planTiempo(activo("G-11", "0"), HOY.minusDays(10));
        PlanPreventivo horas = planHoras(activo("G-12", "1000"), "-10");

        generacion.generar();

        assertThat(ordenesDe(tiempo).get(0).getFechaProgramada()).isEqualTo(HOY);
        assertThat(ordenesDe(horas).get(0).getFechaProgramada()).isEqualTo(HOY);
    }

    @Test
    @DisplayName("HU-03-CA21: un plan activo de un activo dado de baja (en suspenso) no genera órdenes")
    void hu03_ca21_suspendidoNoGenera() {
        Activo activo = activo("G-13", "0");
        PlanPreventivo plan = planTiempo(activo, HOY.plusDays(1));
        darDeBaja(activo);

        ResultadoGeneracion r = generacion.generar();

        assertThat(r.ordenesCreadas()).isEmpty();
        assertThat(ordenesDe(plan)).isEmpty();
    }

    @Test
    @DisplayName("HU-03-CA24: registrar una lectura no crea la orden; la siguiente generación la crea con fecha de hoy")
    void hu03_ca24_lecturaNoGenera() {
        Activo activo = activo("G-14", "1000");
        PlanPreventivo plan = planHoras(activo, "80");
        Usuario quien = tecnico("t_lee", "Lee", "40");

        lecturas.registrar(activo.getId(), new BigDecimal("1050"), quien);
        assertThat(ordenesDe(plan)).isEmpty();

        generacion.generar();
        assertThat(ordenesDe(plan)).singleElement().extracting(OrdenTrabajo::getFechaProgramada).isEqualTo(HOY);
    }

    @Test
    @DisplayName("HU-03-CA25: con una orden pendiente y una lectura que deja ≤ 0 h, no se crea otra y la existente no cambia")
    void hu03_ca25_ordenAbiertaNoCambia() {
        Activo activo = activo("G-15", "1000");
        PlanPreventivo plan = planHoras(activo, "40");
        OrdenTrabajo existente = orden(plan, EstadoOrden.PENDIENTE, HOY.plusDays(2), "3", null);
        Usuario quien = tecnico("t_lee2", "Lee", "40");

        lecturas.registrar(activo.getId(), new BigDecimal("1100"), quien);
        ResultadoGeneracion r = generacion.generar();

        assertThat(r.planesConOrdenAbierta()).isEqualTo(1);
        assertThat(ordenesDe(plan)).hasSize(1);
        OrdenTrabajo despues = ordenesRepo.findById(existente.getId()).orElseThrow();
        assertThat(despues.getFechaProgramada()).isEqualTo(HOY.plusDays(2));
        assertThat(despues.getPrioridad()).isEqualTo(Prioridad.ALTA);
    }
}

package es.ua.si12.mantenimiento.ordenes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.servicio.GeneracionOrdenesService;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;

/** Escenario 3 de spec-003: estados de la orden y activo de baja (hoy = 2026-11-11). */
class EstadoOrdenesTest extends PruebaOrdenes {

    @Autowired
    private GeneracionOrdenesService generacion;

    private ResultActions cancelar(Long id, String json, MockHttpSession sesion) throws Exception {
        return mockMvc.perform(post("/api/ordenes/" + id + "/cancelacion").contentType(MediaType.APPLICATION_JSON)
                .content(json).session(sesion));
    }

    @Test
    @DisplayName("HU-03-CA11: una orden completada o cancelada no se reajusta (409 «ya está cerrada») y no cambia")
    void hu03_ca11_cerradas() throws Exception {
        Usuario a = tecnico("t_a", "Ana", "40");
        PlanPreventivo plan = inactivo(planTiempo(activo("E-01", "0"), HOY));
        OrdenTrabajo completada = orden(plan, EstadoOrden.COMPLETADA, HOY.minusDays(3), "2", a);
        OrdenTrabajo cancelada = orden(plan, EstadoOrden.CANCELADA, HOY.minusDays(1), "2", a);
        MockHttpSession sesion = planificador();

        for (OrdenTrabajo o : new OrdenTrabajo[] {completada, cancelada}) {
            mockMvc.perform(patch("/api/ordenes/" + o.getId()).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"fechaProgramada\":\"2026-11-20\"}").session(sesion))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.mensaje").value("La orden ya está cerrada."));
            assertThat(ordenesRepo.findById(o.getId()).orElseThrow().getFechaProgramada())
                    .isEqualTo(o.getFechaProgramada());
        }
    }

    @Test
    @DisplayName("HU-03-CA12: cancelar con motivo la deja cancelada, fuera de la carga, y el plan genera la siguiente")
    void hu03_ca12_cancelar() throws Exception {
        Usuario a = tecnico("t_a", "Ana", "40");
        PlanPreventivo plan = planTiempo(activo("E-02", "0"), HOY.plusDays(1));
        generacion.generar();
        OrdenTrabajo orden = ordenesRepo.findAll().stream().filter(o -> o.getPlan().getId().equals(plan.getId()))
                .findFirst().orElseThrow();
        MockHttpSession sesion = planificador();

        cancelar(orden.getId(), "{\"motivo\":\"  Parada de línea  \"}", sesion)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));
        OrdenTrabajo cancelada = ordenesRepo.findById(orden.getId()).orElseThrow();
        assertThat(cancelada.getMotivoCancelacion()).isEqualTo("Parada de línea");
        assertThat(cancelada.getFechaCancelacion()).isEqualTo(RelojFijoPruebas.AHORA);
        mockMvc.perform(get("/api/ordenes/carga").param("semana", HOY.toString()).session(sesion))
                .andExpect(jsonPath("$[0].horasProgramadas").value(0));

        assertThat(generacion.generar().ordenesCreadas()).hasSize(1);
        assertThat(a.getId()).isNotNull();
    }

    @Test
    @DisplayName("HU-03-CA12: sin motivo, con solo espacios o con más de 255 caracteres → 400; no pendiente → 409; inexistente → 404")
    void hu03_ca12_cancelacionInvalida() throws Exception {
        PlanPreventivo plan = planTiempo(activo("E-03", "0"), HOY);
        OrdenTrabajo pendiente = orden(plan, EstadoOrden.PENDIENTE, HOY, "2", null);
        OrdenTrabajo enCurso = orden(inactivo(planTiempo(activo("E-04", "0"), HOY)), EstadoOrden.EN_CURSO, HOY, "2", null);
        MockHttpSession sesion = planificador();

        for (String json : new String[] {"{}", "{\"motivo\":\"   \"}", "{\"motivo\":\"" + "x".repeat(256) + "\"}"}) {
            cancelar(pendiente.getId(), json, sesion).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.campos.motivo").exists());
        }
        cancelar(enCurso.getId(), "{\"motivo\":\"No\"}", sesion).andExpect(status().isConflict());
        cancelar(999_999L, "{\"motivo\":\"No\"}", sesion).andExpect(status().isNotFound());
        assertThat(ordenesRepo.findById(pendiente.getId()).orElseThrow().getEstado()).isEqualTo(EstadoOrden.PENDIENTE);
    }

    @Test
    @DisplayName("HU-03-CA22: la pendiente de un activo de baja sale marcada, no cuenta en la carga, no se reajusta (409) y sí se cancela")
    void hu03_ca22_activoDeBaja() throws Exception {
        Usuario a = tecnico("t_a", "Ana", "40");
        Activo activo = activo("E-05", "0");
        OrdenTrabajo orden = orden(planTiempo(activo, HOY), EstadoOrden.PENDIENTE, HOY, "5", a);
        darDeBaja(activo);
        MockHttpSession sesion = planificador();

        mockMvc.perform(get("/api/ordenes").param("semana", HOY.toString()).session(sesion))
                .andExpect(jsonPath("$.contenido[0].activoDeBaja").value(true));
        mockMvc.perform(get("/api/ordenes/carga").param("semana", HOY.toString()).session(sesion))
                .andExpect(jsonPath("$[0].horasProgramadas").value(0));
        mockMvc.perform(patch("/api/ordenes/" + orden.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fechaProgramada\":\"2026-11-20\"}").session(sesion))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El activo está dado de baja: la orden solo se puede cancelar."));
        cancelar(orden.getId(), "{\"motivo\":\"Activo retirado\"}", sesion)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"))
                .andExpect(jsonPath("$.activoDeBaja").value(true));
    }

    @Test
    @DisplayName("HU-03-CA6: el detalle incluye el checklist copiado, el plan y los repuestos del activo")
    void detalle() throws Exception {
        punto("Revisar fugas", 1, true);
        PlanPreventivo plan = planTiempo(activo("E-06", "0"), HOY.plusDays(1));
        generacion.generar();
        OrdenTrabajo orden = ordenesRepo.findAll().stream().filter(o -> o.getPlan().getId().equals(plan.getId()))
                .findFirst().orElseThrow();

        mockMvc.perform(get("/api/ordenes/" + orden.getId()).session(planificador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orden.getId()))
                .andExpect(jsonPath("$.planId").value(plan.getId()))
                .andExpect(jsonPath("$.checklist[0].texto").value("Revisar fugas"))
                .andExpect(jsonPath("$.checklist[0].critico").value(true))
                .andExpect(jsonPath("$.repuestosActivo").isArray())
                .andExpect(jsonPath("$.averia").doesNotExist());
        mockMvc.perform(get("/api/ordenes/999999").session(planificador())).andExpect(status().isNotFound());
    }
}

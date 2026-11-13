package es.ua.si12.mantenimiento.ordenes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;

/** Escenario 3 de spec-003: solo el planificador (HU-03-CA13; FR-009). */
class PermisosOrdenesTest extends PruebaOrdenes {

    @Test
    @DisplayName("HU-03-CA13: técnico, fiabilidad y administrador reciben 403 en los 6 endpoints (sin sesión, 401) y nada cambia")
    void hu03_ca13_soloPlanificador() throws Exception {
        Usuario tec = tecnico("t_tecnico", "Técnico", "40");
        PlanPreventivo plan = planTiempo(activo("P-01", "0"), HOY.plusDays(1));
        planTiempo(activo("P-02", "0"), HOY.plusDays(2));
        OrdenTrabajo orden = orden(plan, EstadoOrden.PENDIENTE, HOY.plusDays(1), "2", tec);
        String semana = HOY.toString();
        List<MockHttpServletRequestBuilder> peticiones = List.of(
                post("/api/ordenes/generacion"),
                get("/api/ordenes").param("semana", semana),
                get("/api/ordenes/" + orden.getId()),
                get("/api/ordenes/carga").param("semana", semana),
                patch("/api/ordenes/" + orden.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fechaProgramada\":\"2026-11-20\"}"),
                post("/api/ordenes/" + orden.getId() + "/cancelacion").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"No autorizado\"}"));
        long antes = ordenesRepo.count();

        for (String usuario : List.of("t_tecnico", "t_fiabilidad", "t_admin")) {
            MockHttpSession sesion = entrar(usuario);
            for (MockHttpServletRequestBuilder peticion : peticiones) {
                mockMvc.perform(peticion.session(sesion))
                        .andExpect(status().isForbidden())
                        .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
            }
        }
        for (MockHttpServletRequestBuilder peticion : peticiones) {
            mockMvc.perform(peticion.session(new MockHttpSession())).andExpect(status().isUnauthorized());
        }

        assertThat(ordenesRepo.count()).isEqualTo(antes);
        OrdenTrabajo sinCambios = ordenesRepo.findById(orden.getId()).orElseThrow();
        assertThat(sinCambios.getEstado()).isEqualTo(EstadoOrden.PENDIENTE);
        assertThat(sinCambios.getFechaProgramada()).isEqualTo(HOY.plusDays(1));

        MockHttpSession planificador = planificador();
        for (MockHttpServletRequestBuilder peticion : peticiones.subList(0, 4)) {
            mockMvc.perform(peticion.session(planificador)).andExpect(status().isOk());
        }
    }
}

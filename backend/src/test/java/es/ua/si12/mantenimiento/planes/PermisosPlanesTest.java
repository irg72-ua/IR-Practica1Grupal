package es.ua.si12.mantenimiento.planes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.planes.dominio.ChecklistItem;
import es.ua.si12.mantenimiento.planes.dominio.EstadoPlan;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;

/** Escenario 5 de spec-002: control de acceso (clarify Q5). */
class PermisosPlanesTest extends PruebaPlanes {

    private static final List<String> OTROS_ROLES = List.of("t_tecnico", "t_fiabilidad", "t_admin");

    @Test
    @DisplayName("HU-02-CA12: técnico, fiabilidad y administrador no pueden crear, modificar ni desactivar planes o checklists")
    void hu02_ca12_soloPlanificadorModifica() throws Exception {
        Activo activo = activo("PP-01", "0");
        PlanPreventivo plan = planTiempo(activo, 30, LocalDate.now(), null);
        ChecklistItem punto = punto(tipo, "Revisar", 1, false);
        String planJson = planJson(activo.getId(), "TIEMPO", "15", LocalDate.now().toString(), "1", "BAJA");
        String puntoJson = "{\"texto\":\"Cambiado\",\"critico\":true}";
        List<MockHttpServletRequestBuilder> peticiones = List.of(
                post("/api/planes").contentType(MediaType.APPLICATION_JSON).content(planJson),
                put("/api/planes/" + plan.getId()).contentType(MediaType.APPLICATION_JSON).content(planJson),
                post("/api/planes/" + plan.getId() + "/desactivacion"),
                post("/api/planes/" + plan.getId() + "/activacion"),
                post("/api/checklists/" + tipo.getId() + "/puntos").contentType(MediaType.APPLICATION_JSON).content(puntoJson),
                put("/api/checklists/" + tipo.getId() + "/puntos/" + punto.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content(puntoJson),
                delete("/api/checklists/" + tipo.getId() + "/puntos/" + punto.getId()),
                put("/api/checklists/" + tipo.getId() + "/orden").contentType(MediaType.APPLICATION_JSON)
                        .content("[" + punto.getId() + "]"));
        for (String usuario : OTROS_ROLES) {
            MockHttpSession sesion = entrar(usuario);
            for (MockHttpServletRequestBuilder peticion : peticiones) {
                mockMvc.perform(peticion.session(sesion))
                        .andExpect(status().isForbidden())
                        .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
            }
        }
        mockMvc.perform(post("/api/planes").contentType(MediaType.APPLICATION_JSON).content(planJson))
                .andExpect(status().isUnauthorized());
        assertThat(planes.count()).isEqualTo(1);
        PlanPreventivo sinCambios = planes.findById(plan.getId()).orElseThrow();
        assertThat(sinCambios.getIntervalo()).isEqualTo(30);
        assertThat(sinCambios.getEstado()).isEqualTo(EstadoPlan.ACTIVO);
        ChecklistItem puntoSinCambios = puntos.findById(punto.getId()).orElseThrow();
        assertThat(puntoSinCambios.getTexto()).isEqualTo("Revisar");
        assertThat(puntoSinCambios.isVigente()).isTrue();
        assertThat(puntos.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("HU-02-CA21: solo el planificador consulta planes y checklists")
    void hu02_ca21_soloPlanificadorConsulta() throws Exception {
        Activo activo = activo("PP-02", "0");
        PlanPreventivo plan = planTiempo(activo, 30, LocalDate.now(), null);
        List<String> rutas = List.of("/api/planes?activoId=" + activo.getId(), "/api/planes/" + plan.getId(),
                "/api/checklists/" + tipo.getId());
        for (String usuario : OTROS_ROLES) {
            MockHttpSession sesion = entrar(usuario);
            for (String ruta : rutas) {
                mockMvc.perform(get(ruta).session(sesion)).andExpect(status().isForbidden());
            }
        }
        MockHttpSession planificador = planificador();
        for (String ruta : rutas) {
            mockMvc.perform(get(ruta).session(planificador)).andExpect(status().isOk());
        }
    }

    @Test
    @DisplayName("HU-02-CA22: fiabilidad y administrador no registran ni consultan lecturas; técnico y planificador sí")
    void hu02_ca22_lecturas() throws Exception {
        Activo activo = activo("PP-03", "100");
        for (String usuario : List.of("t_fiabilidad", "t_admin")) {
            MockHttpSession sesion = entrar(usuario);
            mockMvc.perform(post("/api/activos/" + activo.getId() + "/lecturas").session(sesion)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"valorHoras\":150}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/activos/" + activo.getId() + "/lecturas").session(sesion))
                    .andExpect(status().isForbidden());
        }
        assertThat(activos.findById(activo.getId()).orElseThrow().getHorasUso()).isEqualByComparingTo("100");
        int valor = 110;
        for (String usuario : List.of("t_tecnico", "t_planificador")) {
            mockMvc.perform(post("/api/activos/" + activo.getId() + "/lecturas").session(entrar(usuario))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"valorHoras\":" + valor + "}"))
                    .andExpect(status().isCreated());
            valor += 10;
        }
    }
}

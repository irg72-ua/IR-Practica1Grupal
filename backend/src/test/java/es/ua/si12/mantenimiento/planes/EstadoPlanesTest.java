package es.ua.si12.mantenimiento.planes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.planes.servicio.PlanesService;

/** Escenario 4 de spec-002: desactivar y activar planes y suspensión con el activo de baja. */
class EstadoPlanesTest extends PruebaPlanes {

    @Autowired
    private PlanesService planesService;

    @Test
    @DisplayName("HU-02-CA10: desactivar deja de generar órdenes y conserva las ya generadas; activar lo recupera")
    void hu02_ca10_desactivarYActivar() throws Exception {
        Activo activo = activo("EP-01", "0");
        PlanPreventivo plan = planTiempo(activo, 7, LocalDate.now(), null);
        Long orden = ordenPendiente(plan);
        MockHttpSession sesion = planificador();
        for (int i = 0; i < 2; i++) { // idempotente
            mockMvc.perform(post("/api/planes/" + plan.getId() + "/desactivacion").session(sesion))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.estado").value("INACTIVO"));
        }
        assertThat(planesService.planesActivos()).extracting(PlanPreventivo::getId).doesNotContain(plan.getId());
        assertThat(jdbc.queryForObject("select estado from orden_trabajo where id = ?", String.class, orden))
                .isEqualTo("PENDIENTE");
        mockMvc.perform(post("/api/planes/" + plan.getId() + "/activacion").session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ACTIVO"));
        assertThat(planesService.planesActivos()).extracting(PlanPreventivo::getId).contains(plan.getId());
    }

    @Test
    @DisplayName("HU-02-CA13: con el activo de baja los planes quedan en suspenso; no se modifican ni activan, sí se desactivan")
    void hu02_ca13_suspension() throws Exception {
        Activo activo = activo("EP-02", "0");
        PlanPreventivo plan = planTiempo(activo, 30, LocalDate.now(), null);
        PlanPreventivo inactivo = inactivo(planTiempo(activo, 90, LocalDate.now(), null));
        // El administrador retira el activo: como tiene planes, se da de baja y no se borra.
        mockMvc.perform(delete("/api/activos/" + activo.getId()).session(entrar("t_admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultado").value("DADO_DE_BAJA"));
        MockHttpSession sesion = planificador();
        mockMvc.perform(get("/api/planes/" + plan.getId()).session(sesion))
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.suspendido").value(true));
        assertThat(planesService.planesActivos()).extracting(PlanPreventivo::getId).doesNotContain(plan.getId());

        mockMvc.perform(put("/api/planes/" + plan.getId()).session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content(planJson(null, "TIEMPO", "60", LocalDate.now().toString(), "2", "MEDIA")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(containsString("está dado de baja")));
        mockMvc.perform(post("/api/planes/" + inactivo.getId() + "/activacion").session(sesion))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/planes/" + plan.getId() + "/desactivacion").session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("INACTIVO"))
                .andExpect(jsonPath("$.suspendido").value(false));
    }

    @Test
    @DisplayName("HU-02-CA14: al reactivar el activo los planes vuelven a generar y una intervención pasada queda vencida")
    void hu02_ca14_reactivacion() throws Exception {
        Activo activo = activo("EP-03", "0");
        PlanPreventivo plan = planTiempo(activo, 30, LocalDate.now().minusDays(200), LocalDate.now().minusDays(60));
        MockHttpSession admin = entrar("t_admin");
        mockMvc.perform(delete("/api/activos/" + activo.getId()).session(admin)).andExpect(status().isOk());
        mockMvc.perform(post("/api/activos/" + activo.getId() + "/reactivacion").session(admin))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/planes/" + plan.getId()).session(planificador()))
                .andExpect(jsonPath("$.suspendido").value(false))
                .andExpect(jsonPath("$.proximaFecha").value(LocalDate.now().minusDays(30).toString()));
        assertThat(planesService.planesActivos()).extracting(PlanPreventivo::getId).contains(plan.getId());
    }
}

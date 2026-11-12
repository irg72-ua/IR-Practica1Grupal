package es.ua.si12.mantenimiento.planes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;

/** Escenarios 1, 2 y 4 de spec-002: alta por tiempo y por horas, límites y modificación. */
class PlanesTiempoHorasTest extends PruebaPlanes {

    private long numPlanes() {
        return planes.count();
    }

    // ---------- Escenario 1: plan por tiempo ----------

    @Test
    @DisplayName("HU-02-CA1: plan por tiempo activo con la fecha de inicio como próxima intervención")
    void hu02_ca1_planPorTiempo() throws Exception {
        Activo activo = activo("PT-01", "0");
        punto(tipo, "Revisar nivel de aceite", 1, true);
        String manana = LocalDate.now().plusDays(1).toString();
        mockMvc.perform(post("/api/planes").session(planificador()).contentType(MediaType.APPLICATION_JSON)
                        .content(planJson(activo.getId(), "TIEMPO", "30", manana, "2", "MEDIA")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.proximaFecha").value(manana))
                .andExpect(jsonPath("$.horasReferencia").doesNotExist())
                .andExpect(jsonPath("$.suspendido").value(false))
                .andExpect(jsonPath("$.activo.codigo").value("PT-01"))
                .andExpect(jsonPath("$.avisos").doesNotExist());
    }

    @Test
    @DisplayName("HU-02-CA1 (casos límite): tipo sin checklist avisa y una fecha de inicio pasada se acepta")
    void hu02_ca1_sinChecklistYFechaPasada() throws Exception {
        Activo activo = activo("PT-02", "0");
        String pasada = LocalDate.now().minusDays(5).toString();
        mockMvc.perform(post("/api/planes").session(planificador()).contentType(MediaType.APPLICATION_JSON)
                        .content(planJson(activo.getId(), "TIEMPO", "30", pasada, "2", "BAJA")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.proximaFecha").value(pasada))
                .andExpect(jsonPath("$.avisos[0]").value(containsString("no tiene checklist")));
    }

    @Test
    @DisplayName("HU-02-CA2: intervalo 0, negativo, decimal o no numérico, o campos vacíos → 400 y nada guardado")
    void hu02_ca2_entradaInvalida() throws Exception {
        Activo activo = activo("PT-03", "0");
        MockHttpSession sesion = planificador();
        String hoy = LocalDate.now().toString();
        Map<String, String> casos = Map.of(
                planJson(activo.getId(), "TIEMPO", "0", hoy, "2", "MEDIA"), "intervalo",
                planJson(activo.getId(), "TIEMPO", "-5", hoy, "2", "MEDIA"), "intervalo",
                planJson(activo.getId(), "TIEMPO", "1.5", hoy, "2", "MEDIA"), "intervalo",
                planJson(activo.getId(), "TIEMPO", "30", null, "2", "MEDIA"), "fechaInicio",
                planJson(activo.getId(), null, "30", hoy, "2", "MEDIA"), "tipoPeriodicidad",
                planJson(activo.getId(), "TIEMPO", "30", hoy, "null", "MEDIA"), "duracionEstimadaHoras",
                planJson(activo.getId(), "TIEMPO", "30", hoy, "2", null), "prioridad",
                planJson(activo.getId(), "TIEMPO", "30", hoy, "2", "CRITICA"), "prioridad");
        for (var caso : casos.entrySet()) {
            mockMvc.perform(post("/api/planes").session(sesion).contentType(MediaType.APPLICATION_JSON)
                            .content(caso.getKey()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("VALIDACION"))
                    .andExpect(jsonPath("$.campos." + caso.getValue()).exists());
        }
        mockMvc.perform(post("/api/planes").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content(planJson(activo.getId(), "TIEMPO", "30", hoy, "2", "MEDIA")
                                .replace("Revisión de prueba", "  ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.descripcion").exists());
        mockMvc.perform(post("/api/planes").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content(planJson(activo.getId(), "TIEMPO", "\"abc\"", hoy, "2", "MEDIA")))
                .andExpect(status().isBadRequest());
        assertThat(numPlanes()).isZero();
    }

    @Test
    @DisplayName("HU-02-CA3: un activo de baja no admite planes (409); uno en avería sí")
    void hu02_ca3_activoDeBaja() throws Exception {
        Activo deBaja = darDeBaja(activo("PT-04", "0"));
        Activo enAveria = activo("PT-05", "0");
        enAveria.setEstado(EstadoActivo.EN_AVERIA);
        activos.saveAndFlush(enAveria);
        MockHttpSession sesion = planificador();
        String hoy = LocalDate.now().toString();
        mockMvc.perform(post("/api/planes").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content(planJson(deBaja.getId(), "TIEMPO", "30", hoy, "2", "MEDIA")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(containsString("está dado de baja")));
        assertThat(numPlanes()).isZero();
        mockMvc.perform(post("/api/planes").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content(planJson(enAveria.getId(), "TIEMPO", "30", hoy, "2", "MEDIA")))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("HU-02-CA17: intervalo y duración fuera de los límites → 400 con el límite; los máximos se aceptan")
    void hu02_ca17_limites() throws Exception {
        Activo activo = activo("PT-06", "0");
        MockHttpSession sesion = planificador();
        String hoy = LocalDate.now().toString();
        Map<String, String[]> rechazos = Map.of(
                planJson(activo.getId(), "TIEMPO", "3651", hoy, "2", "MEDIA"), new String[] {"intervalo", "3.650"},
                planJson(activo.getId(), "HORAS", "100001", null, "2", "MEDIA"), new String[] {"intervalo", "100.000"},
                planJson(activo.getId(), "TIEMPO", "30", hoy, "0", "MEDIA"), new String[] {"duracionEstimadaHoras", "mayor que 0"},
                planJson(activo.getId(), "TIEMPO", "30", hoy, "40.01", "MEDIA"), new String[] {"duracionEstimadaHoras", "40"},
                planJson(activo.getId(), "TIEMPO", "30", hoy, "2.555", "MEDIA"), new String[] {"duracionEstimadaHoras", "2 decimales"});
        for (var caso : rechazos.entrySet()) {
            mockMvc.perform(post("/api/planes").session(sesion).contentType(MediaType.APPLICATION_JSON)
                            .content(caso.getKey()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.campos." + caso.getValue()[0]).value(containsString(caso.getValue()[1])));
        }
        assertThat(numPlanes()).isZero();
        for (String valido : new String[] {
                planJson(activo.getId(), "TIEMPO", "3650", hoy, "40", "MEDIA"),
                planJson(activo.getId(), "HORAS", "100000", null, "0.25", "ALTA")}) {
            mockMvc.perform(post("/api/planes").session(sesion).contentType(MediaType.APPLICATION_JSON).content(valido))
                    .andExpect(status().isCreated());
        }
    }

    // ---------- Escenario 2: plan por horas ----------

    @Test
    @DisplayName("HU-02-CA4: plan por horas toma las horas del activo como referencia (1.200 + 500 = 1.700)")
    void hu02_ca4_planPorHoras() throws Exception {
        Activo activo = activo("PT-07", "1200");
        mockMvc.perform(post("/api/planes").session(planificador()).contentType(MediaType.APPLICATION_JSON)
                        .content(planJson(activo.getId(), "HORAS", "500", LocalDate.now().toString(), "3", "ALTA")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.horasReferencia").value(1200.0))
                .andExpect(jsonPath("$.proximasHoras").value(1700.0))
                .andExpect(jsonPath("$.horasRestantes").value(500.0))
                .andExpect(jsonPath("$.fechaInicio").doesNotExist());
    }

    // ---------- Escenario 4: mantener los planes ----------

    @Test
    @DisplayName("HU-02-CA9: cambiar el intervalo recalcula la próxima intervención (tiempo y horas)")
    void hu02_ca9_cambiarIntervalo() throws Exception {
        Activo activo = activo("PT-08", "1450");
        LocalDate ultima = LocalDate.now().minusDays(70);
        PlanPreventivo trimestral = planTiempo(activo, 90, LocalDate.now().minusDays(200), ultima);
        PlanPreventivo porHoras = planHoras(activo, 500, "1200");
        MockHttpSession sesion = planificador();
        mockMvc.perform(put("/api/planes/" + trimestral.getId()).session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content(planJson(null, "TIEMPO", "60", LocalDate.now().minusDays(200).toString(), "2", "MEDIA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proximaFecha").value(ultima.plusDays(60).toString()));
        mockMvc.perform(put("/api/planes/" + porHoras.getId()).session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content(planJson(null, "HORAS", "300", null, "3", "ALTA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horasReferencia").value(1200.0))
                .andExpect(jsonPath("$.proximasHoras").value(1500.0))
                .andExpect(jsonPath("$.horasRestantes").value(50.0));
    }

    @Test
    @DisplayName("HU-02-CA19: de tiempo a horas toma las horas actuales; de horas a tiempo exige fecha; el activo no cambia")
    void hu02_ca19_cambiarPeriodicidad() throws Exception {
        Activo activo = activo("PT-09", "1200");
        Activo otro = activo("PT-10", "0");
        PlanPreventivo plan = planTiempo(activo, 30, LocalDate.now(), LocalDate.now().minusDays(10));
        MockHttpSession sesion = planificador();
        mockMvc.perform(put("/api/planes/" + plan.getId()).session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content(planJson(otro.getId(), "HORAS", "500", null, "2", "MEDIA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horasReferencia").value(1200.0))
                .andExpect(jsonPath("$.fechaInicio").doesNotExist())
                .andExpect(jsonPath("$.proximasHoras").value(1700.0))
                .andExpect(jsonPath("$.activo.codigo").value("PT-09"));
        mockMvc.perform(put("/api/planes/" + plan.getId()).session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content(planJson(null, "TIEMPO", "30", null, "2", "MEDIA")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.fechaInicio").exists());
        String inicio = LocalDate.now().plusDays(3).toString();
        mockMvc.perform(put("/api/planes/" + plan.getId()).session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content(planJson(null, "TIEMPO", "30", inicio, "2", "MEDIA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horasReferencia").doesNotExist())
                .andExpect(jsonPath("$.fechaInicio").value(inicio));
    }

    @Test
    @DisplayName("HU-02-CA20: modificar un plan no cambia su orden ya generada y sin cerrar")
    void hu02_ca20_ordenGeneradaIntacta() throws Exception {
        Activo activo = activo("PT-11", "0");
        PlanPreventivo plan = planTiempo(activo, 30, LocalDate.now(), null);
        Long orden = ordenPendiente(plan);
        mockMvc.perform(put("/api/planes/" + plan.getId()).session(planificador()).contentType(MediaType.APPLICATION_JSON)
                        .content(planJson(null, "TIEMPO", "15", LocalDate.now().toString(), "5", "BAJA")
                                .replace("Revisión de prueba", "Descripción nueva")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prioridad").value("BAJA"));
        Map<String, Object> fila = jdbc.queryForMap(
                "select descripcion, prioridad, duracion_estimada_horas from orden_trabajo where id = ?", orden);
        assertThat(fila.get("descripcion")).isEqualTo("Plan cada 30 días");
        assertThat(fila.get("prioridad")).isEqualTo("MEDIA");
        assertThat(fila.get("duracion_estimada_horas").toString()).isEqualTo("2.00");
    }

    @Test
    @DisplayName("HU-02-CA11: los planes del activo con periodicidad, intervalo, estado y próxima intervención")
    void hu02_ca11_consultarPlanes() throws Exception {
        Activo activo = activo("PT-12", "1450");
        inactivo(planTiempo(activo, 90, LocalDate.now(), null));
        planHoras(activo, 2000, "0");
        planTiempo(activo, 30, LocalDate.now().plusDays(3), null);
        mockMvc.perform(get("/api/planes").param("activoId", activo.getId().toString()).session(planificador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].tipoPeriodicidad").value("TIEMPO"))
                .andExpect(jsonPath("$[0].intervalo").value(30))
                .andExpect(jsonPath("$[0].estado").value("ACTIVO"))
                .andExpect(jsonPath("$[0].proximaFecha").exists())
                .andExpect(jsonPath("$[1].tipoPeriodicidad").value("HORAS"))
                .andExpect(jsonPath("$[1].horasRestantes").value(550.0))
                .andExpect(jsonPath("$[2].estado").value("INACTIVO"));
        mockMvc.perform(get("/api/planes").param("activoId", "999999").session(planificador()))
                .andExpect(status().isNotFound());
    }
}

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
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import com.jayway.jsonpath.JsonPath;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.TipoActivo;
import es.ua.si12.mantenimiento.planes.dominio.ChecklistItem;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;

/** Escenario 3 de spec-002: checklist ordenado por tipo de activo. */
class ChecklistTest extends PruebaPlanes {

    private Long anadir(MockHttpSession sesion, Long tipoId, String texto, boolean critico) throws Exception {
        String cuerpo = mockMvc.perform(post("/api/checklists/" + tipoId + "/puntos").session(sesion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texto\":\"" + texto + "\",\"critico\":" + critico + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(cuerpo, "$.id")).longValue();
    }

    @Test
    @DisplayName("HU-02-CA7: puntos añadidos y reordenados se ven en ese orden en el checklist y en el plan")
    void hu02_ca7_checklistOrdenado() throws Exception {
        MockHttpSession sesion = planificador();
        Long a = anadir(sesion, tipo.getId(), "Revisar nivel de aceite", true);
        Long b = anadir(sesion, tipo.getId(), "Limpiar zona", false);
        Long c = anadir(sesion, tipo.getId(), "Revisar fugas", true);
        mockMvc.perform(put("/api/checklists/" + tipo.getId() + "/orden").session(sesion)
                        .contentType(MediaType.APPLICATION_JSON).content("[" + c + "," + a + "," + b + "]"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/checklists/" + tipo.getId()).session(sesion))
                .andExpect(jsonPath("$[0].texto").value("Revisar fugas"))
                .andExpect(jsonPath("$[0].posicion").value(1))
                .andExpect(jsonPath("$[0].critico").value(true))
                .andExpect(jsonPath("$[1].texto").value("Revisar nivel de aceite"))
                .andExpect(jsonPath("$[2].texto").value("Limpiar zona"))
                .andExpect(jsonPath("$[2].critico").value(false));

        Activo activo = activo("CK-01", "0");
        PlanPreventivo plan = planTiempo(activo, 30, LocalDate.now(), null);
        mockMvc.perform(get("/api/planes/" + plan.getId()).session(sesion))
                .andExpect(jsonPath("$.checklist.length()").value(3))
                .andExpect(jsonPath("$.checklist[0].texto").value("Revisar fugas"))
                .andExpect(jsonPath("$.checklist[2].texto").value("Limpiar zona"));
    }

    @Test
    @DisplayName("HU-02-CA7 (errores): orden con ids que faltan, sobran o son de otro tipo; texto vacío; tipo inexistente")
    void hu02_ca7_errores() throws Exception {
        MockHttpSession sesion = planificador();
        Long a = anadir(sesion, tipo.getId(), "Uno", false);
        Long b = anadir(sesion, tipo.getId(), "Dos", false);
        TipoActivo otro = tipos.saveAndFlush(new TipoActivo("Otro tipo"));
        Long ajeno = anadir(sesion, otro.getId(), "Ajeno", false);
        for (String lista : List.of("[" + a + "]", "[" + a + "," + b + "," + ajeno + "]", "[" + a + "," + ajeno + "]",
                "[" + a + "," + a + "]")) {
            mockMvc.perform(put("/api/checklists/" + tipo.getId() + "/orden").session(sesion)
                            .contentType(MediaType.APPLICATION_JSON).content(lista))
                    .andExpect(status().isBadRequest());
        }
        mockMvc.perform(post("/api/checklists/" + tipo.getId() + "/puntos").session(sesion)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"  \",\"critico\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.texto").exists());
        mockMvc.perform(get("/api/checklists/999999").session(sesion)).andExpect(status().isNotFound());
        mockMvc.perform(put("/api/checklists/" + tipo.getId() + "/puntos/" + ajeno).session(sesion)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"X\",\"critico\":false}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("HU-02-CA8: modificar o retirar un punto no cambia el checklist de las órdenes ya generadas")
    void hu02_ca8_ordenesConservanSuChecklist() throws Exception {
        ChecklistItem uno = punto(tipo, "Comprobar aceite", 1, true);
        ChecklistItem dos = punto(tipo, "Revisar manómetro", 2, false);
        punto(tipo, "Limpiar", 3, false);
        Activo activo = activo("CK-02", "0");
        Long orden = ordenPendiente(planTiempo(activo, 30, LocalDate.now(), null));
        jdbc.update("insert into orden_checklist (orden_id, posicion, texto, critico) "
                + "select ?, posicion, texto, critico from checklist_item where tipo_activo_id = ?", orden, tipo.getId());

        MockHttpSession sesion = planificador();
        mockMvc.perform(put("/api/checklists/" + tipo.getId() + "/puntos/" + uno.getId()).session(sesion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texto\":\"Comprobar nivel de aceite hidráulico\",\"critico\":true}"))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/checklists/" + tipo.getId() + "/puntos/" + dos.getId()).session(sesion))
                .andExpect(status().isNoContent());

        List<Map<String, Object>> copia = jdbc.queryForList(
                "select posicion, texto from orden_checklist where orden_id = ? order by posicion", orden);
        assertThat(copia).extracting(f -> f.get("texto"))
                .containsExactly("Comprobar aceite", "Revisar manómetro", "Limpiar");
        mockMvc.perform(get("/api/checklists/" + tipo.getId()).session(sesion))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].texto").value("Comprobar nivel de aceite hidráulico"))
                .andExpect(jsonPath("$[1].texto").value("Limpiar"))
                .andExpect(jsonPath("$[1].posicion").value(2));
        assertThat(puntos.findById(dos.getId()).orElseThrow().isVigente()).isFalse();
    }
}

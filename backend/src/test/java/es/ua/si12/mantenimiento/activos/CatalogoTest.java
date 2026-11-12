package es.ua.si12.mantenimiento.activos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.Repuesto;
import es.ua.si12.mantenimiento.activos.dominio.TipoActivo;
import es.ua.si12.mantenimiento.planes.dominio.ChecklistItem;
import es.ua.si12.mantenimiento.planes.repositorio.ChecklistItemRepository;

/** Escenarios 3 y 4 de spec-001: tipos de activo, repuestos y vínculos. */
class CatalogoTest extends PruebaActivos {

    @Autowired
    private ChecklistItemRepository checklist;

    // ---------- Escenario 3 ----------

    @Test
    @DisplayName("HU-01-CA8: un tipo nuevo queda disponible con numActivos; un nombre repetido se rechaza")
    void hu01_ca8_altaDeTipo() throws Exception {
        MockHttpSession sesion = admin();
        activo("TIP-08");
        mockMvc.perform(post("/api/tipos-activo").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Bomba\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Bomba"))
                .andExpect(jsonPath("$.numActivos").value(0));
        mockMvc.perform(get("/api/tipos-activo").session(sesion))
                .andExpect(jsonPath("$[?(@.nombre=='Bomba')]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.nombre=='Tipo Prueba')].numActivos").value(1));
        mockMvc.perform(post("/api/tipos-activo").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\" bomba \"}"))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("HU-01-CA9: un tipo en uso no se borra e indica cuántos activos lo usan; uno libre sí")
    void hu01_ca9_tipoEnUso() throws Exception {
        MockHttpSession sesion = admin();
        activo("TIP-91");
        activo("TIP-92");
        mockMvc.perform(delete("/api/tipos-activo/" + tipo.getId()).session(sesion))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(containsString("lo usan 2 activo")));
        TipoActivo libre = tipos.save(new TipoActivo("Libre"));
        mockMvc.perform(delete("/api/tipos-activo/" + libre.getId()).session(sesion))
                .andExpect(status().isNoContent());
        assertThat(tipos.findById(libre.getId())).isEmpty();
    }

    @Test
    @DisplayName("HU-01-CA9 (caso límite): un tipo sin activos pero con checklist no se borra")
    void hu01_ca9_tipoConChecklist() throws Exception {
        TipoActivo conChecklist = tipos.save(new TipoActivo("Con checklist"));
        checklist.save(new ChecklistItem(conChecklist, "Revisar presión", 1, true));
        mockMvc.perform(delete("/api/tipos-activo/" + conChecklist.getId()).session(admin()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(containsString("checklist")));
    }

    // ---------- Escenario 4 ----------

    @Test
    @DisplayName("HU-01-CA10: vincular un repuesto lo muestra en la ficha; vincularlo dos veces no lo duplica")
    void hu01_ca10_vincular() throws Exception {
        MockHttpSession sesion = admin();
        Activo activo = activo("VIN-10");
        Repuesto repuesto = repuesto("R-10");
        repuesto("R-11");
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(put("/api/activos/" + activo.getId() + "/repuestos/" + repuesto.getId()).session(sesion))
                    .andExpect(status().isNoContent());
        }
        mockMvc.perform(get("/api/activos/" + activo.getId() + "/repuestos").session(sesion))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].codigo").value("R-10"));
        mockMvc.perform(get("/api/activos/" + activo.getId()).session(sesion))
                .andExpect(jsonPath("$.repuestos[0].codigo").value("R-10"));
    }

    @Test
    @DisplayName("HU-01-CA11: un código de repuesto repetido se rechaza; sin nombre o unidad se indica el campo")
    void hu01_ca11_codigoRepuestoRepetido() throws Exception {
        MockHttpSession sesion = admin();
        repuesto("RD-6204");
        mockMvc.perform(post("/api/repuestos").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"rd-6204 \",\"nombre\":\"Otro\",\"unidadMedida\":\"ud\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(containsString("RD-6204")));
        mockMvc.perform(post("/api/repuestos").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"NUEVO\",\"nombre\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nombre").exists())
                .andExpect(jsonPath("$.campos.unidadMedida").exists());
        mockMvc.perform(post("/api/repuestos").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\" flt-01\",\"nombre\":\"Filtro\",\"unidadMedida\":\"ud\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("FLT-01"));
    }

    @Test
    @DisplayName("HU-01-CA12: desvincular deja de ofrecer el repuesto, que sigue en el catálogo")
    void hu01_ca12_desvincular() throws Exception {
        MockHttpSession sesion = admin();
        Activo activo = activo("VIN-12");
        Repuesto repuesto = repuesto("R-12");
        activo.getRepuestos().add(repuesto);
        mockMvc.perform(delete("/api/activos/" + activo.getId() + "/repuestos/" + repuesto.getId()).session(sesion))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/activos/" + activo.getId() + "/repuestos").session(sesion))
                .andExpect(jsonPath("$.length()").value(0));
        assertThat(repuestos.findById(repuesto.getId())).isPresent();
    }

    @Test
    @DisplayName("HU-01-CA17: un repuesto con consumos no se elimina")
    void hu01_ca17_repuestoConConsumos() throws Exception {
        Repuesto repuesto = repuesto("R-17");
        when(usoRepuestos.tieneConsumos(repuesto.getId())).thenReturn(true);
        mockMvc.perform(delete("/api/repuestos/" + repuesto.getId()).session(admin()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(containsString("consumos")));
        assertThat(repuestos.findById(repuesto.getId())).isPresent();
    }

    @Test
    @DisplayName("HU-01-CA18: un repuesto sin consumos se elimina con sus vínculos y avisa de los activos afectados")
    void hu01_ca18_repuestoSinConsumos() throws Exception {
        Repuesto repuesto = repuesto("R-18");
        Activo a1 = activo("VIN-181");
        Activo a2 = activo("VIN-182");
        a1.getRepuestos().add(repuesto);
        a2.getRepuestos().add(repuesto);
        mockMvc.perform(delete("/api/repuestos/" + repuesto.getId()).session(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activosAfectados").value(2))
                .andExpect(jsonPath("$.avisos[0]").value(containsString("2 activo")));
        assertThat(repuestos.findById(repuesto.getId())).isEmpty();
        assertThat(a1.getRepuestos()).isEmpty();
    }
}

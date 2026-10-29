package es.ua.si12.mantenimiento.activos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.activos.dominio.Linea;
import es.ua.si12.mantenimiento.activos.dominio.Planta;
import es.ua.si12.mantenimiento.activos.dominio.Repuesto;
import es.ua.si12.mantenimiento.activos.dominio.TipoActivo;

/** Escenarios 1 y 2 de spec-001: jerarquía, baja, solo lectura y reactivación. */
class JerarquiaTest extends PruebaActivos {

    // ---------- Escenario 1 ----------

    @Test
    @DisplayName("HU-01-CA1: planta, línea y activo creados aparecen anidados en el árbol con tipo y ubicación")
    void hu01_ca1_altaYArbol() throws Exception {
        MockHttpSession sesion = admin();
        String plantaId = idDe(mockMvc.perform(post("/api/plantas").session(sesion).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Planta Norte\"}")).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        String lineaId = idDe(mockMvc.perform(post("/api/lineas").session(sesion).contentType(MediaType.APPLICATION_JSON)
                .content("{\"plantaId\":" + plantaId + ",\"nombre\":\"Línea 1\"}")).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        mockMvc.perform(post("/api/activos").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content(activoJson(" tst-01 ", "Compresor nuevo", tipo.getId(), Long.valueOf(lineaId), "Nave 3")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("TST-01"))
                .andExpect(jsonPath("$.estado").value("OPERATIVO"))
                .andExpect(jsonPath("$.fechaAlta").exists())
                .andExpect(jsonPath("$.planta.nombre").value("Planta Norte"));

        mockMvc.perform(get("/api/activos/arbol").session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.planta.nombre=='Planta Norte')].lineas[0].linea.nombre").value("Línea 1"))
                .andExpect(jsonPath("$[?(@.planta.nombre=='Planta Norte')].lineas[0].activos[0].codigo").value("TST-01"))
                .andExpect(jsonPath("$[?(@.planta.nombre=='Planta Norte')].lineas[0].activos[0].tipo.nombre")
                        .value("Tipo Prueba"))
                .andExpect(jsonPath("$[?(@.planta.nombre=='Planta Norte')].lineas[0].activos[0].ubicacion")
                        .value("Nave 3"));
    }

    @Test
    @DisplayName("HU-01-CA2: un código repetido (tras normalizar) se rechaza con 409")
    void hu01_ca2_codigoRepetido() throws Exception {
        activo("PRN-01");
        mockMvc.perform(post("/api/activos").session(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(activoJson(" prn-01", "Otra prensa", tipo.getId(), linea.getId(), "Nave 1")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CONFLICTO"))
                .andExpect(jsonPath("$.mensaje").value("Ya existe un activo con el código «PRN-01»."));
    }

    @Test
    @DisplayName("HU-01-CA3: sin campos obligatorios (o solo espacios) no se guarda y se indican los que faltan")
    void hu01_ca3_camposObligatorios() throws Exception {
        long antes = activos.count();
        mockMvc.perform(post("/api/activos").session(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"  \",\"nombre\":\"\",\"ubicacion\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"))
                .andExpect(jsonPath("$.campos.codigo").exists())
                .andExpect(jsonPath("$.campos.nombre").exists())
                .andExpect(jsonPath("$.campos.tipoId").exists())
                .andExpect(jsonPath("$.campos.lineaId").exists())
                .andExpect(jsonPath("$.campos.ubicacion").exists());
        assertThat(activos.count()).isEqualTo(antes);
    }

    @Test
    @DisplayName("HU-01-CA4: se modifican nombre, tipo, línea y ubicación; cambiar el tipo con planes activos avisa")
    void hu01_ca4_edicionConAviso() throws Exception {
        Activo activo = activo("EDT-01");
        TipoActivo otroTipo = tipos.save(new TipoActivo("Otro tipo"));
        Linea otraLinea = lineas.save(new Linea(planta, "Otra línea"));
        when(planesActivos.contar(any())).thenReturn(2L);

        mockMvc.perform(put("/api/activos/" + activo.getId()).session(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(activoJson(null, "Nombre nuevo", otroTipo.getId(), otraLinea.getId(), "Nave 9")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Nombre nuevo"))
                .andExpect(jsonPath("$.tipo.nombre").value("Otro tipo"))
                .andExpect(jsonPath("$.linea.nombre").value("Otra línea"))
                .andExpect(jsonPath("$.ubicacion").value("Nave 9"))
                .andExpect(jsonPath("$.avisos[0]").value(org.hamcrest.Matchers.containsString("2 plan")));

        mockMvc.perform(put("/api/activos/" + activo.getId()).session(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(activoJson(null, "Nombre nuevo", otroTipo.getId(), otraLinea.getId(), "Nave 10")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avisos").doesNotExist());
    }

    @Test
    @DisplayName("HU-01 casos límite (clarify Q5): nombres repetidos sin distinguir mayúsculas ni espacios; se guardan recortados")
    void hu01_casosLimite_nombresNormalizados() throws Exception {
        MockHttpSession sesion = admin();
        mockMvc.perform(post("/api/plantas").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\" planta prueba \"}"))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/lineas").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"plantaId\":" + planta.getId() + ",\"nombre\":\"LÍNEA PRUEBA\"}"))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/tipos-activo").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\" tipo prueba\"}"))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/tipos-activo").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"  Bomba Centrífuga  \"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Bomba Centrífuga"));
        Planta otraPlanta = plantas.save(new Planta("Planta Sur"));
        mockMvc.perform(post("/api/lineas").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"plantaId\":" + otraPlanta.getId() + ",\"nombre\":\"Línea Prueba\"}"))
                .andExpect(status().isCreated());
    }

    // ---------- Escenario 2 ----------

    @Test
    @DisplayName("HU-01-CA5: no se borra una planta con líneas ni una línea con activos (aunque estén de baja)")
    void hu01_ca5_borradoConDependientes() throws Exception {
        MockHttpSession sesion = admin();
        activoDeBaja("BAJ-05");
        mockMvc.perform(delete("/api/plantas/" + planta.getId()).session(sesion))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.containsString("tiene líneas")));
        mockMvc.perform(delete("/api/lineas/" + linea.getId()).session(sesion))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.containsString("tiene activos")));

        Planta vacia = plantas.save(new Planta("Planta Vacía"));
        Linea lineaVacia = lineas.save(new Linea(vacia, "Línea Vacía"));
        mockMvc.perform(delete("/api/lineas/" + lineaVacia.getId()).session(sesion)).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/plantas/" + vacia.getId()).session(sesion)).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("HU-01-CA6: un activo con datos asociados se da de baja, avisa de las órdenes abiertas y no se retira dos veces")
    void hu01_ca6_bajaConAviso() throws Exception {
        MockHttpSession sesion = admin();
        Activo activo = activo("BAJ-06");
        activo.setEstado(EstadoActivo.EN_AVERIA);
        when(usoOrdenes.tieneDatosAsociados(activo.getId())).thenReturn(true);
        when(ordenesAbiertas.contar(activo.getId())).thenReturn(2L);

        mockMvc.perform(delete("/api/activos/" + activo.getId()).session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultado").value("DADO_DE_BAJA"))
                .andExpect(jsonPath("$.avisos[0]").value(org.hamcrest.Matchers.containsString("2 orden")));
        Activo guardado = activos.findById(activo.getId()).orElseThrow();
        assertThat(guardado.getEstado()).isEqualTo(EstadoActivo.DE_BAJA);
        assertThat(guardado.getFechaBaja()).isNotNull();

        mockMvc.perform(delete("/api/activos/" + activo.getId()).session(sesion))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("HU-01-CA7: un activo sin datos asociados se borra con sus vínculos; con lecturas de contador se da de baja")
    void hu01_ca7_borradoSinDatos() throws Exception {
        MockHttpSession sesion = admin();
        Activo libre = activo("BOR-07");
        libre.getRepuestos().add(repuesto("R-07"));
        mockMvc.perform(delete("/api/activos/" + libre.getId()).session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultado").value("BORRADO"));
        assertThat(activos.findById(libre.getId())).isEmpty();
        mockMvc.perform(get("/api/activos/arbol").session(sesion))
                .andExpect(jsonPath("$..activos[?(@.codigo=='BOR-07')]").isEmpty());

        Activo conLecturas = conLectura(activo("LEC-07"));
        mockMvc.perform(delete("/api/activos/" + conLecturas.getId()).session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultado").value("DADO_DE_BAJA"));
    }

    @Test
    @DisplayName("HU-01-CA15: un activo de baja no se modifica ni cambia sus repuestos")
    void hu01_ca15_bajaSoloLectura() throws Exception {
        MockHttpSession sesion = admin();
        Activo activo = activoDeBaja("BAJ-15");
        Repuesto repuesto = repuesto("R-15");
        mockMvc.perform(put("/api/activos/" + activo.getId()).session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content(activoJson(null, "Otro", tipo.getId(), linea.getId(), "Otra")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.containsString("dado de baja")));
        mockMvc.perform(put("/api/activos/" + activo.getId() + "/repuestos/" + repuesto.getId()).session(sesion))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/api/activos/" + activo.getId() + "/repuestos/" + repuesto.getId()).session(sesion))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("HU-01-CA16: reactivar un activo de baja lo deja operativo y conserva su historial; uno operativo no se reactiva")
    void hu01_ca16_reactivacion() throws Exception {
        MockHttpSession sesion = admin();
        Activo activo = conLectura(activoDeBaja("BAJ-16"));
        activo.getRepuestos().add(repuesto("R-16"));
        mockMvc.perform(post("/api/activos/" + activo.getId() + "/reactivacion").session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("OPERATIVO"))
                .andExpect(jsonPath("$.fechaBaja").isEmpty())
                .andExpect(jsonPath("$.repuestos[0].codigo").value("R-16"));
        assertThat(activos.findById(activo.getId()).orElseThrow().getLecturas()).hasSize(1);

        mockMvc.perform(post("/api/activos/" + activo.getId() + "/reactivacion").session(sesion))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Búsqueda por texto: excluye los de baja salvo incluirBaja=true (la usan spec-006 y spec-007)")
    void busquedaPorTexto() throws Exception {
        activo("BUS-01");
        activoDeBaja("BUS-02");
        mockMvc.perform(get("/api/activos").param("texto", "bus-").session(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/activos").param("texto", "bus-").param("incluirBaja", "true").session(admin()))
                .andExpect(jsonPath("$.length()").value(2));
    }

    private static String activoJson(String codigo, String nombre, Long tipoId, Long lineaId, String ubicacion) {
        return "{" + (codigo == null ? "" : "\"codigo\":\"" + codigo + "\",")
                + "\"nombre\":\"" + nombre + "\",\"tipoId\":" + tipoId + ",\"lineaId\":" + lineaId
                + ",\"ubicacion\":\"" + ubicacion + "\"}";
    }

    private static String idDe(String json) {
        return json.replaceAll(".*\"id\":(\\d+).*", "$1");
    }
}

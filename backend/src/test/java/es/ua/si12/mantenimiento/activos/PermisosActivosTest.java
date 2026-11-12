package es.ua.si12.mantenimiento.activos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.Repuesto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Escenario 5 de spec-001: solo el administrador modifica; todos los roles consultan. */
class PermisosActivosTest extends PruebaActivos {

    @ParameterizedTest(name = "HU-01-CA13: {0} no puede modificar datos maestros")
    @ValueSource(strings = { "t_tecnico", "t_planificador", "t_fiabilidad" })
    @DisplayName("HU-01-CA13: técnico, planificador y responsable de fiabilidad reciben 403 y nada cambia")
    void hu01_ca13_escrituraDenegada(String username) throws Exception {
        Activo activo = activo("PER-13");
        Repuesto repuesto = repuesto("R-13");
        long plantasAntes = plantas.count();
        long activosAntes = activos.count();
        long tiposAntes = tipos.count();
        long repuestosAntes = repuestos.count();
        MockHttpSession sesion = entrar(username);

        for (MockHttpServletRequestBuilder peticion : escrituras(activo, repuesto)) {
            mockMvc.perform(peticion.session(sesion))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
        }
        assertThat(plantas.count()).isEqualTo(plantasAntes);
        assertThat(activos.count()).isEqualTo(activosAntes);
        assertThat(tipos.count()).isEqualTo(tiposAntes);
        assertThat(repuestos.count()).isEqualTo(repuestosAntes);
        assertThat(activos.findById(activo.getId()).orElseThrow().getNombre()).isEqualTo("Activo PER-13");
        assertThat(activo.getRepuestos()).isEmpty();
    }

    @Test
    @DisplayName("HU-01-CA13: sin sesión las escrituras devuelven 401")
    void hu01_ca13_sinSesion() throws Exception {
        Activo activo = activo("PER-14");
        for (MockHttpServletRequestBuilder peticion : escrituras(activo, repuesto("R-14"))) {
            mockMvc.perform(peticion).andExpect(status().isUnauthorized());
        }
    }

    @ParameterizedTest(name = "HU-01-CA14: {0} consulta el árbol y la ficha")
    @ValueSource(strings = { "t_admin", "t_tecnico", "t_planificador", "t_fiabilidad" })
    @DisplayName("HU-01-CA14: los cuatro roles consultan árbol, ficha, tipos y repuestos")
    void hu01_ca14_consultaParaTodos(String username) throws Exception {
        Activo activo = activo("PER-15");
        MockHttpSession sesion = entrar(username);
        for (String ruta : List.of("/api/activos/arbol", "/api/activos/" + activo.getId(),
                "/api/activos/" + activo.getId() + "/repuestos", "/api/activos", "/api/plantas", "/api/lineas",
                "/api/tipos-activo", "/api/repuestos")) {
            mockMvc.perform(get(ruta).session(sesion)).andExpect(status().isOk());
        }
    }

    private List<MockHttpServletRequestBuilder> escrituras(Activo activo, Repuesto repuesto) {
        String json = MediaType.APPLICATION_JSON_VALUE;
        return List.of(
                post("/api/plantas").contentType(json).content("{\"nombre\":\"X\"}"),
                put("/api/plantas/" + planta.getId()).contentType(json).content("{\"nombre\":\"X\"}"),
                delete("/api/plantas/" + planta.getId()),
                post("/api/lineas").contentType(json).content("{\"plantaId\":" + planta.getId() + ",\"nombre\":\"X\"}"),
                put("/api/lineas/" + linea.getId()).contentType(json).content("{\"nombre\":\"X\"}"),
                delete("/api/lineas/" + linea.getId()),
                post("/api/activos").contentType(json).content("{\"codigo\":\"X\",\"nombre\":\"X\",\"tipoId\":"
                        + tipo.getId() + ",\"lineaId\":" + linea.getId() + ",\"ubicacion\":\"X\"}"),
                put("/api/activos/" + activo.getId()).contentType(json).content("{\"nombre\":\"X\",\"tipoId\":"
                        + tipo.getId() + ",\"lineaId\":" + linea.getId() + ",\"ubicacion\":\"X\"}"),
                delete("/api/activos/" + activo.getId()),
                post("/api/activos/" + activo.getId() + "/reactivacion"),
                put("/api/activos/" + activo.getId() + "/repuestos/" + repuesto.getId()),
                delete("/api/activos/" + activo.getId() + "/repuestos/" + repuesto.getId()),
                post("/api/tipos-activo").contentType(json).content("{\"nombre\":\"X\"}"),
                put("/api/tipos-activo/" + tipo.getId()).contentType(json).content("{\"nombre\":\"X\"}"),
                delete("/api/tipos-activo/" + tipo.getId()),
                post("/api/repuestos").contentType(json).content("{\"codigo\":\"X\",\"nombre\":\"X\",\"unidadMedida\":\"ud\"}"),
                put("/api/repuestos/" + repuesto.getId()).contentType(json).content("{\"nombre\":\"X\",\"unidadMedida\":\"ud\"}"),
                delete("/api/repuestos/" + repuesto.getId()));
    }
}

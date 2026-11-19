package es.ua.si12.mantenimiento.planes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.servicio.LecturasContadorService;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.planes.servicio.PlanesService;
import es.ua.si12.mantenimiento.usuarios.repositorio.UsuarioRepository;

/** Escenario 2 de spec-002: lecturas del contador y su efecto en los planes por horas. */
class LecturasContadorTest extends PruebaPlanes {

    @Autowired
    private LecturasContadorService lecturas;

    @Autowired
    private PlanesService planesService;

    @Autowired
    private UsuarioRepository usuarios;

    private void lectura(MockHttpSession sesion, Activo activo, String valor, int estado) throws Exception {
        mockMvc.perform(post("/api/activos/" + activo.getId() + "/lecturas").session(sesion)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"valorHoras\":" + valor + "}"))
                .andExpect(status().is(estado));
    }

    @Test
    @DisplayName("HU-02-CA5: planificador y técnico registran lecturas; las horas y las horas restantes se actualizan")
    void hu02_ca5_registrarLectura() throws Exception {
        Activo activo = activo("LC-01", "1200");
        planHoras(activo, 500, "1200");
        mockMvc.perform(post("/api/activos/" + activo.getId() + "/lecturas").session(entrar("t_tecnico"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"valorHoras\":1300}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.horasUso").value(1300.0));
        MockHttpSession sesion = planificador();
        lectura(sesion, activo, "1450", 201);

        assertThat(activos.findById(activo.getId()).orElseThrow().getHorasUso()).isEqualByComparingTo("1450");
        mockMvc.perform(get("/api/planes").param("activoId", activo.getId().toString()).session(sesion))
                .andExpect(jsonPath("$[0].horasRestantes").value(250.0));
        mockMvc.perform(get("/api/activos/" + activo.getId() + "/lecturas").session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].valorHoras").value(1450.0))
                .andExpect(jsonPath("$[0].fechaHora").exists())
                .andExpect(jsonPath("$[0].usuario.id").value(idPlanificador))
                .andExpect(jsonPath("$[0].usuario.nombre").value("Usuario t_planificador"))
                .andExpect(jsonPath("$[1].usuario.nombre").value("Usuario t_tecnico"));
    }

    @Test
    @DisplayName("HU-02-CA6: una lectura inferior a la última se rechaza; un activo de baja no admite lecturas (409)")
    void hu02_ca6_contadorNoDisminuye() throws Exception {
        Activo activo = activo("LC-02", "1450");
        MockHttpSession sesion = planificador();
        mockMvc.perform(post("/api/activos/" + activo.getId() + "/lecturas").session(sesion)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"valorHoras\":1300}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El contador no puede disminuir."))
                .andExpect(jsonPath("$.campos.valorHoras").value(containsString("1450")));
        assertThat(activos.findById(activo.getId()).orElseThrow().getHorasUso()).isEqualByComparingTo("1450");

        Activo deBaja = darDeBaja(activo("LC-03", "100"));
        lectura(sesion, deBaja, "200", 409);
    }

    @Test
    @DisplayName("HU-02-CA15: una lectura recalcula al momento todos los planes por horas del activo")
    void hu02_ca15_todosLosPlanes() throws Exception {
        Activo activo = activo("LC-04", "1200");
        PlanPreventivo cada500 = planHoras(activo, 500, "1200");
        PlanPreventivo cada2000 = planHoras(activo, 2000, "1200");
        MockHttpSession sesion = planificador();
        lectura(sesion, activo, "1450", 201);
        mockMvc.perform(get("/api/planes").param("activoId", activo.getId().toString()).session(sesion))
                // Ordenados por horas restantes (ACTIVO, HORAS).
                .andExpect(jsonPath("$[0].id").value(cada500.getId()))
                .andExpect(jsonPath("$[0].horasRestantes").value(250.0))
                .andExpect(jsonPath("$[1].id").value(cada2000.getId()))
                .andExpect(jsonPath("$[1].horasRestantes").value(1750.0));
    }

    @Test
    @DisplayName("HU-02-CA16: al cerrar una preventiva con lectura, la nueva referencia es esa lectura; sin ella, las horas actuales")
    void hu02_ca16_referenciaTrasEjecucion() throws Exception {
        Activo activo = activo("LC-05", "1200");
        PlanPreventivo plan = planHoras(activo, 500, "1200");
        // Lo que hará spec-005 en una transacción al cerrar la orden.
        lecturas.registrar(activo.getId(), new BigDecimal("1680"), usuarios.findById(idPlanificador).orElseThrow());
        planesService.registrarEjecucion(plan.getId(), LocalDate.now(), new BigDecimal("1680"));
        mockMvc.perform(get("/api/planes/" + plan.getId()).session(planificador()))
                .andExpect(jsonPath("$.proximasHoras").value(2180.0))
                .andExpect(jsonPath("$.horasRestantes").value(500.0));

        PlanPreventivo otro = planHoras(activo, 300, "1200");
        planesService.registrarEjecucion(otro.getId(), LocalDate.now(), null);
        assertThat(planesService.proximaIntervencion(otro).horas()).isEqualByComparingTo("1980");
    }

    @Test
    @DisplayName("HU-02-CA18: una lectura igual se acepta; más de 2 decimales o más de 9.999.999 h se rechazan")
    void hu02_ca18_limitesLectura() throws Exception {
        Activo activo = activo("LC-06", "1450");
        MockHttpSession sesion = planificador();
        lectura(sesion, activo, "1450", 201);
        assertThat(activos.findById(activo.getId()).orElseThrow().getLecturas()).hasSize(1);
        mockMvc.perform(post("/api/activos/" + activo.getId() + "/lecturas").session(sesion)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"valorHoras\":1450.555}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.valorHoras").value(containsString("2 decimales")));
        mockMvc.perform(post("/api/activos/" + activo.getId() + "/lecturas").session(sesion)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"valorHoras\":10000000}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.valorHoras").value(containsString("9.999.999")));
        lectura(sesion, activo, "9999999", 201);
    }
}

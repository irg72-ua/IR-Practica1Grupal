package es.ua.si12.mantenimiento.ordenes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import es.ua.si12.mantenimiento.usuarios.dominio.Rol;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;

/** Escenario 2 de spec-003: carga semanal y reajuste (hoy = miércoles 2026-11-11). */
class CargaReajusteTest extends PruebaOrdenes {

    @Autowired
    private GeneracionOrdenesService generacion;

    private ResultActions cargaDe(String semana, MockHttpSession sesion) throws Exception {
        return mockMvc.perform(get("/api/ordenes/carga").param("semana", semana).session(sesion));
    }

    private ResultActions reajustar(Long id, String json, MockHttpSession sesion) throws Exception {
        return mockMvc.perform(patch("/api/ordenes/" + id).contentType(MediaType.APPLICATION_JSON).content(json)
                .session(sesion));
    }

    @Test
    @DisplayName("HU-03-CA6: la carga de la semana lista todos los técnicos activos (también a 0) con horas, capacidad, % y nº de órdenes")
    void hu03_ca6_cargaSemanal() throws Exception {
        Usuario ana = tecnico("t_ana", "Ana", "40");
        tecnico("t_bruno", "Bruno", "40");
        tecnicoInactivo("t_dav", "David");
        carga(ana, HOY.minusDays(2), "6");
        carga(ana, HOY.plusDays(4), "4");
        carga(ana, HOY.plusDays(5), "8");
        MockHttpSession sesion = planificador();

        cargaDe("2026-11-12", sesion)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].tecnico.nombreCompleto").value("Ana"))
                .andExpect(jsonPath("$[0].horasProgramadas").value(10.0))
                .andExpect(jsonPath("$[0].capacidad").value(40.0))
                .andExpect(jsonPath("$[0].porcentaje").value(25))
                .andExpect(jsonPath("$[0].numOrdenes").value(2))
                .andExpect(jsonPath("$[1].tecnico.nombreCompleto").value("Bruno"))
                .andExpect(jsonPath("$[1].horasProgramadas").value(0))
                .andExpect(jsonPath("$[1].porcentaje").value(0));
        mockMvc.perform(get("/api/ordenes/carga").session(sesion)).andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/ordenes").param("semana", "2026-11-12").session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(2))
                .andExpect(jsonPath("$.contenido[0].fechaProgramada").value("2026-11-09"))
                .andExpect(jsonPath("$.contenido[0].retrasada").value(true))
                .andExpect(jsonPath("$.contenido[0].activo.linea.nombre").value("Línea Órdenes"))
                .andExpect(jsonPath("$.contenido[0].activo.planta.nombre").value("Planta Órdenes"))
                .andExpect(jsonPath("$.contenido[0].activoDeBaja").value(false));
        mockMvc.perform(get("/api/ordenes").param("estado", "RARO").session(sesion))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.estado").exists());
    }

    @Test
    @DisplayName("HU-03-CA7: reasignar una orden de 8 h de A a B baja 8 h la carga de A y sube 8 h la de B")
    void hu03_ca7_reasignar() throws Exception {
        Usuario a = tecnico("t_a", "Ana", "40");
        Usuario b = tecnico("t_b", "Bruno", "40");
        OrdenTrabajo orden = carga(a, HOY, "8");
        carga(b, HOY, "2");
        MockHttpSession sesion = planificador();

        reajustar(orden.getId(), "{\"tecnicoId\":" + b.getId() + "}", sesion)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tecnico.id").value(b.getId()))
                .andExpect(jsonPath("$.avisos").isEmpty());

        cargaDe(HOY.toString(), sesion)
                .andExpect(jsonPath("$[0].horasProgramadas").value(0))
                .andExpect(jsonPath("$[1].horasProgramadas").value(10.0));
    }

    @Test
    @DisplayName("HU-03-CA8: mover la fecha a otra semana descuenta la carga de la original y la suma en la nueva")
    void hu03_ca8_cambiarSemana() throws Exception {
        Usuario a = tecnico("t_a", "Ana", "40");
        OrdenTrabajo orden = carga(a, HOY, "5");
        MockHttpSession sesion = planificador();

        reajustar(orden.getId(), "{\"fechaProgramada\":\"2026-11-17\"}", sesion).andExpect(status().isOk())
                .andExpect(jsonPath("$.fechaProgramada").value("2026-11-17"));

        cargaDe(HOY.toString(), sesion).andExpect(jsonPath("$[0].horasProgramadas").value(0));
        cargaDe("2026-11-17", sesion).andExpect(jsonPath("$[0].horasProgramadas").value(5.0));
    }

    @Test
    @DisplayName("HU-03-CA9: con 36 h, asignar una orden de 8 h se permite con un aviso de sobrecarga del 110 %")
    void hu03_ca9_avisoSobrecarga() throws Exception {
        Usuario a = tecnico("t_a", "Ana", "40");
        Usuario b = tecnico("t_b", "Bruno", "40");
        carga(a, HOY, "36");
        OrdenTrabajo orden = carga(b, HOY, "8");

        reajustar(orden.getId(), "{\"tecnicoId\":" + a.getId() + "}", planificador())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tecnico.id").value(a.getId()))
                .andExpect(jsonPath("$.avisos[0]").value(containsString("110 %")))
                .andExpect(jsonPath("$.avisos[0]").value(containsString("Ana")));
    }

    @Test
    @DisplayName("HU-03-CA10: la fecha debe estar entre hoy y hoy + 365 días (ambos incluidos)")
    void hu03_ca10_fechaFueraDeRango() throws Exception {
        Usuario a = tecnico("t_a", "Ana", "40");
        OrdenTrabajo orden = carga(a, HOY.plusDays(1), "2");
        MockHttpSession sesion = planificador();

        for (String mala : new String[] {"2026-11-10", "2027-11-12"}) {
            reajustar(orden.getId(), "{\"fechaProgramada\":\"" + mala + "\"}", sesion)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.campos.fechaProgramada").exists());
        }
        reajustar(orden.getId(), "{\"fechaProgramada\":\"2026-11-11\"}", sesion).andExpect(status().isOk());
        reajustar(orden.getId(), "{\"fechaProgramada\":\"2027-11-11\"}", sesion).andExpect(status().isOk());
    }

    @Test
    @DisplayName("HU-03-CA18: técnico inexistente, inactivo o sin rol técnico, duración 0/40,01/1,555 o sin cambios → 400 y la orden no cambia; orden inexistente → 404")
    void hu03_ca18_entradasInvalidas() throws Exception {
        Usuario a = tecnico("t_a", "Ana", "40");
        Usuario inactivo = tecnicoInactivo("t_i", "Inactivo");
        Usuario planif = crearUsuario("t_otro_plan", "Otro planificador", Rol.PLANIFICADOR);
        OrdenTrabajo orden = carga(a, HOY.plusDays(1), "2");
        MockHttpSession sesion = planificador();

        for (Long malo : new Long[] {999_999L, inactivo.getId(), planif.getId()}) {
            reajustar(orden.getId(), "{\"tecnicoId\":" + malo + "}", sesion)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.campos.tecnicoId").value("No es un técnico activo."));
        }
        for (String mala : new String[] {"0", "40.01", "1.555", "-1"}) {
            reajustar(orden.getId(), "{\"duracionEstimadaHoras\":" + mala + "}", sesion)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.campos.duracionEstimadaHoras").exists());
        }
        reajustar(orden.getId(), "{}", sesion).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("No hay cambios que guardar."));
        reajustar(orden.getId(), "{\"tecnicoId\":" + a.getId() + ",\"duracionEstimadaHoras\":2.00}", sesion)
                .andExpect(status().isBadRequest());
        reajustar(999_999L, "{\"duracionEstimadaHoras\":2}", sesion).andExpect(status().isNotFound());
        reajustar(orden.getId(), "{\"duracionEstimadaHoras\":40}", sesion).andExpect(status().isOk());

        OrdenTrabajo despues = ordenesRepo.findById(orden.getId()).orElseThrow();
        assertThat(despues.getTecnico().getId()).isEqualTo(a.getId());
        assertThat(despues.getFechaProgramada()).isEqualTo(HOY.plusDays(1));
    }

    @Test
    @DisplayName("HU-03-CA23: al reactivar el activo su pendiente vuelve a contar y admite el reajuste; generar no la duplica")
    void hu03_ca23_reactivacion() throws Exception {
        Usuario a = tecnico("t_a", "Ana", "40");
        Usuario b = tecnico("t_b", "Bruno", "40");
        Activo activo = activo("R-01", "0");
        PlanPreventivo plan = planTiempo(activo, HOY.plusDays(1));
        OrdenTrabajo orden = orden(plan, EstadoOrden.PENDIENTE, HOY.plusDays(1), "6", a);
        MockHttpSession sesion = planificador();

        darDeBaja(activo);
        cargaDe(HOY.toString(), sesion).andExpect(jsonPath("$[0].horasProgramadas").value(0));
        reajustar(orden.getId(), "{\"tecnicoId\":" + b.getId() + "}", sesion).andExpect(status().isConflict());

        reactivar(activo);
        cargaDe(HOY.toString(), sesion).andExpect(jsonPath("$[0].horasProgramadas").value(6.0));
        reajustar(orden.getId(), "{\"tecnicoId\":" + b.getId() + "}", sesion).andExpect(status().isOk());
        assertThat(generacion.generar().ordenesCreadas()).isEmpty();
        assertThat(ordenesRepo.findAll()).filteredOn(o -> o.getPlan() != null && o.getPlan().getId().equals(plan.getId()))
                .hasSize(1);
    }

    @Test
    @DisplayName("Caso límite: una orden en curso no se reajusta (ni técnico, ni fecha, ni duración) → 409")
    void casoLimite_enCurso() throws Exception {
        Usuario a = tecnico("t_a", "Ana", "40");
        Usuario b = tecnico("t_b", "Bruno", "40");
        PlanPreventivo plan = planTiempo(activo("R-02", "0"), HOY);
        OrdenTrabajo orden = orden(plan, EstadoOrden.EN_CURSO, HOY, "2", a);
        MockHttpSession sesion = planificador();

        for (String json : new String[] {"{\"tecnicoId\":" + b.getId() + "}", "{\"fechaProgramada\":\"2026-11-20\"}",
                "{\"duracionEstimadaHoras\":5}"}) {
            reajustar(orden.getId(), json, sesion).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.mensaje").value(containsString("en curso")));
        }
    }

    @Test
    @DisplayName("Caso límite: las pendientes de un técnico desactivado siguen en la lista con su técnico, no salen en la carga y se pueden reasignar")
    void casoLimite_tecnicoDesactivado() throws Exception {
        Usuario a = tecnico("t_a", "Ana", "40");
        Usuario b = tecnico("t_b", "Bruno", "40");
        OrdenTrabajo orden = carga(a, HOY, "4");
        a.setActivo(false);
        usuarios.saveAndFlush(a);
        MockHttpSession sesion = planificador();

        mockMvc.perform(get("/api/ordenes").param("semana", HOY.toString()).session(sesion))
                .andExpect(jsonPath("$.contenido[0].tecnico.nombreCompleto").value("Ana"));
        cargaDe(HOY.toString(), sesion)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[*].tecnico.nombreCompleto", hasItem("Bruno")));
        reajustar(orden.getId(), "{\"tecnicoId\":" + b.getId() + "}", sesion).andExpect(status().isOk());
    }
}

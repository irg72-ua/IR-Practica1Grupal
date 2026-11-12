package es.ua.si12.mantenimiento.indicadores.historico;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import com.jayway.jsonpath.JsonPath;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.averias.dominio.EstadoAveria;
import es.ua.si12.mantenimiento.comun.Gravedad;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.usuarios.dominio.Rol;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;

/** Escenario 1 de spec-007: histórico cronológico de un activo. */
class HistoricoListaTest extends PruebaHistorico {

    private static final String URL = "/api/historico/activos/";

    @Test
    @DisplayName("HU-07-CA1: dos preventivas y una correctiva completadas, de la más reciente a la más antigua, con tipo, fecha, técnico y tiempo")
    void hu07_ca1_ordenCronologicoInverso() throws Exception {
        Activo a = activo("H-01");
        OrdenTrabajo p1 = preventivaCompletada(a, dia(3, 10, 11), ana, 95);
        Averia av = averia(a, Gravedad.ALTA, dia(5, 2, 8), EstadoAveria.ABIERTA);
        OrdenTrabajo c1 = correctivaCompletada(a, av, dia(5, 2, 12), bruno, 180);
        OrdenTrabajo p2 = preventivaCompletada(a, dia(7, 20, 10), ana, 60);

        pedir(URL + a.getId(), planificador())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo.codigo").value("H-01"))
                .andExpect(jsonPath("$.intervenciones.totalElementos").value(3))
                .andExpect(jsonPath("$.intervenciones.contenido[*].ordenId")
                        .value(contains(p2.getId().intValue(), c1.getId().intValue(), p1.getId().intValue())))
                .andExpect(jsonPath("$.intervenciones.contenido[0].tipo").value("PREVENTIVA"))
                .andExpect(jsonPath("$.intervenciones.contenido[0].fechaIntervencion").value("2026-07-20T10:00:00"))
                .andExpect(jsonPath("$.intervenciones.contenido[1].tipo").value("CORRECTIVA"))
                .andExpect(jsonPath("$.intervenciones.contenido[1].tecnicoNombre").value("Bruno Histórico"))
                .andExpect(jsonPath("$.intervenciones.contenido[1].minutosEmpleados").value(180))
                .andExpect(jsonPath("$.intervenciones.contenido[1].origen.averiaId").value(av.getId().intValue()))
                .andExpect(jsonPath("$.intervenciones.contenido[1].origen.gravedad").value("ALTA"))
                .andExpect(jsonPath("$.intervenciones.contenido[2].origen.planId").value(p1.getPlan().getId().intValue()));
    }

    @Test
    @DisplayName("HU-07-CA2: la cancelada aparece en la posición de su fecha de cancelación, con motivo, técnico asignado y sin tiempo")
    void hu07_ca2_cancelada() throws Exception {
        Activo a = activo("H-02");
        preventivaCompletada(a, dia(3, 1, 10), ana, 60);
        OrdenTrabajo cancelada = cancelada(a, null, dia(4, 1, 9), "Duplicada por error", bruno);
        OrdenTrabajo sinTecnico = cancelada(a, null, dia(2, 1, 9), "Parada de línea", null);
        preventivaCompletada(a, dia(5, 1, 10), ana, 60);

        pedir(URL + a.getId(), planificador())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intervenciones.contenido[1].ordenId").value(cancelada.getId().intValue()))
                .andExpect(jsonPath("$.intervenciones.contenido[1].estado").value("CANCELADA"))
                .andExpect(jsonPath("$.intervenciones.contenido[1].fechaIntervencion").value("2026-04-01T09:00:00"))
                .andExpect(jsonPath("$.intervenciones.contenido[1].motivoCancelacion").value("Duplicada por error"))
                .andExpect(jsonPath("$.intervenciones.contenido[1].tecnicoNombre").value("Bruno Histórico"))
                .andExpect(jsonPath("$.intervenciones.contenido[1].minutosEmpleados").value(nullValue()))
                .andExpect(jsonPath("$.intervenciones.contenido[3].ordenId").value(sinTecnico.getId().intValue()))
                .andExpect(jsonPath("$.intervenciones.contenido[3].tecnicoNombre").value(nullValue()));
    }

    @Test
    @DisplayName("HU-07-CA3: las órdenes pendientes o en curso no figuran como intervenciones realizadas")
    void hu07_ca3_abiertasNoFiguran() throws Exception {
        Activo a = activo("H-03");
        OrdenTrabajo hecha = preventivaCompletada(a, dia(3, 1, 10), ana, 60);
        abierta(a, EstadoOrden.PENDIENTE);
        abierta(a, EstadoOrden.EN_CURSO);

        pedir(URL + a.getId(), planificador())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intervenciones.totalElementos").value(1))
                .andExpect(jsonPath("$.intervenciones.contenido[0].ordenId").value(hecha.getId().intValue()));
    }

    @Test
    @DisplayName("HU-07-CA4: un activo sin intervenciones devuelve una página vacía")
    void hu07_ca4_sinIntervenciones() throws Exception {
        Activo a = activo("H-04");
        abierta(a, EstadoOrden.EN_CURSO);
        pedir(URL + a.getId(), planificador())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intervenciones.totalElementos").value(0))
                .andExpect(jsonPath("$.intervenciones.contenido", hasSize(0)))
                .andExpect(jsonPath("$.averiasAbiertas", hasSize(0)));
    }

    @Test
    @DisplayName("HU-07-CA5: un activo de baja muestra su histórico completo, con la marca de baja y su fecha")
    void hu07_ca5_activoDeBaja() throws Exception {
        Activo a = activo("H-05");
        preventivaCompletada(a, dia(3, 1, 10), ana, 60);
        correctivaCompletada(a, averia(a, Gravedad.MEDIA, dia(4, 1, 8), EstadoAveria.ABIERTA), dia(4, 1, 11), ana, 90);
        abierta(a, EstadoOrden.PENDIENTE);
        darDeBaja(a, dia(6, 30, 8));

        pedir(URL + a.getId(), planificador())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo.estado").value("DE_BAJA"))
                .andExpect(jsonPath("$.activo.fechaBaja").value("2026-06-30T08:00:00"))
                .andExpect(jsonPath("$.activo.linea.nombre").value("Línea Histórico"))
                .andExpect(jsonPath("$.activo.planta.nombre").value("Planta Histórico"))
                .andExpect(jsonPath("$.intervenciones.totalElementos").value(2));
    }

    @Test
    @DisplayName("HU-07-CA18: el histórico de un activo que no existe responde 404")
    void hu07_ca18_activoInexistente() throws Exception {
        pedir(URL + "999999", planificador())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NO_ENCONTRADO"));
    }

    @Test
    @DisplayName("HU-07-CA20: una correctiva cancelada aparece en la lista y su avería, que sigue abierta, en «averías abiertas»")
    void hu07_ca20_correctivaCanceladaConAveriaAbierta() throws Exception {
        Activo a = activo("H-20");
        Averia av = averia(a, Gravedad.CRITICA, dia(8, 1, 7), EstadoAveria.ABIERTA);
        OrdenTrabajo cancelada = cancelada(a, av, dia(8, 1, 12), "Se repara con la parada anual", null);
        averia(a, Gravedad.BAJA, dia(1, 5, 7), EstadoAveria.RESUELTA);

        pedir(URL + a.getId(), planificador())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intervenciones.contenido[0].ordenId").value(cancelada.getId().intValue()))
                .andExpect(jsonPath("$.intervenciones.contenido[0].origen.gravedad").value("CRITICA"))
                .andExpect(jsonPath("$.averiasAbiertas", hasSize(1)))
                .andExpect(jsonPath("$.averiasAbiertas[0].id").value(av.getId().intValue()))
                .andExpect(jsonPath("$.averiasAbiertas[0].gravedad").value("CRITICA"))
                .andExpect(jsonPath("$.averiasAbiertas[0].activo.codigo").value("H-20"))
                .andExpect(jsonPath("$.averiasAbiertas[0].ordenCorrectiva.estado").value("CANCELADA"));
    }

    @Test
    @DisplayName("Casos límite: 25 intervenciones en páginas de 10 sin repetir ni perder ninguna (SC-002)")
    void paginacion() throws Exception {
        Activo a = activo("H-21");
        for (int i = 1; i <= 25; i++) {
            preventivaCompletada(a, dia(1, 1, 8).plusDays(i), ana, 30);
        }
        MockHttpSession sesion = planificador();
        Set<Integer> vistos = new HashSet<>();
        List<String> fechas = new ArrayList<>();
        for (int pagina = 0; pagina < 3; pagina++) {
            String cuerpo = pedir(URL + a.getId() + "?tamano=10&pagina=" + pagina, sesion)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.intervenciones.totalPaginas").value(3))
                    .andReturn().getResponse().getContentAsString();
            List<Integer> ids = JsonPath.read(cuerpo, "$.intervenciones.contenido[*].ordenId");
            vistos.addAll(ids);
            fechas.addAll(JsonPath.read(cuerpo, "$.intervenciones.contenido[*].fechaIntervencion"));
        }
        org.assertj.core.api.Assertions.assertThat(vistos).hasSize(25);
        org.assertj.core.api.Assertions.assertThat(fechas).isSortedAccordingTo(java.util.Comparator.reverseOrder());
    }

    @Test
    @DisplayName("Casos límite: un técnico inactivo se muestra con el nombre copiado al ejecutar; a igual fecha, primero el id mayor")
    void tecnicoInactivoYEmpate() throws Exception {
        Activo a = activo("H-22");
        Usuario david = crearUsuario("h_tecnico4", "David Histórico", Rol.TECNICO);
        OrdenTrabajo primera = preventivaCompletada(a, dia(3, 1, 10), david, 60);
        OrdenTrabajo segunda = preventivaCompletada(a, dia(3, 1, 10), ana, 60);
        david.setActivo(false);
        usuarios.saveAndFlush(david);

        pedir(URL + a.getId(), planificador())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intervenciones.contenido[*].ordenId")
                        .value(contains(segunda.getId().intValue(), primera.getId().intValue())))
                .andExpect(jsonPath("$.intervenciones.contenido[1].tecnicoNombre").value("David Histórico"));
    }
}

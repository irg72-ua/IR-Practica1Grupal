package es.ua.si12.mantenimiento.indicadores.historico;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.Repuesto;
import es.ua.si12.mantenimiento.averias.dominio.EstadoAveria;
import es.ua.si12.mantenimiento.comun.Gravedad;

/** Escenario 3 de spec-007: resumen del periodo (clarify Q1, B2). */
class ResumenHistoricoTest extends PruebaHistorico {

    private String url(Activo a, String consulta) {
        return "/api/historico/activos/" + a.getId() + "/resumen" + (consulta.isEmpty() ? "" : "?" + consulta);
    }

    @Test
    @DisplayName("HU-07-CA11: el resumen cuenta preventivas y correctivas completadas, averías por gravedad y los 3 repuestos más consumidos")
    void hu07_ca11_resumen() throws Exception {
        Activo a = activo("R-11");
        Repuesto aceite = repuesto("R-ACE");
        Repuesto filtro = repuesto("R-FLT");
        Repuesto junta = repuesto("R-JNT");
        Repuesto correa = repuesto("R-CRR");
        preventivaCompletada(a, dia(1, 10, 10), ana, 60, aceite, "2", filtro, "1");
        preventivaCompletada(a, dia(2, 10, 10), ana, 60, aceite, "3");
        correctivaCompletada(a, averia(a, Gravedad.CRITICA, dia(3, 1, 7), EstadoAveria.ABIERTA), dia(3, 1, 12), ana,
                120, junta, "4", correa, "0.5");
        correctivaCompletada(a, averia(a, Gravedad.ALTA, dia(4, 1, 7), EstadoAveria.ABIERTA), dia(4, 1, 12), bruno, 60,
                filtro, "1");
        correctivaCompletada(a, averia(a, Gravedad.ALTA, dia(5, 1, 7), EstadoAveria.ABIERTA), dia(5, 1, 12), bruno, 60);

        pedir(url(a, ""), planificador())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numPreventivas").value(2))
                .andExpect(jsonPath("$.numCorrectivas").value(3))
                .andExpect(jsonPath("$.averiasPorGravedad.BAJA").value(0))
                .andExpect(jsonPath("$.averiasPorGravedad.MEDIA").value(0))
                .andExpect(jsonPath("$.averiasPorGravedad.ALTA").value(2))
                .andExpect(jsonPath("$.averiasPorGravedad.CRITICA").value(1))
                .andExpect(jsonPath("$.repuestosMasConsumidos", hasSize(3)))
                .andExpect(jsonPath("$.repuestosMasConsumidos[*].repuesto.codigo")
                        .value(contains("R-ACE", "R-JNT", "R-FLT")))
                .andExpect(jsonPath("$.repuestosMasConsumidos[0].cantidadTotal").value(5.0))
                .andExpect(jsonPath("$.repuestosMasConsumidos[2].cantidadTotal").value(2.0));
        // Mismo rango que la lista: solo marzo y abril.
        pedir(url(a, "desde=2026-03-01&hasta=2026-04-01"), planificador())
                .andExpect(jsonPath("$.numPreventivas").value(0))
                .andExpect(jsonPath("$.numCorrectivas").value(2))
                .andExpect(jsonPath("$.repuestosMasConsumidos[*].repuesto.codigo")
                        .value(contains("R-JNT", "R-FLT", "R-CRR")));
    }

    @Test
    @DisplayName("HU-07-CA14: la cancelada no cuenta, los empates se ordenan por código y con solo preventivas las averías son 0")
    void hu07_ca14_canceladaEmpatesYPreventivas() throws Exception {
        Activo a = activo("R-14");
        Repuesto b = repuesto("R-B");
        Repuesto c = repuesto("R-C");
        Repuesto z = repuesto("R-A");
        preventivaCompletada(a, dia(1, 10, 10), ana, 60, c, "2", b, "2");
        correctivaCompletada(a, averia(a, Gravedad.MEDIA, dia(2, 1, 7), EstadoAveria.ABIERTA), dia(2, 1, 12), ana, 60,
                z, "2");
        cancelada(a, null, dia(3, 1, 9), "Duplicada", ana);
        cancelada(a, averia(a, Gravedad.CRITICA, dia(3, 2, 7), EstadoAveria.ABIERTA), dia(3, 2, 9), "Mal reportada",
                null);

        MockHttpSession sesion = planificador();
        pedir(url(a, ""), sesion)
                .andExpect(jsonPath("$.numPreventivas").value(1))
                .andExpect(jsonPath("$.numCorrectivas").value(1))
                .andExpect(jsonPath("$.averiasPorGravedad.CRITICA").value(0))
                .andExpect(jsonPath("$.averiasPorGravedad.MEDIA").value(1))
                .andExpect(jsonPath("$.repuestosMasConsumidos[*].repuesto.codigo").value(contains("R-A", "R-B", "R-C")));
        pedir(url(a, "tipo=PREVENTIVA"), sesion)
                .andExpect(jsonPath("$.numPreventivas").value(1))
                .andExpect(jsonPath("$.numCorrectivas").value(0))
                .andExpect(jsonPath("$.averiasPorGravedad.MEDIA").value(0))
                .andExpect(jsonPath("$.averiasPorGravedad.CRITICA").value(0));
    }

    @Test
    @DisplayName("HU-07-CA14: sin intervenciones en el periodo, todo a 0 y sin repuestos")
    void hu07_ca14_vacio() throws Exception {
        Activo a = activo("R-15");
        pedir(url(a, "desde=2030-01-01"), planificador())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numPreventivas").value(0))
                .andExpect(jsonPath("$.numCorrectivas").value(0))
                .andExpect(jsonPath("$.averiasPorGravedad.BAJA").value(0))
                .andExpect(jsonPath("$.repuestosMasConsumidos", hasSize(0)));
        pedir("/api/historico/activos/999999/resumen", planificador()).andExpect(status().isNotFound());
    }
}

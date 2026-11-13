package es.ua.si12.mantenimiento.indicadores.historico;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.averias.dominio.EstadoAveria;
import es.ua.si12.mantenimiento.comun.Gravedad;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;

/** Escenario 3 de spec-007: filtros por tipo y rango (clarify Q2, B3). */
class FiltrosHistoricoTest extends PruebaHistorico {

    private Activo a;
    private OrdenTrabajo marzo;
    private OrdenTrabajo abril;
    private OrdenTrabajo mayo;
    private OrdenTrabajo junio;

    private String url(String consulta) {
        return "/api/historico/activos/" + a.getId() + "?" + consulta;
    }

    private void preparar() {
        a = activo("F-01");
        marzo = preventivaCompletada(a, dia(3, 1, 10), ana, 30);
        abril = correctivaCompletada(a, averia(a, Gravedad.ALTA, dia(4, 1, 8), EstadoAveria.ABIERTA), dia(4, 1, 23),
                ana, 60);
        mayo = cancelada(a, null, dia(5, 1, 9), "Duplicada", ana);
        // Programada el 2026-06-01 pero ejecutada el 2026-06-03: cuenta su fecha de ejecución.
        junio = correctivaCompletada(a, averia(a, Gravedad.BAJA, dia(6, 1, 8), EstadoAveria.ABIERTA), dia(6, 3, 10),
                bruno, 45);
    }

    private static int id(OrdenTrabajo o) {
        return o.getId().intValue();
    }

    @Test
    @DisplayName("HU-07-CA8: filtrar por correctivas muestra solo las correctivas")
    void hu07_ca8_porTipo() throws Exception {
        preparar();
        pedir(url("tipo=CORRECTIVA"), planificador())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intervenciones.contenido[*].ordenId").value(contains(id(junio), id(abril))));
        pedir(url("tipo=preventiva"), planificador())
                .andExpect(jsonPath("$.intervenciones.contenido[*].ordenId").value(contains(id(mayo), id(marzo))));
    }

    @Test
    @DisplayName("HU-07-CA9: el rango incluye ambos días y compara la fecha de la intervención, no la programada")
    void hu07_ca9_rangoIncluyeAmbosDias() throws Exception {
        preparar();
        MockHttpSession sesion = planificador();
        pedir(url("desde=2026-04-01&hasta=2026-05-01"), sesion)
                .andExpect(jsonPath("$.intervenciones.contenido[*].ordenId").value(contains(id(mayo), id(abril))));
        pedir(url("desde=2026-06-02&hasta=2026-06-03"), sesion)
                .andExpect(jsonPath("$.intervenciones.contenido[*].ordenId").value(contains(id(junio))));
        pedir(url("desde=2026-06-01&hasta=2026-06-01"), sesion)
                .andExpect(jsonPath("$.intervenciones.totalElementos").value(0));
    }

    @Test
    @DisplayName("HU-07-CA10: un rango con la fecha de inicio posterior a la de fin se rechaza con 400")
    void hu07_ca10_rangoInvertido() throws Exception {
        preparar();
        pedir(url("desde=2026-12-01&hasta=2026-01-01"), planificador())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"))
                .andExpect(jsonPath("$.campos.desde").exists());
        pedir("/api/historico/activos/" + a.getId() + "/resumen?desde=2026-12-01&hasta=2026-01-01", planificador())
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("HU-07-CA15: rango abierto (solo desde o solo hasta) y rango de un solo día")
    void hu07_ca15_rangoAbiertoYUnDia() throws Exception {
        preparar();
        MockHttpSession sesion = planificador();
        pedir(url("desde=2026-05-01"), sesion)
                .andExpect(jsonPath("$.intervenciones.contenido[*].ordenId").value(contains(id(junio), id(mayo))));
        pedir(url("hasta=2026-04-01"), sesion)
                .andExpect(jsonPath("$.intervenciones.contenido[*].ordenId").value(contains(id(abril), id(marzo))));
        pedir(url("desde=2026-03-01&hasta=2026-03-01"), sesion)
                .andExpect(jsonPath("$.intervenciones.contenido[*].ordenId").value(contains(id(marzo))));
        pedir(url("desde=2030-01-01"), sesion)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intervenciones.totalElementos").value(0));
    }

    @Test
    @DisplayName("HU-07-CA16: tipo desconocido, fecha mal escrita, tamaño 0 o 101 y página negativa → 400 indicando el campo")
    void hu07_ca16_entradasInvalidas() throws Exception {
        preparar();
        MockHttpSession sesion = planificador();
        String[][] casos = {
            {"tipo=OTRA", "tipo"}, {"desde=01/02/2026", "desde"}, {"hasta=2026-13-01", "hasta"},
            {"tamano=0", "tamano"}, {"tamano=101", "tamano"}, {"pagina=-1", "pagina"}, {"tamano=diez", "tamano"}
        };
        for (String[] caso : casos) {
            pedir(url(caso[0]), sesion)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("VALIDACION"))
                    .andExpect(jsonPath("$.campos." + caso[1]).exists());
        }
        pedir(url("tamano=100"), sesion).andExpect(status().isOk());
        pedir(url("tamano=1"), sesion).andExpect(status().isOk());
    }
}

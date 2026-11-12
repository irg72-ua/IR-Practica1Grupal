package es.ua.si12.mantenimiento.indicadores.historico;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;

/** Escenario 4 de spec-007: permisos (principio VI). */
class PermisosHistoricoTest extends PruebaHistorico {

    private List<String> urls() {
        Activo a = activo("P-01");
        OrdenTrabajo o = preventivaCompletada(a, dia(3, 1, 10), ana, 30);
        return List.of("/api/historico/activos/" + a.getId(), "/api/historico/activos/" + a.getId() + "/resumen",
                "/api/historico/intervenciones/" + o.getId());
    }

    @Test
    @DisplayName("HU-07-CA12: el planificador y el responsable de fiabilidad consultan el histórico, el resumen y el detalle")
    void hu07_ca12_lectoresPermitidos() throws Exception {
        List<String> urls = urls();
        for (String usuario : List.of("h_planificador", "h_fiabilidad")) {
            MockHttpSession sesion = entrar(usuario);
            for (String url : urls) {
                pedir(url, sesion).andExpect(status().isOk());
            }
        }
    }

    @Test
    @DisplayName("HU-07-CA13: el técnico y el administrador reciben 403 y sin sesión 401 en los tres endpoints")
    void hu07_ca13_resto403() throws Exception {
        List<String> urls = urls();
        for (String usuario : List.of("h_tecnico1", "h_admin")) {
            MockHttpSession sesion = entrar(usuario);
            for (String url : urls) {
                pedir(url, sesion)
                        .andExpect(status().isForbidden())
                        .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
            }
        }
        for (String url : urls) {
            mockMvc.perform(get(url)).andExpect(status().isUnauthorized());
        }
    }
}

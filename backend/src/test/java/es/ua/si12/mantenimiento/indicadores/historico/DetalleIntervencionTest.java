package es.ua.si12.mantenimiento.indicadores.historico;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.Repuesto;
import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.averias.dominio.EstadoAveria;
import es.ua.si12.mantenimiento.comun.Gravedad;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;

/** Escenario 2 de spec-007: detalle de una intervención. */
class DetalleIntervencionTest extends PruebaHistorico {

    private static final String URL = "/api/historico/intervenciones/";

    @Test
    @DisplayName("HU-07-CA6: el detalle muestra el resultado de cada punto, los consumos, las observaciones y las horas de inicio y fin")
    void hu07_ca6_detalleCompletada() throws Exception {
        Activo a = activo("D-06");
        Repuesto aceite = repuesto("D-ACE");
        Repuesto filtro = repuesto("D-FLT");
        OrdenTrabajo o = preventivaCompletada(a, dia(3, 10, 11), ana, 95, filtro, "1", aceite, "2.5");

        pedir(URL + o.getId(), planificador())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("COMPLETADA"))
                .andExpect(jsonPath("$.inicio").value("2026-03-10T09:25:00"))
                .andExpect(jsonPath("$.fin").value("2026-03-10T11:00:00"))
                .andExpect(jsonPath("$.observaciones").value("Observaciones de la orden " + o.getId()))
                .andExpect(jsonPath("$.puntos", hasSize(2)))
                .andExpect(jsonPath("$.puntos[0].resultado").value("NO_APLICA"))
                .andExpect(jsonPath("$.puntos[0].observacion").value("Ya revisado por producción"))
                .andExpect(jsonPath("$.puntos[1].critico").value(true))
                .andExpect(jsonPath("$.puntos[1].resultado").value("HECHO"))
                .andExpect(jsonPath("$.consumos", hasSize(2)))
                .andExpect(jsonPath("$.consumos[0].repuesto.codigo").value("D-ACE"))
                .andExpect(jsonPath("$.consumos[0].cantidad").value(2.5))
                .andExpect(jsonPath("$.consumos[1].repuesto.unidadMedida").value("ud"))
                .andExpect(jsonPath("$.averia").value(nullValue()));
    }

    @Test
    @DisplayName("HU-07-CA7: el detalle de una correctiva muestra la avería de origen con gravedad, descripción, detección y resolución")
    void hu07_ca7_detalleCorrectiva() throws Exception {
        Activo a = activo("D-07");
        Averia av = averia(a, Gravedad.CRITICA, dia(4, 1, 7), EstadoAveria.ABIERTA);
        OrdenTrabajo o = correctivaCompletada(a, av, dia(4, 1, 13), ana, 300);

        pedir(URL + o.getId(), planificador())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("CORRECTIVA"))
                .andExpect(jsonPath("$.averia.gravedad").value("CRITICA"))
                .andExpect(jsonPath("$.averia.descripcion").value(av.getDescripcion()))
                .andExpect(jsonPath("$.averia.fechaDeteccion").value("2026-04-01T07:00:00"))
                .andExpect(jsonPath("$.averia.fechaResolucion").value("2026-04-01T13:00:00"));
    }

    @Test
    @DisplayName("HU-07-CA21: el detalle de una cancelada muestra cabecera y motivo, sin checklist ni consumos (y su avería si es correctiva)")
    void hu07_ca21_detalleCancelada() throws Exception {
        Activo a = activo("D-21");
        OrdenTrabajo preventiva = cancelada(a, null, dia(5, 1, 9), "Duplicada por error", ana);
        Averia av = averia(a, Gravedad.MEDIA, dia(5, 2, 8), EstadoAveria.ABIERTA);
        OrdenTrabajo correctiva = cancelada(a, av, dia(5, 2, 10), "Avería mal reportada", null);

        pedir(URL + preventiva.getId(), planificador())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"))
                .andExpect(jsonPath("$.motivoCancelacion").value("Duplicada por error"))
                .andExpect(jsonPath("$.fechaIntervencion").value("2026-05-01T09:00:00"))
                .andExpect(jsonPath("$.puntos", hasSize(0)))
                .andExpect(jsonPath("$.consumos", hasSize(0)))
                .andExpect(jsonPath("$.inicio").value(nullValue()))
                .andExpect(jsonPath("$.fin").value(nullValue()))
                .andExpect(jsonPath("$.averia").value(nullValue()));
        pedir(URL + correctiva.getId(), planificador())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averia.gravedad").value("MEDIA"))
                .andExpect(jsonPath("$.averia.fechaResolucion").value(nullValue()));
    }

    @Test
    @DisplayName("HU-07-CA21: el detalle de una orden pendiente o en curso se rechaza con 409 porque no está cerrada")
    void hu07_ca21_noCerrada() throws Exception {
        Activo a = activo("D-22");
        var sesion = planificador();
        for (EstadoOrden estado : new EstadoOrden[] {EstadoOrden.PENDIENTE, EstadoOrden.EN_CURSO}) {
            pedir(URL + abierta(a, estado).getId(), sesion)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.codigo").value("CONFLICTO"));
        }
    }

    @Test
    @DisplayName("HU-07-CA18: el detalle de una orden que no existe responde 404")
    void hu07_ca18_ordenInexistente() throws Exception {
        pedir(URL + "999999", planificador()).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Casos límite: un repuesto que no está vinculado al activo sigue apareciendo en el detalle")
    void repuestoDesvinculado() throws Exception {
        Activo a = activo("D-23");
        OrdenTrabajo o = preventivaCompletada(a, dia(3, 1, 10), ana, 30, repuesto("D-SUELTO"), "1");
        pedir(URL + o.getId(), planificador())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consumos[0].repuesto.codigo").value("D-SUELTO"));
    }
}

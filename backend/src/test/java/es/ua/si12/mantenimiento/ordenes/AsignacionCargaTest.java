package es.ua.si12.mantenimiento.ordenes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.averias.repositorio.AveriaRepository;
import es.ua.si12.mantenimiento.comun.Gravedad;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;
import es.ua.si12.mantenimiento.ordenes.servicio.GeneracionOrdenesService;
import es.ua.si12.mantenimiento.ordenes.servicio.GeneracionOrdenesService.ResultadoGeneracion;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;

/** Asignación automática por ocupación (spec-003, clarify Q2; plan, decisión 3). Hoy = 2026-11-11. */
class AsignacionCargaTest extends PruebaOrdenes {

    @Autowired
    private GeneracionOrdenesService generacion;
    @Autowired
    private AveriaRepository averias;

    private Usuario tecnicoDe(OrdenTrabajo orden) {
        OrdenTrabajo o = ordenesRepo.findById(orden.getId()).orElseThrow();
        return o.getTecnico();
    }

    private OrdenTrabajo unica(ResultadoGeneracion r) {
        assertThat(r.ordenesCreadas()).hasSize(1);
        return r.ordenesCreadas().get(0);
    }

    @Test
    @DisplayName("HU-03-CA5: con 10 h y 4 h programadas (40 h de capacidad), la orden nueva va al técnico de 4 h")
    void hu03_ca5_menosCarga() {
        Usuario a = tecnico("t_a", "Ana", "40");
        Usuario b = tecnico("t_b", "Bruno", "40");
        carga(a, HOY, "10");
        carga(b, HOY.plusDays(1), "4");
        planTiempo(activo("A-01", "0"), HOY.plusDays(2));

        assertThat(tecnicoDe(unica(generacion.generar())).getId()).isEqualTo(b.getId());
    }

    @Test
    @DisplayName("HU-03-CA15: con 10/40 h (25 %) y 6/20 h (30 %), la orden va al de menor porcentaje aunque tenga más horas")
    void hu03_ca15_porcentaje() {
        Usuario a = tecnico("t_a", "Ana", "40");
        Usuario b = tecnico("t_b", "Bruno", "20");
        carga(a, HOY, "10");
        carga(b, HOY, "6");
        planTiempo(activo("A-02", "0"), HOY.plusDays(1));

        assertThat(tecnicoDe(unica(generacion.generar())).getId()).isEqualTo(a.getId());
    }

    @Test
    @DisplayName("HU-03-CA16: si todos superarían el 100 %, se asigna al menos ocupado y hay un aviso de sobrecarga")
    void hu03_ca16_todosSobrecargados() {
        Usuario a = tecnico("t_a", "Ana", "40");
        Usuario b = tecnico("t_b", "Bruno", "40");
        carga(a, HOY, "39");
        carga(b, HOY, "38");
        planTiempo(activo("A-03", "0"), HOY.plusDays(1), "4", Prioridad.MEDIA);

        ResultadoGeneracion r = generacion.generar();

        OrdenTrabajo orden = unica(r);
        assertThat(tecnicoDe(orden).getId()).isEqualTo(b.getId());
        assertThat(r.avisos()).singleElement().asString()
                .contains("OT-" + orden.getId()).contains("Bruno").contains("105 %").contains("09/11/2026");
    }

    @Test
    @DisplayName("HU-03-CA17: tres planes de la misma duración y dos técnicos libres se reparten 2 y 1 (cuenta lo asignado en la ejecución)")
    void hu03_ca17_acumuladoDeLaEjecucion() {
        Usuario a = tecnico("t_a", "Ana", "40");
        Usuario b = tecnico("t_b", "Bruno", "40");
        for (int i = 1; i <= 3; i++) {
            planTiempo(activo("A-1" + i, "0"), HOY.plusDays(1), "3", Prioridad.MEDIA);
        }

        ResultadoGeneracion r = generacion.generar();

        Map<Long, Integer> reparto = new HashMap<>();
        r.ordenesCreadas().forEach(o -> reparto.merge(tecnicoDe(o).getId(), 1, Integer::sum));
        assertThat(reparto).containsEntry(a.getId(), 2).containsEntry(b.getId(), 1);
    }

    @Test
    @DisplayName("SC-002: con técnicos de igual capacidad, la diferencia de carga semanal no supera la duración de la orden más larga")
    void sc002_repartoEquilibrado() {
        List<Usuario> tecnicos = List.of(tecnico("t_a", "Ana", "40"), tecnico("t_b", "Bruno", "40"),
                tecnico("t_c", "Carla", "40"));
        String[] duraciones = {"5", "1", "3", "2", "4", "1.5", "2.5"};
        for (int i = 0; i < duraciones.length; i++) {
            planTiempo(activo("A-2" + i, "0"), HOY.plusDays(1), duraciones[i], Prioridad.MEDIA);
        }

        ResultadoGeneracion r = generacion.generar();

        Map<Long, BigDecimal> horas = new HashMap<>();
        tecnicos.forEach(t -> horas.put(t.getId(), BigDecimal.ZERO));
        r.ordenesCreadas().forEach(o -> horas.merge(tecnicoDe(o).getId(), o.getDuracionEstimadaHoras(), BigDecimal::add));
        BigDecimal max = horas.values().stream().max(BigDecimal::compareTo).orElseThrow();
        BigDecimal min = horas.values().stream().min(BigDecimal::compareTo).orElseThrow();
        assertThat(max.subtract(min)).isLessThanOrEqualTo(new BigDecimal("5"));
    }

    @Test
    @DisplayName("Caso límite: sin ningún técnico activo, la orden se crea sin técnico, sale con sinTecnico=true y hay un aviso")
    void casoLimite_sinTecnicoActivo() throws Exception {
        tecnicoInactivo("t_baja", "Técnico inactivo");
        planTiempo(activo("A-30", "0"), HOY.plusDays(1));

        ResultadoGeneracion r = generacion.generar();

        OrdenTrabajo orden = unica(r);
        assertThat(tecnicoDe(orden)).isNull();
        assertThat(r.avisos()).singleElement().asString().contains("OT-" + orden.getId()).contains("sin técnico");
        mockMvc.perform(get("/api/ordenes").param("sinTecnico", "true").session(planificador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.contenido[0].id").value(orden.getId()))
                .andExpect(jsonPath("$.contenido[0].tecnico").doesNotExist());
    }

    @Test
    @DisplayName("Caso límite: con la misma ocupación gana el de menos órdenes en la semana y, después, el primero por nombre")
    void casoLimite_empates() {
        Usuario zoe = tecnico("t_z", "Zoe", "40");
        Usuario bea = tecnico("t_bea", "Bea", "40");
        Usuario ana = tecnico("t_ana", "Ana", "40");
        carga(zoe, HOY, "4");
        carga(bea, HOY, "2");
        carga(bea, HOY, "2");
        carga(ana, HOY, "2");
        carga(ana, HOY, "2");
        planTiempo(activo("A-31", "0"), HOY.plusDays(1));

        // Todos con 4 h: Zoe tiene 1 orden y las otras dos 2 → Zoe.
        assertThat(tecnicoDe(unica(generacion.generar())).getId()).isEqualTo(zoe.getId());

        planTiempo(activo("A-32", "0"), HOY.plusDays(20));
        Usuario carlos = tecnico("t_carlos", "Carlos", "40");
        Usuario alba = tecnico("t_alba", "Alba", "40");
        PlanPreventivo otraSemana = planTiempo(activo("A-33", "0"), HOY.plusDays(7));
        // Semana siguiente: todos a 0 h y 0 órdenes → por nombre: Alba.
        OrdenTrabajo orden = unica(generacion.generar());
        assertThat(orden.getPlan().getId()).isEqualTo(otraSemana.getId());
        assertThat(tecnicoDe(orden).getId()).isEqualTo(alba.getId());
        assertThat(carlos.getId()).isNotNull();
    }

    @Test
    @DisplayName("Caso límite: una correctiva pendiente cuenta en la carga y desvía la asignación")
    void casoLimite_correctivaCuenta() {
        Usuario a = tecnico("t_a", "Ana", "40");
        Usuario b = tecnico("t_b", "Bruno", "40");
        carga(b, HOY, "2");
        Activo activo = activo("A-40", "0");
        Averia averia = averias.saveAndFlush(new Averia(activo, a, "Avería de prueba", Gravedad.MEDIA,
                RelojFijoPruebas.AHORA, RelojFijoPruebas.AHORA));
        OrdenTrabajo correctiva = new OrdenTrabajo(TipoOrden.CORRECTIVA, activo, "Correctiva", Prioridad.MEDIA, HOY,
                new BigDecimal("8"), RelojFijoPruebas.AHORA);
        correctiva.setAveria(averia);
        correctiva.setTecnico(a);
        ordenesRepo.saveAndFlush(correctiva);
        planTiempo(activo("A-41", "0"), HOY.plusDays(1));

        // Ana: 8 h de correctiva; Bruno: 2 h → Bruno.
        assertThat(tecnicoDe(unica(generacion.generar())).getId()).isEqualTo(b.getId());
    }

    @Test
    @DisplayName("B1: una pendiente de un activo de baja no cuenta en la carga; una en curso de ese activo sí")
    void b1_cargaSinPendientesDeBaja() throws Exception {
        Usuario a = tecnico("t_a", "Ana", "40");
        Activo deBaja = activo("A-50", "0");
        PlanPreventivo plan = inactivo(planTiempo(deBaja, HOY));
        orden(plan, EstadoOrden.PENDIENTE, HOY, "8", a);
        PlanPreventivo otro = inactivo(planTiempo(deBaja, HOY));
        orden(otro, EstadoOrden.EN_CURSO, HOY, "3", a);
        darDeBaja(deBaja);

        mockMvc.perform(get("/api/ordenes/carga").param("semana", HOY.toString()).session(planificador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].horasProgramadas").value(3.0))
                .andExpect(jsonPath("$[0].numOrdenes").value(1));
    }

    @Test
    @DisplayName("Un técnico inactivo nunca recibe órdenes automáticas")
    void tecnicoInactivoNoRecibe() {
        tecnicoInactivo("t_baja", "Aaron (inactivo)");
        Usuario activo = tecnico("t_b", "Bruno", "40");
        carga(activo, HOY, "30");
        planTiempo(activo("A-60", "0"), HOY.plusDays(1));

        assertThat(tecnicoDe(unica(generacion.generar())).getId()).isEqualTo(activo.getId());
        assertThat(LocalDate.of(2026, 11, 9)).isEqualTo(HOY.minusDays(2));
    }
}

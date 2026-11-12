package es.ua.si12.mantenimiento.ordenes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.Linea;
import es.ua.si12.mantenimiento.activos.dominio.Planta;
import es.ua.si12.mantenimiento.activos.dominio.TipoActivo;
import es.ua.si12.mantenimiento.activos.repositorio.ActivoRepository;
import es.ua.si12.mantenimiento.activos.repositorio.LineaRepository;
import es.ua.si12.mantenimiento.activos.repositorio.PlantaRepository;
import es.ua.si12.mantenimiento.activos.repositorio.TipoActivoRepository;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.ordenes.servicio.GeneracionOrdenesService;
import es.ua.si12.mantenimiento.ordenes.servicio.GeneracionOrdenesService.ResultadoGeneracion;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.planes.dominio.TipoPeriodicidad;
import es.ua.si12.mantenimiento.planes.repositorio.PlanPreventivoRepository;
import es.ua.si12.mantenimiento.usuarios.dominio.Rol;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import es.ua.si12.mantenimiento.usuarios.repositorio.UsuarioRepository;

/**
 * Concurrencia de la generación (spec-003, plan, decisión 2; R8, R11). Sin @Transactional: las
 * dos generaciones necesitan datos confirmados y transacciones propias; lo creado se borra al final.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(RelojFijoPruebas.class)
class ConcurrenciaGeneracionTest {

    @Autowired
    private GeneracionOrdenesService generacion;
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PlantaRepository plantas;
    @Autowired
    private LineaRepository lineas;
    @Autowired
    private TipoActivoRepository tipos;
    @Autowired
    private ActivoRepository activos;
    @Autowired
    private PlanPreventivoRepository planes;
    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private PasswordEncoder codificador;

    private final List<Long> planIds = new ArrayList<>();
    private final List<Long> activoIds = new ArrayList<>();
    private final List<Long> usuarioIds = new ArrayList<>();
    private Long lineaId;
    private Long plantaId;
    private Long tipoId;

    @BeforeEach
    void datosConfirmados() {
        Planta planta = plantas.save(new Planta("Planta Concurrencia"));
        Linea linea = lineas.save(new Linea(planta, "Línea Concurrencia"));
        TipoActivo tipo = tipos.save(new TipoActivo("Tipo Concurrencia"));
        plantaId = planta.getId();
        lineaId = linea.getId();
        tipoId = tipo.getId();
        usuarioIds.add(usuarios.save(new Usuario("t_conc_plan", "Planificador", codificador.encode("prueba123"),
                Rol.PLANIFICADOR)).getId());
        usuarioIds.add(usuarios.save(new Usuario("t_conc_tec", "Técnico", codificador.encode("prueba123"),
                Rol.TECNICO)).getId());
        for (int i = 1; i <= 3; i++) {
            Activo a = activos.save(new Activo("CC-0" + i, "Activo concurrencia " + i, tipo, linea, "Nave",
                    LocalDateTime.of(2026, 1, 1, 8, 0)));
            activoIds.add(a.getId());
            PlanPreventivo p = new PlanPreventivo(a, "Plan concurrencia " + i, TipoPeriodicidad.TIEMPO, 30,
                    new BigDecimal("2"), Prioridad.MEDIA);
            p.setFechaInicio(RelojFijoPruebas.HOY.plusDays(i));
            planIds.add(planes.save(p).getId());
        }
    }

    @AfterEach
    void limpiar() {
        String planes = planIds.stream().map(String::valueOf).reduce((a, b) -> a + "," + b).orElseThrow();
        jdbc.update("delete from orden_checklist where orden_id in (select id from orden_trabajo where plan_id in ("
                + planes + "))");
        jdbc.update("delete from orden_trabajo where plan_id in (" + planes + ")");
        jdbc.update("delete from plan_preventivo where id in (" + planes + ")");
        activoIds.forEach(id -> jdbc.update("delete from activo where id = ?", id));
        jdbc.update("delete from linea where id = ?", lineaId);
        jdbc.update("delete from planta where id = ?", plantaId);
        jdbc.update("delete from tipo_activo where id = ?", tipoId);
        usuarioIds.forEach(id -> jdbc.update("delete from usuario where id = ?", id));
    }

    private int abiertasPorPlan(Long planId) {
        return jdbc.queryForObject(
                "select count(*) from orden_trabajo where plan_id = ? and estado in ('PENDIENTE','EN_CURSO')",
                Integer.class, planId);
    }

    private <T> List<T> aLaVez(Callable<T> tarea) throws Exception {
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        CountDownLatch salida = new CountDownLatch(1);
        try {
            List<Future<T>> futuros = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                futuros.add(hilos.submit(() -> {
                    salida.await();
                    return tarea.call();
                }));
            }
            salida.countDown();
            List<T> resultados = new ArrayList<>();
            for (Future<T> f : futuros) {
                resultados.add(f.get(60, TimeUnit.SECONDS));
            }
            return resultados;
        } finally {
            hilos.shutdownNow();
        }
    }

    @Test
    @DisplayName("HU-03-CA3 (concurrencia): dos generaciones a la vez crean una sola orden por plan, sin excepciones")
    void hu03_ca3_dosGeneracionesALaVez() throws Exception {
        List<ResultadoGeneracion> r = aLaVez(generacion::generar);

        int creadas = r.get(0).ordenesCreadas().size() + r.get(1).ordenesCreadas().size();
        assertThat(creadas).isEqualTo(3);
        assertThat(r.get(0).planesConOrdenAbierta() + r.get(1).planesConOrdenAbierta()).isEqualTo(3);
        planIds.forEach(id -> assertThat(abiertasPorPlan(id)).isEqualTo(1));
    }

    @Test
    @DisplayName("HU-03-CA3 (concurrencia): dos POST /api/ordenes/generacion simultáneos responden 200, nunca 500")
    void hu03_ca3_dosPeticionesALaVez() throws Exception {
        MockHttpSession sesion = (MockHttpSession) mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"t_conc_plan\",\"contrasena\":\"prueba123\"}"))
                .andExpect(status().isOk()).andReturn().getRequest().getSession(false);

        List<Integer> estados = aLaVez(() -> mockMvc.perform(post("/api/ordenes/generacion").session(sesion))
                .andReturn().getResponse().getStatus());

        assertThat(estados).containsExactly(200, 200);
        planIds.forEach(id -> assertThat(abiertasPorPlan(id)).isEqualTo(1));
    }
}

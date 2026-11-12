package es.ua.si12.mantenimiento.planes;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.activos.dominio.Linea;
import es.ua.si12.mantenimiento.activos.dominio.Planta;
import es.ua.si12.mantenimiento.activos.dominio.TipoActivo;
import es.ua.si12.mantenimiento.activos.repositorio.ActivoRepository;
import es.ua.si12.mantenimiento.activos.repositorio.LineaRepository;
import es.ua.si12.mantenimiento.activos.repositorio.PlantaRepository;
import es.ua.si12.mantenimiento.activos.repositorio.TipoActivoRepository;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.planes.dominio.ChecklistItem;
import es.ua.si12.mantenimiento.planes.dominio.EstadoPlan;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.planes.dominio.TipoPeriodicidad;
import es.ua.si12.mantenimiento.planes.repositorio.ChecklistItemRepository;
import es.ua.si12.mantenimiento.planes.repositorio.PlanPreventivoRepository;
import es.ua.si12.mantenimiento.soporte.PruebaIntegracion;
import es.ua.si12.mantenimiento.usuarios.dominio.Rol;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import es.ua.si12.mantenimiento.usuarios.repositorio.UsuarioRepository;

/**
 * Base de las pruebas de spec-002: usuarios de los cuatro roles, una jerarquía mínima y
 * utilidades para crear activos, planes y puntos de checklist. Sin sustitutos: usa las
 * implementaciones reales de planes y los verificadores provisionales del resto de módulos.
 */
abstract class PruebaPlanes extends PruebaIntegracion {

    protected static final String CONTRASENA = "prueba123";

    @Autowired
    protected PlantaRepository plantas;

    @Autowired
    protected LineaRepository lineas;

    @Autowired
    protected TipoActivoRepository tipos;

    @Autowired
    protected ActivoRepository activos;

    @Autowired
    protected PlanPreventivoRepository planes;

    @Autowired
    protected ChecklistItemRepository puntos;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private PasswordEncoder codificador;

    protected Long idPlanificador;
    protected Linea linea;
    protected TipoActivo tipo;

    @BeforeEach
    void prepararBase() {
        crearUsuario("t_admin", Rol.ADMIN_DATOS_MAESTROS);
        crearUsuario("t_tecnico", Rol.TECNICO);
        idPlanificador = crearUsuario("t_planificador", Rol.PLANIFICADOR);
        crearUsuario("t_fiabilidad", Rol.RESPONSABLE_FIABILIDAD);
        Planta planta = plantas.save(new Planta("Planta Planes"));
        linea = lineas.save(new Linea(planta, "Línea Planes"));
        tipo = tipos.save(new TipoActivo("Tipo Planes"));
    }

    protected Activo activo(String codigo, String horas) {
        Activo activo = new Activo(codigo, "Activo " + codigo, tipo, linea, "Nave de prueba",
                LocalDateTime.now().minusDays(30));
        activo.setHorasUso(new BigDecimal(horas));
        return activos.saveAndFlush(activo);
    }

    protected Activo darDeBaja(Activo activo) {
        activo.setEstado(EstadoActivo.DE_BAJA);
        activo.setFechaBaja(LocalDateTime.now().minusDays(1));
        return activos.saveAndFlush(activo);
    }

    protected PlanPreventivo planTiempo(Activo activo, int dias, LocalDate inicio, LocalDate ultima) {
        PlanPreventivo plan = new PlanPreventivo(activo, "Plan cada " + dias + " días", TipoPeriodicidad.TIEMPO, dias,
                new BigDecimal("2"), Prioridad.MEDIA);
        plan.setFechaInicio(inicio);
        plan.setFechaUltimaEjecucion(ultima);
        return planes.saveAndFlush(plan);
    }

    protected PlanPreventivo planHoras(Activo activo, int horas, String referencia) {
        PlanPreventivo plan = new PlanPreventivo(activo, "Plan cada " + horas + " h", TipoPeriodicidad.HORAS, horas,
                new BigDecimal("3"), Prioridad.ALTA);
        plan.setHorasReferencia(new BigDecimal(referencia));
        return planes.saveAndFlush(plan);
    }

    protected PlanPreventivo inactivo(PlanPreventivo plan) {
        plan.setEstado(EstadoPlan.INACTIVO);
        return planes.saveAndFlush(plan);
    }

    protected ChecklistItem punto(TipoActivo deTipo, String texto, int posicion, boolean critico) {
        return puntos.saveAndFlush(new ChecklistItem(deTipo, texto, posicion, critico));
    }

    /** Orden PENDIENTE de un plan, creada con SQL (el módulo ordenes es de spec-003). */
    protected Long ordenPendiente(PlanPreventivo plan) {
        jdbc.update("""
                insert into orden_trabajo (tipo, activo_id, plan_id, descripcion, prioridad, fecha_programada,
                    duracion_estimada_horas, estado, fecha_creacion)
                values ('PREVENTIVA', ?, ?, ?, ?, current_date, ?, 'PENDIENTE', current_timestamp)""",
                plan.getActivo().getId(), plan.getId(), plan.getDescripcion(), plan.getPrioridad().name(),
                plan.getDuracionEstimadaHoras());
        return jdbc.queryForObject("select max(id) from orden_trabajo", Long.class);
    }

    protected MockHttpSession planificador() throws Exception {
        return entrar("t_planificador");
    }

    protected MockHttpSession entrar(String username) throws Exception {
        var resultado = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"" + username + "\",\"contrasena\":\"" + CONTRASENA + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) resultado.getRequest().getSession(false);
    }

    protected static String planJson(Long activoId, String tipoPeriodicidad, String intervalo, String fechaInicio,
            String duracion, String prioridad) {
        return "{\"activoId\":" + activoId + ",\"descripcion\":\"Revisión de prueba\",\"tipoPeriodicidad\":"
                + comillas(tipoPeriodicidad) + ",\"intervalo\":" + intervalo + ",\"fechaInicio\":"
                + comillas(fechaInicio) + ",\"duracionEstimadaHoras\":" + duracion + ",\"prioridad\":"
                + comillas(prioridad) + "}";
    }

    private static String comillas(String valor) {
        return valor == null ? "null" : "\"" + valor + "\"";
    }

    private Long crearUsuario(String username, Rol rol) {
        return usuarios.save(new Usuario(username, "Usuario " + username, codificador.encode(CONTRASENA), rol)).getId();
    }
}

package es.ua.si12.mantenimiento.ordenes;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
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
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;
import es.ua.si12.mantenimiento.ordenes.repositorio.OrdenTrabajoRepository;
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
 * Base de las pruebas de spec-003: reloj fijo (hoy = 2026-11-11), usuarios de los roles no
 * técnicos (cada prueba crea sus técnicos), una jerarquía mínima y utilidades para crear
 * activos, planes y órdenes. No carga los datos de ejemplo (R6); todo se revierte al terminar.
 */
@Import(RelojFijoPruebas.class)
abstract class PruebaOrdenes extends PruebaIntegracion {

    protected static final LocalDate HOY = RelojFijoPruebas.HOY;
    protected static final String CONTRASENA = "prueba123";
    private static final AtomicInteger SECUENCIA = new AtomicInteger();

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
    protected OrdenTrabajoRepository ordenesRepo;
    @Autowired
    protected UsuarioRepository usuarios;
    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    private PasswordEncoder codificador;

    protected Linea linea;
    protected TipoActivo tipo;

    @BeforeEach
    void prepararBase() {
        crearUsuario("t_admin", "Administrador", Rol.ADMIN_DATOS_MAESTROS);
        crearUsuario("t_planificador", "Planificador", Rol.PLANIFICADOR);
        crearUsuario("t_fiabilidad", "Fiabilidad", Rol.RESPONSABLE_FIABILIDAD);
        Planta planta = plantas.save(new Planta("Planta Órdenes"));
        linea = lineas.save(new Linea(planta, "Línea Órdenes"));
        tipo = tipos.save(new TipoActivo("Tipo Órdenes"));
    }

    protected Usuario tecnico(String username, String nombre, String capacidad) {
        Usuario u = new Usuario(username, nombre, codificador.encode(CONTRASENA), Rol.TECNICO);
        u.setCapacidadSemanalHoras(new BigDecimal(capacidad));
        return usuarios.saveAndFlush(u);
    }

    protected Usuario tecnicoInactivo(String username, String nombre) {
        Usuario u = tecnico(username, nombre, "40");
        u.setActivo(false);
        return usuarios.saveAndFlush(u);
    }

    protected Activo activo(String codigo, String horas) {
        Activo a = new Activo(codigo, "Activo " + codigo, tipo, linea, "Nave de pruebas",
                LocalDateTime.of(2026, 1, 1, 8, 0));
        a.setHorasUso(new BigDecimal(horas));
        return activos.saveAndFlush(a);
    }

    protected Activo darDeBaja(Activo a) {
        a.setEstado(EstadoActivo.DE_BAJA);
        a.setFechaBaja(RelojFijoPruebas.AHORA.minusDays(1));
        return activos.saveAndFlush(a);
    }

    protected Activo reactivar(Activo a) {
        a.setEstado(EstadoActivo.OPERATIVO);
        a.setFechaBaja(null);
        return activos.saveAndFlush(a);
    }

    /** Plan por tiempo cuya próxima intervención es `proxima` (fecha de inicio, sin ejecuciones). */
    protected PlanPreventivo planTiempo(Activo a, LocalDate proxima, String duracion, Prioridad prioridad) {
        PlanPreventivo p = new PlanPreventivo(a, "Revisión " + a.getCodigo(), TipoPeriodicidad.TIEMPO, 30,
                new BigDecimal(duracion), prioridad);
        p.setFechaInicio(proxima);
        return planes.saveAndFlush(p);
    }

    protected PlanPreventivo planTiempo(Activo a, LocalDate proxima) {
        return planTiempo(a, proxima, "2", Prioridad.MEDIA);
    }

    /** Plan por horas (500 h) al que le faltan `restantes` horas. */
    protected PlanPreventivo planHoras(Activo a, String restantes) {
        int intervalo = 500;
        BigDecimal referencia = a.getHorasUso().add(new BigDecimal(restantes)).subtract(BigDecimal.valueOf(intervalo));
        PlanPreventivo p = new PlanPreventivo(a, "Plan 500 h " + a.getCodigo(), TipoPeriodicidad.HORAS, intervalo,
                new BigDecimal("3"), Prioridad.ALTA);
        p.setHorasReferencia(referencia);
        return planes.saveAndFlush(p);
    }

    protected PlanPreventivo inactivo(PlanPreventivo p) {
        p.setEstado(EstadoPlan.INACTIVO);
        return planes.saveAndFlush(p);
    }

    protected ChecklistItem punto(String texto, int posicion, boolean critico) {
        return puntos.saveAndFlush(new ChecklistItem(tipo, texto, posicion, critico));
    }

    /** Orden preventiva ya existente de un plan. */
    protected OrdenTrabajo orden(PlanPreventivo p, EstadoOrden estado, LocalDate fecha, String horas, Usuario tecnico) {
        OrdenTrabajo o = new OrdenTrabajo(TipoOrden.PREVENTIVA, p.getActivo(), p.getDescripcion(), p.getPrioridad(),
                fecha, new BigDecimal(horas), RelojFijoPruebas.AHORA.minusDays(3));
        o.setPlan(p);
        o.setTecnico(tecnico);
        o.setEstado(estado);
        if (estado == EstadoOrden.CANCELADA) {
            o.setMotivoCancelacion("Prueba");
            o.setFechaCancelacion(RelojFijoPruebas.AHORA.minusDays(1));
        }
        return ordenesRepo.saveAndFlush(o);
    }

    /** Orden PENDIENTE de `horas` para un técnico en `fecha`, con su propio activo y un plan inactivo. */
    protected OrdenTrabajo carga(Usuario tecnico, LocalDate fecha, String horas) {
        Activo a = activo("C" + SECUENCIA.incrementAndGet(), "0");
        PlanPreventivo p = inactivo(planTiempo(a, HOY.plusDays(60)));
        return orden(p, EstadoOrden.PENDIENTE, fecha, horas, tecnico);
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

    protected Usuario crearUsuario(String username, String nombre, Rol rol) {
        return usuarios.saveAndFlush(new Usuario(username, nombre, codificador.encode(CONTRASENA), rol));
    }
}

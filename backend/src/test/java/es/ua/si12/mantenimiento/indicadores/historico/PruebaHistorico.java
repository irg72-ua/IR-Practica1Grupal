package es.ua.si12.mantenimiento.indicadores.historico;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.activos.dominio.Linea;
import es.ua.si12.mantenimiento.activos.dominio.Planta;
import es.ua.si12.mantenimiento.activos.dominio.Repuesto;
import es.ua.si12.mantenimiento.activos.dominio.TipoActivo;
import es.ua.si12.mantenimiento.activos.repositorio.ActivoRepository;
import es.ua.si12.mantenimiento.activos.repositorio.LineaRepository;
import es.ua.si12.mantenimiento.activos.repositorio.PlantaRepository;
import es.ua.si12.mantenimiento.activos.repositorio.RepuestoRepository;
import es.ua.si12.mantenimiento.activos.repositorio.TipoActivoRepository;
import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.averias.dominio.EstadoAveria;
import es.ua.si12.mantenimiento.averias.repositorio.AveriaRepository;
import es.ua.si12.mantenimiento.comun.Gravedad;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.ejecucion.dominio.ConsumoRepuesto;
import es.ua.si12.mantenimiento.ejecucion.dominio.RegistroEjecucion;
import es.ua.si12.mantenimiento.ejecucion.dominio.ResultadoChecklist;
import es.ua.si12.mantenimiento.ejecucion.dominio.ResultadoPunto;
import es.ua.si12.mantenimiento.ejecucion.repositorio.ConsumoRepuestoRepository;
import es.ua.si12.mantenimiento.ejecucion.repositorio.RegistroEjecucionRepository;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.dominio.PuntoChecklistOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;
import es.ua.si12.mantenimiento.ordenes.repositorio.OrdenTrabajoRepository;
import es.ua.si12.mantenimiento.planes.dominio.EstadoPlan;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.planes.dominio.TipoPeriodicidad;
import es.ua.si12.mantenimiento.planes.repositorio.PlanPreventivoRepository;
import es.ua.si12.mantenimiento.soporte.PruebaIntegracion;
import es.ua.si12.mantenimiento.usuarios.dominio.Rol;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import es.ua.si12.mantenimiento.usuarios.repositorio.UsuarioRepository;
import jakarta.persistence.EntityManager;

/**
 * Base de las pruebas del histórico (spec-007). Crea sus propios datos con los repositorios de
 * cada módulo (permitido en pruebas: ArquitecturaModularTest las excluye) y se revierte al acabar.
 * Fechas fijas de 2026; el histórico no depende de «hoy».
 */
abstract class PruebaHistorico extends PruebaIntegracion {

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
    protected RepuestoRepository repuestos;
    @Autowired
    protected PlanPreventivoRepository planes;
    @Autowired
    protected OrdenTrabajoRepository ordenesRepo;
    @Autowired
    protected RegistroEjecucionRepository registros;
    @Autowired
    protected ConsumoRepuestoRepository consumos;
    @Autowired
    protected AveriaRepository averias;
    @Autowired
    protected UsuarioRepository usuarios;
    @Autowired
    private PasswordEncoder codificador;
    @Autowired
    private EntityManager em;

    protected Linea linea;
    protected TipoActivo tipo;
    protected Usuario ana;
    protected Usuario bruno;

    @BeforeEach
    void prepararBase() {
        crearUsuario("h_admin", "Administrador", Rol.ADMIN_DATOS_MAESTROS);
        crearUsuario("h_planificador", "Planificador", Rol.PLANIFICADOR);
        crearUsuario("h_fiabilidad", "Fiabilidad", Rol.RESPONSABLE_FIABILIDAD);
        ana = crearUsuario("h_tecnico1", "Ana Histórico", Rol.TECNICO);
        bruno = crearUsuario("h_tecnico2", "Bruno Histórico", Rol.TECNICO);
        Planta planta = plantas.save(new Planta("Planta Histórico"));
        linea = lineas.save(new Linea(planta, "Línea Histórico"));
        tipo = tipos.save(new TipoActivo("Tipo Histórico"));
    }

    protected static LocalDateTime dia(int mes, int dia, int hora) {
        return LocalDateTime.of(2026, mes, dia, hora, 0);
    }

    protected Activo activo(String codigo) {
        return activos.saveAndFlush(new Activo(codigo, "Activo " + codigo, tipo, linea, "Nave de pruebas",
                LocalDateTime.of(2025, 1, 1, 8, 0)));
    }

    protected Activo darDeBaja(Activo a, LocalDateTime fecha) {
        a.setEstado(EstadoActivo.DE_BAJA);
        a.setFechaBaja(fecha);
        return activos.saveAndFlush(a);
    }

    protected Repuesto repuesto(String codigo) {
        return repuestos.saveAndFlush(new Repuesto(codigo, "Repuesto " + codigo, "ud"));
    }

    protected PlanPreventivo plan(Activo a) {
        PlanPreventivo p = new PlanPreventivo(a, "Revisión " + a.getCodigo() + " " + SECUENCIA.incrementAndGet(),
                TipoPeriodicidad.TIEMPO, 30, new BigDecimal("2"), Prioridad.MEDIA);
        p.setFechaInicio(LocalDate.of(2026, 1, 1));
        p.setEstado(EstadoPlan.INACTIVO);
        return planes.saveAndFlush(p);
    }

    protected Averia averia(Activo a, Gravedad gravedad, LocalDateTime deteccion, EstadoAveria estado) {
        Averia av = new Averia(a, ana, "Avería " + gravedad + " " + SECUENCIA.incrementAndGet(), gravedad, deteccion,
                deteccion);
        av.setEstado(estado);
        if (estado == EstadoAveria.RESUELTA) {
            av.setFechaResolucion(deteccion.plusHours(3));
        }
        return averias.saveAndFlush(av);
    }

    private OrdenTrabajo nueva(TipoOrden tipoOrden, Activo a, PlanPreventivo p, Averia av, LocalDate programada,
            Usuario tecnico, EstadoOrden estado) {
        OrdenTrabajo o = new OrdenTrabajo(tipoOrden, a, p != null ? p.getDescripcion() : av.getDescripcion(),
                Prioridad.MEDIA, programada, new BigDecimal("2"), programada.minusDays(3).atStartOfDay());
        o.setPlan(p);
        o.setAveria(av);
        o.setTecnico(tecnico);
        o.setEstado(estado);
        return o;
    }

    /** Preventiva COMPLETADA con checklist de 2 puntos (el 2.º crítico), registro y consumos opcionales. */
    protected OrdenTrabajo preventivaCompletada(Activo a, LocalDateTime fin, Usuario tecnico, int minutos,
            Object... consumosRepuestoCantidad) {
        OrdenTrabajo o = nueva(TipoOrden.PREVENTIVA, a, plan(a), null, fin.toLocalDate().minusDays(2), tecnico,
                EstadoOrden.COMPLETADA);
        o.getChecklist().add(new PuntoChecklistOrden(1, "Revisar nivel de aceite", false));
        o.getChecklist().add(new PuntoChecklistOrden(2, "Comprobar presión", true));
        o = ordenesRepo.saveAndFlush(o);
        RegistroEjecucion r = registro(o, tecnico, fin, minutos);
        r.getResultados().add(new ResultadoPunto(1, ResultadoChecklist.NO_APLICA, "Ya revisado por producción"));
        r.getResultados().add(new ResultadoPunto(2, ResultadoChecklist.HECHO, null));
        r = registros.saveAndFlush(r);
        agregarConsumos(r, consumosRepuestoCantidad);
        return o;
    }

    /** Correctiva COMPLETADA de una avería (que pasa a RESUELTA con su fin). */
    protected OrdenTrabajo correctivaCompletada(Activo a, Averia av, LocalDateTime fin, Usuario tecnico, int minutos,
            Object... consumosRepuestoCantidad) {
        av.setEstado(EstadoAveria.RESUELTA);
        av.setFechaResolucion(fin);
        averias.saveAndFlush(av);
        OrdenTrabajo o = ordenesRepo.saveAndFlush(nueva(TipoOrden.CORRECTIVA, a, null, av,
                av.getFechaDeteccion().toLocalDate(), tecnico, EstadoOrden.COMPLETADA));
        RegistroEjecucion r = registros.saveAndFlush(registro(o, tecnico, fin, minutos));
        agregarConsumos(r, consumosRepuestoCantidad);
        return o;
    }

    /** Orden CANCELADA (preventiva si `av` es null; si no, correctiva de esa avería, que sigue ABIERTA). */
    protected OrdenTrabajo cancelada(Activo a, Averia av, LocalDateTime fecha, String motivo, Usuario tecnico) {
        OrdenTrabajo o = av == null
                ? nueva(TipoOrden.PREVENTIVA, a, plan(a), null, fecha.toLocalDate(), tecnico, EstadoOrden.CANCELADA)
                : nueva(TipoOrden.CORRECTIVA, a, null, av, fecha.toLocalDate(), tecnico, EstadoOrden.CANCELADA);
        o.setMotivoCancelacion(motivo);
        o.setFechaCancelacion(fecha);
        return ordenesRepo.saveAndFlush(o);
    }

    protected OrdenTrabajo abierta(Activo a, EstadoOrden estado) {
        return ordenesRepo.saveAndFlush(nueva(TipoOrden.PREVENTIVA, a, plan(a), null, LocalDate.of(2026, 11, 1),
                ana, estado));
    }

    private RegistroEjecucion registro(OrdenTrabajo o, Usuario tecnico, LocalDateTime fin, int minutos) {
        RegistroEjecucion r = new RegistroEjecucion(o, tecnico, tecnico.getNombreCompleto(), fin.minusMinutes(minutos));
        r.setFin(fin);
        r.setMinutosEmpleados(minutos);
        r.setObservaciones("Observaciones de la orden " + o.getId());
        return r;
    }

    private void agregarConsumos(RegistroEjecucion r, Object... pares) {
        for (int i = 0; i < pares.length; i += 2) {
            consumos.saveAndFlush(new ConsumoRepuesto(r, (Repuesto) pares[i], new BigDecimal(pares[i + 1].toString())));
        }
    }

    protected MockHttpSession entrar(String username) throws Exception {
        var resultado = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"" + username + "\",\"contrasena\":\"" + CONTRASENA + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) resultado.getRequest().getSession(false);
    }

    protected MockHttpSession planificador() throws Exception {
        return entrar("h_planificador");
    }

    /**
     * La prueba y la petición comparten transacción: se vacía el contexto de persistencia para que
     * la petición lea de la base de datos como en producción (p. ej. el lado inverso
     * Averia.ordenCorrectiva).
     */
    protected ResultActions pedir(String url, MockHttpSession sesion) throws Exception {
        em.flush();
        em.clear();
        return mockMvc.perform(get(url).session(sesion));
    }

    protected Usuario crearUsuario(String username, String nombre, Rol rol) {
        return usuarios.saveAndFlush(new Usuario(username, nombre, codificador.encode(CONTRASENA), rol));
    }
}

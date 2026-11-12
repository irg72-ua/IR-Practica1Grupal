package es.ua.si12.mantenimiento.activos;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.activos.dominio.LecturaContador;
import es.ua.si12.mantenimiento.activos.dominio.Linea;
import es.ua.si12.mantenimiento.activos.dominio.Planta;
import es.ua.si12.mantenimiento.activos.dominio.Repuesto;
import es.ua.si12.mantenimiento.activos.dominio.TipoActivo;
import es.ua.si12.mantenimiento.activos.repositorio.ActivoRepository;
import es.ua.si12.mantenimiento.activos.repositorio.LineaRepository;
import es.ua.si12.mantenimiento.activos.repositorio.PlantaRepository;
import es.ua.si12.mantenimiento.activos.repositorio.RepuestoRepository;
import es.ua.si12.mantenimiento.activos.repositorio.TipoActivoRepository;
import es.ua.si12.mantenimiento.averias.servicio.VerificadorUsoActivoAverias;
import es.ua.si12.mantenimiento.ejecucion.servicio.VerificadorUsoRepuestoEjecucion;
import es.ua.si12.mantenimiento.ordenes.servicio.OrdenesAbiertasActivoOrdenes;
import es.ua.si12.mantenimiento.ordenes.servicio.VerificadorUsoActivoOrdenes;
import es.ua.si12.mantenimiento.planes.servicio.PlanesActivosActivoPlanes;
import es.ua.si12.mantenimiento.planes.servicio.VerificadorUsoActivoPlanes;
import es.ua.si12.mantenimiento.soporte.PruebaIntegracion;
import es.ua.si12.mantenimiento.usuarios.dominio.Rol;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import es.ua.si12.mantenimiento.usuarios.repositorio.UsuarioRepository;

/**
 * Base de las pruebas de spec-001: usuarios de los cuatro roles, datos mínimos de jerarquía y
 * sustitutos de los verificadores y contadores que implementan otras specs (002, 003, 005, 006).
 * Por defecto los sustitutos dicen «sin datos asociados», «sin consumos» y cuentan 0; cada
 * prueba los ajusta para cubrir el camino que necesite.
 */
abstract class PruebaActivos extends PruebaIntegracion {

    protected static final String CONTRASENA = "prueba123";

    @MockitoBean
    protected VerificadorUsoActivoPlanes usoPlanes;

    @MockitoBean
    protected VerificadorUsoActivoOrdenes usoOrdenes;

    @MockitoBean
    protected VerificadorUsoActivoAverias usoAverias;

    @MockitoBean
    protected VerificadorUsoRepuestoEjecucion usoRepuestos;

    @MockitoBean
    protected OrdenesAbiertasActivoOrdenes ordenesAbiertas;

    @MockitoBean
    protected PlanesActivosActivoPlanes planesActivos;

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
    private UsuarioRepository usuarios;

    @Autowired
    private PasswordEncoder codificador;

    protected Long idAdmin;
    protected Planta planta;
    protected Linea linea;
    protected TipoActivo tipo;

    @BeforeEach
    void prepararBase() {
        idAdmin = crearUsuario("t_admin", Rol.ADMIN_DATOS_MAESTROS);
        crearUsuario("t_tecnico", Rol.TECNICO);
        crearUsuario("t_planificador", Rol.PLANIFICADOR);
        crearUsuario("t_fiabilidad", Rol.RESPONSABLE_FIABILIDAD);
        planta = plantas.save(new Planta("Planta Prueba"));
        linea = lineas.save(new Linea(planta, "Línea Prueba"));
        tipo = tipos.save(new TipoActivo("Tipo Prueba"));
    }

    protected Activo activo(String codigo) {
        return activo(codigo, linea, tipo);
    }

    protected Activo activo(String codigo, Linea enLinea, TipoActivo deTipo) {
        return activos.save(new Activo(codigo, "Activo " + codigo, deTipo, enLinea, "Nave de prueba",
                LocalDateTime.now().minusDays(10)));
    }

    protected Activo activoDeBaja(String codigo) {
        Activo activo = activo(codigo);
        activo.setEstado(EstadoActivo.DE_BAJA);
        activo.setFechaBaja(LocalDateTime.now().minusDays(1));
        return activos.save(activo);
    }

    protected Activo conLectura(Activo activo) {
        activo.getLecturas().add(new LecturaContador(LocalDateTime.now(), BigDecimal.TEN, idAdmin));
        return activos.save(activo);
    }

    protected Repuesto repuesto(String codigo) {
        return repuestos.save(new Repuesto(codigo, "Repuesto " + codigo, "ud"));
    }

    protected MockHttpSession admin() throws Exception {
        return entrar("t_admin");
    }

    protected MockHttpSession entrar(String username) throws Exception {
        var resultado = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"" + username + "\",\"contrasena\":\"" + CONTRASENA + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) resultado.getRequest().getSession(false);
    }

    private Long crearUsuario(String username, Rol rol) {
        return usuarios.save(new Usuario(username, "Usuario " + username, codificador.encode(CONTRASENA), rol)).getId();
    }
}

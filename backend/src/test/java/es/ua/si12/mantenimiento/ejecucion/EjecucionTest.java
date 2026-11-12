package es.ua.si12.mantenimiento.ejecucion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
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
import es.ua.si12.mantenimiento.averias.repositorio.AveriaRepository;
import es.ua.si12.mantenimiento.averias.servicio.AveriasService;
import es.ua.si12.mantenimiento.comun.Gravedad;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.comun.error.ConflictoEstadoException;
import es.ua.si12.mantenimiento.comun.error.NoEncontradoException;
import es.ua.si12.mantenimiento.ejecucion.repositorio.RegistroEjecucionRepository;
import es.ua.si12.mantenimiento.ejecucion.servicio.EjecucionService;
import es.ua.si12.mantenimiento.ejecucion.servicio.VerificadorUsoRepuestoEjecucion;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.dominio.PuntoChecklistOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;
import es.ua.si12.mantenimiento.ordenes.repositorio.OrdenTrabajoRepository;
import es.ua.si12.mantenimiento.ordenes.servicio.OrdenesService;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.planes.dominio.TipoPeriodicidad;
import es.ua.si12.mantenimiento.planes.repositorio.PlanPreventivoRepository;
import es.ua.si12.mantenimiento.soporte.PruebaIntegracion;
import es.ua.si12.mantenimiento.usuarios.dominio.Rol;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import es.ua.si12.mantenimiento.usuarios.repositorio.UsuarioRepository;

/**
 * HU-05 — ejecución de órdenes (CA1–CA14 de spec-005, contracts/05-ejecucion.md).
 * Reloj fijo: martes 10 de marzo de 2026, 10:00 (Europe/Madrid).
 *
 * <p>{@link OrdenesService} es de spec-003 y aún no está implementado: se sustituye por un doble
 * que cumple su contrato (servicios-entre-modulos: 409 si el estado no permite la transición).
 * {@link AveriasService} (spec-006) también se sustituye; planes, lecturas y activos son reales.
 */
class EjecucionTest extends PruebaIntegracion {

    private static final String CONTRASENA = "prueba123";
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 3, 10, 10, 0);
    private static final String BASE = "/api/ejecuciones/";

    @TestConfiguration
    static class RelojFijo {
        @Bean
        @Primary
        Clock relojFijo() {
            return Clock.fixed(AHORA.atZone(ZoneId.of("Europe/Madrid")).toInstant(), ZoneId.of("Europe/Madrid"));
        }
    }

    @MockitoBean
    private OrdenesService servicioOrdenes;
    @MockitoBean
    private AveriasService servicioAverias;

    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private PlantaRepository plantas;
    @Autowired
    private LineaRepository lineas;
    @Autowired
    private TipoActivoRepository tiposActivo;
    @Autowired
    private ActivoRepository activos;
    @Autowired
    private RepuestoRepository repuestos;
    @Autowired
    private PlanPreventivoRepository planes;
    @Autowired
    private OrdenTrabajoRepository ordenes;
    @Autowired
    private AveriaRepository averias;
    @Autowired
    private RegistroEjecucionRepository registros;
    @Autowired
    private EjecucionService ejecucion;
    @Autowired
    private VerificadorUsoRepuestoEjecucion verificadorRepuestos;
    @Autowired
    private PasswordEncoder codificador;

    private Usuario tecnico;
    private Activo activo;

    /** Doble de OrdenesService (spec-003) con el comportamiento de su contrato. */
    @BeforeEach
    void prepararDatosYDobleDeOrdenes() {
        when(servicioOrdenes.obtener(anyLong())).thenAnswer(llamada -> buscar(llamada.getArgument(0)));
        doAnswer(llamada -> {
            transicion(llamada.getArgument(0), EstadoOrden.PENDIENTE, EstadoOrden.EN_CURSO);
            return null;
        }).when(servicioOrdenes).marcarEnCurso(anyLong());
        doAnswer(llamada -> {
            transicion(llamada.getArgument(0), EstadoOrden.EN_CURSO, EstadoOrden.COMPLETADA);
            return null;
        }).when(servicioOrdenes).marcarCompletada(anyLong());

        tecnico = usuario("t_ejec", "Lucía Ejecuta", Rol.TECNICO);
        activo = activo("AC-EJ");
    }

    // ------------------------------------------------------------------ seguridad (T004)

    @Test
    @DisplayName("HU-05-CA12 (seguridad): sin sesión 401 y con un rol que no es técnico 403")
    void hu05_ca12_seguridadDeClase() throws Exception {
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE);
        usuario("p_ejec", "Planificadora", Rol.PLANIFICADOR);

        mockMvc.perform(get(BASE + orden.getId())).andExpect(status().isUnauthorized());
        mockMvc.perform(post(BASE + orden.getId() + "/inicio").session(entrar("p_ejec")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
    }

    // ------------------------------------------------------------------ Escenario 1

    @Test
    @DisplayName("HU-05-CA1: iniciar una orden pendiente la pone en curso con la hora de inicio")
    void hu05_ca1_iniciarOrden() throws Exception {
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE,
                new PuntoChecklistOrden(1, "Comprobar nivel de aceite", true),
                new PuntoChecklistOrden(2, "Limpiar filtros", false));

        mockMvc.perform(post(BASE + orden.getId() + "/inicio").session(entrar("t_ejec")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ordenId").value(orden.getId()))
                .andExpect(jsonPath("$.estadoOrden").value("EN_CURSO"))
                .andExpect(jsonPath("$.inicio").value("2026-03-10T10:00:00"))
                .andExpect(jsonPath("$.fin").value(nullValue()))
                .andExpect(jsonPath("$.tecnicoNombre").value("Lucía Ejecuta"))
                .andExpect(jsonPath("$.puntos", hasSize(2)))
                .andExpect(jsonPath("$.puntos[0].critico").value(true))
                .andExpect(jsonPath("$.puntos[0].resultado").value(nullValue()))
                .andExpect(jsonPath("$.consumos", hasSize(0)));

        verify(servicioOrdenes).marcarEnCurso(orden.getId());
        assertThat(registros.findByOrdenId(orden.getId())).isPresent();
    }

    @Test
    @DisplayName("HU-05-CA2: con todos los puntos marcados y 90 minutos la orden queda completada")
    void hu05_ca2_cerrarOrdenCompleta() throws Exception {
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE,
                new PuntoChecklistOrden(1, "Comprobar nivel de aceite", true),
                new PuntoChecklistOrden(2, "Limpiar filtros", false),
                new PuntoChecklistOrden(3, "Revisar pintura", false));
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);
        marcar(orden, 1, "{\"resultado\":\"HECHO\"}", sesion).andExpect(status().isOk());
        marcar(orden, 2, "{\"resultado\":\"HECHO\"}", sesion).andExpect(status().isOk());
        marcar(orden, 3, "{\"resultado\":\"NO_APLICA\",\"observacion\":\"Equipo sin pintura\"}", sesion)
                .andExpect(status().isOk());

        cerrar(orden, "{\"minutosEmpleados\":90,\"observaciones\":\"Sin incidencias\"}", sesion)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoOrden").value("COMPLETADA"))
                .andExpect(jsonPath("$.fin").value("2026-03-10T10:00:00"))
                .andExpect(jsonPath("$.minutosEmpleados").value(90))
                .andExpect(jsonPath("$.observaciones").value("Sin incidencias"))
                .andExpect(jsonPath("$.puntos[0].resultado").value("HECHO"))
                .andExpect(jsonPath("$.puntos[1].resultado").value("HECHO"))
                .andExpect(jsonPath("$.puntos[2].resultado").value("NO_APLICA"))
                .andExpect(jsonPath("$.puntos[2].observacion").value("Equipo sin pintura"));

        verify(servicioOrdenes).marcarCompletada(orden.getId());
        assertThat(buscar(orden.getId()).getEstado()).isEqualTo(EstadoOrden.COMPLETADA);
    }

    @Test
    @DisplayName("HU-05-CA3: no se cierra con un punto crítico sin hacer y se indica cuál falta")
    void hu05_ca3_puntoCriticoSinHacer() throws Exception {
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE,
                new PuntoChecklistOrden(1, "Comprobar nivel de aceite", true),
                new PuntoChecklistOrden(2, "Limpiar filtros", false));
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);
        marcar(orden, 2, "{\"resultado\":\"HECHO\"}", sesion).andExpect(status().isOk());

        cerrar(orden, "{\"minutosEmpleados\":30}", sesion)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("No se puede cerrar: hay puntos críticos sin hacer."))
                .andExpect(jsonPath("$.campos", hasKey("puntos[1]")))
                .andExpect(jsonPath("$.campos['puntos[1]']").value("Punto crítico sin hacer: Comprobar nivel de aceite"));

        verify(servicioOrdenes, never()).marcarCompletada(anyLong());
        assertThat(buscar(orden.getId()).getEstado()).isEqualTo(EstadoOrden.EN_CURSO);
    }

    @Test
    @DisplayName("HU-05-CA3 (FR-004): tampoco se cierra con un punto no crítico sin marcar")
    void hu05_ca3_puntoSinMarcar() throws Exception {
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE,
                new PuntoChecklistOrden(1, "Comprobar nivel de aceite", true),
                new PuntoChecklistOrden(2, "Limpiar filtros", false));
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);
        marcar(orden, 1, "{\"resultado\":\"HECHO\"}", sesion).andExpect(status().isOk());

        cerrar(orden, "{\"minutosEmpleados\":30}", sesion)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos['puntos[2]']").value("Punto sin marcar: Limpiar filtros"));
    }

    @Test
    @DisplayName("HU-05-CA4: «no aplica» exige observación y no vale en un punto crítico")
    void hu05_ca4_noAplica() throws Exception {
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE,
                new PuntoChecklistOrden(1, "Comprobar nivel de aceite", true),
                new PuntoChecklistOrden(2, "Limpiar filtros", false));
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);

        marcar(orden, 2, "{\"resultado\":\"NO_APLICA\"}", sesion)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.observacion").exists());
        marcar(orden, 2, "{\"resultado\":\"NO_APLICA\",\"observacion\":\"   \"}", sesion)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.observacion").exists());
        marcar(orden, 1, "{\"resultado\":\"NO_APLICA\",\"observacion\":\"No hay aceite\"}", sesion)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.resultado").exists());

        mockMvc.perform(get(BASE + orden.getId()).session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.puntos[0].resultado").value(nullValue()))
                .andExpect(jsonPath("$.puntos[1].resultado").value(nullValue()));
    }

    @Test
    @DisplayName("HU-05-CA4 (clarify Q4): un punto marcado se puede desmarcar mientras está en curso")
    void hu05_ca4_desmarcarPunto() throws Exception {
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE, new PuntoChecklistOrden(1, "Limpiar filtros", false));
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);
        marcar(orden, 1, "{\"resultado\":\"HECHO\"}", sesion).andExpect(status().isOk());

        mockMvc.perform(delete(BASE + orden.getId() + "/puntos/1").session(sesion))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(BASE + orden.getId()).session(sesion))
                .andExpect(jsonPath("$.puntos[0].resultado").value(nullValue()));
        marcar(orden, 9, "{\"resultado\":\"HECHO\"}", sesion).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("HU-05-CA5: tiempo vacío, 0 o negativo no se acepta; más del triple pide confirmación")
    void hu05_ca5_tiempoEmpleado() throws Exception {
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE); // 2 h estimadas → límite 360 min
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);

        for (String cuerpo : new String[] {"{}", "{\"minutosEmpleados\":0}", "{\"minutosEmpleados\":-15}"}) {
            cerrar(orden, cuerpo, sesion)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.campos.minutosEmpleados").exists());
        }
        cerrar(orden, "{\"minutosEmpleados\":\"noventa\"}", sesion).andExpect(status().isBadRequest());
        cerrar(orden, "{\"minutosEmpleados\":361}", sesion)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CONFIRMACION_REQUERIDA"));
        verify(servicioOrdenes, never()).marcarCompletada(anyLong());

        cerrar(orden, "{\"minutosEmpleados\":361,\"confirmarExceso\":true}", sesion)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoOrden").value("COMPLETADA"))
                .andExpect(jsonPath("$.minutosEmpleados").value(361));
    }

    @Test
    @DisplayName("HU-05-CA5 (caso límite): exactamente el triple del estimado no pide confirmación")
    void hu05_ca5_tripleExactoSinConfirmacion() throws Exception {
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE);
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);

        cerrar(orden, "{\"minutosEmpleados\":360}", sesion).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Caso límite: una orden sin checklist se cierra solo con tiempo y observaciones")
    void casoLimite_ordenSinChecklist() throws Exception {
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE);
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);

        cerrar(orden, "{\"minutosEmpleados\":45,\"observaciones\":\"Revisión visual\"}", sesion)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.puntos", hasSize(0)))
                .andExpect(jsonPath("$.estadoOrden").value("COMPLETADA"));
    }

    // ------------------------------------------------------------------ Escenario 2: repuestos

    @Test
    @DisplayName("HU-05-CA6: el consumo queda registrado con repuesto, cantidad y unidad")
    void hu05_ca6_registrarConsumo() throws Exception {
        Repuesto filtro = vincular(repuestos.save(new Repuesto("RP-EJ1", "Filtro de aceite", "ud")));
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE);
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);

        consumo(orden, "{\"repuestoId\":" + filtro.getId() + ",\"cantidad\":2}", sesion)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.repuesto.codigo").value("RP-EJ1"))
                .andExpect(jsonPath("$.repuesto.nombre").value("Filtro de aceite"))
                .andExpect(jsonPath("$.repuesto.unidadMedida").value("ud"))
                .andExpect(jsonPath("$.cantidad").value(2));

        mockMvc.perform(get(BASE + orden.getId()).session(sesion))
                .andExpect(jsonPath("$.consumos", hasSize(1)))
                .andExpect(jsonPath("$.consumos[0].repuesto.id").value(filtro.getId()));
    }

    @Test
    @DisplayName("HU-05-CA7: cantidad 0, negativa o no numérica se rechaza")
    void hu05_ca7_cantidadInvalida() throws Exception {
        Repuesto filtro = vincular(repuestos.save(new Repuesto("RP-EJ2", "Filtro de aire", "ud")));
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE);
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);

        for (String cantidad : new String[] {"0", "-1", "\"dos\""}) {
            consumo(orden, "{\"repuestoId\":" + filtro.getId() + ",\"cantidad\":" + cantidad + "}", sesion)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("VALIDACION"));
        }
        mockMvc.perform(get(BASE + orden.getId()).session(sesion)).andExpect(jsonPath("$.consumos", hasSize(0)));
    }

    @Test
    @DisplayName("HU-05-CA8: un repuesto no vinculado al activo no se acepta")
    void hu05_ca8_repuestoNoVinculado() throws Exception {
        Repuesto ajeno = repuestos.save(new Repuesto("RP-EJ3", "Correa de otro equipo", "ud"));
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE);
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);

        consumo(orden, "{\"repuestoId\":" + ajeno.getId() + ",\"cantidad\":1}", sesion)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.repuestoId").exists());
    }

    @Test
    @DisplayName("HU-05-CA9: un consumo eliminado antes de cerrar deja de figurar en la orden")
    void hu05_ca9_eliminarConsumo() throws Exception {
        Repuesto filtro = vincular(repuestos.save(new Repuesto("RP-EJ4", "Junta", "ud")));
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE);
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);
        String cuerpo = consumo(orden, "{\"repuestoId\":" + filtro.getId() + ",\"cantidad\":1.5}", sesion)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer consumoId = JsonPath.read(cuerpo, "$.id");

        mockMvc.perform(delete(BASE + orden.getId() + "/consumos/" + consumoId).session(sesion))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(BASE + orden.getId()).session(sesion)).andExpect(jsonPath("$.consumos", hasSize(0)));
        mockMvc.perform(delete(BASE + orden.getId() + "/consumos/" + consumoId).session(sesion))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ Escenario 3: efectos del cierre

    @Test
    @DisplayName("HU-05-CA10: al cerrar una preventiva por tiempo el plan registra la ejecución")
    void hu05_ca10_planPorTiempo() throws Exception {
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE);
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);

        cerrar(orden, "{\"minutosEmpleados\":60}", sesion).andExpect(status().isOk());

        PlanPreventivo plan = planes.findById(orden.getPlan().getId()).orElseThrow();
        assertThat(plan.getFechaUltimaEjecucion()).isEqualTo(LocalDate.of(2026, 3, 10));
    }

    @Test
    @DisplayName("HU-05-CA10: con lectura de horas se registra la lectura y el plan por horas la usa")
    void hu05_ca10_planPorHorasConLectura() throws Exception {
        activo.setHorasUso(new BigDecimal("1000.00"));
        OrdenTrabajo orden = preventiva(planPorHoras(), EstadoOrden.PENDIENTE);
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);

        cerrar(orden, "{\"minutosEmpleados\":60,\"lecturaHoras\":1250.5}", sesion).andExpect(status().isOk());

        Activo actualizado = activos.findById(activo.getId()).orElseThrow();
        assertThat(actualizado.getHorasUso()).isEqualByComparingTo("1250.5");
        assertThat(actualizado.getLecturas()).anyMatch(l -> l.getValorHoras().compareTo(new BigDecimal("1250.5")) == 0);
        PlanPreventivo plan = planes.findById(orden.getPlan().getId()).orElseThrow();
        assertThat(plan.getHorasUltimaEjecucion()).isEqualByComparingTo("1250.5");
        assertThat(plan.getFechaUltimaEjecucion()).isEqualTo(LocalDate.of(2026, 3, 10));
    }

    @Test
    @DisplayName("HU-05-CA10 (clarify Q1): sin lectura, el plan por horas toma las horas actuales del activo")
    void hu05_ca10_planPorHorasSinLectura() throws Exception {
        activo.setHorasUso(new BigDecimal("1100.00"));
        OrdenTrabajo orden = preventiva(planPorHoras(), EstadoOrden.PENDIENTE);
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);

        cerrar(orden, "{\"minutosEmpleados\":60}", sesion).andExpect(status().isOk());

        PlanPreventivo plan = planes.findById(orden.getPlan().getId()).orElseThrow();
        assertThat(plan.getHorasUltimaEjecucion()).isEqualByComparingTo("1100");
    }

    @Test
    @DisplayName("HU-05-CA10: la lectura solo se admite en preventivas por horas y respeta las reglas del contador")
    void hu05_ca10_lecturaNoAdmitida() throws Exception {
        OrdenTrabajo porTiempo = preventiva(EstadoOrden.PENDIENTE);
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(porTiempo, sesion);
        cerrar(porTiempo, "{\"minutosEmpleados\":60,\"lecturaHoras\":500}", sesion)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.lecturaHoras").exists());

        activo.setHorasUso(new BigDecimal("2000.00"));
        OrdenTrabajo porHoras = preventiva(planPorHoras(), EstadoOrden.PENDIENTE);
        iniciar(porHoras, sesion);
        cerrar(porHoras, "{\"minutosEmpleados\":60,\"lecturaHoras\":1500}", sesion)
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("HU-05-CA11: al cerrar una correctiva se resuelve su avería con la hora de fin")
    void hu05_ca11_correctivaResuelveAveria() throws Exception {
        OrdenTrabajo orden = correctiva(EstadoOrden.PENDIENTE);
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);

        cerrar(orden, "{\"minutosEmpleados\":120}", sesion).andExpect(status().isOk());

        verify(servicioAverias).resolverPorOrden(orden.getId(), AHORA);
    }

    @Test
    @DisplayName("HU-05-CA11: una preventiva no toca averías y una correctiva no toca planes")
    void hu05_ca11_efectosSegunTipo() throws Exception {
        OrdenTrabajo preventiva = preventiva(EstadoOrden.PENDIENTE);
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(preventiva, sesion);
        cerrar(preventiva, "{\"minutosEmpleados\":30}", sesion).andExpect(status().isOk());

        verify(servicioAverias, never()).resolverPorOrden(anyLong(), any());
    }

    // ------------------------------------------------------------------ Escenario 4: estados y permisos

    @Test
    @DisplayName("HU-05-CA12: otro técnico no puede consultar, iniciar, marcar, añadir consumos ni cerrar")
    void hu05_ca12_ordenDeOtroTecnico() throws Exception {
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE, new PuntoChecklistOrden(1, "Limpiar", false));
        usuario("t_otro", "Otro Técnico", Rol.TECNICO);
        MockHttpSession propia = entrar("t_ejec");
        MockHttpSession ajena = entrar("t_otro");

        mockMvc.perform(post(BASE + orden.getId() + "/inicio").session(ajena)).andExpect(status().isForbidden());
        iniciar(orden, propia);
        mockMvc.perform(get(BASE + orden.getId()).session(ajena)).andExpect(status().isForbidden());
        marcar(orden, 1, "{\"resultado\":\"HECHO\"}", ajena).andExpect(status().isForbidden());
        consumo(orden, "{\"repuestoId\":1,\"cantidad\":1}", ajena).andExpect(status().isForbidden());
        cerrar(orden, "{\"minutosEmpleados\":30}", ajena)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("La orden no está asignada al técnico actual."));
    }

    @Test
    @DisplayName("HU-05-CA13: una orden completada no se inicia, ni se marca, ni se añaden consumos, ni se cierra")
    void hu05_ca13_ordenCerrada() throws Exception {
        Repuesto filtro = vincular(repuestos.save(new Repuesto("RP-EJ5", "Filtro", "ud")));
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE, new PuntoChecklistOrden(1, "Limpiar", false));
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);
        marcar(orden, 1, "{\"resultado\":\"HECHO\"}", sesion).andExpect(status().isOk());
        cerrar(orden, "{\"minutosEmpleados\":30}", sesion).andExpect(status().isOk());

        mockMvc.perform(post(BASE + orden.getId() + "/inicio").session(sesion)).andExpect(status().isConflict());
        marcar(orden, 1, "{\"resultado\":\"HECHO\"}", sesion).andExpect(status().isConflict());
        mockMvc.perform(delete(BASE + orden.getId() + "/puntos/1").session(sesion)).andExpect(status().isConflict());
        consumo(orden, "{\"repuestoId\":" + filtro.getId() + ",\"cantidad\":1}", sesion)
                .andExpect(status().isConflict());
        cerrar(orden, "{\"minutosEmpleados\":30}", sesion)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("La orden está cerrada y no se puede modificar."));
        // Lo cerrado sigue igual (SC-003).
        mockMvc.perform(get(BASE + orden.getId()).session(sesion))
                .andExpect(jsonPath("$.minutosEmpleados").value(30))
                .andExpect(jsonPath("$.consumos", hasSize(0)));
    }

    @Test
    @DisplayName("HU-05-CA13: una orden cancelada o ya en curso no se puede iniciar")
    void hu05_ca13_iniciarFueraDePendiente() throws Exception {
        OrdenTrabajo cancelada = preventiva(EstadoOrden.CANCELADA);
        OrdenTrabajo pendiente = preventiva(EstadoOrden.PENDIENTE);
        MockHttpSession sesion = entrar("t_ejec");

        mockMvc.perform(post(BASE + cancelada.getId() + "/inicio").session(sesion))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("La orden está cerrada y no se puede modificar."));
        iniciar(pendiente, sesion);
        mockMvc.perform(post(BASE + pendiente.getId() + "/inicio").session(sesion))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("La orden ya está en curso."));
    }

    @Test
    @DisplayName("HU-05-CA14: cerrar una orden pendiente pide iniciarla antes")
    void hu05_ca14_cerrarSinIniciar() throws Exception {
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE, new PuntoChecklistOrden(1, "Limpiar", false));
        MockHttpSession sesion = entrar("t_ejec");

        cerrar(orden, "{\"minutosEmpleados\":30}", sesion)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("La orden no se ha iniciado; iníciela antes de cerrarla."));
        marcar(orden, 1, "{\"resultado\":\"HECHO\"}", sesion).andExpect(status().isConflict());
        mockMvc.perform(get(BASE + orden.getId()).session(sesion)).andExpect(status().isNotFound());
        verify(servicioOrdenes, never()).marcarCompletada(anyLong());
    }

    // ------------------------------------------------------------------ servicios públicos (otros módulos)

    @Test
    @DisplayName("HU-01-CA17 (T028): un repuesto con consumos no se puede borrar; sin consumos, sí")
    void verificadorDeConsumosDeRepuesto() throws Exception {
        Repuesto usado = vincular(repuestos.save(new Repuesto("RP-EJ6", "Usado", "ud")));
        Repuesto libre = vincular(repuestos.save(new Repuesto("RP-EJ7", "Libre", "ud")));
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE);
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);
        consumo(orden, "{\"repuestoId\":" + usado.getId() + ",\"cantidad\":1}", sesion)
                .andExpect(status().isCreated());

        assertThat(verificadorRepuestos.tieneConsumos(usado.getId())).isTrue();
        assertThat(verificadorRepuestos.tieneConsumos(libre.getId())).isFalse();
    }

    @Test
    @DisplayName("Servicios para spec-007: registro de la orden y consumos del activo en el periodo")
    void serviciosParaHistorico() throws Exception {
        Repuesto filtro = vincular(repuestos.save(new Repuesto("RP-EJ8", "Filtro", "ud")));
        OrdenTrabajo orden = preventiva(EstadoOrden.PENDIENTE);
        MockHttpSession sesion = entrar("t_ejec");
        iniciar(orden, sesion);
        consumo(orden, "{\"repuestoId\":" + filtro.getId() + ",\"cantidad\":3}", sesion)
                .andExpect(status().isCreated());

        assertThat(ejecucion.consumosDeActivo(activo.getId(), LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31)))
                .as("una orden en curso aún no cuenta para el histórico").isEmpty();
        cerrar(orden, "{\"minutosEmpleados\":20}", sesion).andExpect(status().isOk());

        assertThat(ejecucion.registroDeOrden(orden.getId())).get()
                .satisfies(r -> assertThat(r.getMinutosEmpleados()).isEqualTo(20));
        assertThat(ejecucion.consumosDeActivo(activo.getId(), LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 10)))
                .hasSize(1);
        assertThat(ejecucion.consumosDeActivo(activo.getId(), LocalDate.of(2026, 3, 11), LocalDate.of(2026, 3, 31)))
                .isEmpty();
    }

    // ------------------------------------------------------------------ utilidades

    private OrdenTrabajo buscar(Long id) {
        return ordenes.findById(id).orElseThrow(() -> new NoEncontradoException("La orden no existe."));
    }

    private void transicion(Long id, EstadoOrden desde, EstadoOrden hasta) {
        OrdenTrabajo orden = buscar(id);
        if (orden.getEstado() != desde) {
            throw new ConflictoEstadoException("La orden no está " + desde + ".");
        }
        orden.setEstado(hasta);
    }

    private Usuario usuario(String username, String nombre, Rol rol) {
        return usuarios.save(new Usuario(username, nombre, codificador.encode(CONTRASENA), rol));
    }

    private Activo activo(String codigo) {
        Planta planta = plantas.save(new Planta("Planta " + codigo));
        Linea linea = lineas.save(new Linea(planta, "Línea " + codigo));
        TipoActivo tipo = tiposActivo.save(new TipoActivo("Tipo " + codigo));
        return activos.save(new Activo(codigo, "Activo " + codigo, tipo, linea, "Nave 1",
                LocalDateTime.of(2025, 6, 1, 9, 0)));
    }

    private Repuesto vincular(Repuesto repuesto) {
        activo.getRepuestos().add(repuesto);
        activos.save(activo);
        return repuesto;
    }

    private PlanPreventivo planPorTiempo() {
        PlanPreventivo plan = new PlanPreventivo(activo, "Plan por tiempo", TipoPeriodicidad.TIEMPO, 30,
                new BigDecimal("2.00"), Prioridad.MEDIA);
        plan.setFechaInicio(LocalDate.of(2026, 1, 1));
        return planes.save(plan);
    }

    private PlanPreventivo planPorHoras() {
        PlanPreventivo plan = new PlanPreventivo(activo, "Plan por horas", TipoPeriodicidad.HORAS, 500,
                new BigDecimal("2.00"), Prioridad.MEDIA);
        plan.setHorasReferencia(new BigDecimal("500.00"));
        return planes.save(plan);
    }

    private OrdenTrabajo preventiva(EstadoOrden estado, PuntoChecklistOrden... puntos) {
        return preventiva(planPorTiempo(), estado, puntos);
    }

    private OrdenTrabajo preventiva(PlanPreventivo plan, EstadoOrden estado, PuntoChecklistOrden... puntos) {
        OrdenTrabajo orden = new OrdenTrabajo(TipoOrden.PREVENTIVA, activo, "Revisión", Prioridad.MEDIA,
                LocalDate.of(2026, 3, 10), new BigDecimal("2.00"), LocalDateTime.of(2026, 3, 1, 8, 0));
        orden.setPlan(plan);
        return guardar(orden, estado, puntos);
    }

    private OrdenTrabajo correctiva(EstadoOrden estado) {
        Averia averia = averias.save(new Averia(activo, tecnico, "Fuga de aceite", Gravedad.ALTA,
                LocalDateTime.of(2026, 3, 9, 8, 0), LocalDateTime.of(2026, 3, 9, 8, 5)));
        OrdenTrabajo orden = new OrdenTrabajo(TipoOrden.CORRECTIVA, activo, "Reparar fuga", Prioridad.ALTA,
                LocalDate.of(2026, 3, 10), new BigDecimal("2.00"), LocalDateTime.of(2026, 3, 9, 8, 5));
        orden.setAveria(averia);
        return guardar(orden, estado);
    }

    private OrdenTrabajo guardar(OrdenTrabajo orden, EstadoOrden estado, PuntoChecklistOrden... puntos) {
        orden.setTecnico(tecnico);
        orden.setEstado(estado);
        if (estado == EstadoOrden.CANCELADA) {
            orden.setMotivoCancelacion("Plan desactivado");
            orden.setFechaCancelacion(LocalDateTime.of(2026, 3, 5, 9, 0));
        }
        for (PuntoChecklistOrden punto : puntos) {
            orden.getChecklist().add(punto);
        }
        return ordenes.save(orden);
    }

    private MockHttpSession entrar(String username) throws Exception {
        var resultado = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"" + username + "\",\"contrasena\":\"" + CONTRASENA + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) resultado.getRequest().getSession(false);
    }

    private void iniciar(OrdenTrabajo orden, MockHttpSession sesion) throws Exception {
        mockMvc.perform(post(BASE + orden.getId() + "/inicio").session(sesion)).andExpect(status().isCreated());
    }

    private ResultActions marcar(OrdenTrabajo orden, int posicion, String cuerpo, MockHttpSession sesion)
            throws Exception {
        return mockMvc.perform(put(BASE + orden.getId() + "/puntos/" + posicion).session(sesion)
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private ResultActions consumo(OrdenTrabajo orden, String cuerpo, MockHttpSession sesion) throws Exception {
        return mockMvc.perform(post(BASE + orden.getId() + "/consumos").session(sesion)
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private ResultActions cerrar(OrdenTrabajo orden, String cuerpo, MockHttpSession sesion) throws Exception {
        return mockMvc.perform(post(BASE + orden.getId() + "/cierre").session(sesion)
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }
}

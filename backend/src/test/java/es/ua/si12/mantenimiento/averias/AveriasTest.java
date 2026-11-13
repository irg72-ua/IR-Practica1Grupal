package es.ua.si12.mantenimiento.averias;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.activos.dominio.Linea;
import es.ua.si12.mantenimiento.activos.dominio.Planta;
import es.ua.si12.mantenimiento.activos.dominio.TipoActivo;
import es.ua.si12.mantenimiento.activos.repositorio.ActivoRepository;
import es.ua.si12.mantenimiento.activos.repositorio.LineaRepository;
import es.ua.si12.mantenimiento.activos.repositorio.PlantaRepository;
import es.ua.si12.mantenimiento.activos.repositorio.TipoActivoRepository;
import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.averias.dominio.EstadoAveria;
import es.ua.si12.mantenimiento.averias.repositorio.AveriaRepository;
import es.ua.si12.mantenimiento.averias.repositorio.AvisoRepository;
import es.ua.si12.mantenimiento.averias.servicio.AveriasService;
import es.ua.si12.mantenimiento.averias.servicio.VerificadorUsoActivoAverias;
import es.ua.si12.mantenimiento.comun.Gravedad;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;
import es.ua.si12.mantenimiento.ordenes.repositorio.OrdenTrabajoRepository;
import es.ua.si12.mantenimiento.soporte.PruebaIntegracion;
import es.ua.si12.mantenimiento.usuarios.dominio.Rol;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import es.ua.si12.mantenimiento.usuarios.repositorio.UsuarioRepository;

/**
 * HU-06 — reporte de averías y avisos urgentes (CA1–CA12 de spec-006, contracts/06-averias.md) y
 * servicios públicos del módulo (resolverPorOrden, consultas por periodo y verificador de uso).
 * Reloj fijo: martes 10 de marzo de 2026, 10:00 (Europe/Madrid). Servicios de otras specs reales.
 */
class AveriasTest extends PruebaIntegracion {

    private static final String CONTRASENA = "prueba123";
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 3, 10, 10, 0);

    @TestConfiguration
    static class RelojFijo {
        @Bean
        @Primary
        Clock relojFijo() {
            return Clock.fixed(AHORA.atZone(ZoneId.of("Europe/Madrid")).toInstant(), ZoneId.of("Europe/Madrid"));
        }
    }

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
    private AveriaRepository averias;
    @Autowired
    private AvisoRepository avisos;
    @Autowired
    private OrdenTrabajoRepository ordenes;
    @Autowired
    private AveriasService servicio;
    @Autowired
    private VerificadorUsoActivoAverias verificador;
    @Autowired
    private PasswordEncoder codificador;

    private Usuario tecnico;
    private Activo activo;

    @BeforeEach
    void prepararDatos() {
        tecnico = usuario("t_av", "Tomás Averías", Rol.TECNICO);
        usuario("p_av", "Paula Planifica", Rol.PLANIFICADOR);
        usuario("p_av2", "Pedro Planifica", Rol.PLANIFICADOR);
        usuario("f_av", "Fabiola Fiabilidad", Rol.RESPONSABLE_FIABILIDAD);
        usuario("a_av", "Adrián Admin", Rol.ADMIN_DATOS_MAESTROS);
        activo = activo("AV-01");
    }

    // ------------------------------------------------------------------ Escenario 1: reportar

    @Test
    @DisplayName("HU-06-CA1: reportar una avería media la deja abierta y pone el activo en avería")
    void hu06_ca1_reportarAveriaMedia() throws Exception {
        String cuerpo = reportar(entrar("t_av"), activo.getId(), "Ruido metálico en el reductor", "MEDIA", null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("ABIERTA"))
                .andExpect(jsonPath("$.gravedad").value("MEDIA"))
                .andExpect(jsonPath("$.descripcion").value("Ruido metálico en el reductor"))
                .andExpect(jsonPath("$.fechaDeteccion").value("2026-03-10T10:00:00"))
                .andExpect(jsonPath("$.reportadaPor.nombreCompleto").value("Tomás Averías"))
                .andExpect(jsonPath("$.activo.codigo").value("AV-01"))
                .andExpect(jsonPath("$.activo.tipo.nombre").value("Tipo AV-01"))
                .andExpect(jsonPath("$.avisos", hasSize(0)))
                .andReturn().getResponse().getContentAsString();

        Averia averia = averias.findById(id(cuerpo)).orElseThrow();
        assertThat(averia.getReportadaPor().getId()).isEqualTo(tecnico.getId());
        assertThat(averia.getFechaRegistro()).isEqualTo(AHORA);
        assertThat(activos.findById(activo.getId()).orElseThrow().getEstado()).isEqualTo(EstadoActivo.EN_AVERIA);
    }

    @Test
    @DisplayName("HU-06-CA2: la avería media crea una correctiva pendiente, sin técnico y de prioridad media")
    void hu06_ca2_ordenCorrectiva() throws Exception {
        String cuerpo = reportar(entrar("t_av"), activo.getId(), "Correa desgastada", "MEDIA", null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ordenCorrectiva.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.ordenCorrectiva.prioridad").value("MEDIA"))
                .andReturn().getResponse().getContentAsString();

        OrdenTrabajo orden = ordenes.findById(((Integer) JsonPath.read(cuerpo, "$.ordenCorrectiva.id")).longValue())
                .orElseThrow();
        assertThat(orden.getTipo()).isEqualTo(TipoOrden.CORRECTIVA);
        assertThat(orden.getTecnico()).isNull();
        assertThat(orden.getAveria().getId()).isEqualTo(id(cuerpo));
    }

    @Test
    @DisplayName("HU-06-CA2 (FR-002, SC-003): toda gravedad crea su correctiva con prioridad igual a la gravedad")
    void hu06_ca2_prioridadIgualAGravedad() throws Exception {
        MockHttpSession sesion = entrar("t_av");
        for (Gravedad gravedad : Gravedad.values()) {
            Activo otro = activo("AV-" + gravedad);
            reportar(sesion, otro.getId(), "Fallo " + gravedad, gravedad.name(), null)
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.ordenCorrectiva.prioridad").value(Prioridad.valueOf(gravedad.name()).name()));
        }
    }

    @Test
    @DisplayName("HU-06-CA3: sin activo, sin descripción o sin gravedad no se registra y se indica qué falta")
    void hu06_ca3_camposObligatorios() throws Exception {
        MockHttpSession sesion = entrar("t_av");
        enviar(sesion, "{\"descripcion\":\"Fuga\",\"gravedad\":\"BAJA\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.activoId").exists());
        enviar(sesion, "{\"activoId\":" + activo.getId() + ",\"descripcion\":\"   \",\"gravedad\":\"BAJA\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.descripcion").exists());
        enviar(sesion, "{\"activoId\":" + activo.getId() + ",\"descripcion\":\"Fuga\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.gravedad").exists());

        assertThat(averias.count()).isZero();
        assertThat(activos.findById(activo.getId()).orElseThrow().getEstado()).isEqualTo(EstadoActivo.OPERATIVO);
    }

    @Test
    @DisplayName("HU-06-CA4: la detección por defecto es ahora, se admite una pasada y se rechaza una futura")
    void hu06_ca4_fechaDeteccion() throws Exception {
        MockHttpSession sesion = entrar("t_av");
        reportar(sesion, activo.getId(), "Detectada hace dos días", "BAJA", "2026-03-08T07:30:00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fechaDeteccion").value("2026-03-08T07:30:00"));
        reportar(sesion, activo.getId(), "Detectada mañana", "BAJA", "2026-03-10T10:01:00")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.fechaDeteccion").exists());

        assertThat(averias.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("HU-06-CA5: un activo dado de baja no admite averías (409) y no se crea nada")
    void hu06_ca5_activoDeBaja() throws Exception {
        activo.setEstado(EstadoActivo.DE_BAJA);
        activo.setFechaBaja(LocalDateTime.of(2026, 3, 1, 9, 0));
        activos.save(activo);

        reportar(entrar("t_av"), activo.getId(), "No arranca", "ALTA", null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El activo AV-01 está dado de baja."));
        assertThat(averias.count()).isZero();
        assertThat(ordenes.findAll()).noneMatch(o -> o.getActivo().getId().equals(activo.getId()));
    }

    @Test
    @DisplayName("Caso límite (clarify Q4): una segunda avería en un activo en avería se registra con aviso")
    void casoLimite_segundaAveriaAbierta() throws Exception {
        MockHttpSession sesion = entrar("t_av");
        reportar(sesion, activo.getId(), "Primera avería", "BAJA", null).andExpect(status().isCreated());

        reportar(sesion, activo.getId(), "Segunda avería", "ALTA", null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.avisos", hasSize(1)))
                .andExpect(jsonPath("$.avisos[0]").value("El activo ya tenía otra avería abierta; se registra igualmente."));

        assertThat(averias.findByActivoIdAndEstadoOrderByFechaDeteccionAscIdAsc(activo.getId(), EstadoAveria.ABIERTA))
                .hasSize(2);
        assertThat(activos.findById(activo.getId()).orElseThrow().getEstado()).isEqualTo(EstadoActivo.EN_AVERIA);
    }

    @Test
    @DisplayName("HU-06-CA2 (clarify Q2): un planificador también puede reportar una avería")
    void hu06_planificadorReporta() throws Exception {
        reportar(entrar("p_av"), activo.getId(), "Visto en la ronda", "BAJA", null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reportadaPor.nombreCompleto").value("Paula Planifica"));
    }

    // ------------------------------------------------------------------ Escenario 2: aviso urgente

    @Test
    @DisplayName("HU-06-CA6: una avería crítica crea un aviso no leído y una correctiva de prioridad crítica")
    void hu06_ca6_averiaCritica() throws Exception {
        String cuerpo = reportar(entrar("t_av"), activo.getId(), "Rotura del eje principal", "CRITICA", null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ordenCorrectiva.prioridad").value("CRITICA"))
                .andReturn().getResponse().getContentAsString();
        Integer ordenId = JsonPath.read(cuerpo, "$.ordenCorrectiva.id");

        assertThat(avisos.count()).isEqualTo(1);
        mockMvc.perform(get("/api/avisos").session(entrar("p_av")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].leido").value(false))
                .andExpect(jsonPath("$[0].leidoPor").value(nullValue()))
                .andExpect(jsonPath("$[0].fechaHora").value("2026-03-10T10:00:00"))
                .andExpect(jsonPath("$[0].averia.descripcion").value("Rotura del eje principal"))
                .andExpect(jsonPath("$[0].averia.gravedad").value("CRITICA"))
                .andExpect(jsonPath("$[0].activo.codigo").value("AV-01"))
                .andExpect(jsonPath("$[0].activo.ubicacion").value("Nave 3"))
                .andExpect(jsonPath("$[0].activo.linea.nombre").value("Línea AV-01"))
                .andExpect(jsonPath("$[0].activo.planta.nombre").value("Planta AV-01"))
                .andExpect(jsonPath("$[0].ordenCorrectivaId").value(ordenId));
    }

    @Test
    @DisplayName("HU-06-CA7: el planificador ve el total de no leídos y los avisos del más reciente al más antiguo")
    void hu06_ca7_bandejaYTotal() throws Exception {
        MockHttpSession tecnicoSesion = entrar("t_av");
        reportar(tecnicoSesion, activo("AV-A").getId(), "Primera crítica", "CRITICA", "2026-03-10T08:00:00");
        String segunda = reportar(tecnicoSesion, activo("AV-B").getId(), "Segunda crítica", "CRITICA", null)
                .andReturn().getResponse().getContentAsString();
        MockHttpSession planificador = entrar("p_av");

        mockMvc.perform(get("/api/avisos/no-leidos/total").session(planificador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2));
        String lista = mockMvc.perform(get("/api/avisos").session(planificador))
                .andExpect(jsonPath("$", hasSize(2)))
                .andReturn().getResponse().getContentAsString();
        Integer primeroId = JsonPath.read(lista, "$[0].id");
        Integer segundoId = JsonPath.read(lista, "$[1].id");
        assertThat(primeroId).as("mismo instante: el último creado primero").isGreaterThan(segundoId);
        assertThat((Integer) JsonPath.read(lista, "$[0].averia.id")).isEqualTo(id(segunda).intValue());

        mockMvc.perform(post("/api/avisos/" + segundoId + "/lectura").session(planificador)).andExpect(status().isOk());
        mockMvc.perform(get("/api/avisos?soloNoLeidos=true").session(planificador))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(primeroId));
    }

    @Test
    @DisplayName("HU-06-CA8: marcar un aviso como leído lo saca del total, es común e idempotente")
    void hu06_ca8_marcarLeido() throws Exception {
        reportar(entrar("t_av"), activo.getId(), "Incendio en el motor", "CRITICA", null);
        Long avisoId = avisos.findAll().get(0).getId();
        MockHttpSession paula = entrar("p_av");

        mockMvc.perform(post("/api/avisos/" + avisoId + "/lectura").session(paula))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leido").value(true))
                .andExpect(jsonPath("$.leidoPor.nombreCompleto").value("Paula Planifica"))
                .andExpect(jsonPath("$.fechaLectura").value("2026-03-10T10:00:00"))
                .andExpect(jsonPath("$.ordenCorrectivaId").exists());
        mockMvc.perform(get("/api/avisos/no-leidos/total").session(paula)).andExpect(jsonPath("$.total").value(0));

        mockMvc.perform(post("/api/avisos/" + avisoId + "/lectura").session(entrar("p_av2")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leidoPor.nombreCompleto").value("Paula Planifica"));
        mockMvc.perform(post("/api/avisos/999999/lectura").session(paula)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("HU-06-CA9: las averías baja, media y alta no generan aviso urgente (sí correctiva)")
    void hu06_ca9_sinAvisoSiNoEsCritica() throws Exception {
        MockHttpSession sesion = entrar("t_av");
        for (String gravedad : new String[] {"BAJA", "MEDIA", "ALTA"}) {
            reportar(sesion, activo("AV-" + gravedad).getId(), "Fallo " + gravedad, gravedad, null)
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.ordenCorrectiva.id").exists());
        }
        assertThat(avisos.count()).isZero();
        mockMvc.perform(get("/api/avisos/no-leidos/total").session(entrar("p_av"))).andExpect(jsonPath("$.total").value(0));
    }

    // ------------------------------------------------------------------ Escenario 3: mis averías y permisos

    @Test
    @DisplayName("HU-06-CA10: «mis averías» muestra solo las propias, la más reciente primero, con su orden")
    void hu06_ca10_misAverias() throws Exception {
        MockHttpSession tomas = entrar("t_av");
        usuario("t_av2", "Otra Técnica", Rol.TECNICO);
        reportar(tomas, activo.getId(), "Antigua", "BAJA", "2026-03-01T09:00:00");
        String reciente = reportar(tomas, activo("AV-02").getId(), "Reciente", "ALTA", null)
                .andReturn().getResponse().getContentAsString();
        reportar(entrar("t_av2"), activo("AV-03").getId(), "De otra persona", "MEDIA", null);

        mockMvc.perform(get("/api/averias/mias").session(tomas))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].descripcion").value("Reciente"))
                .andExpect(jsonPath("$[0].activo.codigo").value("AV-02"))
                .andExpect(jsonPath("$[0].gravedad").value("ALTA"))
                .andExpect(jsonPath("$[0].estado").value("ABIERTA"))
                .andExpect(jsonPath("$[0].ordenCorrectiva.prioridad").value("ALTA"))
                .andExpect(jsonPath("$[1].descripcion").value("Antigua"));

        mockMvc.perform(get("/api/averias/" + id(reciente)).session(entrar("t_av2"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/averias/" + id(reciente)).session(entrar("p_av")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descripcion").value("Reciente"));
        mockMvc.perform(get("/api/averias/999999").session(tomas)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("HU-06-CA11: el responsable de fiabilidad y el administrador no pueden reportar averías")
    void hu06_ca11_rolesSinPermisoParaReportar() throws Exception {
        for (String usuario : new String[] {"f_av", "a_av"}) {
            reportar(entrar(usuario), activo.getId(), "Intento", "BAJA", null)
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
        }
        mockMvc.perform(post("/api/averias").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        assertThat(averias.count()).isZero();
    }

    @Test
    @DisplayName("HU-06-CA12: quien no es planificador no puede ver ni marcar avisos")
    void hu06_ca12_avisosSoloPlanificador() throws Exception {
        mockMvc.perform(get("/api/avisos")).andExpect(status().isUnauthorized());
        for (String usuario : new String[] {"t_av", "f_av", "a_av"}) {
            MockHttpSession sesion = entrar(usuario);
            mockMvc.perform(get("/api/avisos").session(sesion)).andExpect(status().isForbidden());
            mockMvc.perform(get("/api/avisos/no-leidos/total").session(sesion)).andExpect(status().isForbidden());
            mockMvc.perform(post("/api/avisos/1/lectura").session(sesion)).andExpect(status().isForbidden());
        }
    }

    // ------------------------------------------------------------------ servicios para otras specs

    @Test
    @DisplayName("HU-05-CA11 (servicio de spec-006): resolver la última avería abierta devuelve el activo a operativo")
    void resolverPorOrden_ultimaAbierta() throws Exception {
        MockHttpSession sesion = entrar("t_av");
        String primera = reportar(sesion, activo.getId(), "Primera", "BAJA", null).andReturn().getResponse()
                .getContentAsString();
        String segunda = reportar(sesion, activo.getId(), "Segunda", "MEDIA", null).andReturn().getResponse()
                .getContentAsString();
        LocalDateTime fin = AHORA.plusHours(2);

        servicio.resolverPorOrden(ordenId(primera), fin);
        Averia resuelta = averias.findById(id(primera)).orElseThrow();
        assertThat(resuelta.getEstado()).isEqualTo(EstadoAveria.RESUELTA);
        assertThat(resuelta.getFechaResolucion()).isEqualTo(fin);
        assertThat(activos.findById(activo.getId()).orElseThrow().getEstado())
                .as("aún queda otra abierta").isEqualTo(EstadoActivo.EN_AVERIA);

        servicio.resolverPorOrden(ordenId(segunda), fin);
        assertThat(activos.findById(activo.getId()).orElseThrow().getEstado()).isEqualTo(EstadoActivo.OPERATIVO);
    }

    @Test
    @DisplayName("HU-05-CA11 (servicio de spec-006): una orden que no viene de una avería no cambia nada")
    void resolverPorOrden_ordenSinAveria() {
        servicio.resolverPorOrden(999999L, AHORA);
        assertThat(averias.count()).isZero();
    }

    @Test
    @DisplayName("Servicios para spec-008: averías abiertas de un activo y averías por periodo y planta")
    void consultasPorPeriodo() throws Exception {
        MockHttpSession sesion = entrar("t_av");
        Activo otroDePlanta = activo("AV-OTRA");
        reportar(sesion, activo.getId(), "Febrero", "BAJA", "2026-02-15T10:00:00");
        reportar(sesion, activo.getId(), "Marzo", "ALTA", "2026-03-09T23:30:00");
        reportar(sesion, otroDePlanta.getId(), "Marzo en otra planta", "MEDIA", "2026-03-05T12:00:00");

        assertThat(servicio.abiertasDeActivo(activo.getId())).extracting(Averia::getDescripcion)
                .containsExactly("Febrero", "Marzo");
        assertThat(servicio.deActivoEnPeriodo(activo.getId(), LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 9)))
                .extracting(Averia::getDescripcion).containsExactly("Marzo");
        assertThat(servicio.averiasEnPeriodo(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31), null))
                .extracting(Averia::getDescripcion).containsExactly("Marzo en otra planta", "Marzo");
        Long plantaId = activo.getLinea().getPlanta().getId();
        assertThat(servicio.averiasEnPeriodo(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 3, 31), plantaId))
                .extracting(Averia::getDescripcion).containsExactly("Febrero", "Marzo");
    }

    @Test
    @DisplayName("HU-01-CA6/CA7 (verificador de spec-006): un activo con averías tiene datos asociados")
    void verificadorDeUsoDelActivo() throws Exception {
        Activo sinAverias = activo("AV-LIMPIO");
        reportar(entrar("t_av"), activo.getId(), "Fallo", "BAJA", null);

        assertThat(verificador.tieneDatosAsociados(activo.getId())).isTrue();
        assertThat(verificador.tieneDatosAsociados(sinAverias.getId())).isFalse();
    }

    // ------------------------------------------------------------------ utilidades

    private Usuario usuario(String username, String nombre, Rol rol) {
        return usuarios.save(new Usuario(username, nombre, codificador.encode(CONTRASENA), rol));
    }

    private Activo activo(String codigo) {
        Planta planta = plantas.save(new Planta("Planta " + codigo));
        Linea linea = lineas.save(new Linea(planta, "Línea " + codigo));
        TipoActivo tipo = tiposActivo.save(new TipoActivo("Tipo " + codigo));
        return activos.save(new Activo(codigo, "Activo " + codigo, tipo, linea, "Nave 3",
                LocalDateTime.of(2025, 6, 1, 9, 0)));
    }

    private MockHttpSession entrar(String username) throws Exception {
        var resultado = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"" + username + "\",\"contrasena\":\"" + CONTRASENA + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) resultado.getRequest().getSession(false);
    }

    private ResultActions enviar(MockHttpSession sesion, String cuerpo) throws Exception {
        return mockMvc.perform(post("/api/averias").session(sesion).contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo));
    }

    private ResultActions reportar(MockHttpSession sesion, Long activoId, String descripcion, String gravedad,
            String fechaDeteccion) throws Exception {
        String fecha = fechaDeteccion == null ? "" : ",\"fechaDeteccion\":\"" + fechaDeteccion + "\"";
        return enviar(sesion, "{\"activoId\":" + activoId + ",\"descripcion\":\"" + descripcion
                + "\",\"gravedad\":\"" + gravedad + "\"" + fecha + "}");
    }

    private static Long id(String cuerpo) {
        return ((Integer) JsonPath.read(cuerpo, "$.id")).longValue();
    }

    private static Long ordenId(String cuerpo) {
        return ((Integer) JsonPath.read(cuerpo, "$.ordenCorrectiva.id")).longValue();
    }
}

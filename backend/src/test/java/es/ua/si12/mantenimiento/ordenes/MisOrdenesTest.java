package es.ua.si12.mantenimiento.ordenes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.jayway.jsonpath.JsonPath;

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
import es.ua.si12.mantenimiento.averias.repositorio.AveriaRepository;
import es.ua.si12.mantenimiento.comun.Gravedad;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.dominio.PuntoChecklistOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;
import es.ua.si12.mantenimiento.ordenes.repositorio.OrdenTrabajoRepository;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.planes.dominio.TipoPeriodicidad;
import es.ua.si12.mantenimiento.planes.repositorio.PlanPreventivoRepository;
import es.ua.si12.mantenimiento.soporte.PruebaIntegracion;
import es.ua.si12.mantenimiento.usuarios.dominio.Rol;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import es.ua.si12.mantenimiento.usuarios.repositorio.UsuarioRepository;

/**
 * HU-04 — «mis órdenes»: lista, filtros, detalle y permisos (CA1–CA10 de spec-004).
 * Reloj fijo: martes 10 de marzo de 2026 (semana en curso: lun 9 → dom 15).
 */
class MisOrdenesTest extends PruebaIntegracion {

    private static final String CONTRASENA = "prueba123";
    private static final LocalDate MARTES = LocalDate.of(2026, 3, 10);
    private static final LocalDate LUNES = LocalDate.of(2026, 3, 9);
    private static final LocalDate SEMANA_ANTERIOR = LocalDate.of(2026, 3, 3);

    @TestConfiguration
    static class RelojFijo {
        @Bean
        @Primary
        Clock relojFijo() {
            LocalDateTime momento = LocalDateTime.of(2026, 3, 10, 10, 0);
            return Clock.fixed(momento.atZone(ZoneId.of("Europe/Madrid")).toInstant(),
                    ZoneId.of("Europe/Madrid"));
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
    private OrdenTrabajoRepository ordenes;
    @Autowired
    private PlanPreventivoRepository planes;
    @Autowired
    private AveriaRepository averias;
    @Autowired
    private RepuestoRepository repuestos;
    @Autowired
    private PasswordEncoder codificador;

    @Test
    @DisplayName("HU-04-CA1: la lista sale ordenada por prioridad CRITICA, ALTA, BAJA")
    void hu04_ca1_listaOrdenadaPorPrioridad() throws Exception {
        Usuario tecnico = usuario("t_ca1", "Técnico CA1", Rol.TECNICO);
        Activo activo = activo("AC-CA1");
        preventiva(activo, tecnico, Prioridad.BAJA, MARTES, EstadoOrden.PENDIENTE);
        preventiva(activo, tecnico, Prioridad.CRITICA, MARTES, EstadoOrden.PENDIENTE);
        preventiva(activo, tecnico, Prioridad.ALTA, MARTES, EstadoOrden.EN_CURSO);

        mockMvc.perform(get("/api/mis-ordenes").session(entrar("t_ca1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido", hasSize(3)))
                .andExpect(jsonPath("$.contenido[0].prioridad").value("CRITICA"))
                .andExpect(jsonPath("$.contenido[1].prioridad").value("ALTA"))
                .andExpect(jsonPath("$.contenido[2].prioridad").value("BAJA"));
    }

    @Test
    @DisplayName("HU-04-CA2: a igual prioridad, la fecha programada más antigua aparece primero")
    void hu04_ca2_mismaPrioridadSeOrdenaPorFecha() throws Exception {
        Usuario tecnico = usuario("t_ca2", "Técnico CA2", Rol.TECNICO);
        Activo activo = activo("AC-CA2");
        OrdenTrabajo diez = preventiva(activo, tecnico, Prioridad.ALTA, MARTES, EstadoOrden.PENDIENTE);
        OrdenTrabajo cinco = preventiva(activo, tecnico, Prioridad.ALTA, LocalDate.of(2026, 3, 5),
                EstadoOrden.PENDIENTE);

        String cuerpo = mockMvc.perform(get("/api/mis-ordenes").session(entrar("t_ca2")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido", hasSize(2)))
                .andExpect(jsonPath("$.contenido[0].fechaProgramada").value("2026-03-05"))
                .andExpect(jsonPath("$.contenido[1].fechaProgramada").value("2026-03-10"))
                .andReturn().getResponse().getContentAsString();

        List<Long> ids = idsDe(cuerpo);
        assertThat(ids).containsExactly(cinco.getId(), diez.getId());
    }

    @Test
    @DisplayName("HU-04-CA3: cada fila incluye la ubicación completa del activo y su técnico")
    void hu04_ca3_ubicacionCompletaDelActivo() throws Exception {
        Usuario tecnico = usuario("t_ca3", "Ana Técnica", Rol.TECNICO);
        Activo activo = activo("AC-CA3");
        preventiva(activo, tecnico, Prioridad.MEDIA, MARTES, EstadoOrden.PENDIENTE);

        String cuerpo = mockMvc.perform(get("/api/mis-ordenes").session(entrar("t_ca3")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido[0].activo.planta.nombre").value("Planta AC-CA3"))
                .andExpect(jsonPath("$.contenido[0].activo.linea.nombre").value("Línea AC-CA3"))
                .andExpect(jsonPath("$.contenido[0].activo.codigo").value("AC-CA3"))
                .andExpect(jsonPath("$.contenido[0].activo.nombre").value("Activo AC-CA3"))
                .andExpect(jsonPath("$.contenido[0].activo.ubicacion").value("Nave 2, columna 4"))
                .andExpect(jsonPath("$.contenido[0].tecnico.nombreCompleto").value("Ana Técnica"))
                .andExpect(jsonPath("$.contenido[0].tipo").value("PREVENTIVA"))
                .andExpect(jsonPath("$.contenido[0].estado").value("PENDIENTE"))
                .andReturn().getResponse().getContentAsString();

        assertThat(cuerpo).contains("\"duracionEstimadaHoras\":2.00");
    }

    @Test
    @DisplayName("HU-04-CA3 (contrato 03, B3): la lista y el detalle indican si el activo está dado de baja")
    void hu04_ca3_activoDeBaja() throws Exception {
        Usuario tecnico = usuario("t_baja", "Técnico Baja", Rol.TECNICO);
        Activo deBaja = activo("AC-BAJA");
        Activo operativo = activo("AC-OPER");
        OrdenTrabajo ordenBaja = preventiva(deBaja, tecnico, Prioridad.ALTA, MARTES, EstadoOrden.PENDIENTE);
        OrdenTrabajo ordenOperativa = preventiva(operativo, tecnico, Prioridad.BAJA, MARTES, EstadoOrden.PENDIENTE);
        deBaja.setEstado(EstadoActivo.DE_BAJA);
        deBaja.setFechaBaja(LocalDateTime.of(2026, 3, 9, 12, 0));
        activos.save(deBaja);
        MockHttpSession sesion = entrar("t_baja");

        mockMvc.perform(get("/api/mis-ordenes").session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido[0].id").value(ordenBaja.getId()))
                .andExpect(jsonPath("$.contenido[0].activoDeBaja").value(true))
                .andExpect(jsonPath("$.contenido[1].id").value(ordenOperativa.getId()))
                .andExpect(jsonPath("$.contenido[1].activoDeBaja").value(false));
        mockMvc.perform(get("/api/mis-ordenes/" + ordenBaja.getId()).session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activoDeBaja").value(true));
    }

    @Test
    @DisplayName("HU-04-CA4: las órdenes COMPLETADA y CANCELADA no aparecen en la lista")
    void hu04_ca4_lasCerradasNoAparecenEnLaLista() throws Exception {
        Usuario tecnico = usuario("t_ca4", "Técnico CA4", Rol.TECNICO);
        Activo activo = activo("AC-CA4");
        OrdenTrabajo abierta = preventiva(activo, tecnico, Prioridad.BAJA, MARTES, EstadoOrden.PENDIENTE);
        OrdenTrabajo completada = preventiva(activo, tecnico, Prioridad.CRITICA, MARTES,
                EstadoOrden.COMPLETADA);
        OrdenTrabajo cancelada = preventiva(activo, tecnico, Prioridad.ALTA, MARTES,
                EstadoOrden.CANCELADA);

        String cuerpo = mockMvc.perform(get("/api/mis-ordenes").session(entrar("t_ca4")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido", hasSize(1)))
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andReturn().getResponse().getContentAsString();

        assertThat(idsDe(cuerpo)).containsExactly(abierta.getId())
                .doesNotContain(completada.getId(), cancelada.getId());
    }

    @Test
    @DisplayName("HU-04-CA5: abierta con fecha anterior a hoy aparece marcada como retrasada")
    void hu04_ca5_marcaDeRetrasada() throws Exception {
        Usuario tecnico = usuario("t_ca5", "Técnico CA5", Rol.TECNICO);
        Activo activo = activo("AC-CA5");
        preventiva(activo, tecnico, Prioridad.CRITICA, SEMANA_ANTERIOR, EstadoOrden.PENDIENTE);
        correctiva(activo, tecnico, Prioridad.ALTA, MARTES, EstadoOrden.EN_CURSO);

        mockMvc.perform(get("/api/mis-ordenes").session(entrar("t_ca5")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido[0].fechaProgramada").value("2026-03-03"))
                .andExpect(jsonPath("$.contenido[0].retrasada").value(true))
                .andExpect(jsonPath("$.contenido[1].fechaProgramada").value("2026-03-10"))
                .andExpect(jsonPath("$.contenido[1].retrasada").value(false));
    }

    @Test
    @DisplayName("HU-04-CA6: Hoy incluye hoy y retrasadas de cualquier semana; Esta semana solo lunes-domingo")
    void hu04_ca6_filtrosHoyYSemana() throws Exception {
        Usuario tecnico = usuario("t_ca6", "Técnico CA6", Rol.TECNICO);
        Activo activo = activo("AC-CA6");
        OrdenTrabajo hoy = preventiva(activo, tecnico, Prioridad.MEDIA, MARTES, EstadoOrden.PENDIENTE);
        OrdenTrabajo lunes = preventiva(activo, tecnico, Prioridad.MEDIA, LUNES, EstadoOrden.PENDIENTE);
        OrdenTrabajo retrasada = preventiva(activo, tecnico, Prioridad.MEDIA, SEMANA_ANTERIOR,
                EstadoOrden.PENDIENTE);
        MockHttpSession sesion = entrar("t_ca6");

        String todas = mockMvc.perform(get("/api/mis-ordenes?filtro=TODAS").session(sesion))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(idsDe(todas)).containsExactlyInAnyOrder(hoy.getId(), lunes.getId(), retrasada.getId());

        String hoyFiltro = mockMvc.perform(get("/api/mis-ordenes?filtro=HOY").session(sesion))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(idsDe(hoyFiltro)).containsExactlyInAnyOrder(hoy.getId(), lunes.getId(), retrasada.getId());

        String semana = mockMvc.perform(get("/api/mis-ordenes?filtro=SEMANA").session(sesion))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(idsDe(semana)).containsExactlyInAnyOrder(hoy.getId(), lunes.getId())
                .doesNotContain(retrasada.getId());
    }

    @Test
    @DisplayName("HU-04-CA7: el detalle de la preventiva muestra checklist y repuestos y sin avería")
    void hu04_ca7_detallePreventiva() throws Exception {
        Usuario tecnico = usuario("t_ca7p", "Técnico CA7", Rol.TECNICO);
        Activo activo = activo("AC-CA7P");
        PlanPreventivo plan = plan(activo);
        OrdenTrabajo orden = new OrdenTrabajo(TipoOrden.PREVENTIVA, activo, "Revisión general", Prioridad.ALTA,
                MARTES, new BigDecimal("2.00"), LocalDateTime.of(2026, 3, 1, 8, 0));
        orden.setPlan(plan);
        orden.setTecnico(tecnico);
        orden.setEstado(EstadoOrden.PENDIENTE);
        orden.getChecklist().add(new PuntoChecklistOrden(1, "Nivel de aceite", true));
        orden.getChecklist().add(new PuntoChecklistOrden(2, "Estado de correas", false));
        ordenes.save(orden);
        Repuesto filtro = repuestos.save(new Repuesto("RP-CA7", "Filtro hidráulico", "ud"));
        activo.getRepuestos().add(filtro);
        activos.save(activo);

        String cuerpo = mockMvc.perform(get("/api/mis-ordenes/" + orden.getId()).session(entrar("t_ca7p")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("PREVENTIVA"))
                .andExpect(jsonPath("$.checklist", hasSize(2)))
                .andExpect(jsonPath("$.checklist[0].posicion").value(1))
                .andExpect(jsonPath("$.checklist[0].texto").value("Nivel de aceite"))
                .andExpect(jsonPath("$.checklist[0].critico").value(true))
                .andExpect(jsonPath("$.checklist[1].texto").value("Estado de correas"))
                .andExpect(jsonPath("$.checklist[1].critico").value(false))
                .andExpect(jsonPath("$.repuestosActivo", hasSize(1)))
                .andExpect(jsonPath("$.repuestosActivo[0].codigo").value("RP-CA7"))
                .andExpect(jsonPath("$.repuestosActivo[0].nombre").value("Filtro hidráulico"))
                .andExpect(jsonPath("$.repuestosActivo[0].unidadMedida").value("ud"))
                .andExpect(jsonPath("$.averia").value(nullValue()))
                .andReturn().getResponse().getContentAsString();

        Integer planId = JsonPath.read(cuerpo, "$.planId");
        Integer idRepuesto = JsonPath.read(cuerpo, "$.repuestosActivo[0].id");
        Integer idOrden = JsonPath.read(cuerpo, "$.id");
        assertThat(planId).isEqualTo(plan.getId().intValue());
        assertThat(idRepuesto).isEqualTo(filtro.getId().intValue());
        assertThat(idOrden).isEqualTo(orden.getId().intValue());
    }

    @Test
    @DisplayName("HU-04-CA7: el detalle de la correctiva muestra checklist vacío y los datos de la avería")
    void hu04_ca7_detalleCorrectivaConAveria() throws Exception {
        Usuario tecnico = usuario("t_ca7c", "Técnico CA7C", Rol.TECNICO);
        Activo activo = activo("AC-CA7C");
        Averia averia = averias.save(new Averia(activo, tecnico, "Fuga en la bomba de refrigeración",
                Gravedad.ALTA, LocalDateTime.of(2026, 3, 9, 11, 0), LocalDateTime.of(2026, 3, 9, 11, 10)));
        OrdenTrabajo orden = new OrdenTrabajo(TipoOrden.CORRECTIVA, activo, "Reparación de avería",
                Prioridad.CRITICA, LUNES, new BigDecimal("2.00"), LocalDateTime.of(2026, 3, 1, 8, 0));
        orden.setAveria(averia);
        orden.setTecnico(tecnico);
        orden.setEstado(EstadoOrden.EN_CURSO);
        ordenes.save(orden);

        mockMvc.perform(get("/api/mis-ordenes/" + orden.getId()).session(entrar("t_ca7c")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("CORRECTIVA"))
                .andExpect(jsonPath("$.checklist", hasSize(0)))
                .andExpect(jsonPath("$.planId").value(nullValue()))
                .andExpect(jsonPath("$.averia.descripcion").value("Fuga en la bomba de refrigeración"))
                .andExpect(jsonPath("$.averia.gravedad").value("ALTA"))
                .andExpect(jsonPath("$.averia.estado").value("ABIERTA"))
                .andExpect(jsonPath("$.averia.fechaDeteccion").value("2026-03-09T11:00:00"));
    }

    @Test
    @DisplayName("HU-04-CA4 (detalle): una orden cerrada del propio técnico devuelve 404")
    void hu04_ca4_detalleDeOrdenCerradaDevuelve404() throws Exception {
        Usuario tecnico = usuario("t_ca4d", "Técnico CA4D", Rol.TECNICO);
        Activo activo = activo("AC-CA4D");
        OrdenTrabajo completada = preventiva(activo, tecnico, Prioridad.ALTA, MARTES,
                EstadoOrden.COMPLETADA);
        OrdenTrabajo cancelada = preventiva(activo, tecnico, Prioridad.ALTA, MARTES,
                EstadoOrden.CANCELADA);
        MockHttpSession sesion = entrar("t_ca4d");

        mockMvc.perform(get("/api/mis-ordenes/" + completada.getId()).session(sesion))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NO_ENCONTRADO"));
        mockMvc.perform(get("/api/mis-ordenes/" + cancelada.getId()).session(sesion))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NO_ENCONTRADO"));
    }

    @Test
    @DisplayName("HU-04-CA8: un técnico sin órdenes abiertas ve la lista vacía")
    void hu04_ca8_listaVacia() throws Exception {
        Usuario tecnico = usuario("t_ca8", "Técnico CA8", Rol.TECNICO);
        Activo activo = activo("AC-CA8");
        preventiva(activo, tecnico, Prioridad.ALTA, MARTES, EstadoOrden.COMPLETADA);

        mockMvc.perform(get("/api/mis-ordenes").session(entrar("t_ca8")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido", hasSize(0)))
                .andExpect(jsonPath("$.totalElementos").value(0))
                .andExpect(jsonPath("$.pagina").value(0))
                .andExpect(jsonPath("$.tamano").value(20));
    }

    @Test
    @DisplayName("T013: un filtro fuera de la lista cerrada devuelve 400 VALIDACION con el campo")
    void filtroInvalidoDevuelve400() throws Exception {
        usuario("t_filtro", "Técnico Filtro", Rol.TECNICO);

        mockMvc.perform(get("/api/mis-ordenes?filtro=XYZ").session(entrar("t_filtro")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"))
                .andExpect(jsonPath("$.campos.filtro").exists());
    }

    @Test
    @DisplayName("HU-04-CA9: el técnico no ve órdenes de otro y su detalle devuelve 403")
    void hu04_ca9_noVeOrdenesDeOtroTecnico() throws Exception {
        Usuario tecnicoA = usuario("t_ca9a", "Técnico A", Rol.TECNICO);
        Usuario tecnicoB = usuario("t_ca9b", "Técnico B", Rol.TECNICO);
        Activo activo = activo("AC-CA9");
        OrdenTrabajo deA = preventiva(activo, tecnicoA, Prioridad.ALTA, MARTES, EstadoOrden.PENDIENTE);
        OrdenTrabajo deB = preventiva(activo, tecnicoB, Prioridad.CRITICA, MARTES, EstadoOrden.PENDIENTE);
        MockHttpSession sesionA = entrar("t_ca9a");

        String cuerpo = mockMvc.perform(get("/api/mis-ordenes").session(sesionA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido", hasSize(1)))
                .andReturn().getResponse().getContentAsString();
        assertThat(idsDe(cuerpo)).containsExactly(deA.getId()).doesNotContain(deB.getId());

        mockMvc.perform(get("/api/mis-ordenes/" + deB.getId()).session(sesionA))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
    }

    @Test
    @DisplayName("HU-04-CA10: sin sesión 401; planificador y admin reciben 403 en lista y detalle")
    void hu04_ca10_rolesSinAcceso() throws Exception {
        usuario("t_plan", "Planificador CA10", Rol.PLANIFICADOR);
        usuario("t_admin", "Admin CA10", Rol.ADMIN_DATOS_MAESTROS);
        Long idInexistente = 999_999L;

        mockMvc.perform(get("/api/mis-ordenes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"));
        mockMvc.perform(get("/api/mis-ordenes/" + idInexistente))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"));

        for (String username : List.of("t_plan", "t_admin")) {
            MockHttpSession sesion = entrar(username);
            mockMvc.perform(get("/api/mis-ordenes").session(sesion))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
            mockMvc.perform(get("/api/mis-ordenes/" + idInexistente).session(sesion))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
        }
    }

    // --- Utilidades de datos de prueba (los tests excluyen las reglas de arquitectura) ---------

    private Usuario usuario(String username, String nombre, Rol rol) {
        return usuarios.save(new Usuario(username, nombre, codificador.encode(CONTRASENA), rol));
    }

    private Activo activo(String codigo) {
        Planta planta = plantas.save(new Planta("Planta " + codigo));
        Linea linea = lineas.save(new Linea(planta, "Línea " + codigo));
        TipoActivo tipo = tiposActivo.save(new TipoActivo("Tipo " + codigo));
        return activos.save(new Activo(codigo, "Activo " + codigo, tipo, linea, "Nave 2, columna 4",
                LocalDateTime.of(2025, 6, 1, 9, 0)));
    }

    private OrdenTrabajo preventiva(Activo activo, Usuario tecnico, Prioridad prioridad,
            LocalDate fechaProgramada, EstadoOrden estado) {
        OrdenTrabajo orden = new OrdenTrabajo(TipoOrden.PREVENTIVA, activo, "Revisión general", prioridad,
                fechaProgramada, new BigDecimal("2.00"), LocalDateTime.of(2026, 3, 1, 8, 0));
        orden.setPlan(plan(activo));
        orden.setTecnico(tecnico);
        orden.setEstado(estado);
        return guardar(orden);
    }

    private OrdenTrabajo correctiva(Activo activo, Usuario tecnico, Prioridad prioridad,
            LocalDate fechaProgramada, EstadoOrden estado) {
        OrdenTrabajo orden = new OrdenTrabajo(TipoOrden.CORRECTIVA, activo, "Reparación de avería", prioridad,
                fechaProgramada, new BigDecimal("2.00"), LocalDateTime.of(2026, 3, 1, 8, 0));
        orden.setAveria(averias.save(new Averia(activo, tecnico, "Ruido anormal en el rodamiento", Gravedad.ALTA,
                LocalDateTime.of(2026, 3, 9, 11, 0), LocalDateTime.of(2026, 3, 9, 11, 10))));
        orden.setTecnico(tecnico);
        orden.setEstado(estado);
        return guardar(orden);
    }

    /** Guarda aplicando los CHECK del esquema (preventiva ⇔ plan, correctiva ⇔ avería…). */
    private OrdenTrabajo guardar(OrdenTrabajo orden) {
        if (orden.getEstado() == EstadoOrden.CANCELADA) {
            orden.setMotivoCancelacion("Sin repuestos disponibles");
            orden.setFechaCancelacion(LocalDateTime.of(2026, 3, 2, 12, 0));
        }
        return ordenes.save(orden);
    }

    private PlanPreventivo plan(Activo activo) {
        PlanPreventivo plan = new PlanPreventivo(activo, "Plan de mantenimiento", TipoPeriodicidad.TIEMPO, 90,
                new BigDecimal("2.50"), Prioridad.MEDIA);
        plan.setFechaInicio(LocalDate.of(2025, 1, 1));
        return planes.save(plan);
    }

    private MockHttpSession entrar(String username) throws Exception {
        var resultado = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"" + username + "\",\"contrasena\":\"" + CONTRASENA + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) resultado.getRequest().getSession(false);
    }

    private static List<Long> idsDe(String cuerpo) {
        List<Integer> ids = JsonPath.read(cuerpo, "$.contenido[*].id");
        return ids.stream().map(Integer::longValue).toList();
    }
}

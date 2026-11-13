package es.ua.si12.mantenimiento.indicadores;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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
import es.ua.si12.mantenimiento.comun.Gravedad;
import es.ua.si12.mantenimiento.soporte.PruebaIntegracion;
import es.ua.si12.mantenimiento.usuarios.dominio.Rol;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import es.ua.si12.mantenimiento.usuarios.repositorio.UsuarioRepository;

/**
 * HU-08 — indicadores MTBF y MTTR (CA1–CA12 de spec-008, contracts/08-indicadores.md).
 * Reloj fijo: 31 de marzo de 2026, 12:00. Periodo de 30 días = 2026-02-01 … 2026-03-02 (720 h).
 */
class IndicadoresTest extends PruebaIntegracion {

    private static final String CONTRASENA = "prueba123";
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 3, 31, 12, 0);
    private static final String PERIODO_30 = "desde=2026-02-01&hasta=2026-03-02";
    private static final LocalDateTime ALTA_ANTIGUA = LocalDateTime.of(2025, 1, 1, 0, 0);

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
    private PasswordEncoder codificador;

    private Usuario tecnico;
    private TipoActivo tipo;
    private Planta planta;
    private Linea linea;

    @BeforeEach
    void prepararDatos() {
        tecnico = usuario("t_ind", Rol.TECNICO);
        usuario("f_ind", Rol.RESPONSABLE_FIABILIDAD);
        usuario("p_ind", Rol.PLANIFICADOR);
        usuario("a_ind", Rol.ADMIN_DATOS_MAESTROS);
        tipo = tiposActivo.save(new TipoActivo("Tipo IND"));
        planta = plantas.save(new Planta("Planta IND"));
        linea = lineas.save(new Linea(planta, "Línea IND"));
    }

    // ------------------------------------------------------------------ Escenario 1: por activo

    @Test
    @DisplayName("HU-08-CA1: 3 averías en 30 días (720 h) dan 3 fallos y un MTBF de 240 h")
    void hu08_ca1_mtbf() throws Exception {
        Activo activo = activo("IND-A", linea, ALTA_ANTIGUA);
        resuelta(activo, LocalDateTime.of(2026, 2, 5, 8, 0), 2);
        resuelta(activo, LocalDateTime.of(2026, 2, 15, 8, 0), 4);
        resuelta(activo, LocalDateTime.of(2026, 2, 25, 8, 0), 6);

        consultar("activos", PERIODO_30, "f_ind")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.periodo.desde").value("2026-02-01"))
                .andExpect(jsonPath("$.periodo.hasta").value("2026-03-02"))
                .andExpect(jsonPath("$.filas", hasSize(1)))
                .andExpect(jsonPath("$.filas[0].activo.codigo").value("IND-A"))
                .andExpect(jsonPath("$.filas[0].linea.nombre").value("Línea IND"))
                .andExpect(jsonPath("$.filas[0].planta.nombre").value("Planta IND"))
                .andExpect(jsonPath("$.filas[0].horasAlta").value(720.0))
                .andExpect(jsonPath("$.filas[0].fallos").value(3))
                .andExpect(jsonPath("$.filas[0].mtbfHoras").value(240.0))
                .andExpect(jsonPath("$.filas[0].mtbfTexto").value("240,0 h"));
    }

    @Test
    @DisplayName("HU-08-CA2: averías resueltas en 2, 4 y 6 horas dan un MTTR de 4 h")
    void hu08_ca2_mttr() throws Exception {
        Activo activo = activo("IND-A", linea, ALTA_ANTIGUA);
        resuelta(activo, LocalDateTime.of(2026, 2, 5, 8, 0), 2);
        resuelta(activo, LocalDateTime.of(2026, 2, 15, 8, 0), 4);
        resuelta(activo, LocalDateTime.of(2026, 2, 25, 8, 0), 6);

        consultar("activos", PERIODO_30, "f_ind")
                .andExpect(jsonPath("$.filas[0].mttrHoras").value(4.0))
                .andExpect(jsonPath("$.filas[0].mttrTexto").value("4,0 h"))
                .andExpect(jsonPath("$.filas[0].averiasAbiertas").value(0));
    }

    @Test
    @DisplayName("HU-08-CA3: un activo sin averías muestra 0 fallos, «sin fallos en el periodo» y «sin datos»")
    void hu08_ca3_sinAverias() throws Exception {
        activo("IND-SIN", linea, ALTA_ANTIGUA);

        consultar("activos", PERIODO_30, "f_ind")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filas[0].fallos").value(0))
                .andExpect(jsonPath("$.filas[0].mtbfHoras").value(nullValue()))
                .andExpect(jsonPath("$.filas[0].mttrHoras").value(nullValue()))
                .andExpect(jsonPath("$.filas[0].mtbfTexto").value("Sin fallos en el periodo"))
                .andExpect(jsonPath("$.filas[0].mttrTexto").value("Sin datos"));
    }

    @Test
    @DisplayName("HU-08-CA4: las averías abiertas cuentan como fallo, no entran en el MTTR y se indican")
    void hu08_ca4_abiertas() throws Exception {
        Activo activo = activo("IND-AB", linea, ALTA_ANTIGUA);
        resuelta(activo, LocalDateTime.of(2026, 2, 5, 8, 0), 3);
        abierta(activo, LocalDateTime.of(2026, 2, 20, 8, 0));

        consultar("activos", PERIODO_30, "f_ind")
                .andExpect(jsonPath("$.filas[0].fallos").value(2))
                .andExpect(jsonPath("$.filas[0].averiasAbiertas").value(1))
                .andExpect(jsonPath("$.filas[0].mtbfHoras").value(360.0))
                .andExpect(jsonPath("$.filas[0].mttrHoras").value(3.0));
    }

    @Test
    @DisplayName("HU-08-CA5: el backend da los valores para ordenar; el que más falla tiene el menor MTBF")
    void hu08_ca5_valoresParaOrdenar() throws Exception {
        Activo fragil = activo("IND-1", linea, ALTA_ANTIGUA);
        Activo robusto = activo("IND-2", linea, ALTA_ANTIGUA);
        for (int dia = 2; dia <= 26; dia += 6) {
            abierta(fragil, LocalDateTime.of(2026, 2, dia, 9, 0));
        }
        abierta(robusto, LocalDateTime.of(2026, 2, 10, 9, 0));

        String cuerpo = consultar("activos", PERIODO_30, "f_ind").andReturn().getResponse().getContentAsString();
        List<Map<String, Object>> filas = JsonPath.read(cuerpo, "$.filas");
        Map<String, Object> primeroPorMtbf = filas.stream()
                .min((a, b) -> Double.compare(((Number) a.get("mtbfHoras")).doubleValue(),
                        ((Number) b.get("mtbfHoras")).doubleValue()))
                .orElseThrow();
        assertThat(((Map<?, ?>) primeroPorMtbf.get("activo")).get("codigo")).isEqualTo("IND-1");
    }

    @Test
    @DisplayName("Casos límite: solo cuentan las horas de alta; sin alta en el periodo no aparece; 1 decimal")
    void casosLimite_horasDeAlta() throws Exception {
        Activo aMitad = activo("IND-ALTA", linea, LocalDateTime.of(2026, 2, 16, 0, 0)); // 15 días = 360 h
        abierta(aMitad, LocalDateTime.of(2026, 2, 20, 10, 0));
        Activo deBaja = activo("IND-BAJA", linea, ALTA_ANTIGUA);
        deBaja.setEstado(EstadoActivo.DE_BAJA);
        deBaja.setFechaBaja(LocalDateTime.of(2026, 2, 11, 0, 0)); // 10 días = 240 h
        activos.save(deBaja);
        activo("IND-POST", linea, LocalDateTime.of(2026, 3, 20, 0, 0)); // alta posterior al periodo
        Activo sieteFallos = activo("IND-DEC", linea, ALTA_ANTIGUA);
        for (int dia = 2; dia <= 26; dia += 4) {
            abierta(sieteFallos, LocalDateTime.of(2026, 2, dia, 9, 0));
        }

        String cuerpo = consultar("activos", PERIODO_30, "f_ind").andReturn().getResponse().getContentAsString();
        assertThat(fila(cuerpo, "IND-ALTA")).containsEntry("horasAlta", 360.0).containsEntry("mtbfHoras", 360.0);
        assertThat(fila(cuerpo, "IND-BAJA")).containsEntry("horasAlta", 240.0);
        // 720 h / 7 fallos = 102,857… → un decimal
        assertThat(fila(cuerpo, "IND-DEC")).containsEntry("mtbfHoras", 102.9).containsEntry("mtbfTexto", "102,9 h");
        assertThat((List<?>) JsonPath.read(cuerpo, "$.filas[?(@.activo.codigo == 'IND-POST')]")).isEmpty();
    }

    @Test
    @DisplayName("Caso límite: una avería del periodo resuelta después de su fin entra en el MTTR")
    void casoLimite_resueltaTrasElPeriodo() throws Exception {
        Activo activo = activo("IND-TARDE", linea, ALTA_ANTIGUA);
        resuelta(activo, LocalDateTime.of(2026, 3, 2, 22, 0), 5); // se resuelve el 3 de marzo

        consultar("activos", PERIODO_30, "f_ind")
                .andExpect(jsonPath("$.filas[0].fallos").value(1))
                .andExpect(jsonPath("$.filas[0].mttrHoras").value(5.0));
    }

    // ------------------------------------------------------------------ Escenario 2: por línea

    @Test
    @DisplayName("HU-08-CA6: una línea con 2 activos de 720 h y 2 + 4 fallos da 6 fallos y MTBF de 240 h")
    void hu08_ca6_porLinea() throws Exception {
        Activo a = activo("IND-L1", linea, ALTA_ANTIGUA);
        Activo b = activo("IND-L2", linea, ALTA_ANTIGUA);
        resuelta(a, LocalDateTime.of(2026, 2, 3, 8, 0), 1);
        resuelta(a, LocalDateTime.of(2026, 2, 13, 8, 0), 3);
        for (int dia : new int[] {4, 10, 16, 22}) {
            resuelta(b, LocalDateTime.of(2026, 2, dia, 8, 0), 6);
        }
        lineas.save(new Linea(planta, "Línea vacía"));

        consultar("lineas", PERIODO_30, "f_ind")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filas", hasSize(1)))
                .andExpect(jsonPath("$.filas[0].linea.nombre").value("Línea IND"))
                .andExpect(jsonPath("$.filas[0].numActivos").value(2))
                .andExpect(jsonPath("$.filas[0].horasAlta").value(1440.0))
                .andExpect(jsonPath("$.filas[0].fallos").value(6))
                .andExpect(jsonPath("$.filas[0].mtbfHoras").value(240.0))
                // MTTR de línea = media de todas sus reparaciones: (1 + 3 + 6 × 4) / 6 = 4,7 (no (2 + 6) / 2)
                .andExpect(jsonPath("$.filas[0].mttrHoras").value(4.7))
                .andExpect(jsonPath("$.filas[0].mttrTexto").value("4,7 h"));
    }

    @Test
    @DisplayName("HU-08-CA7: el desglose de una línea muestra los indicadores de cada uno de sus activos")
    void hu08_ca7_desgloseDeLinea() throws Exception {
        Linea otra = lineas.save(new Linea(planta, "Otra línea"));
        activo("IND-D1", linea, ALTA_ANTIGUA);
        activo("IND-D2", linea, ALTA_ANTIGUA);
        activo("IND-OTRA", otra, ALTA_ANTIGUA);

        consultar("activos", PERIODO_30 + "&lineaId=" + linea.getId(), "f_ind")
                .andExpect(jsonPath("$.filas", hasSize(2)))
                .andExpect(jsonPath("$.filas[0].activo.codigo").value("IND-D1"))
                .andExpect(jsonPath("$.filas[1].activo.codigo").value("IND-D2"));
    }

    // ------------------------------------------------------------------ Escenario 3: periodo y filtros

    @Test
    @DisplayName("HU-08-CA8: al cambiar el periodo se recalcula solo con sus averías; por defecto, 12 meses")
    void hu08_ca8_cambioDePeriodo() throws Exception {
        Activo activo = activo("IND-P", linea, ALTA_ANTIGUA);
        resuelta(activo, LocalDateTime.of(2026, 2, 5, 8, 0), 2);
        resuelta(activo, LocalDateTime.of(2025, 11, 5, 8, 0), 8);

        consultar("activos", PERIODO_30, "f_ind")
                .andExpect(jsonPath("$.filas[0].fallos").value(1))
                .andExpect(jsonPath("$.filas[0].mttrHoras").value(2.0));
        consultar("activos", "desde=2025-11-01&hasta=2025-11-30", "f_ind")
                .andExpect(jsonPath("$.filas[0].fallos").value(1))
                .andExpect(jsonPath("$.filas[0].mttrHoras").value(8.0));
        consultar("activos", "", "f_ind")
                .andExpect(jsonPath("$.periodo.desde").value("2025-03-31"))
                .andExpect(jsonPath("$.periodo.hasta").value("2026-03-31"))
                .andExpect(jsonPath("$.filas[0].fallos").value(2));
    }

    @Test
    @DisplayName("HU-08-CA9: un periodo con inicio posterior al fin, fin futuro o mal escrito no es válido")
    void hu08_ca9_periodoNoValido() throws Exception {
        consultar("activos", "desde=2026-03-10&hasta=2026-03-01", "f_ind")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El periodo no es válido."))
                .andExpect(jsonPath("$.campos.desde").exists());
        consultar("lineas", "hasta=2026-04-01", "f_ind")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.hasta").exists());
        consultar("activos", "desde=01/02/2026", "f_ind")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.desde").value("Use el formato AAAA-MM-DD."));
    }

    @Test
    @DisplayName("HU-08-CA10: al filtrar por planta solo se ven sus líneas y activos")
    void hu08_ca10_filtroPlanta() throws Exception {
        Planta otraPlanta = plantas.save(new Planta("Otra planta IND"));
        Linea lineaOtra = lineas.save(new Linea(otraPlanta, "Línea de la otra"));
        Activo propio = activo("IND-PL1", linea, ALTA_ANTIGUA);
        Activo ajeno = activo("IND-PL2", lineaOtra, ALTA_ANTIGUA);
        abierta(propio, LocalDateTime.of(2026, 2, 10, 9, 0));
        abierta(ajeno, LocalDateTime.of(2026, 2, 10, 9, 0));

        consultar("activos", PERIODO_30 + "&plantaId=" + planta.getId(), "f_ind")
                .andExpect(jsonPath("$.filas", hasSize(1)))
                .andExpect(jsonPath("$.filas[0].activo.codigo").value("IND-PL1"));
        consultar("lineas", PERIODO_30 + "&plantaId=" + otraPlanta.getId(), "f_ind")
                .andExpect(jsonPath("$.filas", hasSize(1)))
                .andExpect(jsonPath("$.filas[0].linea.nombre").value("Línea de la otra"))
                .andExpect(jsonPath("$.filas[0].fallos").value(1));
    }

    // ------------------------------------------------------------------ Escenario 4: permisos

    @Test
    @DisplayName("HU-08-CA11: el responsable de fiabilidad y el planificador pueden ver los indicadores")
    void hu08_ca11_rolesConAcceso() throws Exception {
        activo("IND-R", linea, ALTA_ANTIGUA);
        for (String usuario : new String[] {"f_ind", "p_ind"}) {
            consultar("activos", PERIODO_30, usuario).andExpect(status().isOk());
            consultar("lineas", PERIODO_30, usuario).andExpect(status().isOk());
        }
    }

    @Test
    @DisplayName("HU-08-CA12: el técnico y el administrador no pueden ver los indicadores")
    void hu08_ca12_rolesSinAcceso() throws Exception {
        for (String usuario : new String[] {"t_ind", "a_ind"}) {
            consultar("activos", "", usuario).andExpect(status().isForbidden());
            consultar("lineas", "", usuario).andExpect(status().isForbidden());
        }
        mockMvc.perform(get("/api/indicadores/activos")).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ rendimiento

    @Test
    @DisplayName("SC-003: 200 activos y 2.000 averías se calculan en menos de 3 segundos")
    void sc003_rendimiento() throws Exception {
        List<Linea> diezLineas = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            diezLineas.add(lineas.save(new Linea(planta, "Línea SC " + i)));
        }
        List<Activo> doscientos = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            doscientos.add(new Activo(String.format("SC-%03d", i), "Activo SC " + i, tipo, diezLineas.get(i % 10),
                    "Nave", ALTA_ANTIGUA));
        }
        activos.saveAll(doscientos);
        List<Averia> dosMil = new ArrayList<>();
        for (int i = 0; i < 2000; i++) {
            LocalDateTime deteccion = LocalDateTime.of(2025, 4, 1, 0, 0).plusHours(i * 4L);
            Averia averia = new Averia(doscientos.get(i % 200), tecnico, "Fallo " + i, Gravedad.MEDIA, deteccion, deteccion);
            if (i % 3 != 0) {
                averia.setEstado(EstadoAveria.RESUELTA);
                averia.setFechaResolucion(deteccion.plusHours(1 + i % 5));
            }
            dosMil.add(averia);
        }
        averias.saveAll(dosMil);
        averias.flush();
        MockHttpSession sesion = entrar("f_ind");

        for (String vista : new String[] {"activos", "lineas"}) {
            long inicio = System.nanoTime();
            String cuerpo = mockMvc.perform(get("/api/indicadores/" + vista + "?plantaId=" + planta.getId()).session(sesion))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            long milisegundos = (System.nanoTime() - inicio) / 1_000_000;
            List<?> filas = JsonPath.read(cuerpo, "$.filas");
            assertThat(filas).hasSize("activos".equals(vista) ? 200 : 10);
            assertThat(milisegundos).as("tiempo de /api/indicadores/" + vista).isLessThan(3000);
            System.out.println("SC-003 /api/indicadores/" + vista + ": " + milisegundos + " ms");
        }
    }

    // ------------------------------------------------------------------ utilidades

    private Usuario usuario(String username, Rol rol) {
        return usuarios.save(new Usuario(username, "Usuario " + username, codificador.encode(CONTRASENA), rol));
    }

    private Activo activo(String codigo, Linea enLinea, LocalDateTime alta) {
        return activos.save(new Activo(codigo, "Activo " + codigo, tipo, enLinea, "Nave", alta));
    }

    private void abierta(Activo activo, LocalDateTime deteccion) {
        averias.save(new Averia(activo, tecnico, "Fallo", Gravedad.MEDIA, deteccion, deteccion));
    }

    private void resuelta(Activo activo, LocalDateTime deteccion, int horasReparacion) {
        Averia averia = new Averia(activo, tecnico, "Fallo", Gravedad.ALTA, deteccion, deteccion);
        averia.setEstado(EstadoAveria.RESUELTA);
        averia.setFechaResolucion(deteccion.plusHours(horasReparacion));
        averias.save(averia);
    }

    private MockHttpSession entrar(String username) throws Exception {
        var resultado = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"" + username + "\",\"contrasena\":\"" + CONTRASENA + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) resultado.getRequest().getSession(false);
    }

    private ResultActions consultar(String vista, String parametros, String usuario) throws Exception {
        return mockMvc.perform(get("/api/indicadores/" + vista + "?" + parametros).session(entrar(usuario)));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> fila(String cuerpo, String codigo) {
        List<Map<String, Object>> filas = JsonPath.read(cuerpo, "$.filas[?(@.activo.codigo == '" + codigo + "')]");
        assertThat(filas).as("fila de " + codigo).hasSize(1);
        return filas.get(0);
    }
}

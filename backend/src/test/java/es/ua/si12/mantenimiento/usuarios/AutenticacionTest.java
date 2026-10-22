package es.ua.si12.mantenimiento.usuarios;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import es.ua.si12.mantenimiento.soporte.PruebaIntegracion;
import es.ua.si12.mantenimiento.usuarios.dominio.Rol;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import es.ua.si12.mantenimiento.usuarios.repositorio.UsuarioRepository;

class AutenticacionTest extends PruebaIntegracion {

    private static final String CONTRASENA = "prueba123";

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private PasswordEncoder codificador;

    @BeforeEach
    void crearUsuarios() {
        crear("p_tecnico", "Técnico Activo", Rol.TECNICO, true);
        crear("p_tecnico_baja", "Técnico De Baja", Rol.TECNICO, false);
        crear("p_planificador", "Planificador Prueba", Rol.PLANIFICADOR, true);
        crear("p_fiabilidad", "Fiabilidad Prueba", Rol.RESPONSABLE_FIABILIDAD, true);
        crear("p_admin", "Admin Prueba", Rol.ADMIN_DATOS_MAESTROS, true);
    }

    @Test
    @DisplayName("Q2: GET /api/auth/yo sin sesión devuelve 401 NO_AUTENTICADO")
    void q2_yoSinSesionDevuelve401() throws Exception {
        mockMvc.perform(get("/api/auth/yo"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"));
    }

    @ParameterizedTest(name = "Q3: login correcto con rol {0}")
    @EnumSource(Rol.class)
    @DisplayName("Q3: login correcto devuelve el usuario con su rol y /api/auth/yo responde con la misma sesión")
    void q3_loginCorrectoConCadaRol(Rol rol) throws Exception {
        String username = switch (rol) {
            case TECNICO -> "p_tecnico";
            case PLANIFICADOR -> "p_planificador";
            case RESPONSABLE_FIABILIDAD -> "p_fiabilidad";
            case ADMIN_DATOS_MAESTROS -> "p_admin";
        };
        MockHttpSession sesion = entrar(username);
        mockMvc.perform(get("/api/auth/yo").session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.rol").value(rol.name()));
    }

    @Test
    @DisplayName("Q3: la respuesta del login nunca contiene passwordHash")
    void q3_respuestaSinPasswordHash() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credenciales("p_tecnico", CONTRASENA)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("password"))))
                .andExpect(content().string(not(containsString("$2a$"))));
    }

    @Test
    @DisplayName("Q4: contraseña errónea devuelve 401")
    void q4_contrasenaErroneaDevuelve401() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credenciales("p_tecnico", "otra")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"));
    }

    @Test
    @DisplayName("Q4: usuario inactivo devuelve 401")
    void q4_usuarioInactivoDevuelve401() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credenciales("p_tecnico_baja", CONTRASENA)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Q4: login sin usuario devuelve 400 VALIDACION con el campo")
    void q4_loginSinUsuarioDevuelve400() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"\",\"contrasena\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.usuario").exists());
    }

    @Test
    @DisplayName("Q5: TECNICO en GET /api/usuarios/tecnicos devuelve 403 ACCESO_DENEGADO")
    void q5_tecnicoNoVeTecnicos() throws Exception {
        mockMvc.perform(get("/api/usuarios/tecnicos").session(entrar("p_tecnico")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
    }

    @Test
    @DisplayName("Q5: PLANIFICADOR recibe solo técnicos activos")
    void q5_planificadorRecibeTecnicosActivos() throws Exception {
        String cuerpo = mockMvc.perform(get("/api/usuarios/tecnicos").session(entrar("p_planificador")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(cuerpo).contains("Técnico Activo").doesNotContain("Técnico De Baja");
    }

    @Test
    @DisplayName("Logout invalida la sesión: después /api/auth/yo da 401")
    void logoutInvalidaLaSesion() throws Exception {
        MockHttpSession sesion = entrar("p_tecnico");
        mockMvc.perform(post("/api/auth/logout").session(sesion)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/auth/yo").session(sesion)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Principio VI: todos los métodos de @RestController declaran @PreAuthorize salvo POST /api/auth/login")
    void principioVI_todosLosEndpointsDeclaranAcceso() throws Exception {
        ClassPathScanningCandidateComponentProvider escaner = new ClassPathScanningCandidateComponentProvider(false);
        escaner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        List<String> sinDeclarar = new ArrayList<>();
        for (var candidato : escaner.findCandidateComponents("es.ua.si12.mantenimiento")) {
            Class<?> clase = Class.forName(candidato.getBeanClassName());
            for (Method metodo : clase.getDeclaredMethods()) {
                boolean esEndpoint = AnnotatedElementUtils.hasAnnotation(metodo, RequestMapping.class);
                boolean declarado = metodo.isAnnotationPresent(PreAuthorize.class)
                        || clase.isAnnotationPresent(PreAuthorize.class);
                boolean esLogin = clase.getSimpleName().equals("AuthController") && metodo.getName().equals("login");
                if (esEndpoint && !declarado && !esLogin) {
                    sinDeclarar.add(clase.getSimpleName() + "." + metodo.getName());
                }
            }
        }
        assertThat(sinDeclarar).as("Endpoints sin @PreAuthorize").isEmpty();
    }

    private void crear(String username, String nombre, Rol rol, boolean activo) {
        Usuario usuario = new Usuario(username, nombre, codificador.encode(CONTRASENA), rol);
        usuario.setActivo(activo);
        usuarios.save(usuario);
    }

    private MockHttpSession entrar(String username) throws Exception {
        var resultado = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credenciales(username, CONTRASENA)))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) resultado.getRequest().getSession(false);
    }

    private static String credenciales(String usuario, String contrasena) {
        return "{\"usuario\":\"" + usuario + "\",\"contrasena\":\"" + contrasena + "\"}";
    }
}

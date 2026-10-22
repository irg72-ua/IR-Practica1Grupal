package es.ua.si12.mantenimiento.usuarios.web;

import java.util.Locale;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import es.ua.si12.mantenimiento.comun.error.NoAutenticadoException;
import es.ua.si12.mantenimiento.usuarios.servicio.UsuariosService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

/** Inicio y cierre de sesión (contracts/00-convenciones-api.md §5). */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager gestorAutenticacion;
    private final SecurityContextRepository contextos;
    private final UsuariosService usuarios;

    public AuthController(AuthenticationManager gestorAutenticacion, SecurityContextRepository contextos,
            UsuariosService usuarios) {
        this.gestorAutenticacion = gestorAutenticacion;
        this.contextos = contextos;
        this.usuarios = usuarios;
    }

    /**
     * Público por SecurityConfig: es el único endpoint sin @PreAuthorize (principio VI).
     * Contraseña errónea o usuario inactivo → 401.
     */
    @PostMapping("/login")
    public UsuarioActualDto login(@Valid @RequestBody LoginEntrada entrada, HttpServletRequest peticion,
            HttpServletResponse respuesta) {
        Authentication autenticacion;
        try {
            autenticacion = gestorAutenticacion.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
                    entrada.usuario().trim().toLowerCase(Locale.ROOT), entrada.contrasena()));
        } catch (AuthenticationException e) {
            throw new NoAutenticadoException("Usuario o contraseña incorrectos.");
        }
        // Nuevo identificador de sesión al autenticarse (evita la fijación de sesión).
        if (peticion.getSession(false) != null) {
            peticion.changeSessionId();
        }
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(autenticacion);
        SecurityContextHolder.setContext(contexto);
        contextos.saveContext(contexto, peticion, respuesta);
        return UsuarioActualDto.de(usuarios.usuarioActual());
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest peticion) {
        HttpSession sesion = peticion.getSession(false);
        if (sesion != null) {
            sesion.invalidate();
        }
        SecurityContextHolder.clearContext();
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/yo")
    public UsuarioActualDto yo() {
        return UsuarioActualDto.de(usuarios.usuarioActual());
    }
}

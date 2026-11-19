package es.ua.si12.mantenimiento.usuarios.servicio;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.comun.error.NoAutenticadoException;
import es.ua.si12.mantenimiento.comun.error.NoEncontradoException;
import es.ua.si12.mantenimiento.usuarios.dominio.Rol;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import es.ua.si12.mantenimiento.usuarios.repositorio.UsuarioRepository;

/** Servicio público del módulo usuarios (contracts/servicios-entre-modulos.md). */
@Service
@Transactional(readOnly = true)
public class UsuariosService {

    private final UsuarioRepository usuarios;

    public UsuariosService(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    /** Usuario de la sesión actual. */
    public Usuario usuarioActual() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion == null || !autenticacion.isAuthenticated()) {
            throw new NoAutenticadoException("Debe iniciar sesión.");
        }
        return usuarios.findByUsername(autenticacion.getName())
                .orElseThrow(() -> new NoEncontradoException("El usuario de la sesión no existe."));
    }

    /**
     * Usuario por id, activo o no (U1 de spec-002: nombre de quien registró una lectura).
     * 404 ({@link NoEncontradoException}) si no existe.
     */
    public Usuario obtener(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new NoEncontradoException("El usuario no existe."));
    }

    /** Técnicos que pueden recibir órdenes (rol TECNICO y activos), por nombre. */
    public List<Usuario> tecnicosActivos() {
        return usuarios.findByRolAndActivoTrueOrderByNombreCompletoAsc(Rol.TECNICO);
    }
}

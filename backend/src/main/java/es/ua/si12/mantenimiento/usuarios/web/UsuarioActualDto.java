package es.ua.si12.mantenimiento.usuarios.web;

import es.ua.si12.mantenimiento.usuarios.dominio.Rol;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;

/** Usuario de la sesión (contracts/00-convenciones-api.md §5). Nunca incluye la contraseña. */
public record UsuarioActualDto(Long id, String username, String nombreCompleto, Rol rol) {

    public static UsuarioActualDto de(Usuario usuario) {
        return new UsuarioActualDto(usuario.getId(), usuario.getUsername(), usuario.getNombreCompleto(),
                usuario.getRol());
    }
}

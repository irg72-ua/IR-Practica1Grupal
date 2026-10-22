package es.ua.si12.mantenimiento.usuarios.seguridad;

import java.util.Locale;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import es.ua.si12.mantenimiento.usuarios.repositorio.UsuarioRepository;

/** Carga el usuario para Spring Security: autoridad ROLE_<rol>; inactivo = deshabilitado. */
@Service
@Transactional(readOnly = true)
public class DetallesUsuarioService implements UserDetailsService {

    private final UsuarioRepository usuarios;

    public DetallesUsuarioService(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        Usuario usuario = usuarios.findByUsername(username.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        return User.withUsername(usuario.getUsername())
                .password(usuario.getPasswordHash())
                .roles(usuario.getRol().name())
                .disabled(!usuario.isActivo())
                .build();
    }
}

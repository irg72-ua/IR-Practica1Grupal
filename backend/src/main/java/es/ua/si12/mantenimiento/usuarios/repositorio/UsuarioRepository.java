package es.ua.si12.mantenimiento.usuarios.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import es.ua.si12.mantenimiento.usuarios.dominio.Rol;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;

/** Repositorio de Usuario; solo se usa desde el módulo usuarios (principio II). */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsername(String username);

    List<Usuario> findByRolAndActivoTrueOrderByNombreCompletoAsc(Rol rol);
}

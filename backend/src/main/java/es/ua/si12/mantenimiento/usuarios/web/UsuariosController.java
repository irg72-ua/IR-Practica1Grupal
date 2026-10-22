package es.ua.si12.mantenimiento.usuarios.web;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import es.ua.si12.mantenimiento.usuarios.servicio.UsuariosService;

/** Consulta de usuarios (contracts/00-convenciones-api.md §5). */
@RestController
@RequestMapping("/api/usuarios")
public class UsuariosController {

    private final UsuariosService usuarios;

    public UsuariosController(UsuariosService usuarios) {
        this.usuarios = usuarios;
    }

    @PreAuthorize("hasRole('PLANIFICADOR')")
    @GetMapping("/tecnicos")
    public List<TecnicoDto> tecnicos() {
        return usuarios.tecnicosActivos().stream().map(TecnicoDto::de).toList();
    }
}

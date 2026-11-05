package es.ua.si12.mantenimiento.activos.web;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import es.ua.si12.mantenimiento.activos.servicio.LecturasContadorService;
import es.ua.si12.mantenimiento.usuarios.servicio.UsuariosService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * Lecturas del contador de horas (contracts/01-activos.md §Lecturas; spec-002). Solo el
 * planificador y el técnico (HU-02-CA22; clarify Q2).
 */
@RestController
@RequestMapping("/api/activos/{id}/lecturas")
public class LecturasController {

    private static final String PLAN_O_TEC = "hasAnyRole('PLANIFICADOR','TECNICO')";

    /** `usuario` solo con el id mientras no se acuerde U1 (analyze de spec-002). */
    public record UsuarioRef(Long id) {
    }

    public record LecturaDto(LocalDateTime fechaHora, BigDecimal valorHoras, UsuarioRef usuario) {
    }

    public record LecturaEntrada(@NotNull(message = "Es obligatoria") BigDecimal valorHoras) {
    }

    public record HorasDto(BigDecimal horasUso) {
    }

    private final LecturasContadorService lecturas;
    private final UsuariosService usuarios;

    public LecturasController(LecturasContadorService lecturas, UsuariosService usuarios) {
        this.lecturas = lecturas;
        this.usuarios = usuarios;
    }

    @PreAuthorize(PLAN_O_TEC)
    @GetMapping
    public List<LecturaDto> listar(@PathVariable Long id) {
        return lecturas.listar(id).stream()
                .map(l -> new LecturaDto(l.getFechaHora(), l.getValorHoras(), new UsuarioRef(l.getUsuarioId())))
                .toList();
    }

    /** HU-02-CA5, CA6, CA18. */
    @PreAuthorize(PLAN_O_TEC)
    @PostMapping
    public ResponseEntity<HorasDto> registrar(@PathVariable Long id, @Valid @RequestBody LecturaEntrada entrada) {
        lecturas.registrar(id, entrada.valorHoras(), usuarios.usuarioActual());
        return ResponseEntity.created(URI.create("/api/activos/" + id + "/lecturas"))
                .body(new HorasDto(lecturas.horasUso(id)));
    }
}

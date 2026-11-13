package es.ua.si12.mantenimiento.activos.web;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import es.ua.si12.mantenimiento.activos.servicio.CatalogoService;
import es.ua.si12.mantenimiento.activos.servicio.CatalogoService.BorradoRepuesto;
import es.ua.si12.mantenimiento.activos.web.ActivosDtos.BorradoRepuestoDto;
import es.ua.si12.mantenimiento.activos.web.ActivosDtos.RepuestoDto;
import es.ua.si12.mantenimiento.activos.web.ActivosDtos.RepuestoEntrada;
import jakarta.validation.Valid;

/** Catálogo de repuestos (contracts/01-activos.md §Repuestos; spec-001). */
@RestController
@RequestMapping("/api/repuestos")
public class RepuestosController {

    private static final String ADMIN = "hasRole('ADMIN_DATOS_MAESTROS')";

    private final CatalogoService catalogo;

    public RepuestosController(CatalogoService catalogo) {
        this.catalogo = catalogo;
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public List<RepuestoDto> repuestos() {
        return catalogo.repuestos().stream().map(RepuestoDto::de).toList();
    }

    @PreAuthorize(ADMIN)
    @PostMapping
    public ResponseEntity<RepuestoDto> crear(@Valid @RequestBody RepuestoEntrada entrada) {
        RepuestoDto repuesto = RepuestoDto.de(
                catalogo.crearRepuesto(entrada.codigo(), entrada.nombre(), entrada.unidadMedida()));
        return ResponseEntity.created(URI.create("/api/repuestos/" + repuesto.id())).body(repuesto);
    }

    @PreAuthorize(ADMIN)
    @PutMapping("/{id}")
    public RepuestoDto editar(@PathVariable Long id, @Valid @RequestBody RepuestoEntrada entrada) {
        return RepuestoDto.de(catalogo.editarRepuesto(id, entrada.nombre(), entrada.unidadMedida()));
    }

    /** HU-01-CA17/CA18. */
    @PreAuthorize(ADMIN)
    @DeleteMapping("/{id}")
    public BorradoRepuestoDto borrar(@PathVariable Long id) {
        BorradoRepuesto borrado = catalogo.borrarRepuesto(id);
        return new BorradoRepuestoDto(borrado.activosAfectados(), borrado.avisos());
    }
}

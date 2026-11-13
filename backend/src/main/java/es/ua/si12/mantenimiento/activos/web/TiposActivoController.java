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
import es.ua.si12.mantenimiento.activos.servicio.CatalogoService.TipoConUso;
import es.ua.si12.mantenimiento.activos.web.ActivosDtos.NombreEntrada;
import es.ua.si12.mantenimiento.activos.web.ActivosDtos.TipoDto;
import jakarta.validation.Valid;

/** Tipos de activo (contracts/01-activos.md §Tipos de activo; spec-001). */
@RestController
@RequestMapping("/api/tipos-activo")
public class TiposActivoController {

    private static final String ADMIN = "hasRole('ADMIN_DATOS_MAESTROS')";

    private final CatalogoService catalogo;

    public TiposActivoController(CatalogoService catalogo) {
        this.catalogo = catalogo;
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public List<TipoDto> tipos() {
        return catalogo.tipos().stream().map(TiposActivoController::dto).toList();
    }

    @PreAuthorize(ADMIN)
    @PostMapping
    public ResponseEntity<TipoDto> crear(@Valid @RequestBody NombreEntrada entrada) {
        TipoDto tipo = dto(catalogo.crearTipo(entrada.nombre()));
        return ResponseEntity.created(URI.create("/api/tipos-activo/" + tipo.id())).body(tipo);
    }

    @PreAuthorize(ADMIN)
    @PutMapping("/{id}")
    public TipoDto renombrar(@PathVariable Long id, @Valid @RequestBody NombreEntrada entrada) {
        return dto(catalogo.renombrarTipo(id, entrada.nombre()));
    }

    @PreAuthorize(ADMIN)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> borrar(@PathVariable Long id) {
        catalogo.borrarTipo(id);
        return ResponseEntity.noContent().build();
    }

    private static TipoDto dto(TipoConUso t) {
        return new TipoDto(t.tipo().getId(), t.tipo().getNombre(), t.numActivos());
    }
}

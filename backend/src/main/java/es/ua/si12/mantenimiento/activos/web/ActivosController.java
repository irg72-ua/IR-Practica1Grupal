package es.ua.si12.mantenimiento.activos.web;

import java.net.URI;
import java.util.ArrayList;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.servicio.CatalogoService;
import es.ua.si12.mantenimiento.activos.servicio.ConAvisos;
import es.ua.si12.mantenimiento.activos.servicio.JerarquiaService;
import es.ua.si12.mantenimiento.activos.servicio.JerarquiaService.DatosActivo;
import es.ua.si12.mantenimiento.activos.servicio.JerarquiaService.Retirada;
import es.ua.si12.mantenimiento.activos.web.ActivosDtos.ActivoDetalle;
import es.ua.si12.mantenimiento.activos.web.ActivosDtos.ActivoEntrada;
import es.ua.si12.mantenimiento.activos.web.ActivosDtos.ActivoResumen;
import es.ua.si12.mantenimiento.activos.web.ActivosDtos.NodoLinea;
import es.ua.si12.mantenimiento.activos.web.ActivosDtos.NodoPlanta;
import es.ua.si12.mantenimiento.activos.web.ActivosDtos.Ref;
import es.ua.si12.mantenimiento.activos.web.ActivosDtos.RepuestoDto;
import es.ua.si12.mantenimiento.activos.web.ActivosDtos.RetiradaDto;
import jakarta.validation.Valid;

/** Activos y sus repuestos vinculados (contracts/01-activos.md §Activos y §Repuestos; spec-001). */
@RestController
@RequestMapping("/api/activos")
public class ActivosController {

    private static final String ADMIN = "hasRole('ADMIN_DATOS_MAESTROS')";

    private final JerarquiaService jerarquia;
    private final CatalogoService catalogo;

    public ActivosController(JerarquiaService jerarquia, CatalogoService catalogo) {
        this.jerarquia = jerarquia;
        this.catalogo = catalogo;
    }

    /** HU-01-CA1, CA14: árbol planta › línea › activo, con todas las plantas y líneas. */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/arbol")
    public List<NodoPlanta> arbol() {
        List<NodoPlanta> arbol = new ArrayList<>();
        jerarquia.arbol().forEach((planta, lineas) -> {
            List<NodoLinea> nodos = new ArrayList<>();
            lineas.forEach((linea, activos) -> nodos.add(new NodoLinea(new Ref(linea.getId(), linea.getNombre()),
                    activos.stream().map(ActivoResumen::de).toList())));
            arbol.add(new NodoPlanta(new Ref(planta.getId(), planta.getNombre()), nodos));
        });
        return arbol;
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public List<ActivoResumen> buscar(@RequestParam(required = false) String texto,
            @RequestParam(defaultValue = "false") boolean incluirBaja,
            @RequestParam(required = false) Long lineaId) {
        return jerarquia.buscar(texto, null, lineaId, incluirBaja).stream().map(ActivoResumen::de).toList();
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public ActivoDetalle detalle(@PathVariable Long id) {
        return ActivoDetalle.de(jerarquia.detalle(id));
    }

    @PreAuthorize(ADMIN)
    @PostMapping
    public ResponseEntity<ActivoDetalle> crear(@Valid @RequestBody ActivoEntrada entrada) {
        Activo activo = jerarquia.crearActivo(datos(entrada));
        return ResponseEntity.created(URI.create("/api/activos/" + activo.getId())).body(ActivoDetalle.de(activo));
    }

    @PreAuthorize(ADMIN)
    @PutMapping("/{id}")
    public ActivoDetalle editar(@PathVariable Long id, @Valid @RequestBody ActivoEntrada entrada) {
        ConAvisos<Activo> resultado = jerarquia.editarActivo(id, datos(entrada));
        return ActivoDetalle.de(resultado.valor(), resultado.avisos());
    }

    @PreAuthorize(ADMIN)
    @DeleteMapping("/{id}")
    public RetiradaDto retirar(@PathVariable Long id) {
        Retirada retirada = jerarquia.retirar(id);
        return new RetiradaDto(retirada.borrado() ? "BORRADO" : "DADO_DE_BAJA", retirada.avisos());
    }

    @PreAuthorize(ADMIN)
    @PostMapping("/{id}/reactivacion")
    public ActivoDetalle reactivar(@PathVariable Long id) {
        return ActivoDetalle.de(jerarquia.reactivar(id));
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}/repuestos")
    public List<RepuestoDto> repuestos(@PathVariable Long id) {
        return ActivoDetalle.de(jerarquia.detalle(id)).repuestos();
    }

    @PreAuthorize(ADMIN)
    @PutMapping("/{id}/repuestos/{repuestoId}")
    public ResponseEntity<Void> vincular(@PathVariable Long id, @PathVariable Long repuestoId) {
        catalogo.vincular(id, repuestoId);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize(ADMIN)
    @DeleteMapping("/{id}/repuestos/{repuestoId}")
    public ResponseEntity<Void> desvincular(@PathVariable Long id, @PathVariable Long repuestoId) {
        catalogo.desvincular(id, repuestoId);
        return ResponseEntity.noContent().build();
    }

    private static DatosActivo datos(ActivoEntrada e) {
        return new DatosActivo(e.codigo(), e.nombre(), e.tipoId(), e.lineaId(), e.ubicacion());
    }
}

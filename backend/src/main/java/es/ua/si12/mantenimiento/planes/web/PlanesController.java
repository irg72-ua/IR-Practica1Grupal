package es.ua.si12.mantenimiento.planes.web;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import es.ua.si12.mantenimiento.planes.servicio.GestionPlanesService;
import es.ua.si12.mantenimiento.planes.web.PlanesDtos.PlanDto;
import es.ua.si12.mantenimiento.planes.web.PlanesDtos.PlanEntrada;
import jakarta.validation.Valid;

/**
 * Planes preventivos (contracts/02-planes.md; spec-002). Solo el planificador consulta y
 * gestiona planes (HU-02-CA12, CA21; clarify Q5).
 */
@RestController
@RequestMapping("/api/planes")
public class PlanesController {

    private static final String PLAN = "hasRole('PLANIFICADOR')";

    private final GestionPlanesService gestion;

    public PlanesController(GestionPlanesService gestion) {
        this.gestion = gestion;
    }

    /** HU-02-CA11. */
    @PreAuthorize(PLAN)
    @GetMapping
    public List<PlanDto> deActivo(@RequestParam Long activoId) {
        return gestion.listarPorActivo(activoId).stream().map(PlanDto::de).toList();
    }

    /** HU-02-CA7: detalle con el checklist vigente. */
    @PreAuthorize(PLAN)
    @GetMapping("/{id}")
    public PlanDto detalle(@PathVariable Long id) {
        return PlanDto.de(gestion.detalle(id));
    }

    /** HU-02-CA1…CA4, CA17. */
    @PreAuthorize(PLAN)
    @PostMapping
    public ResponseEntity<PlanDto> crear(@Valid @RequestBody PlanEntrada entrada) {
        PlanDto plan = PlanDto.de(gestion.crear(entrada.aEntrada()));
        return ResponseEntity.created(URI.create("/api/planes/" + plan.id())).body(plan);
    }

    /** HU-02-CA9, CA13, CA19, CA20 (el activoId de la entrada se ignora). */
    @PreAuthorize(PLAN)
    @PutMapping("/{id}")
    public PlanDto modificar(@PathVariable Long id, @Valid @RequestBody PlanEntrada entrada) {
        return PlanDto.de(gestion.modificar(id, entrada.aEntrada()));
    }

    /** HU-02-CA10. */
    @PreAuthorize(PLAN)
    @PostMapping("/{id}/desactivacion")
    public PlanDto desactivar(@PathVariable Long id) {
        return PlanDto.de(gestion.desactivar(id));
    }

    /** HU-02-CA10, CA13 (409 si el activo está de baja). */
    @PreAuthorize(PLAN)
    @PostMapping("/{id}/activacion")
    public PlanDto activar(@PathVariable Long id) {
        return PlanDto.de(gestion.activar(id));
    }
}

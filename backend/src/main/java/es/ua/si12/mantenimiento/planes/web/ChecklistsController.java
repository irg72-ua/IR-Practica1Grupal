package es.ua.si12.mantenimiento.planes.web;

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

import es.ua.si12.mantenimiento.planes.servicio.ChecklistService;
import es.ua.si12.mantenimiento.planes.web.PlanesDtos.PuntoDto;
import es.ua.si12.mantenimiento.planes.web.PlanesDtos.PuntoEntrada;
import jakarta.validation.Valid;

/** Checklist por tipo de activo (contracts/02-planes.md §Checklist; HU-02-CA7, CA8, CA12, CA21). */
@RestController
@RequestMapping("/api/checklists/{tipoActivoId}")
public class ChecklistsController {

    private static final String PLAN = "hasRole('PLANIFICADOR')";

    private final ChecklistService checklists;

    public ChecklistsController(ChecklistService checklists) {
        this.checklists = checklists;
    }

    @PreAuthorize(PLAN)
    @GetMapping
    public List<PuntoDto> listar(@PathVariable Long tipoActivoId) {
        return checklists.listar(tipoActivoId).stream().map(PuntoDto::de).toList();
    }

    @PreAuthorize(PLAN)
    @PostMapping("/puntos")
    public ResponseEntity<PuntoDto> anadir(@PathVariable Long tipoActivoId, @Valid @RequestBody PuntoEntrada entrada) {
        PuntoDto punto = PuntoDto.de(checklists.anadir(tipoActivoId, entrada.texto(), entrada.critico()));
        return ResponseEntity.created(URI.create("/api/checklists/" + tipoActivoId + "/puntos/" + punto.id()))
                .body(punto);
    }

    @PreAuthorize(PLAN)
    @PutMapping("/puntos/{puntoId}")
    public PuntoDto modificar(@PathVariable Long tipoActivoId, @PathVariable Long puntoId,
            @Valid @RequestBody PuntoEntrada entrada) {
        return PuntoDto.de(checklists.modificar(tipoActivoId, puntoId, entrada.texto(), entrada.critico()));
    }

    @PreAuthorize(PLAN)
    @DeleteMapping("/puntos/{puntoId}")
    public ResponseEntity<Void> retirar(@PathVariable Long tipoActivoId, @PathVariable Long puntoId) {
        checklists.retirar(tipoActivoId, puntoId);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize(PLAN)
    @PutMapping("/orden")
    public List<PuntoDto> reordenar(@PathVariable Long tipoActivoId, @RequestBody List<Long> ids) {
        return checklists.reordenar(tipoActivoId, ids).stream().map(PuntoDto::de).toList();
    }
}

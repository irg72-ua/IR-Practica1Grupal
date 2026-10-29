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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import es.ua.si12.mantenimiento.activos.servicio.JerarquiaService;
import es.ua.si12.mantenimiento.activos.web.ActivosDtos.LineaDto;
import es.ua.si12.mantenimiento.activos.web.ActivosDtos.LineaEntrada;
import es.ua.si12.mantenimiento.activos.web.ActivosDtos.NombreEntrada;
import es.ua.si12.mantenimiento.activos.web.ActivosDtos.PlantaDto;
import jakarta.validation.Valid;

/** Plantas y líneas (contracts/01-activos.md §Plantas y líneas; spec-001). */
@RestController
public class PlantasController {

    private static final String ADMIN = "hasRole('ADMIN_DATOS_MAESTROS')";

    private final JerarquiaService jerarquia;

    public PlantasController(JerarquiaService jerarquia) {
        this.jerarquia = jerarquia;
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/api/plantas")
    public List<PlantaDto> plantas() {
        return jerarquia.plantas().stream().map(PlantaDto::de).toList();
    }

    @PreAuthorize(ADMIN)
    @PostMapping("/api/plantas")
    public ResponseEntity<PlantaDto> crearPlanta(@Valid @RequestBody NombreEntrada entrada) {
        PlantaDto planta = PlantaDto.de(jerarquia.crearPlanta(entrada.nombre()));
        return ResponseEntity.created(URI.create("/api/plantas/" + planta.id())).body(planta);
    }

    @PreAuthorize(ADMIN)
    @PutMapping("/api/plantas/{id}")
    public PlantaDto renombrarPlanta(@PathVariable Long id, @Valid @RequestBody NombreEntrada entrada) {
        return PlantaDto.de(jerarquia.renombrarPlanta(id, entrada.nombre()));
    }

    @PreAuthorize(ADMIN)
    @DeleteMapping("/api/plantas/{id}")
    public ResponseEntity<Void> borrarPlanta(@PathVariable Long id) {
        jerarquia.borrarPlanta(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/api/lineas")
    public List<LineaDto> lineas(@RequestParam(required = false) Long plantaId) {
        return jerarquia.lineas(plantaId).stream().map(LineaDto::de).toList();
    }

    @PreAuthorize(ADMIN)
    @PostMapping("/api/lineas")
    public ResponseEntity<LineaDto> crearLinea(@Valid @RequestBody LineaEntrada entrada) {
        LineaDto linea = LineaDto.de(jerarquia.crearLinea(entrada.plantaId(), entrada.nombre()));
        return ResponseEntity.created(URI.create("/api/lineas/" + linea.id())).body(linea);
    }

    @PreAuthorize(ADMIN)
    @PutMapping("/api/lineas/{id}")
    public LineaDto renombrarLinea(@PathVariable Long id, @Valid @RequestBody NombreEntrada entrada) {
        return LineaDto.de(jerarquia.renombrarLinea(id, entrada.nombre()));
    }

    @PreAuthorize(ADMIN)
    @DeleteMapping("/api/lineas/{id}")
    public ResponseEntity<Void> borrarLinea(@PathVariable Long id) {
        jerarquia.borrarLinea(id);
        return ResponseEntity.noContent().build();
    }
}

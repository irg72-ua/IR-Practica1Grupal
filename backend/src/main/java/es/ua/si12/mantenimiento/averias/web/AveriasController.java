package es.ua.si12.mantenimiento.averias.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import es.ua.si12.mantenimiento.averias.servicio.AveriasService;
import es.ua.si12.mantenimiento.averias.web.AveriasDtos.AveriaDto;
import es.ua.si12.mantenimiento.averias.web.AveriasDtos.ReporteDto;
import es.ua.si12.mantenimiento.averias.web.AveriasDtos.ReporteEntrada;

/** Averías (contracts/06-averias.md): solo técnicos y planificadores (HU-06-CA11; clarify Q2). */
@RestController
@RequestMapping("/api/averias")
@PreAuthorize("hasAnyRole('TECNICO','PLANIFICADOR')")
public class AveriasController {

    private final AveriasService servicio;

    public AveriasController(AveriasService servicio) {
        this.servicio = servicio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReporteDto reportar(@Validated @RequestBody ReporteEntrada entrada) {
        return servicio.reportar(entrada);
    }

    @GetMapping("/mias")
    public List<AveriaDto> mias() {
        return servicio.mias();
    }

    @GetMapping("/{id}")
    public AveriaDto obtener(@PathVariable Long id) {
        return servicio.obtener(id);
    }
}

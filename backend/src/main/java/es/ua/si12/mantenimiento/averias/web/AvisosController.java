package es.ua.si12.mantenimiento.averias.web;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import es.ua.si12.mantenimiento.averias.servicio.AveriasService;
import es.ua.si12.mantenimiento.averias.web.AveriasDtos.AvisoDto;
import es.ua.si12.mantenimiento.averias.web.AveriasDtos.TotalDto;

/** Avisos urgentes (contracts/06-averias.md): solo planificadores (HU-06-CA12). */
@RestController
@RequestMapping("/api/avisos")
@PreAuthorize("hasRole('PLANIFICADOR')")
public class AvisosController {

    private final AveriasService servicio;

    public AvisosController(AveriasService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<AvisoDto> listar(@RequestParam(defaultValue = "false") boolean soloNoLeidos) {
        return servicio.avisos(soloNoLeidos);
    }

    @GetMapping("/no-leidos/total")
    public TotalDto totalNoLeidos() {
        return new TotalDto(servicio.totalNoLeidos());
    }

    @PostMapping("/{id}/lectura")
    public AvisoDto marcarLeido(@PathVariable Long id) {
        return servicio.marcarLeido(id);
    }
}

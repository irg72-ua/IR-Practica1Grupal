package es.ua.si12.mantenimiento.ordenes.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import es.ua.si12.mantenimiento.comun.PaginaDto;
import es.ua.si12.mantenimiento.ordenes.servicio.MisOrdenesService;

/**
 * «Mis órdenes» del técnico (contracts/03-ordenes.md): lista paginada y detalle, de solo
 * lectura. Solo rol TECNICO (CA10/Fr-007); el detalle añade 403/404 por propiedad y estado.
 */
@RestController
@RequestMapping("/api/mis-ordenes")
@PreAuthorize("hasRole('TECNICO')")
public class MisOrdenesController {

    private final MisOrdenesService servicio;

    public MisOrdenesController(MisOrdenesService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public PaginaDto<OrdenResumen> lista(
            @RequestParam(defaultValue = "TODAS") String filtro,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamano) {
        return servicio.lista(filtro, pagina, tamano);
    }

    @GetMapping("/{id}")
    public OrdenDetalle detalle(@PathVariable Long id) {
        return servicio.detalle(id);
    }
}

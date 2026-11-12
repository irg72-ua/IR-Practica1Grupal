package es.ua.si12.mantenimiento.ejecucion.web;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import es.ua.si12.mantenimiento.ejecucion.servicio.EjecucionService;
import es.ua.si12.mantenimiento.ejecucion.web.EjecucionEntradas.CierreEntrada;
import es.ua.si12.mantenimiento.ejecucion.web.EjecucionEntradas.ConsumoEntrada;
import es.ua.si12.mantenimiento.ejecucion.web.EjecucionEntradas.PuntoEntrada;

/**
 * Ejecución de órdenes (contracts/05-ejecucion.md): 7 rutas, todas solo para TECNICO
 * (HU-05-CA12); la propiedad de la orden y los estados los comprueba el servicio (403/409).
 */
@RestController
@RequestMapping("/api/ejecuciones/{ordenId}")
@PreAuthorize("hasRole('TECNICO')")
public class EjecucionController {

    private final EjecucionService servicio;

    public EjecucionController(EjecucionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public EjecucionDto consultar(@PathVariable Long ordenId) {
        return servicio.consultar(ordenId);
    }

    @PostMapping("/inicio")
    @ResponseStatus(HttpStatus.CREATED)
    public EjecucionDto iniciar(@PathVariable Long ordenId) {
        return servicio.iniciar(ordenId);
    }

    @PutMapping("/puntos/{posicion}")
    public EjecucionDto marcarPunto(@PathVariable Long ordenId, @PathVariable int posicion,
            @Validated @RequestBody PuntoEntrada entrada) {
        return servicio.marcarPunto(ordenId, posicion, entrada);
    }

    @DeleteMapping("/puntos/{posicion}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desmarcarPunto(@PathVariable Long ordenId, @PathVariable int posicion) {
        servicio.desmarcarPunto(ordenId, posicion);
    }

    @PostMapping("/consumos")
    @ResponseStatus(HttpStatus.CREATED)
    public ConsumoDto registrarConsumo(@PathVariable Long ordenId, @Validated @RequestBody ConsumoEntrada entrada) {
        return servicio.registrarConsumo(ordenId, entrada);
    }

    @DeleteMapping("/consumos/{consumoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarConsumo(@PathVariable Long ordenId, @PathVariable Long consumoId) {
        servicio.eliminarConsumo(ordenId, consumoId);
    }

    @PostMapping("/cierre")
    public EjecucionDto cerrar(@PathVariable Long ordenId, @Validated @RequestBody CierreEntrada entrada) {
        return servicio.cerrar(ordenId, entrada);
    }
}

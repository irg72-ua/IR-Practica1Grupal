package es.ua.si12.mantenimiento.indicadores.fiabilidad.web;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import es.ua.si12.mantenimiento.comun.error.EntradaInvalidaException;
import es.ua.si12.mantenimiento.indicadores.fiabilidad.servicio.IndicadoresService;
import es.ua.si12.mantenimiento.indicadores.fiabilidad.web.IndicadoresDtos.IndicadorActivo;
import es.ua.si12.mantenimiento.indicadores.fiabilidad.web.IndicadoresDtos.IndicadorLinea;
import es.ua.si12.mantenimiento.indicadores.fiabilidad.web.IndicadoresDtos.Indicadores;

/**
 * Indicadores de fiabilidad (contracts/08-indicadores.md): responsable de fiabilidad y
 * planificador (HU-08-CA11); el resto, 403 (CA12). Aquí solo se lee el formato de las fechas.
 */
@RestController
@RequestMapping("/api/indicadores")
@PreAuthorize("hasAnyRole('RESPONSABLE_FIABILIDAD','PLANIFICADOR')")
public class IndicadoresController {

    private final IndicadoresService servicio;

    public IndicadoresController(IndicadoresService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/activos")
    public Indicadores<IndicadorActivo> activos(@RequestParam(required = false) String desde,
            @RequestParam(required = false) String hasta, @RequestParam(required = false) Long plantaId,
            @RequestParam(required = false) Long lineaId) {
        return servicio.porActivo(fecha("desde", desde), fecha("hasta", hasta), plantaId, lineaId);
    }

    @GetMapping("/lineas")
    public Indicadores<IndicadorLinea> lineas(@RequestParam(required = false) String desde,
            @RequestParam(required = false) String hasta, @RequestParam(required = false) Long plantaId) {
        return servicio.porLinea(fecha("desde", desde), fecha("hasta", hasta), plantaId);
    }

    /** HU-08-CA9: una fecha mal formada también es un periodo no válido (400 con `campos`). */
    private static LocalDate fecha(String campo, String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(valor.strip());
        } catch (DateTimeParseException e) {
            throw new EntradaInvalidaException("El periodo no es válido.",
                    Map.of(campo, "Use el formato AAAA-MM-DD."));
        }
    }
}

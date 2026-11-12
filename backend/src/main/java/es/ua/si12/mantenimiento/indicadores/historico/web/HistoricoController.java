package es.ua.si12.mantenimiento.indicadores.historico.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import es.ua.si12.mantenimiento.indicadores.historico.servicio.FiltroHistorico;
import es.ua.si12.mantenimiento.indicadores.historico.servicio.HistoricoDtos.HistoricoActivoDto;
import es.ua.si12.mantenimiento.indicadores.historico.servicio.HistoricoDtos.IntervencionDetalleDto;
import es.ua.si12.mantenimiento.indicadores.historico.servicio.HistoricoDtos.ResumenHistoricoDto;
import es.ua.si12.mantenimiento.indicadores.historico.servicio.HistoricoService;

/**
 * Histórico de intervenciones (contracts/07-historico.md; spec-007). Solo lectura, para
 * planificador y responsable de fiabilidad (HU-07-CA12, CA13). Los parámetros llegan como texto
 * para devolver el 400 común con `campos` (plan, decisión 6).
 */
@RestController
@RequestMapping("/api/historico")
public class HistoricoController {

    private static final String LECTORES = "hasAnyRole('PLANIFICADOR','RESPONSABLE_FIABILIDAD')";

    private final HistoricoService servicio;

    public HistoricoController(HistoricoService servicio) {
        this.servicio = servicio;
    }

    /** HU-07-CA1–CA5, CA8–CA10, CA15–CA18, CA20. */
    @PreAuthorize(LECTORES)
    @GetMapping("/activos/{activoId}")
    public HistoricoActivoDto historico(@PathVariable Long activoId, @RequestParam(required = false) String tipo,
            @RequestParam(required = false) String desde, @RequestParam(required = false) String hasta,
            @RequestParam(required = false) String pagina, @RequestParam(required = false) String tamano) {
        return servicio.historico(activoId, FiltroHistorico.de(tipo, desde, hasta, pagina, tamano));
    }

    /** HU-07-CA11, CA14. */
    @PreAuthorize(LECTORES)
    @GetMapping("/activos/{activoId}/resumen")
    public ResumenHistoricoDto resumen(@PathVariable Long activoId, @RequestParam(required = false) String tipo,
            @RequestParam(required = false) String desde, @RequestParam(required = false) String hasta) {
        return servicio.resumen(activoId, FiltroHistorico.de(tipo, desde, hasta, null, null));
    }

    /** HU-07-CA6, CA7, CA18, CA21. */
    @PreAuthorize(LECTORES)
    @GetMapping("/intervenciones/{ordenId}")
    public IntervencionDetalleDto detalle(@PathVariable Long ordenId) {
        return servicio.detalle(ordenId);
    }
}

package es.ua.si12.mantenimiento.ordenes.web;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import es.ua.si12.mantenimiento.comun.PaginaDto;
import es.ua.si12.mantenimiento.comun.error.EntradaInvalidaException;
import es.ua.si12.mantenimiento.ordenes.servicio.CargaService;
import es.ua.si12.mantenimiento.ordenes.servicio.GeneracionOrdenesService;
import es.ua.si12.mantenimiento.ordenes.servicio.GestionOrdenesService;
import es.ua.si12.mantenimiento.ordenes.web.OrdenesDtos.CancelacionEntrada;
import es.ua.si12.mantenimiento.ordenes.web.OrdenesDtos.CargaTecnicoDto;
import es.ua.si12.mantenimiento.ordenes.web.OrdenesDtos.OrdenConAvisosDto;
import es.ua.si12.mantenimiento.ordenes.web.OrdenesDtos.OrdenDetalleDto;
import es.ua.si12.mantenimiento.ordenes.web.OrdenesDtos.OrdenResumenDto;
import es.ua.si12.mantenimiento.ordenes.web.OrdenesDtos.ReajusteEntrada;
import es.ua.si12.mantenimiento.ordenes.web.OrdenesDtos.ResultadoGeneracionDto;
import jakarta.validation.Valid;

/**
 * Gestión de órdenes y carga (contracts/03-ordenes.md §Gestión; spec-003). Solo el planificador,
 * también en las consultas (HU-03-CA13).
 */
@RestController
@RequestMapping("/api/ordenes")
public class OrdenesController {

    private static final String PLAN = "hasRole('PLANIFICADOR')";
    private static final int TAMANO_MAXIMO = 100;

    private final GeneracionOrdenesService generacion;
    private final GestionOrdenesService gestion;
    private final CargaService carga;

    public OrdenesController(GeneracionOrdenesService generacion, GestionOrdenesService gestion, CargaService carga) {
        this.generacion = generacion;
        this.gestion = gestion;
        this.carga = carga;
    }

    /** HU-03-CA1–CA5, CA14–CA17, CA19–CA21, CA24, CA25. */
    @PreAuthorize(PLAN)
    @PostMapping("/generacion")
    public ResultadoGeneracionDto generar() {
        GeneracionOrdenesService.ResultadoGeneracion r = generacion.generar();
        LocalDate hoy = gestion.hoy();
        return new ResultadoGeneracionDto(r.ordenesCreadas().stream().map(o -> OrdenResumenDto.desde(o, hoy)).toList(),
                r.planesRevisados(), r.planesConOrdenAbierta(), r.avisos());
    }

    /** HU-03-CA6. */
    @PreAuthorize(PLAN)
    @GetMapping
    public PaginaDto<OrdenResumenDto> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate semana,
            @RequestParam(required = false) String estado, @RequestParam(required = false) Long tecnicoId,
            @RequestParam(defaultValue = "false") boolean sinTecnico, @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamano) {
        if (pagina < 0 || tamano < 1 || tamano > TAMANO_MAXIMO) {
            throw new EntradaInvalidaException("Paginación no válida: página ≥ 0 y tamaño entre 1 y 100.");
        }
        LocalDate hoy = gestion.hoy();
        return PaginaDto.de(gestion.listar(semana, estado, tecnicoId, sinTecnico, PageRequest.of(pagina, tamano)),
                o -> OrdenResumenDto.desde(o, hoy));
    }

    /** HU-03-CA6, CA9, CA22, CA23. */
    @PreAuthorize(PLAN)
    @GetMapping("/carga")
    public List<CargaTecnicoDto> carga(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate semana) {
        return carga.cargaSemana(semana).stream().map(CargaTecnicoDto::de).toList();
    }

    @PreAuthorize(PLAN)
    @GetMapping("/{id}")
    public OrdenDetalleDto detalle(@PathVariable Long id) {
        GestionOrdenesService.DetalleOrden d = gestion.detalle(id);
        return OrdenDetalleDto.desde(d.orden(), d.repuestosActivo(), gestion.hoy());
    }

    /** HU-03-CA7–CA11, CA18, CA22, CA23. */
    @PreAuthorize(PLAN)
    @PatchMapping("/{id}")
    public OrdenConAvisosDto reajustar(@PathVariable Long id, @RequestBody ReajusteEntrada entrada) {
        GestionOrdenesService.OrdenReajustada r = gestion.reajustar(id, entrada.aCambios());
        return new OrdenConAvisosDto(OrdenResumenDto.desde(r.orden(), gestion.hoy()), r.avisos());
    }

    /** HU-03-CA12, CA22. */
    @PreAuthorize(PLAN)
    @PostMapping("/{id}/cancelacion")
    public OrdenResumenDto cancelar(@PathVariable Long id, @Valid @RequestBody CancelacionEntrada entrada) {
        return OrdenResumenDto.desde(gestion.cancelar(id, entrada.motivo()), gestion.hoy());
    }
}

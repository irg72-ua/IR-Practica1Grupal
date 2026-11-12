package es.ua.si12.mantenimiento.indicadores.historico.servicio;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.Repuesto;
import es.ua.si12.mantenimiento.activos.servicio.ActivosService;
import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.comun.Gravedad;
import es.ua.si12.mantenimiento.comun.PaginaDto;
import es.ua.si12.mantenimiento.comun.error.ConflictoEstadoException;
import es.ua.si12.mantenimiento.ejecucion.dominio.RegistroEjecucion;
import es.ua.si12.mantenimiento.ejecucion.dominio.ResultadoPunto;
import es.ua.si12.mantenimiento.indicadores.historico.repositorio.HistoricoRepository;
import es.ua.si12.mantenimiento.indicadores.historico.servicio.HistoricoDtos.ActivoHistoricoDto;
import es.ua.si12.mantenimiento.indicadores.historico.servicio.HistoricoDtos.AveriaAbiertaDto;
import es.ua.si12.mantenimiento.indicadores.historico.servicio.HistoricoDtos.AveriaOrigenDto;
import es.ua.si12.mantenimiento.indicadores.historico.servicio.HistoricoDtos.ConsumoDto;
import es.ua.si12.mantenimiento.indicadores.historico.servicio.HistoricoDtos.HistoricoActivoDto;
import es.ua.si12.mantenimiento.indicadores.historico.servicio.HistoricoDtos.IntervencionDetalleDto;
import es.ua.si12.mantenimiento.indicadores.historico.servicio.HistoricoDtos.IntervencionResumenDto;
import es.ua.si12.mantenimiento.indicadores.historico.servicio.HistoricoDtos.OrigenDto;
import es.ua.si12.mantenimiento.indicadores.historico.servicio.HistoricoDtos.PuntoDto;
import es.ua.si12.mantenimiento.indicadores.historico.servicio.HistoricoDtos.RepuestoConsumidoDto;
import es.ua.si12.mantenimiento.indicadores.historico.servicio.HistoricoDtos.RepuestoDto;
import es.ua.si12.mantenimiento.indicadores.historico.servicio.HistoricoDtos.ResumenHistoricoDto;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;
import es.ua.si12.mantenimiento.ordenes.servicio.OrdenesService;

/**
 * Histórico de intervenciones de un activo (spec-007, HU-07). Solo lectura. Las órdenes cerradas
 * salen de OrdenesService.cerradasDeActivo (la misma selección para la lista y el resumen); los
 * registros, consumos y averías, de HistoricoRepository (plan, decisiones 2 y 3; B1).
 */
@Service
@Transactional(readOnly = true)
public class HistoricoService {

    private static final int TOP_REPUESTOS = 3;

    private final ActivosService activos;
    private final OrdenesService ordenes;
    private final HistoricoRepository historico;

    public HistoricoService(ActivosService activos, OrdenesService ordenes, HistoricoRepository historico) {
        this.activos = activos;
        this.ordenes = ordenes;
        this.historico = historico;
    }

    /** HU-07-CA1–CA5, CA8–CA10, CA15–CA18, CA20: cabecera, averías abiertas y una página de intervenciones. */
    public HistoricoActivoDto historico(Long activoId, FiltroHistorico filtro) {
        Activo activo = activos.obtener(activoId);
        Page<OrdenTrabajo> pagina = ordenes.cerradasDeActivo(activoId, filtro.tipo(), filtro.desde(), filtro.hasta(),
                PageRequest.of(filtro.pagina(), filtro.tamano()));
        Map<Long, RegistroEjecucion> registros = registrosDe(pagina.getContent());
        List<AveriaAbiertaDto> abiertas = historico.averiasAbiertas(activoId).stream()
                .map(AveriaAbiertaDto::de).toList();
        return new HistoricoActivoDto(ActivoHistoricoDto.de(activo), abiertas,
                PaginaDto.de(pagina, o -> resumen(o, registros.get(o.getId()))));
    }

    /** HU-07-CA11, CA14: solo las COMPLETADAS de la misma selección que la lista (B2). */
    public ResumenHistoricoDto resumen(Long activoId, FiltroHistorico filtro) {
        activos.obtener(activoId);
        List<OrdenTrabajo> completadas = ordenes.cerradasDeActivo(activoId, filtro.tipo(), filtro.desde(),
                        filtro.hasta(), Pageable.unpaged()).getContent().stream()
                .filter(o -> o.getEstado() == EstadoOrden.COMPLETADA)
                .toList();
        long preventivas = completadas.stream().filter(o -> o.getTipo() == TipoOrden.PREVENTIVA).count();
        Map<Gravedad, Long> gravedades = new EnumMap<>(Gravedad.class);
        for (Gravedad g : Gravedad.values()) {
            gravedades.put(g, 0L);
        }
        completadas.stream().filter(o -> o.getTipo() == TipoOrden.CORRECTIVA && o.getAveria() != null)
                .forEach(o -> gravedades.merge(o.getAveria().getGravedad(), 1L, Long::sum));
        List<RepuestoConsumidoDto> top = completadas.isEmpty() ? List.of()
                : historico.totalesRepuestos(completadas.stream().map(OrdenTrabajo::getId).toList(),
                                PageRequest.of(0, TOP_REPUESTOS)).stream()
                        .map(fila -> new RepuestoConsumidoDto(RepuestoDto.de((Repuesto) fila[0]), (BigDecimal) fila[1]))
                        .toList();
        return new ResumenHistoricoDto(preventivas, completadas.size() - preventivas, gravedades, top);
    }

    /** HU-07-CA6, CA7, CA18, CA21: detalle de una intervención cerrada; 409 si la orden no está cerrada. */
    public IntervencionDetalleDto detalle(Long ordenId) {
        OrdenTrabajo orden = ordenes.obtener(ordenId);
        if (orden.getEstado() != EstadoOrden.COMPLETADA && orden.getEstado() != EstadoOrden.CANCELADA) {
            throw new ConflictoEstadoException("La orden no está cerrada: todavía no forma parte del histórico.");
        }
        RegistroEjecucion registro = orden.getEstado() == EstadoOrden.COMPLETADA
                ? historico.registroDeOrden(ordenId).orElse(null) : null;
        IntervencionResumenDto r = resumen(orden, registro);
        List<PuntoDto> puntos = List.of();
        List<ConsumoDto> consumos = List.of();
        if (registro != null) {
            Map<Integer, ResultadoPunto> resultados = registro.getResultados().stream()
                    .collect(Collectors.toMap(ResultadoPunto::getPosicion, Function.identity(), (a, b) -> a));
            puntos = orden.getChecklist().stream().map(p -> {
                ResultadoPunto res = resultados.get(p.getPosicion());
                return new PuntoDto(p.getPosicion(), p.getTexto(), p.isCritico(),
                        res == null ? null : res.getResultado(), res == null ? null : res.getObservacion());
            }).toList();
            consumos = historico.consumosDeRegistro(registro.getId()).stream()
                    .map(c -> new ConsumoDto(c.getId(), RepuestoDto.de(c.getRepuesto()), c.getCantidad()))
                    .toList();
        }
        Averia averia = orden.getAveria();
        return new IntervencionDetalleDto(r.ordenId(), r.tipo(), r.estado(), r.fechaIntervencion(), r.tecnicoNombre(),
                r.minutosEmpleados(), r.origen(), r.motivoCancelacion(), orden.getDescripcion(),
                registro == null ? null : registro.getInicio(), registro == null ? null : registro.getFin(),
                registro == null ? null : registro.getObservaciones(), puntos, consumos,
                averia == null ? null : new AveriaOrigenDto(averia.getDescripcion(), averia.getGravedad(),
                        averia.getFechaDeteccion(), averia.getFechaResolucion()));
    }

    private Map<Long, RegistroEjecucion> registrosDe(List<OrdenTrabajo> lista) {
        if (lista.isEmpty()) {
            return Map.of();
        }
        return historico.registrosDeOrdenes(lista.stream().map(OrdenTrabajo::getId).toList()).stream()
                .collect(Collectors.toMap(r -> r.getOrden().getId(), Function.identity()));
    }

    /**
     * Fecha, técnico y tiempo de una intervención (plan, decisión 4; B4): completada → datos del
     * registro; cancelada → fecha de cancelación y técnico asignado, sin tiempo; completada sin
     * registro (anómalo) → fecha programada y técnico de la orden.
     */
    private static IntervencionResumenDto resumen(OrdenTrabajo o, RegistroEjecucion registro) {
        LocalDateTime fecha;
        String tecnico;
        Integer minutos = null;
        if (o.getEstado() == EstadoOrden.COMPLETADA && registro != null) {
            fecha = registro.getFin() != null ? registro.getFin() : o.getFechaProgramada().atStartOfDay();
            tecnico = registro.getTecnicoNombre();
            minutos = registro.getMinutosEmpleados();
        } else {
            fecha = o.getFechaCancelacion() != null ? o.getFechaCancelacion() : o.getFechaProgramada().atStartOfDay();
            tecnico = o.getTecnico() == null ? null : o.getTecnico().getNombreCompleto();
        }
        OrigenDto origen = o.getTipo() == TipoOrden.PREVENTIVA
                ? new OrigenDto(o.getPlan() == null ? null : o.getPlan().getId(),
                        o.getPlan() == null ? o.getDescripcion() : o.getPlan().getDescripcion(), null, null)
                : new OrigenDto(null, null, o.getAveria() == null ? null : o.getAveria().getId(),
                        o.getAveria() == null ? null : o.getAveria().getGravedad());
        return new IntervencionResumenDto(o.getId(), o.getTipo(), o.getEstado(), fecha, tecnico, minutos, origen,
                o.getMotivoCancelacion());
    }
}

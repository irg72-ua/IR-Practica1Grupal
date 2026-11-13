package es.ua.si12.mantenimiento.ordenes.servicio;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.comun.error.ConflictoEstadoException;
import es.ua.si12.mantenimiento.comun.error.NoEncontradoException;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;
import es.ua.si12.mantenimiento.ordenes.repositorio.GestionOrdenesRepository;

/**
 * Servicio público del módulo ordenes (contracts/servicios-entre-modulos.md). Lo implementa
 * spec-003 (plan, decisión 11); lo usan spec-005, spec-006 y spec-007.
 */
@Service
@Transactional(readOnly = true)
public class OrdenesService {

    /** Duración por defecto de una correctiva (data-model.md §OrdenTrabajo). */
    public static final BigDecimal DURACION_CORRECTIVA = new BigDecimal("2");
    private static final LocalDate SIN_LIMITE_DESDE = LocalDate.of(1900, 1, 1);
    private static final LocalDate SIN_LIMITE_HASTA = LocalDate.of(9999, 12, 31);

    private final GestionOrdenesRepository ordenes;
    private final Clock reloj;

    public OrdenesService(GestionOrdenesRepository ordenes, Clock reloj) {
        this.ordenes = ordenes;
        this.reloj = reloj;
    }

    /** Correctiva pendiente, sin técnico, prioridad = gravedad, para hoy y 2 h (spec-006, HU-06-CA2). */
    @Transactional
    public OrdenTrabajo crearCorrectiva(Averia averia) {
        String descripcion = averia.getDescripcion();
        if (descripcion.length() > 255) {
            descripcion = descripcion.substring(0, 255);
        }
        OrdenTrabajo orden = new OrdenTrabajo(TipoOrden.CORRECTIVA, averia.getActivo(), descripcion,
                Prioridad.valueOf(averia.getGravedad().name()), LocalDate.now(reloj), DURACION_CORRECTIVA,
                LocalDateTime.now(reloj));
        orden.setAveria(averia);
        return ordenes.save(orden);
    }

    public OrdenTrabajo obtener(Long id) {
        return ordenes.findById(id).orElseThrow(() -> new NoEncontradoException("La orden no existe."));
    }

    /**
     * 409 si no está PENDIENTE (spec-005, HU-05-CA1) y 409 si el activo está de baja (B4,
     * provisional hasta el acuerdo con Francisco).
     */
    @Transactional
    public void marcarEnCurso(Long id) {
        OrdenTrabajo orden = obtener(id);
        if (orden.getEstado() != EstadoOrden.PENDIENTE) {
            throw new ConflictoEstadoException("Solo se puede iniciar una orden pendiente.");
        }
        if (orden.getActivo().getEstado() == EstadoActivo.DE_BAJA) {
            throw new ConflictoEstadoException("El activo está dado de baja: la orden no se puede iniciar.");
        }
        orden.setEstado(EstadoOrden.EN_CURSO);
    }

    /** 409 si no está EN_CURSO (spec-005, HU-05-CA2). */
    @Transactional
    public void marcarCompletada(Long id) {
        OrdenTrabajo orden = obtener(id);
        if (orden.getEstado() != EstadoOrden.EN_CURSO) {
            throw new ConflictoEstadoException("Solo se puede completar una orden en curso.");
        }
        orden.setEstado(EstadoOrden.COMPLETADA);
    }

    /**
     * Órdenes COMPLETADAS y CANCELADAS de un activo (histórico, spec-007), filtradas y ordenadas
     * (desc.) por la fecha de la intervención: fin del registro o fecha de cancelación.
     */
    public Page<OrdenTrabajo> cerradasDeActivo(Long activoId, TipoOrden tipo, LocalDate desde, LocalDate hasta,
            Pageable pageable) {
        return ordenes.cerradasDeActivo(activoId, List.of(EstadoOrden.COMPLETADA, EstadoOrden.CANCELADA),
                tipo != null, tipo != null ? tipo : TipoOrden.PREVENTIVA,
                desde != null ? desde : SIN_LIMITE_DESDE, hasta != null ? hasta : SIN_LIMITE_HASTA, pageable);
    }
}

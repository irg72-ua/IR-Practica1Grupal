package es.ua.si12.mantenimiento.ordenes.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.activos.dominio.Repuesto;
import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.averias.dominio.EstadoAveria;
import es.ua.si12.mantenimiento.comun.Gravedad;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;
import es.ua.si12.mantenimiento.ordenes.servicio.CargaService.CargaTecnico;
import es.ua.si12.mantenimiento.ordenes.servicio.ReglasOrden;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO de spec-003 (contracts/03-ordenes.md). OrdenResumenDto y OrdenDetalleDto reproducen el JSON
 * de OrdenResumen/OrdenDetalle del contrato, más `activoDeBaja` (B3). No se llaman igual que los
 * ficheros que crea spec-004 para no chocar al fusionar; se unificarán entonces (plan, decisión 13).
 */
public final class OrdenesDtos {

    private OrdenesDtos() {
    }

    public record Ref(Long id, String nombre) {
    }

    public record TecnicoRef(Long id, String nombreCompleto) {
        static TecnicoRef de(Usuario u) {
            return u == null ? null : new TecnicoRef(u.getId(), u.getNombreCompleto());
        }
    }

    public record ActivoUbicacion(Long id, String codigo, String nombre, String ubicacion, Ref linea, Ref planta) {
        static ActivoUbicacion de(Activo a) {
            return new ActivoUbicacion(a.getId(), a.getCodigo(), a.getNombre(), a.getUbicacion(),
                    new Ref(a.getLinea().getId(), a.getLinea().getNombre()),
                    new Ref(a.getLinea().getPlanta().getId(), a.getLinea().getPlanta().getNombre()));
        }
    }

    /** OrdenResumen del contrato + `activoDeBaja` (calculado, B3). */
    public record OrdenResumenDto(Long id, TipoOrden tipo, String descripcion, Prioridad prioridad, EstadoOrden estado,
            LocalDate fechaProgramada, BigDecimal duracionEstimadaHoras, boolean retrasada, TecnicoRef tecnico,
            ActivoUbicacion activo, boolean activoDeBaja) {

        public static OrdenResumenDto desde(OrdenTrabajo o, LocalDate hoy) {
            boolean abierta = o.getEstado() == EstadoOrden.PENDIENTE || o.getEstado() == EstadoOrden.EN_CURSO;
            return new OrdenResumenDto(o.getId(), o.getTipo(), o.getDescripcion(), o.getPrioridad(), o.getEstado(),
                    o.getFechaProgramada(), o.getDuracionEstimadaHoras(), abierta && o.getFechaProgramada().isBefore(hoy),
                    TecnicoRef.de(o.getTecnico()), ActivoUbicacion.de(o.getActivo()),
                    o.getActivo().getEstado() == EstadoActivo.DE_BAJA);
        }
    }

    public record PuntoDto(int posicion, String texto, boolean critico) {
    }

    public record RepuestoDto(Long id, String codigo, String nombre, String unidadMedida) {
        static RepuestoDto de(Repuesto r) {
            return new RepuestoDto(r.getId(), r.getCodigo(), r.getNombre(), r.getUnidadMedida());
        }
    }

    public record AveriaRef(Long id, String descripcion, Gravedad gravedad, LocalDateTime fechaDeteccion,
            EstadoAveria estado) {
        static AveriaRef de(Averia a) {
            return a == null ? null
                    : new AveriaRef(a.getId(), a.getDescripcion(), a.getGravedad(), a.getFechaDeteccion(), a.getEstado());
        }
    }

    /** OrdenDetalle del contrato: OrdenResumen + plan, motivo, checklist, repuestos y avería. */
    public record OrdenDetalleDto(@JsonUnwrapped OrdenResumenDto resumen, Long planId, String motivoCancelacion,
            List<PuntoDto> checklist, List<RepuestoDto> repuestosActivo, AveriaRef averia) {

        public static OrdenDetalleDto desde(OrdenTrabajo o, List<Repuesto> repuestos, LocalDate hoy) {
            return new OrdenDetalleDto(OrdenResumenDto.desde(o, hoy), o.getPlan() == null ? null : o.getPlan().getId(),
                    o.getMotivoCancelacion(),
                    o.getChecklist().stream().map(p -> new PuntoDto(p.getPosicion(), p.getTexto(), p.isCritico())).toList(),
                    repuestos.stream().map(RepuestoDto::de).toList(), AveriaRef.de(o.getAveria()));
        }
    }

    /** Respuesta del PATCH: OrdenResumen + `avisos` de sobrecarga (contracts/00 §4). */
    public record OrdenConAvisosDto(@JsonUnwrapped OrdenResumenDto orden, List<String> avisos) {
    }

    /** Entrada del PATCH; los campos ausentes o nulos no cambian (plan, decisión 5). */
    public record ReajusteEntrada(LocalDate fechaProgramada, Long tecnicoId, BigDecimal duracionEstimadaHoras) {
        ReglasOrden.Cambios aCambios() {
            return new ReglasOrden.Cambios(fechaProgramada, tecnicoId, duracionEstimadaHoras);
        }
    }

    public record CancelacionEntrada(
            @NotBlank(message = "Es obligatorio") @Size(max = 255, message = "Como máximo 255 caracteres") String motivo) {
    }

    public record CargaTecnicoDto(TecnicoRef tecnico, BigDecimal horasProgramadas, BigDecimal capacidad, int porcentaje,
            long numOrdenes) {
        static CargaTecnicoDto de(CargaTecnico c) {
            return new CargaTecnicoDto(TecnicoRef.de(c.tecnico()), c.horasProgramadas(), c.capacidad(), c.porcentaje(),
                    c.numOrdenes());
        }
    }

    /** Respuesta de POST /api/ordenes/generacion (contracts/03 + B5). */
    public record ResultadoGeneracionDto(List<OrdenResumenDto> ordenesCreadas, int planesRevisados,
            int planesConOrdenAbierta, List<String> avisos) {
    }
}

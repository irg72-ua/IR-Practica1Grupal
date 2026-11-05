package es.ua.si12.mantenimiento.planes.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.planes.dominio.ChecklistItem;
import es.ua.si12.mantenimiento.planes.dominio.EstadoPlan;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.planes.dominio.TipoPeriodicidad;
import es.ua.si12.mantenimiento.planes.servicio.GestionPlanesService.EntradaPlan;
import es.ua.si12.mantenimiento.planes.servicio.GestionPlanesService.VistaPlan;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** DTO de entrada y salida del módulo planes (contracts/02-planes.md). */
public final class PlanesDtos {

    private PlanesDtos() {
    }

    public record Ref(Long id, String nombre) {
    }

    /** Mismo formato que ActivoResumen del contrato 01. */
    public record ActivoResumen(Long id, String codigo, String nombre, Ref tipo, EstadoActivo estado,
            String ubicacion) {
        static ActivoResumen de(Activo a) {
            return new ActivoResumen(a.getId(), a.getCodigo(), a.getNombre(),
                    new Ref(a.getTipo().getId(), a.getTipo().getNombre()), a.getEstado(), a.getUbicacion());
        }
    }

    /**
     * PlanEntrada. El intervalo llega como número decimal para poder rechazar los decimales
     * (Jackson convertiría 1,5 en 1 si fuera int; plan §2). Las reglas de rango están en ReglasPlan.
     */
    public record PlanEntrada(Long activoId,
            @NotBlank(message = "Es obligatoria") @Size(max = 255, message = "Como máximo 255 caracteres") String descripcion,
            @NotNull(message = "Es obligatorio (tiempo u horas de uso)") TipoPeriodicidad tipoPeriodicidad,
            @NotNull(message = "Es obligatorio") BigDecimal intervalo,
            LocalDate fechaInicio,
            @NotNull(message = "Es obligatoria") BigDecimal duracionEstimadaHoras,
            @NotNull(message = "Es obligatoria") Prioridad prioridad) {

        EntradaPlan aEntrada() {
            return new EntradaPlan(activoId, descripcion, tipoPeriodicidad, intervalo, fechaInicio,
                    duracionEstimadaHoras, prioridad);
        }
    }

    public record PuntoDto(Long id, int posicion, String texto, boolean critico) {
        static PuntoDto de(ChecklistItem p) {
            return new PuntoDto(p.getId(), p.getPosicion(), p.getTexto(), p.isCritico());
        }
    }

    public record PuntoEntrada(
            @NotBlank(message = "Es obligatorio") @Size(max = 255, message = "Como máximo 255 caracteres") String texto,
            @NotNull(message = "Es obligatorio") Boolean critico) {
    }

    /**
     * PlanDto (+ `checklist` en el detalle y `avisos` en el alta). `suspendido` = ACTIVO con el
     * activo de baja (HU-02-CA13).
     */
    public record PlanDto(Long id, ActivoResumen activo, String descripcion, TipoPeriodicidad tipoPeriodicidad,
            int intervalo, LocalDate fechaInicio, BigDecimal horasReferencia, BigDecimal duracionEstimadaHoras,
            Prioridad prioridad, EstadoPlan estado, LocalDate fechaUltimaEjecucion, LocalDate proximaFecha,
            BigDecimal proximasHoras, BigDecimal horasRestantes, boolean suspendido,
            @JsonInclude(JsonInclude.Include.NON_NULL) List<PuntoDto> checklist,
            @JsonInclude(JsonInclude.Include.NON_EMPTY) List<String> avisos) {

        static PlanDto de(VistaPlan v) {
            PlanPreventivo p = v.plan();
            return new PlanDto(p.getId(), ActivoResumen.de(p.getActivo()), p.getDescripcion(),
                    p.getTipoPeriodicidad(), p.getIntervalo(), p.getFechaInicio(), p.getHorasReferencia(),
                    p.getDuracionEstimadaHoras(), p.getPrioridad(), p.getEstado(), p.getFechaUltimaEjecucion(),
                    v.proxima().fecha(), v.proxima().horas(), v.proxima().horasRestantes(), v.suspendido(),
                    v.checklist() == null ? null : v.checklist().stream().map(PuntoDto::de).toList(),
                    v.avisos());
        }
    }
}

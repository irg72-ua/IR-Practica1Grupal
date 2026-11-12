package es.ua.si12.mantenimiento.activos.web;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.activos.dominio.Linea;
import es.ua.si12.mantenimiento.activos.dominio.Planta;
import es.ua.si12.mantenimiento.activos.dominio.Repuesto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** DTO de entrada y salida del módulo activos (contracts/01-activos.md). */
public final class ActivosDtos {

    private ActivosDtos() {
    }

    /** Referencia a otra entidad en la salida: id y nombre. */
    public record Ref(Long id, String nombre) {
    }

    public record PlantaDto(Long id, String nombre) {
        static PlantaDto de(Planta p) {
            return new PlantaDto(p.getId(), p.getNombre());
        }
    }

    public record LineaDto(Long id, String nombre, Long plantaId) {
        static LineaDto de(Linea l) {
            return new LineaDto(l.getId(), l.getNombre(), l.getPlanta().getId());
        }
    }

    public record RepuestoDto(Long id, String codigo, String nombre, String unidadMedida) {
        static RepuestoDto de(Repuesto r) {
            return new RepuestoDto(r.getId(), r.getCodigo(), r.getNombre(), r.getUnidadMedida());
        }
    }

    public record TipoDto(Long id, String nombre, long numActivos) {
    }

    public record ActivoResumen(Long id, String codigo, String nombre, Ref tipo, EstadoActivo estado,
            String ubicacion) {
        static ActivoResumen de(Activo a) {
            return new ActivoResumen(a.getId(), a.getCodigo(), a.getNombre(),
                    new Ref(a.getTipo().getId(), a.getTipo().getNombre()), a.getEstado(), a.getUbicacion());
        }
    }

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public record ActivoDetalle(Long id, String codigo, String nombre, Ref tipo, EstadoActivo estado,
            String ubicacion, Ref planta, Ref linea, BigDecimal horasUso, LocalDateTime fechaAlta,
            @JsonInclude(JsonInclude.Include.ALWAYS) LocalDateTime fechaBaja,
            @JsonInclude(JsonInclude.Include.ALWAYS) List<RepuestoDto> repuestos, List<String> avisos) {

        static ActivoDetalle de(Activo a) {
            return de(a, List.of());
        }

        static ActivoDetalle de(Activo a, List<String> avisos) {
            Linea linea = a.getLinea();
            return new ActivoDetalle(a.getId(), a.getCodigo(), a.getNombre(),
                    new Ref(a.getTipo().getId(), a.getTipo().getNombre()), a.getEstado(), a.getUbicacion(),
                    new Ref(linea.getPlanta().getId(), linea.getPlanta().getNombre()),
                    new Ref(linea.getId(), linea.getNombre()), a.getHorasUso(), a.getFechaAlta(),
                    a.getFechaBaja(),
                    a.getRepuestos().stream().sorted(Comparator.comparing(Repuesto::getCodigo))
                            .map(RepuestoDto::de).toList(),
                    avisos);
        }
    }

    public record NodoLinea(Ref linea, List<ActivoResumen> activos) {
    }

    public record NodoPlanta(Ref planta, List<NodoLinea> lineas) {
    }

    public record RetiradaDto(String resultado, List<String> avisos) {
    }

    public record BorradoRepuestoDto(long activosAfectados, List<String> avisos) {
    }

    // ---------- Entradas ----------

    public record NombreEntrada(@NotBlank(message = "Es obligatorio") @Size(max = 100) String nombre) {
    }

    public record LineaEntrada(@NotNull(message = "Es obligatoria") Long plantaId,
            @NotBlank(message = "Es obligatorio") @Size(max = 100) String nombre) {
    }

    /** Alta y edición de activo; en la edición el código no se envía. Obligatorios: el servicio. */
    public record ActivoEntrada(@Size(max = 30) String codigo, @Size(max = 120) String nombre, Long tipoId,
            Long lineaId, @Size(max = 255) String ubicacion) {
    }

    public record RepuestoEntrada(@Size(max = 30) String codigo, @Size(max = 120) String nombre,
            @Size(max = 20) String unidadMedida) {
    }
}

package es.ua.si12.mantenimiento.averias.web;

import java.time.LocalDateTime;
import java.util.List;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.averias.dominio.Aviso;
import es.ua.si12.mantenimiento.averias.dominio.EstadoAveria;
import es.ua.si12.mantenimiento.comun.Gravedad;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Entradas y salidas de contracts/06-averias.md (con `ActivoResumen` de contracts/01-activos.md). */
public final class AveriasDtos {

    private AveriasDtos() {
    }

    /** `POST /api/averias` (HU-06-CA3, CA4). La descripción no tiene longitud mínima (analyze v2, U2). */
    public record ReporteEntrada(
            @NotNull(message = "Elija el activo averiado.") Long activoId,
            @NotBlank(message = "Describa la avería.")
            @Size(max = 1000, message = "La descripción no puede superar 1000 caracteres.") String descripcion,
            @NotNull(message = "Indique la gravedad.") Gravedad gravedad,
            LocalDateTime fechaDeteccion) {
    }

    public record Ref(Long id, String nombre) {
    }

    public record UsuarioRef(Long id, String nombreCompleto) {

        static UsuarioRef de(Usuario usuario) {
            return usuario == null ? null : new UsuarioRef(usuario.getId(), usuario.getNombreCompleto());
        }
    }

    /** `ActivoResumen` = `{id, codigo, nombre, tipo:{id,nombre}, estado, ubicacion}`. */
    public record ActivoResumen(Long id, String codigo, String nombre, Ref tipo, EstadoActivo estado,
            String ubicacion) {

        static ActivoResumen de(Activo activo) {
            return new ActivoResumen(activo.getId(), activo.getCodigo(), activo.getNombre(),
                    new Ref(activo.getTipo().getId(), activo.getTipo().getNombre()), activo.getEstado(),
                    activo.getUbicacion());
        }
    }

    public record OrdenRef(Long id, EstadoOrden estado, Prioridad prioridad) {

        static OrdenRef de(OrdenTrabajo orden) {
            return orden == null ? null : new OrdenRef(orden.getId(), orden.getEstado(), orden.getPrioridad());
        }
    }

    /** `AveriaDto` de contracts/06-averias.md. */
    public record AveriaDto(Long id, ActivoResumen activo, String descripcion, Gravedad gravedad,
            LocalDateTime fechaDeteccion, EstadoAveria estado, LocalDateTime fechaResolucion,
            UsuarioRef reportadaPor, OrdenRef ordenCorrectiva) {

        public static AveriaDto de(Averia averia, OrdenTrabajo orden) {
            return new AveriaDto(averia.getId(), ActivoResumen.de(averia.getActivo()), averia.getDescripcion(),
                    averia.getGravedad(), averia.getFechaDeteccion(), averia.getEstado(),
                    averia.getFechaResolucion(), UsuarioRef.de(averia.getReportadaPor()), OrdenRef.de(orden));
        }
    }

    /** Respuesta del reporte: `AveriaDto` + `avisos` (contrato 06; clarify Q4). */
    public record ReporteDto(Long id, ActivoResumen activo, String descripcion, Gravedad gravedad,
            LocalDateTime fechaDeteccion, EstadoAveria estado, LocalDateTime fechaResolucion,
            UsuarioRef reportadaPor, OrdenRef ordenCorrectiva, List<String> avisos) {

        public static ReporteDto de(AveriaDto averia, List<String> avisos) {
            return new ReporteDto(averia.id(), averia.activo(), averia.descripcion(), averia.gravedad(),
                    averia.fechaDeteccion(), averia.estado(), averia.fechaResolucion(), averia.reportadaPor(),
                    averia.ordenCorrectiva(), avisos);
        }
    }

    public record AveriaRef(Long id, String descripcion, Gravedad gravedad, LocalDateTime fechaDeteccion) {
    }

    public record ActivoUbicacion(Long id, String codigo, String nombre, String ubicacion, Ref linea,
            Ref planta) {
    }

    /** `AvisoDto` de contracts/06-averias.md. */
    public record AvisoDto(Long id, LocalDateTime fechaHora, boolean leido, UsuarioRef leidoPor,
            LocalDateTime fechaLectura, AveriaRef averia, ActivoUbicacion activo, Long ordenCorrectivaId) {

        public static AvisoDto de(Aviso aviso, OrdenTrabajo orden) {
            Averia averia = aviso.getAveria();
            Activo activo = averia.getActivo();
            return new AvisoDto(aviso.getId(), aviso.getFechaHora(), aviso.isLeido(),
                    UsuarioRef.de(aviso.getLeidoPor()), aviso.getFechaLectura(),
                    new AveriaRef(averia.getId(), averia.getDescripcion(), averia.getGravedad(),
                            averia.getFechaDeteccion()),
                    new ActivoUbicacion(activo.getId(), activo.getCodigo(), activo.getNombre(), activo.getUbicacion(),
                            new Ref(activo.getLinea().getId(), activo.getLinea().getNombre()),
                            new Ref(activo.getLinea().getPlanta().getId(), activo.getLinea().getPlanta().getNombre())),
                    orden == null ? null : orden.getId());
        }
    }

    public record TotalDto(long total) {
    }
}

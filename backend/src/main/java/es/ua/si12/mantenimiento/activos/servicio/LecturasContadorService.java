package es.ua.si12.mantenimiento.activos.servicio;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.activos.dominio.LecturaContador;
import es.ua.si12.mantenimiento.activos.repositorio.ActivoRepository;
import es.ua.si12.mantenimiento.comun.error.ConflictoEstadoException;
import es.ua.si12.mantenimiento.comun.error.EntradaInvalidaException;
import es.ua.si12.mantenimiento.comun.error.NoEncontradoException;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;

/**
 * Lecturas del contador de horas (research R12; HU-02-CA5, CA6, CA18; clarify Q2 y Q3). Las
 * registran el planificador y el técnico desde la ficha del activo, y spec-005 al cerrar una
 * preventiva (HU-05-CA10). La validación vive aquí y no en planes (grafo R9; analyze I3).
 */
@Service
@Transactional(readOnly = true)
public class LecturasContadorService {

    public static final BigDecimal MAX_HORAS = new BigDecimal("9999999");

    private final ActivoRepository activos;
    private final Clock reloj;

    public LecturasContadorService(ActivoRepository activos, Clock reloj) {
        this.activos = activos;
        this.reloj = reloj;
    }

    /**
     * Registra la lectura y actualiza las horas del activo. Rechaza lecturas inferiores a la
     * última (una igual se acepta), de más de 9.999.999 h o con más de 2 decimales, y 409 si el
     * activo está de baja. Bloquea la fila del activo para que dos lecturas simultáneas no se
     * salten la regla.
     */
    @Transactional
    public void registrar(Long activoId, BigDecimal horas, Usuario usuario) {
        Activo activo = activos.findByIdParaActualizar(activoId)
                .orElseThrow(() -> new NoEncontradoException("El activo no existe."));
        if (activo.getEstado() == EstadoActivo.DE_BAJA) {
            throw new ConflictoEstadoException("El activo " + activo.getCodigo() + " está dado de baja.");
        }
        validar(horas, activo.getHorasUso());
        activo.getLecturas().add(new LecturaContador(LocalDateTime.now(reloj), horas, usuario.getId()));
        activo.setHorasUso(horas);
    }

    /** Horas de uso actuales del activo (respuesta del registro). */
    public BigDecimal horasUso(Long activoId) {
        return activos.findById(activoId)
                .orElseThrow(() -> new NoEncontradoException("El activo no existe."))
                .getHorasUso();
    }

    /** Lecturas del activo, la más reciente primero. 404 si no existe. */
    public List<LecturaContador> listar(Long activoId) {
        Activo activo = activos.findById(activoId)
                .orElseThrow(() -> new NoEncontradoException("El activo no existe."));
        return activo.getLecturas().stream()
                .sorted(Comparator.comparing(LecturaContador::getFechaHora).reversed()
                        .thenComparing(LecturaContador::getValorHoras, Comparator.reverseOrder()))
                .toList();
    }

    private static void validar(BigDecimal horas, BigDecimal ultima) {
        String error = null;
        if (horas == null) {
            error = "Es obligatoria";
        } else if (horas.stripTrailingZeros().scale() > 2) {
            error = "Como máximo 2 decimales";
        } else if (horas.compareTo(MAX_HORAS) > 0) {
            error = "El máximo es 9.999.999 horas";
        } else if (horas.compareTo(ultima) < 0) {
            error = "El contador no puede disminuir: la última lectura es " + ultima.stripTrailingZeros().toPlainString()
                    + " h";
        }
        if (error != null) {
            throw new EntradaInvalidaException(
                    horas != null && horas.compareTo(ultima) < 0 && horas.compareTo(MAX_HORAS) <= 0
                            ? "El contador no puede disminuir."
                            : "Hay campos con errores; revíselos e inténtelo de nuevo.",
                    Map.of("valorHoras", error));
        }
    }
}

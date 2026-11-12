package es.ua.si12.mantenimiento.activos.servicio;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.activos.dominio.Repuesto;
import es.ua.si12.mantenimiento.activos.repositorio.ActivoRepository;
import es.ua.si12.mantenimiento.comun.error.ConflictoEstadoException;
import es.ua.si12.mantenimiento.comun.error.NoEncontradoException;

/**
 * Servicio público del módulo activos (contracts/servicios-entre-modulos.md): es la única puerta
 * de los demás módulos a los activos. Lo implementa spec-001.
 */
@Service
@Transactional(readOnly = true)
public class ActivosService {

    private final ActivoRepository activos;
    private final JerarquiaService jerarquia;

    public ActivosService(ActivoRepository activos, JerarquiaService jerarquia) {
        this.activos = activos;
        this.jerarquia = jerarquia;
    }

    /** 404 si no existe. Devuelve el activo con tipo, línea, planta y repuestos cargados. */
    public Activo obtener(Long id) {
        return jerarquia.detalle(id);
    }

    /** 409 si el activo está de baja (HU-02-CA3, HU-06-CA5). */
    public Activo exigirNoDeBaja(Long id) {
        Activo activo = obtener(id);
        if (activo.getEstado() == EstadoActivo.DE_BAJA) {
            throw new ConflictoEstadoException("El activo " + activo.getCodigo() + " está dado de baja.");
        }
        return activo;
    }

    /**
     * EN_AVERIA / OPERATIVO (spec-006 y spec-005). No modifica un activo DE_BAJA: solo sale de la
     * baja con la reactivación del administrador (HU-01-CA16; acordado el 2026-10-29).
     */
    @Transactional
    public void cambiarEstado(Long id, EstadoActivo estado) {
        Activo activo = activos.findById(id).orElseThrow(() -> new NoEncontradoException("El activo no existe."));
        if (activo.getEstado() == EstadoActivo.DE_BAJA || estado == EstadoActivo.DE_BAJA) {
            return;
        }
        activo.setEstado(estado);
    }

    /** HU-05-CA8. */
    public boolean repuestoVinculado(Long activoId, Long repuestoId) {
        return obtener(activoId).getRepuestos().stream().anyMatch(r -> r.getId().equals(repuestoId));
    }

    /** Repuestos vinculados al activo, por código (detalle de orden, spec-004 y spec-005). */
    public List<Repuesto> repuestosDe(Long activoId) {
        return obtener(activoId).getRepuestos().stream()
                .sorted((a, b) -> a.getCodigo().compareTo(b.getCodigo()))
                .toList();
    }

    /** Activos con su línea y planta, filtrables; incluye los de baja (indicadores, spec-008). */
    public List<Activo> activosConUbicacion(Long plantaId, Long lineaId) {
        return jerarquia.buscar(null, plantaId, lineaId, true);
    }
}

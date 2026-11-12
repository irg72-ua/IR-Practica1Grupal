package es.ua.si12.mantenimiento.ordenes.servicio;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.hibernate.Hibernate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.activos.dominio.Repuesto;
import es.ua.si12.mantenimiento.activos.servicio.ActivosService;
import es.ua.si12.mantenimiento.comun.error.ConflictoEstadoException;
import es.ua.si12.mantenimiento.comun.error.EntradaInvalidaException;
import es.ua.si12.mantenimiento.comun.error.NoEncontradoException;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.repositorio.GestionOrdenesRepository;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import es.ua.si12.mantenimiento.usuarios.servicio.UsuariosService;

/**
 * Consulta, reajuste y cancelación de órdenes por el planificador (spec-003, Escenarios 2 y 3;
 * plan, decisiones 5–7 y 10).
 */
@Service
@Transactional(readOnly = true)
public class GestionOrdenesService {

    private static final LocalDate SIN_LIMITE_DESDE = LocalDate.of(1900, 1, 1);
    private static final LocalDate SIN_LIMITE_HASTA = LocalDate.of(9999, 12, 31);

    private final GestionOrdenesRepository ordenes;
    private final UsuariosService usuarios;
    private final ActivosService activos;
    private final CargaService carga;
    private final Clock reloj;

    public GestionOrdenesService(GestionOrdenesRepository ordenes, UsuariosService usuarios, ActivosService activos,
            CargaService carga, Clock reloj) {
        this.ordenes = ordenes;
        this.usuarios = usuarios;
        this.activos = activos;
        this.carga = carga;
        this.reloj = reloj;
    }

    /** Detalle: la orden con su checklist copiado y los repuestos de su activo. */
    public record DetalleOrden(OrdenTrabajo orden, List<Repuesto> repuestosActivo) {
    }

    /** Orden reajustada y avisos de sobrecarga (contracts/00 §4). */
    public record OrdenReajustada(OrdenTrabajo orden, List<String> avisos) {
    }

    public LocalDate hoy() {
        return LocalDate.now(reloj);
    }

    /** HU-03-CA6. Por defecto, las no cerradas; `semana` es cualquier fecha de la semana. */
    public Page<OrdenTrabajo> listar(LocalDate semana, String estado, Long tecnicoId, boolean sinTecnico,
            Pageable pageable) {
        List<EstadoOrden> estados = estado == null || estado.isBlank()
                ? List.of(EstadoOrden.PENDIENTE, EstadoOrden.EN_CURSO)
                : List.of(estadoDe(estado));
        LocalDate desde = semana == null ? SIN_LIMITE_DESDE : AsignacionTecnicos.lunesDe(semana);
        LocalDate hasta = semana == null ? SIN_LIMITE_HASTA : desde.plusDays(6);
        return ordenes.buscar(estados, desde, hasta, tecnicoId != null, tecnicoId != null ? tecnicoId : -1L,
                sinTecnico, pageable);
    }

    public DetalleOrden detalle(Long id) {
        OrdenTrabajo orden = conActivo(id);
        Hibernate.initialize(orden.getChecklist());
        List<Repuesto> repuestos = activos.repuestosDe(orden.getActivo().getId());
        return new DetalleOrden(orden, repuestos);
    }

    /** HU-03-CA7–CA11, CA18, CA22, CA23 (plan, decisión 5: 404 → 409 → 409 → 400). */
    @Transactional
    public OrdenReajustada reajustar(Long id, ReglasOrden.Cambios cambios) {
        OrdenTrabajo orden = conActivo(id);
        exigirPendiente(orden, "reajustar");
        if (orden.getActivo().getEstado() == EstadoActivo.DE_BAJA) {
            throw new ConflictoEstadoException("El activo está dado de baja: la orden solo se puede cancelar.");
        }
        LocalDate hoy = hoy();
        ReglasOrden.validar(cambios, orden, hoy);
        Usuario nuevoTecnico = null;
        if (cambios.tecnicoId() != null) {
            nuevoTecnico = usuarios.tecnicosActivos().stream()
                    .filter(t -> t.getId().equals(cambios.tecnicoId()))
                    .findFirst()
                    .orElseThrow(() -> new EntradaInvalidaException("Hay campos con errores; revíselos e inténtelo de nuevo.",
                            Map.of("tecnicoId", "No es un técnico activo.")));
        }
        if (cambios.fechaProgramada() != null) {
            orden.setFechaProgramada(cambios.fechaProgramada());
        }
        if (nuevoTecnico != null) {
            orden.setTecnico(nuevoTecnico);
        }
        if (cambios.duracionEstimadaHoras() != null) {
            orden.setDuracionEstimadaHoras(cambios.duracionEstimadaHoras());
        }
        ordenes.flush();
        List<String> avisos = new ArrayList<>();
        if (orden.getTecnico() != null) {
            CargaService.CargaTecnico cargaTecnico = carga.cargaDe(orden.getTecnico(), orden.getFechaProgramada());
            if (cargaTecnico.ocupacion().compareTo(java.math.BigDecimal.ONE) > 0) {
                avisos.add(orden.getTecnico().getNombreCompleto() + " queda al " + cargaTecnico.porcentaje()
                        + " % de su capacidad en la semana del "
                        + AsignacionTecnicos.lunesDe(orden.getFechaProgramada()).format(AsignacionTecnicos.FECHA) + ".");
            }
        }
        return new OrdenReajustada(orden, avisos);
    }

    /** HU-03-CA12 y CA22: se permite aunque el activo esté de baja. */
    @Transactional
    public OrdenTrabajo cancelar(Long id, String motivo) {
        OrdenTrabajo orden = conActivo(id);
        exigirPendiente(orden, "cancelar");
        orden.setEstado(EstadoOrden.CANCELADA);
        orden.setMotivoCancelacion(motivo.trim());
        orden.setFechaCancelacion(LocalDateTime.now(reloj));
        return orden;
    }

    private OrdenTrabajo conActivo(Long id) {
        return ordenes.buscarConActivo(id).orElseThrow(() -> new NoEncontradoException("La orden no existe."));
    }

    private static void exigirPendiente(OrdenTrabajo orden, String accion) {
        switch (orden.getEstado()) {
            case PENDIENTE -> {
            }
            case EN_CURSO -> throw new ConflictoEstadoException(
                    "La orden está en curso y no se puede " + accion + ".");
            default -> throw new ConflictoEstadoException("La orden ya está cerrada.");
        }
    }

    private static EstadoOrden estadoDe(String estado) {
        try {
            return EstadoOrden.valueOf(estado.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new EntradaInvalidaException("Estado no válido.",
                    Map.of("estado", "Debe ser PENDIENTE, EN_CURSO, COMPLETADA o CANCELADA."));
        }
    }
}

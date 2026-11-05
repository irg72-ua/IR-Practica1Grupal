package es.ua.si12.mantenimiento.planes.servicio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.activos.servicio.ActivosService;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.comun.error.ConflictoEstadoException;
import es.ua.si12.mantenimiento.comun.error.EntradaInvalidaException;
import es.ua.si12.mantenimiento.comun.error.NoEncontradoException;
import es.ua.si12.mantenimiento.planes.dominio.ChecklistItem;
import es.ua.si12.mantenimiento.planes.dominio.EstadoPlan;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.planes.dominio.TipoPeriodicidad;
import es.ua.si12.mantenimiento.planes.repositorio.PlanPreventivoRepository;
import es.ua.si12.mantenimiento.planes.servicio.ReglasPlan.DatosPlan;

/**
 * Gestión de planes que usa solo el controlador del módulo (HU-02-CA1…CA4, CA9…CA11, CA13,
 * CA14, CA17, CA19, CA20). Devuelve vistas ya calculadas porque open-in-view está desactivado.
 */
@Service
@Transactional(readOnly = true)
public class GestionPlanesService {

    /** Entrada de un plan (contracts/02-planes.md, PlanEntrada). */
    public record EntradaPlan(Long activoId, String descripcion, TipoPeriodicidad tipoPeriodicidad,
            BigDecimal intervalo, LocalDate fechaInicio, BigDecimal duracionEstimadaHoras, Prioridad prioridad) {
    }

    /** Plan con sus valores calculados, listo para convertir en PlanDto. */
    public record VistaPlan(PlanPreventivo plan, ProximaIntervencion proxima, boolean suspendido,
            List<ChecklistItem> checklist, List<String> avisos) {
    }

    private final PlanPreventivoRepository planes;
    private final PlanesService planesService;
    private final ChecklistService checklists;
    private final ActivosService activos;

    public GestionPlanesService(PlanPreventivoRepository planes, PlanesService planesService,
            ChecklistService checklists, ActivosService activos) {
        this.planes = planes;
        this.planesService = planesService;
        this.checklists = checklists;
        this.activos = activos;
    }

    /** HU-02-CA1…CA4, CA17: activo no de baja; HORAS toma las horas actuales como referencia. */
    @Transactional
    public VistaPlan crear(EntradaPlan entrada) {
        if (entrada.activoId() == null) {
            throw new EntradaInvalidaException("Hay campos con errores; revíselos e inténtelo de nuevo.",
                    Map.of("activoId", "Es obligatorio"));
        }
        Activo activo = activos.exigirNoDeBaja(entrada.activoId());
        DatosPlan datos = validar(entrada);
        PlanPreventivo plan = new PlanPreventivo(activo, datos.descripcion(), datos.tipoPeriodicidad(),
                datos.intervalo(), datos.duracionEstimadaHoras(), datos.prioridad());
        if (datos.tipoPeriodicidad() == TipoPeriodicidad.TIEMPO) {
            plan.setFechaInicio(datos.fechaInicio());
        } else {
            plan.setHorasReferencia(activo.getHorasUso());
        }
        planes.save(plan);
        List<String> avisos = new ArrayList<>();
        if (checklists.checklistVigente(activo.getTipo().getId()).isEmpty()) {
            avisos.add("El tipo «" + activo.getTipo().getNombre()
                    + "» no tiene checklist: las órdenes de este plan no tendrán comprobaciones.");
        }
        return vista(plan, null, avisos);
    }

    /** HU-02-CA11: planes del activo (también de un activo de baja), ACTIVO primero. */
    public List<VistaPlan> listarPorActivo(Long activoId) {
        activos.obtener(activoId);
        return planes.findDeActivo(activoId).stream()
                .map(p -> vista(p, null, List.of()))
                .sorted(Comparator.comparing((VistaPlan v) -> v.plan().getEstado() != EstadoPlan.ACTIVO)
                        .thenComparing(v -> v.plan().getTipoPeriodicidad())
                        .thenComparing(v -> v.proxima().fecha(), Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(v -> v.proxima().horasRestantes(),
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(v -> v.plan().getId()))
                .toList();
    }

    /** HU-02-CA7: detalle con el checklist vigente del tipo del activo. */
    public VistaPlan detalle(Long id) {
        PlanPreventivo plan = obtener(id);
        return vista(plan, checklists.checklistVigente(plan.getActivo().getTipo().getId()), List.of());
    }

    /**
     * HU-02-CA9, CA13, CA19, CA20 (clarify Q4): todo salvo el activo. Al pasar a HORAS la
     * referencia son las horas actuales; al pasar a TIEMPO se exige fecha de inicio. No toca
     * ninguna orden ya generada (planes no conoce ordenes).
     */
    @Transactional
    public VistaPlan modificar(Long id, EntradaPlan entrada) {
        PlanPreventivo plan = obtener(id);
        exigirActivoNoDeBaja(plan, "modificar");
        DatosPlan datos = validar(entrada);
        TipoPeriodicidad anterior = plan.getTipoPeriodicidad();
        plan.setDescripcion(datos.descripcion());
        plan.setIntervalo(datos.intervalo());
        plan.setDuracionEstimadaHoras(datos.duracionEstimadaHoras());
        plan.setPrioridad(datos.prioridad());
        plan.setTipoPeriodicidad(datos.tipoPeriodicidad());
        if (datos.tipoPeriodicidad() == TipoPeriodicidad.TIEMPO) {
            plan.setFechaInicio(datos.fechaInicio());
            plan.setHorasReferencia(null);
            plan.setHorasUltimaEjecucion(null);
        } else if (anterior != TipoPeriodicidad.HORAS) {
            // Cambio a horas: nueva referencia y sin horas de una ejecución de otra periodicidad.
            plan.setFechaInicio(null);
            plan.setHorasReferencia(plan.getActivo().getHorasUso());
            plan.setHorasUltimaEjecucion(null);
        }
        return vista(plan, null, List.of());
    }

    /** HU-02-CA10, CA13: siempre permitido (también con el activo de baja) e idempotente. */
    @Transactional
    public VistaPlan desactivar(Long id) {
        PlanPreventivo plan = obtener(id);
        plan.setEstado(EstadoPlan.INACTIVO);
        return vista(plan, null, List.of());
    }

    /** HU-02-CA10, CA13: 409 si el activo está de baja. */
    @Transactional
    public VistaPlan activar(Long id) {
        PlanPreventivo plan = obtener(id);
        exigirActivoNoDeBaja(plan, "activar");
        plan.setEstado(EstadoPlan.ACTIVO);
        return vista(plan, null, List.of());
    }

    private PlanPreventivo obtener(Long id) {
        return planes.findById(id).orElseThrow(() -> new NoEncontradoException("El plan no existe."));
    }

    private static void exigirActivoNoDeBaja(PlanPreventivo plan, String accion) {
        Activo activo = plan.getActivo();
        if (activo.getEstado() == EstadoActivo.DE_BAJA) {
            throw new ConflictoEstadoException("El activo " + activo.getCodigo()
                    + " está dado de baja: sus planes están en suspenso y no se pueden " + accion + ".");
        }
    }

    private static DatosPlan validar(EntradaPlan e) {
        return ReglasPlan.validar(e.descripcion(), e.tipoPeriodicidad(), e.intervalo(), e.fechaInicio(),
                e.duracionEstimadaHoras(), e.prioridad());
    }

    private VistaPlan vista(PlanPreventivo plan, List<ChecklistItem> checklist, List<String> avisos) {
        // Inicializa activo y tipo dentro de la transacción (open-in-view desactivado).
        plan.getActivo().getTipo().getNombre();
        return new VistaPlan(plan, planesService.proximaIntervencion(plan), planesService.esSuspendido(plan),
                checklist, avisos);
    }
}

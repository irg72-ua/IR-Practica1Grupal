package es.ua.si12.mantenimiento.ordenes.servicio;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.repositorio.GestionOrdenesRepository;
import es.ua.si12.mantenimiento.planes.dominio.ChecklistItem;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.planes.dominio.TipoPeriodicidad;
import es.ua.si12.mantenimiento.planes.servicio.ChecklistService;
import es.ua.si12.mantenimiento.planes.servicio.PlanesService;
import es.ua.si12.mantenimiento.planes.servicio.ProximaIntervencion;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import es.ua.si12.mantenimiento.usuarios.servicio.UsuariosService;

/**
 * Generación de órdenes preventivas (spec-003, Escenario 1; FR-001, FR-002; plan, decisiones 1–3).
 * La usan el endpoint manual y la ejecución diaria programada.
 */
@Service
public class GeneracionOrdenesService {

    /** Horizonte de los planes por tiempo, en días (límite incluido, HU-03-CA19). */
    public static final int HORIZONTE_DIAS = 7;
    /** Umbral de los planes por horas: horas restantes ≤ 50 (límite incluido, HU-03-CA19). */
    public static final BigDecimal UMBRAL_HORAS = new BigDecimal("50");

    private final GestionOrdenesRepository ordenes;
    private final PlanesService planes;
    private final ChecklistService checklists;
    private final UsuariosService usuarios;
    private final CargaService carga;
    private final Clock reloj;

    public GeneracionOrdenesService(GestionOrdenesRepository ordenes, PlanesService planes,
            ChecklistService checklists, UsuariosService usuarios, CargaService carga, Clock reloj) {
        this.ordenes = ordenes;
        this.planes = planes;
        this.checklists = checklists;
        this.usuarios = usuarios;
        this.carga = carga;
        this.reloj = reloj;
    }

    /** Resultado de una ejecución (contracts/03 + B5). */
    public record ResultadoGeneracion(List<OrdenTrabajo> ordenesCreadas, int planesRevisados,
            int planesConOrdenAbierta, List<String> avisos) {
    }

    @Transactional
    public ResultadoGeneracion generar() {
        LocalDate hoy = LocalDate.now(reloj);
        LocalDateTime ahora = LocalDateTime.now(reloj);
        // Orden fijo por id: dos generaciones simultáneas esperan en el mismo orden y no se interbloquean.
        List<PlanPreventivo> activos = planes.planesActivos().stream()
                .sorted(Comparator.comparing(PlanPreventivo::getId))
                .toList();
        Set<Long> conOrdenAbierta = new HashSet<>(
                ordenes.planesConOrdenAbierta(List.of(EstadoOrden.PENDIENTE, EstadoOrden.EN_CURSO)));
        AsignacionTecnicos asignacion = new AsignacionTecnicos(usuarios.tecnicosActivos(), carga::filasSemana);

        List<Long> creadas = new ArrayList<>();
        List<String> avisos = new ArrayList<>();
        int yaConOrden = 0;
        for (PlanPreventivo plan : activos) {
            if (conOrdenAbierta.contains(plan.getId())) {
                yaConOrden++;
                continue;
            }
            Optional<LocalDate> fecha = fechaSiEntraEnHorizonte(plan, hoy);
            if (fecha.isEmpty()) {
                continue;
            }
            AsignacionTecnicos.Eleccion eleccion = asignacion.elegir(fecha.get(), plan.getDuracionEstimadaHoras());
            Long tecnicoId = eleccion.tecnico().map(Usuario::getId).orElse(null);
            List<Long> id = ordenes.insertarPreventivaSiNoHayAbierta(plan.getActivo().getId(), plan.getId(),
                    plan.getDescripcion(), plan.getPrioridad().name(), fecha.get(), plan.getDuracionEstimadaHoras(),
                    tecnicoId, ahora);
            if (id.isEmpty()) {
                // Otra generación simultánea creó la orden del plan: cuenta como «ya tenía orden».
                yaConOrden++;
                continue;
            }
            Long ordenId = id.get(0);
            for (ChecklistItem punto : checklists.checklistVigente(plan.getActivo().getTipo().getId())) {
                ordenes.insertarPuntoChecklist(ordenId, punto.getPosicion(), punto.getTexto(), punto.isCritico());
            }
            asignacion.registrar(eleccion);
            creadas.add(ordenId);
            avisoDe(ordenId, eleccion).ifPresent(avisos::add);
        }
        List<OrdenTrabajo> nuevas = creadas.isEmpty() ? List.of() : ordenes.buscarVarias(creadas);
        return new ResultadoGeneracion(nuevas, activos.size(), yaConOrden, avisos);
    }

    /** Fecha programada si el plan entra en el horizonte (HU-03-CA1, CA2, CA4, CA19, CA20). */
    static Optional<LocalDate> fechaSiEntra(ProximaIntervencion proxima, TipoPeriodicidad tipo, LocalDate hoy) {
        if (tipo == TipoPeriodicidad.TIEMPO) {
            LocalDate fecha = proxima.fecha();
            if (fecha == null || fecha.isAfter(hoy.plusDays(HORIZONTE_DIAS))) {
                return Optional.empty();
            }
            return Optional.of(fecha.isBefore(hoy) ? hoy : fecha);
        }
        BigDecimal restantes = proxima.horasRestantes();
        if (restantes == null || restantes.compareTo(UMBRAL_HORAS) > 0) {
            return Optional.empty();
        }
        return Optional.of(hoy);
    }

    private Optional<LocalDate> fechaSiEntraEnHorizonte(PlanPreventivo plan, LocalDate hoy) {
        return fechaSiEntra(planes.proximaIntervencion(plan), plan.getTipoPeriodicidad(), hoy);
    }

    private static Optional<String> avisoDe(Long ordenId, AsignacionTecnicos.Eleccion eleccion) {
        if (eleccion.tecnico().isEmpty()) {
            return Optional.of("OT-" + ordenId + " sin técnico: no hay técnicos activos; asígnela a mano.");
        }
        if (eleccion.sobrecarga()) {
            return Optional.of("OT-" + ordenId + " asignada a " + eleccion.tecnico().get().getNombreCompleto() + ": "
                    + AsignacionTecnicos.porcentaje(eleccion.ocupacionResultante())
                    + " % de ocupación en la semana del " + eleccion.lunes().format(AsignacionTecnicos.FECHA) + ".");
        }
        return Optional.empty();
    }
}

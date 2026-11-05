package es.ua.si12.mantenimiento.planes.servicio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.comun.error.NoEncontradoException;
import es.ua.si12.mantenimiento.planes.dominio.EstadoPlan;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.planes.dominio.TipoPeriodicidad;
import es.ua.si12.mantenimiento.planes.repositorio.PlanPreventivoRepository;

/**
 * Servicio público del módulo planes (contracts/servicios-entre-modulos.md). Lo usan spec-003
 * (generación de órdenes) y spec-005 (cierre de una preventiva). Lo implementa spec-002.
 */
@Service
@Transactional(readOnly = true)
public class PlanesService {

    private final PlanPreventivoRepository planes;

    public PlanesService(PlanPreventivoRepository planes) {
        this.planes = planes;
    }

    /**
     * Al cerrar una preventiva (spec-005, HU-05-CA10; HU-02-CA16): fija la fecha de la última
     * ejecución y, en planes por horas, la nueva referencia = las horas recibidas o, si no llegan,
     * las horas actuales del activo. Funciona aunque el activo esté de baja (HU-01-CA6).
     */
    @Transactional
    public void registrarEjecucion(Long planId, LocalDate fecha, BigDecimal horasActivo) {
        PlanPreventivo plan = planes.findById(planId)
                .orElseThrow(() -> new NoEncontradoException("El plan no existe."));
        plan.setFechaUltimaEjecucion(fecha);
        if (plan.getTipoPeriodicidad() == TipoPeriodicidad.HORAS) {
            plan.setHorasUltimaEjecucion(horasActivo != null ? horasActivo : plan.getActivo().getHorasUso());
        }
    }

    /**
     * Planes que generan órdenes (spec-003): ACTIVO y cuyo activo no está de baja. Los de un
     * activo de baja quedan en suspenso y vuelven solos al reactivarlo (HU-02-CA13/CA14).
     */
    public List<PlanPreventivo> planesActivos() {
        return planes.findActivosNoDeBaja();
    }

    /** Fórmulas de data-model.md §PlanPreventivo; se calcula al leer (HU-02-CA9, CA15). */
    public ProximaIntervencion proximaIntervencion(PlanPreventivo plan) {
        if (plan.getTipoPeriodicidad() == TipoPeriodicidad.TIEMPO) {
            LocalDate fecha = plan.getFechaUltimaEjecucion() != null
                    ? plan.getFechaUltimaEjecucion().plusDays(plan.getIntervalo())
                    : plan.getFechaInicio();
            return new ProximaIntervencion(fecha, null, null);
        }
        BigDecimal base = plan.getHorasUltimaEjecucion() != null
                ? plan.getHorasUltimaEjecucion()
                : plan.getHorasReferencia();
        BigDecimal proximas = base.add(BigDecimal.valueOf(plan.getIntervalo()));
        return new ProximaIntervencion(null, proximas, proximas.subtract(plan.getActivo().getHorasUso()));
    }

    /** Suspendido = ACTIVO con el activo de baja (HU-02-CA13); no se guarda. */
    public boolean esSuspendido(PlanPreventivo plan) {
        return plan.getEstado() == EstadoPlan.ACTIVO && plan.getActivo().getEstado() == EstadoActivo.DE_BAJA;
    }
}

package es.ua.si12.mantenimiento.planes.servicio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;

/**
 * Servicio público del módulo planes (contracts/servicios-entre-modulos.md).
 * Base común: solo las firmas; la lógica la implementa spec-002.
 */
@Service
public class PlanesService {

    private static final String PENDIENTE = "Pendiente de spec-002";

    /** Al cerrar una preventiva (spec-005, HU-05-CA10). */
    public void registrarEjecucion(Long planId, LocalDate fecha, BigDecimal horasActivo) {
        throw new UnsupportedOperationException(PENDIENTE);
    }

    /** Planes ACTIVO (generación de órdenes, spec-003). */
    public List<PlanPreventivo> planesActivos() {
        throw new UnsupportedOperationException(PENDIENTE);
    }

    public ProximaIntervencion proximaIntervencion(PlanPreventivo plan) {
        throw new UnsupportedOperationException(PENDIENTE);
    }
}

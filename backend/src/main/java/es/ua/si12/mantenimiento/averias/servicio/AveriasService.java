package es.ua.si12.mantenimiento.averias.servicio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import es.ua.si12.mantenimiento.averias.dominio.Averia;

/**
 * Servicio público del módulo averias (contracts/servicios-entre-modulos.md).
 * Base común: solo las firmas; la lógica la implementa spec-006.
 */
@Service
public class AveriasService {

    private static final String PENDIENTE = "Pendiente de spec-006";

    /** RESUELTA con fecha de fin y activo a OPERATIVO si no quedan abiertas (spec-005, HU-05-CA11). */
    public void resolverPorOrden(Long ordenId, LocalDateTime fin) {
        throw new UnsupportedOperationException(PENDIENTE);
    }

    /** Averías abiertas de un activo (histórico, spec-007). */
    public List<Averia> abiertasDeActivo(Long activoId) {
        throw new UnsupportedOperationException(PENDIENTE);
    }

    /** Averías de un activo detectadas en el periodo (histórico, spec-007). */
    public List<Averia> deActivoEnPeriodo(Long activoId, LocalDate desde, LocalDate hasta) {
        throw new UnsupportedOperationException(PENDIENTE);
    }

    /** Averías detectadas en el periodo, opcionalmente de una planta (MTBF/MTTR, spec-008). */
    public List<Averia> averiasEnPeriodo(LocalDate desde, LocalDate hasta, Long plantaId) {
        throw new UnsupportedOperationException(PENDIENTE);
    }
}

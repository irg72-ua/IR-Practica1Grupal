package es.ua.si12.mantenimiento.ordenes.servicio;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;

/**
 * Servicio público del módulo ordenes (contracts/servicios-entre-modulos.md).
 * Base común: solo las firmas; la lógica la implementa spec-003.
 */
@Service
public class OrdenesService {

    private static final String PENDIENTE = "Pendiente de spec-003";

    /** Correctiva pendiente, sin técnico, prioridad = gravedad (spec-006, HU-06-CA2). */
    public OrdenTrabajo crearCorrectiva(Averia averia) {
        throw new UnsupportedOperationException(PENDIENTE);
    }

    public OrdenTrabajo obtener(Long id) {
        throw new UnsupportedOperationException(PENDIENTE);
    }

    /** 409 si no está PENDIENTE (spec-005, HU-05-CA1). */
    public void marcarEnCurso(Long id) {
        throw new UnsupportedOperationException(PENDIENTE);
    }

    /** 409 si no está EN_CURSO (spec-005, HU-05-CA2). */
    public void marcarCompletada(Long id) {
        throw new UnsupportedOperationException(PENDIENTE);
    }

    /** Órdenes COMPLETADAS y CANCELADAS de un activo (histórico, spec-007). */
    public Page<OrdenTrabajo> cerradasDeActivo(Long activoId, TipoOrden tipo, LocalDate desde, LocalDate hasta,
            Pageable pageable) {
        throw new UnsupportedOperationException(PENDIENTE);
    }
}

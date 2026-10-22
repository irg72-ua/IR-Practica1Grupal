package es.ua.si12.mantenimiento.activos.servicio;

import java.util.List;

import org.springframework.stereotype.Service;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.activos.dominio.Repuesto;

/**
 * Servicio público del módulo activos (contracts/servicios-entre-modulos.md).
 * Base común: solo las firmas; la lógica la implementa spec-001.
 */
@Service
public class ActivosService {

    private static final String PENDIENTE = "Pendiente de spec-001";

    private final List<UsoActivoVerificador> verificadoresUso;

    public ActivosService(List<UsoActivoVerificador> verificadoresUso) {
        this.verificadoresUso = verificadoresUso;
    }

    /** 404 si no existe. */
    public Activo obtener(Long id) {
        throw new UnsupportedOperationException(PENDIENTE);
    }

    /** 409 si el activo está de baja (HU-02-CA3, HU-06-CA5). */
    public Activo exigirNoDeBaja(Long id) {
        throw new UnsupportedOperationException(PENDIENTE);
    }

    /** EN_AVERIA / OPERATIVO (lo usa spec-006). */
    public void cambiarEstado(Long id, EstadoActivo estado) {
        throw new UnsupportedOperationException(PENDIENTE);
    }

    /** HU-05-CA8. */
    public boolean repuestoVinculado(Long activoId, Long repuestoId) {
        throw new UnsupportedOperationException(PENDIENTE);
    }

    /** Repuestos vinculados al activo (detalle de orden, spec-004 y spec-005). */
    public List<Repuesto> repuestosDe(Long activoId) {
        throw new UnsupportedOperationException(PENDIENTE);
    }

    /** Activos con su línea y planta, filtrables (indicadores, spec-008). */
    public List<Activo> activosConUbicacion(Long plantaId, Long lineaId) {
        throw new UnsupportedOperationException(PENDIENTE);
    }
}

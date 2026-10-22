package es.ua.si12.mantenimiento.ejecucion.servicio;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import es.ua.si12.mantenimiento.ejecucion.dominio.ConsumoRepuesto;
import es.ua.si12.mantenimiento.ejecucion.dominio.RegistroEjecucion;

/**
 * Servicio público del módulo ejecucion (contracts/servicios-entre-modulos.md).
 * Base común: solo las firmas; la lógica la implementa spec-005.
 */
@Service
public class EjecucionService {

    private static final String PENDIENTE = "Pendiente de spec-005";

    /** Registro de ejecución de una orden (detalle de intervención, spec-007). */
    public Optional<RegistroEjecucion> registroDeOrden(Long ordenId) {
        throw new UnsupportedOperationException(PENDIENTE);
    }

    /** Consumos de un activo en el periodo (top 3 repuestos, HU-07-CA11). */
    public List<ConsumoRepuesto> consumosDeActivo(Long activoId, LocalDate desde, LocalDate hasta) {
        throw new UnsupportedOperationException(PENDIENTE);
    }
}

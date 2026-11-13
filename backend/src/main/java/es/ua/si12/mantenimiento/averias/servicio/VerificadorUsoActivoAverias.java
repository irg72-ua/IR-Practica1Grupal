package es.ua.si12.mantenimiento.averias.servicio;

import org.springframework.stereotype.Component;

import es.ua.si12.mantenimiento.activos.servicio.UsoActivoVerificador;
import es.ua.si12.mantenimiento.averias.repositorio.AveriaRepository;

/**
 * ¿Tiene el activo averías? Si las tiene, se da de baja en lugar de borrarse (HU-01-CA6/CA7).
 * Usa el repositorio del propio módulo (no {@link AveriasService}) para no crear un ciclo de
 * dependencias con {@code ActivosService}, que recibe todos los verificadores.
 */
@Component
public class VerificadorUsoActivoAverias implements UsoActivoVerificador {

    private final AveriaRepository averias;

    public VerificadorUsoActivoAverias(AveriaRepository averias) {
        this.averias = averias;
    }

    @Override
    public boolean tieneDatosAsociados(Long activoId) {
        return averias.existsByActivoId(activoId);
    }
}

package es.ua.si12.mantenimiento.activos.servicio;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;

import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;

/**
 * Lecturas del contador de horas (research R12). Base común: solo la firma; la implementa
 * spec-002 y la usa spec-005 (HU-05-CA10).
 */
@Service
public class LecturasContadorService {

    /** Rechaza lecturas inferiores a la última (HU-02-CA6). */
    public void registrar(Long activoId, BigDecimal horas, Usuario usuario) {
        throw new UnsupportedOperationException("Pendiente de spec-002");
    }
}

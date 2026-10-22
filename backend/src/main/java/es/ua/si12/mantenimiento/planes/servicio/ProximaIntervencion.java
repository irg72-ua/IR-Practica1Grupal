package es.ua.si12.mantenimiento.planes.servicio;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Próxima intervención de un plan: fecha (TIEMPO) u horas y horas restantes (HORAS). */
public record ProximaIntervencion(LocalDate fecha, BigDecimal horas, BigDecimal horasRestantes) {
}

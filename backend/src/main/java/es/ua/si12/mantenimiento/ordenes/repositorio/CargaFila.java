package es.ua.si12.mantenimiento.ordenes.repositorio;

import java.math.BigDecimal;

/** Una fila de la consulta agregada de carga: horas y número de órdenes de un técnico en una semana. */
public record CargaFila(Long tecnicoId, BigDecimal horas, Long numOrdenes) {
}

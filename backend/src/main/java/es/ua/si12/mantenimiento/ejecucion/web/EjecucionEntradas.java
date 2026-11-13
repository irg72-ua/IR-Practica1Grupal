package es.ua.si12.mantenimiento.ejecucion.web;

import java.math.BigDecimal;

import es.ua.si12.mantenimiento.ejecucion.dominio.ResultadoChecklist;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cuerpos de entrada de contracts/05-ejecucion.md (validación de forma; las reglas, en el servicio). */
public final class EjecucionEntradas {

    private EjecucionEntradas() {
    }

    /** `PUT .../puntos/{posicion}` (HU-05-CA4). */
    public record PuntoEntrada(
            @NotNull(message = "Indique si el punto está hecho o no aplica.") ResultadoChecklist resultado,
            @Size(max = 500, message = "La observación no puede superar 500 caracteres.") String observacion) {
    }

    /** `POST .../consumos` (HU-05-CA6, CA7). */
    public record ConsumoEntrada(
            @NotNull(message = "Elija el repuesto.") Long repuestoId,
            @NotNull(message = "Indique la cantidad.")
            @DecimalMin(value = "0", inclusive = false, message = "La cantidad debe ser mayor que 0.")
            @Digits(integer = 8, fraction = 2, message = "La cantidad admite como máximo 2 decimales.")
            BigDecimal cantidad) {
    }

    /** `POST .../cierre` (HU-05-CA2, CA5, CA10). */
    public record CierreEntrada(
            Integer minutosEmpleados,
            @Size(max = 1000, message = "Las observaciones no pueden superar 1000 caracteres.") String observaciones,
            BigDecimal lecturaHoras,
            Boolean confirmarExceso) {
    }
}

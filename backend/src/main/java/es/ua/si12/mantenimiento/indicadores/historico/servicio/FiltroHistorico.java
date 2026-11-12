package es.ua.si12.mantenimiento.indicadores.historico.servicio;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

import es.ua.si12.mantenimiento.comun.error.EntradaInvalidaException;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;

/**
 * Filtros del histórico ya validados (spec-007, clarify Q2, B3): tipo y rango opcionales y
 * abiertos, ambos días incluidos; por defecto, página 0 de 20 (máximo 100).
 */
public record FiltroHistorico(TipoOrden tipo, LocalDate desde, LocalDate hasta, int pagina, int tamano) {

    public static final int TAMANO_POR_DEFECTO = 20;
    public static final int TAMANO_MAXIMO = 100;

    /** Convierte los parámetros de la petición; cualquier error → 400 con `campos` (HU-07-CA10, CA16). */
    public static FiltroHistorico de(String tipo, String desde, String hasta, String pagina, String tamano) {
        Map<String, String> campos = new LinkedHashMap<>();
        TipoOrden tipoOrden = null;
        if (vacio(tipo) != null) {
            try {
                tipoOrden = TipoOrden.valueOf(tipo.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                campos.put("tipo", "Tipo de intervención desconocido: use PREVENTIVA o CORRECTIVA.");
            }
        }
        LocalDate fechaDesde = fecha("desde", desde, campos);
        LocalDate fechaHasta = fecha("hasta", hasta, campos);
        int numPagina = entero("pagina", pagina, 0, campos);
        int numTamano = entero("tamano", tamano, TAMANO_POR_DEFECTO, campos);
        if (!campos.containsKey("pagina") && numPagina < 0) {
            campos.put("pagina", "La página debe ser 0 o mayor.");
        }
        if (!campos.containsKey("tamano") && (numTamano < 1 || numTamano > TAMANO_MAXIMO)) {
            campos.put("tamano", "El tamaño de página debe estar entre 1 y " + TAMANO_MAXIMO + ".");
        }
        if (campos.isEmpty() && fechaDesde != null && fechaHasta != null && fechaDesde.isAfter(fechaHasta)) {
            campos.put("desde", "El rango de fechas no es válido: la fecha de inicio es posterior a la de fin.");
        }
        if (!campos.isEmpty()) {
            throw new EntradaInvalidaException(campos.values().iterator().next(), campos);
        }
        return new FiltroHistorico(tipoOrden, fechaDesde, fechaHasta, numPagina, numTamano);
    }

    private static String vacio(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private static LocalDate fecha(String campo, String valor, Map<String, String> campos) {
        if (vacio(valor) == null) {
            return null;
        }
        try {
            return LocalDate.parse(valor.trim());
        } catch (DateTimeParseException e) {
            campos.put(campo, "Fecha no válida: use el formato AAAA-MM-DD.");
            return null;
        }
    }

    private static int entero(String campo, String valor, int porDefecto, Map<String, String> campos) {
        if (vacio(valor) == null) {
            return porDefecto;
        }
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            campos.put(campo, "Debe ser un número entero.");
            return porDefecto;
        }
    }
}

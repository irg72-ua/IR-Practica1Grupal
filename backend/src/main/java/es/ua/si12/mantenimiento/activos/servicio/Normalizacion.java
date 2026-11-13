package es.ua.si12.mantenimiento.activos.servicio;

import java.util.Locale;

/**
 * Normalización de textos del módulo activos (data-model.md y clarify Q5 de spec-001): los
 * códigos se guardan sin espacios al inicio o final y en mayúsculas; los nombres solo sin esos
 * espacios. Un texto vacío tras el recorte se trata como ausente (null).
 */
public final class Normalizacion {

    private Normalizacion() {
    }

    public static String codigo(String texto) {
        String recortado = nombre(texto);
        return recortado == null ? null : recortado.toUpperCase(Locale.ROOT);
    }

    public static String nombre(String texto) {
        if (texto == null) {
            return null;
        }
        String recortado = texto.strip();
        return recortado.isEmpty() ? null : recortado;
    }
}

package es.ua.si12.mantenimiento.activos.servicio;

import java.util.List;

/**
 * Resultado de una operación correcta con avisos que no bloquean (contracts/00 §4, campo
 * «avisos»).
 */
public record ConAvisos<T>(T valor, List<String> avisos) {

    public ConAvisos {
        avisos = List.copyOf(avisos);
    }
}

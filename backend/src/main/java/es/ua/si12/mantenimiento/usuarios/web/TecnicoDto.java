package es.ua.si12.mantenimiento.usuarios.web;

import java.math.BigDecimal;

import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;

/** Técnico disponible para asignar órdenes. */
public record TecnicoDto(Long id, String nombreCompleto, BigDecimal capacidadSemanalHoras) {

    public static TecnicoDto de(Usuario usuario) {
        return new TecnicoDto(usuario.getId(), usuario.getNombreCompleto(), usuario.getCapacidadSemanalHoras());
    }
}

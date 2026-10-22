package es.ua.si12.mantenimiento.usuarios.web;

import jakarta.validation.constraints.NotBlank;

/** Cuerpo de POST /api/auth/login. */
public record LoginEntrada(
        @NotBlank(message = "Indique el usuario") String usuario,
        @NotBlank(message = "Indique la contraseña") String contrasena) {
}

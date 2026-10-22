package es.ua.si12.mantenimiento.activos.dominio;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Lectura del contador de horas de un activo (colección incrustada; research R12). */
@Embeddable
public class LecturaContador {

    @Column(nullable = false)
    private LocalDateTime fechaHora;

    /** No puede ser inferior a la última lectura (lo comprueba spec-002). */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valorHoras;

    /** Usuario que registra la lectura. */
    @Column(nullable = false)
    private Long usuarioId;

    protected LecturaContador() {
    }

    public LecturaContador(LocalDateTime fechaHora, BigDecimal valorHoras, Long usuarioId) {
        this.fechaHora = fechaHora;
        this.valorHoras = valorHoras;
        this.usuarioId = usuarioId;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public BigDecimal getValorHoras() {
        return valorHoras;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }
}

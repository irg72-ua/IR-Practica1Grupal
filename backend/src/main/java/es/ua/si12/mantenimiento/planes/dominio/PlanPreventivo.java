package es.ua.si12.mantenimiento.planes.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.comun.Prioridad;

/**
 * Plan de mantenimiento preventivo de un activo. La próxima intervención NO se guarda: la calcula
 * PlanesService (data-model.md, módulo planes).
 */
@Entity
@Table(name = "plan_preventivo")
public class PlanPreventivo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "activo_id", nullable = false)
    private Activo activo;

    @Column(nullable = false, length = 255)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoPeriodicidad tipoPeriodicidad;

    /** > 0: días si TIEMPO, horas si HORAS. */
    @Column(nullable = false)
    private int intervalo;

    /** Obligatoria si TIEMPO; nula si HORAS. Puede estar en el pasado. */
    private LocalDate fechaInicio;

    /** Obligatorias si HORAS (horas del activo al crear el plan); nulas si TIEMPO. */
    @Column(precision = 10, scale = 2)
    private BigDecimal horasReferencia;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal duracionEstimadaHoras;

    /** Solo ALTA, MEDIA o BAJA. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Prioridad prioridad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoPlan estado = EstadoPlan.ACTIVO;

    /** Nula hasta la primera ejecución (la fija spec-005). */
    private LocalDate fechaUltimaEjecucion;

    /** Nulas hasta la primera ejecución (planes por horas). */
    @Column(precision = 10, scale = 2)
    private BigDecimal horasUltimaEjecucion;

    protected PlanPreventivo() {
    }

    public PlanPreventivo(Activo activo, String descripcion, TipoPeriodicidad tipoPeriodicidad, int intervalo,
            BigDecimal duracionEstimadaHoras, Prioridad prioridad) {
        this.activo = activo;
        this.descripcion = descripcion;
        this.tipoPeriodicidad = tipoPeriodicidad;
        this.intervalo = intervalo;
        this.duracionEstimadaHoras = duracionEstimadaHoras;
        this.prioridad = prioridad;
    }

    public Long getId() {
        return id;
    }

    public Activo getActivo() {
        return activo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public TipoPeriodicidad getTipoPeriodicidad() {
        return tipoPeriodicidad;
    }

    public void setTipoPeriodicidad(TipoPeriodicidad tipoPeriodicidad) {
        this.tipoPeriodicidad = tipoPeriodicidad;
    }

    public int getIntervalo() {
        return intervalo;
    }

    public void setIntervalo(int intervalo) {
        this.intervalo = intervalo;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDate fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public BigDecimal getHorasReferencia() {
        return horasReferencia;
    }

    public void setHorasReferencia(BigDecimal horasReferencia) {
        this.horasReferencia = horasReferencia;
    }

    public BigDecimal getDuracionEstimadaHoras() {
        return duracionEstimadaHoras;
    }

    public void setDuracionEstimadaHoras(BigDecimal duracionEstimadaHoras) {
        this.duracionEstimadaHoras = duracionEstimadaHoras;
    }

    public Prioridad getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(Prioridad prioridad) {
        this.prioridad = prioridad;
    }

    public EstadoPlan getEstado() {
        return estado;
    }

    public void setEstado(EstadoPlan estado) {
        this.estado = estado;
    }

    public LocalDate getFechaUltimaEjecucion() {
        return fechaUltimaEjecucion;
    }

    public void setFechaUltimaEjecucion(LocalDate fechaUltimaEjecucion) {
        this.fechaUltimaEjecucion = fechaUltimaEjecucion;
    }

    public BigDecimal getHorasUltimaEjecucion() {
        return horasUltimaEjecucion;
    }

    public void setHorasUltimaEjecucion(BigDecimal horasUltimaEjecucion) {
        this.horasUltimaEjecucion = horasUltimaEjecucion;
    }
}

package es.ua.si12.mantenimiento.averias.dominio;

import java.time.LocalDateTime;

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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.comun.Gravedad;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;

/** Avería imprevista de un activo (data-model.md, módulo averias). */
@Entity
@Table(name = "averia")
public class Averia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** No puede estar DE_BAJA (lo comprueba spec-006). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "activo_id", nullable = false)
    private Activo activo;

    /** Técnico o planificador. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reportada_por_id", nullable = false)
    private Usuario reportadaPor;

    @Column(nullable = false, length = 1000)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Gravedad gravedad;

    /** ≤ ahora (por defecto, ahora). */
    @Column(nullable = false)
    private LocalDateTime fechaDeteccion;

    @Column(nullable = false)
    private LocalDateTime fechaRegistro;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoAveria estado = EstadoAveria.ABIERTA;

    /** Obligatoria si RESUELTA: fin del registro de su orden correctiva. */
    private LocalDateTime fechaResolucion;

    /** Lado inverso de la relación 1:1 con su orden correctiva. */
    @OneToOne(mappedBy = "averia")
    private OrdenTrabajo ordenCorrectiva;

    @Version
    @Column(nullable = false)
    private long version;

    protected Averia() {
    }

    public Averia(Activo activo, Usuario reportadaPor, String descripcion, Gravedad gravedad,
            LocalDateTime fechaDeteccion, LocalDateTime fechaRegistro) {
        this.activo = activo;
        this.reportadaPor = reportadaPor;
        this.descripcion = descripcion;
        this.gravedad = gravedad;
        this.fechaDeteccion = fechaDeteccion;
        this.fechaRegistro = fechaRegistro;
    }

    public Long getId() {
        return id;
    }

    public Activo getActivo() {
        return activo;
    }

    public Usuario getReportadaPor() {
        return reportadaPor;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public Gravedad getGravedad() {
        return gravedad;
    }

    public LocalDateTime getFechaDeteccion() {
        return fechaDeteccion;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public EstadoAveria getEstado() {
        return estado;
    }

    public void setEstado(EstadoAveria estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaResolucion() {
        return fechaResolucion;
    }

    public void setFechaResolucion(LocalDateTime fechaResolucion) {
        this.fechaResolucion = fechaResolucion;
    }

    public OrdenTrabajo getOrdenCorrectiva() {
        return ordenCorrectiva;
    }

    public long getVersion() {
        return version;
    }
}

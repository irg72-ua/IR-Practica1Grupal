package es.ua.si12.mantenimiento.ordenes.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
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
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;

/** Orden de trabajo preventiva o correctiva (data-model.md, módulo ordenes). Se muestra como «OT-{id}». */
@Entity
@Table(name = "orden_trabajo")
public class OrdenTrabajo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private TipoOrden tipo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "activo_id", nullable = false)
    private Activo activo;

    /** Obligatorio si PREVENTIVA; nulo si CORRECTIVA. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id")
    private PlanPreventivo plan;

    /** Obligatoria si CORRECTIVA (1:1); nula si PREVENTIVA. */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "averia_id", unique = true)
    private Averia averia;

    @Column(nullable = false, length = 255)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Prioridad prioridad;

    @Column(nullable = false)
    private LocalDate fechaProgramada;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal duracionEstimadaHoras;

    /** Nulo = sin asignar. Si no es nulo, rol TECNICO y activo. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tecnico_id")
    private Usuario tecnico;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EstadoOrden estado = EstadoOrden.PENDIENTE;

    /** Obligatorio si CANCELADA. */
    @Column(length = 255)
    private String motivoCancelacion;

    @Column(nullable = false)
    private LocalDateTime fechaCreacion;

    /** Obligatoria si CANCELADA. */
    private LocalDateTime fechaCancelacion;

    @ElementCollection
    @CollectionTable(name = "orden_checklist", joinColumns = @JoinColumn(name = "orden_id"))
    @OrderBy("posicion ASC")
    private List<PuntoChecklistOrden> checklist = new ArrayList<>();

    @Version
    @Column(nullable = false)
    private long version;

    protected OrdenTrabajo() {
    }

    public OrdenTrabajo(TipoOrden tipo, Activo activo, String descripcion, Prioridad prioridad,
            LocalDate fechaProgramada, BigDecimal duracionEstimadaHoras, LocalDateTime fechaCreacion) {
        this.tipo = tipo;
        this.activo = activo;
        this.descripcion = descripcion;
        this.prioridad = prioridad;
        this.fechaProgramada = fechaProgramada;
        this.duracionEstimadaHoras = duracionEstimadaHoras;
        this.fechaCreacion = fechaCreacion;
    }

    public Long getId() {
        return id;
    }

    public TipoOrden getTipo() {
        return tipo;
    }

    public Activo getActivo() {
        return activo;
    }

    public PlanPreventivo getPlan() {
        return plan;
    }

    public void setPlan(PlanPreventivo plan) {
        this.plan = plan;
    }

    public Averia getAveria() {
        return averia;
    }

    public void setAveria(Averia averia) {
        this.averia = averia;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Prioridad getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(Prioridad prioridad) {
        this.prioridad = prioridad;
    }

    public LocalDate getFechaProgramada() {
        return fechaProgramada;
    }

    public void setFechaProgramada(LocalDate fechaProgramada) {
        this.fechaProgramada = fechaProgramada;
    }

    public BigDecimal getDuracionEstimadaHoras() {
        return duracionEstimadaHoras;
    }

    public void setDuracionEstimadaHoras(BigDecimal duracionEstimadaHoras) {
        this.duracionEstimadaHoras = duracionEstimadaHoras;
    }

    public Usuario getTecnico() {
        return tecnico;
    }

    public void setTecnico(Usuario tecnico) {
        this.tecnico = tecnico;
    }

    public EstadoOrden getEstado() {
        return estado;
    }

    public void setEstado(EstadoOrden estado) {
        this.estado = estado;
    }

    public String getMotivoCancelacion() {
        return motivoCancelacion;
    }

    public void setMotivoCancelacion(String motivoCancelacion) {
        this.motivoCancelacion = motivoCancelacion;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public LocalDateTime getFechaCancelacion() {
        return fechaCancelacion;
    }

    public void setFechaCancelacion(LocalDateTime fechaCancelacion) {
        this.fechaCancelacion = fechaCancelacion;
    }

    public List<PuntoChecklistOrden> getChecklist() {
        return checklist;
    }

    public long getVersion() {
        return version;
    }
}

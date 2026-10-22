package es.ua.si12.mantenimiento.activos.dominio;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/** Equipo físico de una línea (data-model.md, módulo activos). */
@Entity
@Table(name = "activo")
public class Activo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Único; normalizado (trim + mayúsculas) por el servicio antes de guardar. */
    @Column(nullable = false, unique = true, length = 30)
    private String codigo;

    @Column(nullable = false, length = 120)
    private String nombre;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tipo_id", nullable = false)
    private TipoActivo tipo;

    /** Se puede cambiar (traslado); conserva el historial. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "linea_id", nullable = false)
    private Linea linea;

    /** Texto libre («Nave 2, puesto 14, lado norte»). */
    @Column(nullable = false, length = 255)
    private String ubicacion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoActivo estado = EstadoActivo.OPERATIVO;

    /** ≥ 0; valor de la última lectura. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal horasUso = BigDecimal.ZERO;

    /** Instante de alta (lo usa el MTBF de spec-008). */
    @Column(nullable = false)
    private LocalDateTime fechaAlta;

    /** Nulo salvo DE_BAJA. */
    private LocalDateTime fechaBaja;

    @ManyToMany
    @JoinTable(name = "activo_repuesto",
            joinColumns = @JoinColumn(name = "activo_id"),
            inverseJoinColumns = @JoinColumn(name = "repuesto_id"))
    private Set<Repuesto> repuestos = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "activo_lectura_contador", joinColumns = @JoinColumn(name = "activo_id"))
    @OrderBy("fechaHora ASC")
    private List<LecturaContador> lecturas = new ArrayList<>();

    protected Activo() {
    }

    public Activo(String codigo, String nombre, TipoActivo tipo, Linea linea, String ubicacion,
            LocalDateTime fechaAlta) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.tipo = tipo;
        this.linea = linea;
        this.ubicacion = ubicacion;
        this.fechaAlta = fechaAlta;
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public TipoActivo getTipo() {
        return tipo;
    }

    public void setTipo(TipoActivo tipo) {
        this.tipo = tipo;
    }

    public Linea getLinea() {
        return linea;
    }

    public void setLinea(Linea linea) {
        this.linea = linea;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public void setUbicacion(String ubicacion) {
        this.ubicacion = ubicacion;
    }

    public EstadoActivo getEstado() {
        return estado;
    }

    public void setEstado(EstadoActivo estado) {
        this.estado = estado;
    }

    public BigDecimal getHorasUso() {
        return horasUso;
    }

    public void setHorasUso(BigDecimal horasUso) {
        this.horasUso = horasUso;
    }

    public LocalDateTime getFechaAlta() {
        return fechaAlta;
    }

    public void setFechaAlta(LocalDateTime fechaAlta) {
        this.fechaAlta = fechaAlta;
    }

    public LocalDateTime getFechaBaja() {
        return fechaBaja;
    }

    public void setFechaBaja(LocalDateTime fechaBaja) {
        this.fechaBaja = fechaBaja;
    }

    public Set<Repuesto> getRepuestos() {
        return repuestos;
    }

    public List<LecturaContador> getLecturas() {
        return lecturas;
    }
}

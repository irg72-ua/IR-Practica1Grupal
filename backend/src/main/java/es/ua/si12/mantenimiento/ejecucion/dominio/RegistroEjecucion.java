package es.ua.si12.mantenimiento.ejecucion.dominio;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;

/** Registro de la ejecución de una orden (1:1); se crea al iniciarla (data-model.md, módulo ejecucion). */
@Entity
@Table(name = "registro_ejecucion")
public class RegistroEjecucion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "orden_id", nullable = false, unique = true)
    private OrdenTrabajo orden;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tecnico_id", nullable = false)
    private Usuario tecnico;

    /** Copia del nombre al iniciar (HU-07: se muestra aunque el usuario se dé de baja). */
    @Column(nullable = false, length = 120)
    private String tecnicoNombre;

    @Column(nullable = false)
    private LocalDateTime inicio;

    /** Obligatorio al cerrar. */
    private LocalDateTime fin;

    /** Obligatorio al cerrar, > 0. */
    private Integer minutosEmpleados;

    @Column(length = 1000)
    private String observaciones;

    @ElementCollection
    @CollectionTable(name = "ejecucion_resultado_punto", joinColumns = @JoinColumn(name = "registro_id"))
    @OrderBy("posicion ASC")
    private List<ResultadoPunto> resultados = new ArrayList<>();

    protected RegistroEjecucion() {
    }

    public RegistroEjecucion(OrdenTrabajo orden, Usuario tecnico, String tecnicoNombre, LocalDateTime inicio) {
        this.orden = orden;
        this.tecnico = tecnico;
        this.tecnicoNombre = tecnicoNombre;
        this.inicio = inicio;
    }

    public Long getId() {
        return id;
    }

    public OrdenTrabajo getOrden() {
        return orden;
    }

    public Usuario getTecnico() {
        return tecnico;
    }

    public String getTecnicoNombre() {
        return tecnicoNombre;
    }

    public LocalDateTime getInicio() {
        return inicio;
    }

    public LocalDateTime getFin() {
        return fin;
    }

    public void setFin(LocalDateTime fin) {
        this.fin = fin;
    }

    public Integer getMinutosEmpleados() {
        return minutosEmpleados;
    }

    public void setMinutosEmpleados(Integer minutosEmpleados) {
        this.minutosEmpleados = minutosEmpleados;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public List<ResultadoPunto> getResultados() {
        return resultados;
    }
}

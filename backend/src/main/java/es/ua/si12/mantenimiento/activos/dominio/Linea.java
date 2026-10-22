package es.ua.si12.mantenimiento.activos.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Línea de producción de una planta; nombre único dentro de su planta. */
@Entity
@Table(name = "linea", uniqueConstraints = @UniqueConstraint(columnNames = { "planta_id", "nombre" }))
public class Linea {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "planta_id", nullable = false)
    private Planta planta;

    @Column(nullable = false, length = 100)
    private String nombre;

    protected Linea() {
    }

    public Linea(Planta planta, String nombre) {
        this.planta = planta;
        this.nombre = nombre;
    }

    public Long getId() {
        return id;
    }

    public Planta getPlanta() {
        return planta;
    }

    public void setPlanta(Planta planta) {
        this.planta = planta;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }
}

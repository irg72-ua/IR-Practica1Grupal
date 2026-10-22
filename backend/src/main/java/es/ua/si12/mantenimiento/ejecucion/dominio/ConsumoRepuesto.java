package es.ua.si12.mantenimiento.ejecucion.dominio;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import es.ua.si12.mantenimiento.activos.dominio.Repuesto;

/** Repuesto usado en una ejecución; la unidad es la del repuesto. */
@Entity
@Table(name = "consumo_repuesto")
public class ConsumoRepuesto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registro_id", nullable = false)
    private RegistroEjecucion registro;

    /** Al registrarlo debe estar vinculado al activo de la orden (spec-005). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "repuesto_id", nullable = false)
    private Repuesto repuesto;

    /** > 0. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal cantidad;

    protected ConsumoRepuesto() {
    }

    public ConsumoRepuesto(RegistroEjecucion registro, Repuesto repuesto, BigDecimal cantidad) {
        this.registro = registro;
        this.repuesto = repuesto;
        this.cantidad = cantidad;
    }

    public Long getId() {
        return id;
    }

    public RegistroEjecucion getRegistro() {
        return registro;
    }

    public Repuesto getRepuesto() {
        return repuesto;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }
}

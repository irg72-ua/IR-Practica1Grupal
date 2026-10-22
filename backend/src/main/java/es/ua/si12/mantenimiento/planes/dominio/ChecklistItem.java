package es.ua.si12.mantenimiento.planes.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import es.ua.si12.mantenimiento.activos.dominio.TipoActivo;

/** Punto de comprobación del checklist de un tipo de activo. Retirar = vigente a false. */
@Entity
@Table(name = "checklist_item")
public class ChecklistItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tipo_activo_id", nullable = false)
    private TipoActivo tipoActivo;

    @Column(nullable = false, length = 255)
    private String texto;

    /** ≥ 1; orden dentro del tipo. */
    @Column(nullable = false)
    private int posicion;

    @Column(nullable = false)
    private boolean critico;

    @Column(nullable = false)
    private boolean vigente = true;

    protected ChecklistItem() {
    }

    public ChecklistItem(TipoActivo tipoActivo, String texto, int posicion, boolean critico) {
        this.tipoActivo = tipoActivo;
        this.texto = texto;
        this.posicion = posicion;
        this.critico = critico;
    }

    public Long getId() {
        return id;
    }

    public TipoActivo getTipoActivo() {
        return tipoActivo;
    }

    public String getTexto() {
        return texto;
    }

    public void setTexto(String texto) {
        this.texto = texto;
    }

    public int getPosicion() {
        return posicion;
    }

    public void setPosicion(int posicion) {
        this.posicion = posicion;
    }

    public boolean isCritico() {
        return critico;
    }

    public void setCritico(boolean critico) {
        this.critico = critico;
    }

    public boolean isVigente() {
        return vigente;
    }

    public void setVigente(boolean vigente) {
        this.vigente = vigente;
    }
}

package es.ua.si12.mantenimiento.ordenes.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Copia de un punto del checklist hecha al generar la orden (research R10). */
@Embeddable
public class PuntoChecklistOrden {

    @Column(nullable = false)
    private int posicion;

    @Column(nullable = false, length = 255)
    private String texto;

    @Column(nullable = false)
    private boolean critico;

    protected PuntoChecklistOrden() {
    }

    public PuntoChecklistOrden(int posicion, String texto, boolean critico) {
        this.posicion = posicion;
        this.texto = texto;
        this.critico = critico;
    }

    public int getPosicion() {
        return posicion;
    }

    public String getTexto() {
        return texto;
    }

    public boolean isCritico() {
        return critico;
    }
}

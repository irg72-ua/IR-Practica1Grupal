package es.ua.si12.mantenimiento.ejecucion.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/** Resultado de un punto del checklist copiado en la orden, enlazado por su posición (research R10). */
@Embeddable
public class ResultadoPunto {

    @Column(nullable = false)
    private int posicion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ResultadoChecklist resultado;

    /** Obligatoria si NO_APLICA. */
    @Column(length = 500)
    private String observacion;

    protected ResultadoPunto() {
    }

    public ResultadoPunto(int posicion, ResultadoChecklist resultado, String observacion) {
        this.posicion = posicion;
        this.resultado = resultado;
        this.observacion = observacion;
    }

    public int getPosicion() {
        return posicion;
    }

    public ResultadoChecklist getResultado() {
        return resultado;
    }

    public String getObservacion() {
        return observacion;
    }
}

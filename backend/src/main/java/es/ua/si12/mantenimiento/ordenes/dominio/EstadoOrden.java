package es.ua.si12.mantenimiento.ordenes.dominio;

/** PENDIENTE → EN_CURSO → COMPLETADA; PENDIENTE → CANCELADA. Los dos últimos son finales. */
public enum EstadoOrden {
    PENDIENTE, EN_CURSO, COMPLETADA, CANCELADA
}

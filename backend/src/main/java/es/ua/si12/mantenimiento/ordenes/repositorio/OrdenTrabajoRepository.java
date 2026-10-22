package es.ua.si12.mantenimiento.ordenes.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;

/** Repositorio de OrdenTrabajo; solo se usa desde el módulo ordenes (principio II). */
public interface OrdenTrabajoRepository extends JpaRepository<OrdenTrabajo, Long> {
}

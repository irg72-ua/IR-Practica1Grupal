package es.ua.si12.mantenimiento.ejecucion.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import es.ua.si12.mantenimiento.ejecucion.dominio.RegistroEjecucion;

/** Repositorio de RegistroEjecucion; solo se usa desde el módulo ejecucion (principio II). */
public interface RegistroEjecucionRepository extends JpaRepository<RegistroEjecucion, Long> {
}

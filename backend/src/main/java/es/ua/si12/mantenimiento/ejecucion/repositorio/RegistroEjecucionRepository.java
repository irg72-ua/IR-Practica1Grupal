package es.ua.si12.mantenimiento.ejecucion.repositorio;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import es.ua.si12.mantenimiento.ejecucion.dominio.RegistroEjecucion;

/** Repositorio de RegistroEjecucion; solo se usa desde el módulo ejecucion (principio II). */
public interface RegistroEjecucionRepository extends JpaRepository<RegistroEjecucion, Long> {

    /** Registro 1:1 de la orden (spec-005, plan §1). */
    Optional<RegistroEjecucion> findByOrdenId(Long ordenId);
}

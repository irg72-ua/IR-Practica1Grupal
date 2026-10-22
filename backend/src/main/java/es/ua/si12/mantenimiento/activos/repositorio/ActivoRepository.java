package es.ua.si12.mantenimiento.activos.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import es.ua.si12.mantenimiento.activos.dominio.Activo;

/** Repositorio de Activo; solo se usa desde el módulo activos (principio II). */
public interface ActivoRepository extends JpaRepository<Activo, Long> {
}

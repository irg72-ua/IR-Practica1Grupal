package es.ua.si12.mantenimiento.planes.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;

/** Repositorio de PlanPreventivo; solo se usa desde el módulo planes (principio II). */
public interface PlanPreventivoRepository extends JpaRepository<PlanPreventivo, Long> {
}

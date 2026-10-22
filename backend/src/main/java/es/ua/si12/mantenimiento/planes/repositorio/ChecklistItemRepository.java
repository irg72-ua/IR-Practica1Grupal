package es.ua.si12.mantenimiento.planes.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import es.ua.si12.mantenimiento.planes.dominio.ChecklistItem;

/** Repositorio de ChecklistItem; solo se usa desde el módulo planes (principio II). */
public interface ChecklistItemRepository extends JpaRepository<ChecklistItem, Long> {
}

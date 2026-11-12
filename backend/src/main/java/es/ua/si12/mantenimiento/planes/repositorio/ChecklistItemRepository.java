package es.ua.si12.mantenimiento.planes.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.ua.si12.mantenimiento.planes.dominio.ChecklistItem;

/** Repositorio de ChecklistItem; solo se usa desde el módulo planes (principio II). */
public interface ChecklistItemRepository extends JpaRepository<ChecklistItem, Long> {

    /** Checklist vigente de un tipo: puntos con vigente=true por posición (data-model.md). */
    @Query("""
            select c from ChecklistItem c
            where c.tipoActivo.id = :tipoId and c.vigente = true
            order by c.posicion, c.id""")
    List<ChecklistItem> findVigentes(@Param("tipoId") Long tipoActivoId);
}

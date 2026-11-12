package es.ua.si12.mantenimiento.activos.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.ua.si12.mantenimiento.activos.dominio.TipoActivo;

/** Repositorio de TipoActivo; solo se usa desde el módulo activos (principio II). */
public interface TipoActivoRepository extends JpaRepository<TipoActivo, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    List<TipoActivo> findAllByOrderByNombreAsc();

    /** Borrado directo en BD: si hay checklist (spec-002), la clave ajena lo impide (HU-01-CA9). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from TipoActivo t where t.id = :id")
    void borrar(@Param("id") Long id);
}

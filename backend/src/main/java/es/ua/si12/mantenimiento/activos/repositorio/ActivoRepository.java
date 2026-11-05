package es.ua.si12.mantenimiento.activos.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import jakarta.persistence.LockModeType;

/** Repositorio de Activo; solo se usa desde el módulo activos (principio II). */
public interface ActivoRepository extends JpaRepository<Activo, Long> {

    /** Todos los activos con tipo, línea y planta en una sola consulta (árbol, SC-003). */
    @Query("""
            select a from Activo a
            join fetch a.tipo join fetch a.linea l join fetch l.planta
            order by a.codigo""")
    List<Activo> findAllConJerarquia();

    /** Detalle con jerarquía y repuestos vinculados. */
    @Query("""
            select distinct a from Activo a
            join fetch a.tipo join fetch a.linea l join fetch l.planta
            left join fetch a.repuestos
            where a.id = :id""")
    Optional<Activo> findDetalle(@Param("id") Long id);

    /**
     * Activo bloqueado para escritura (SELECT … FOR UPDATE): dos lecturas de contador simultáneas
     * no pueden saltarse la regla «≥ última lectura» (spec-002, plan §4).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Activo a where a.id = :id")
    Optional<Activo> findByIdParaActualizar(@Param("id") Long id);

    boolean existsByCodigo(String codigo);

    boolean existsByLineaId(Long lineaId);

    long countByTipoId(Long tipoId);

    @Query("select a.tipo.id, count(a) from Activo a group by a.tipo.id")
    List<Object[]> contarPorTipo();

    @Query("select a from Activo a join a.repuestos r where r.id = :repuestoId")
    List<Activo> findByRepuesto(@Param("repuestoId") Long repuestoId);
}

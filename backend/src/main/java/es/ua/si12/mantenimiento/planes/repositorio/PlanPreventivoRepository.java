package es.ua.si12.mantenimiento.planes.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.ua.si12.mantenimiento.planes.dominio.EstadoPlan;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;

/** Repositorio de PlanPreventivo; solo se usa desde el módulo planes (principio II). */
public interface PlanPreventivoRepository extends JpaRepository<PlanPreventivo, Long> {

    /** Planes de un activo con el activo y su tipo cargados (HU-02-CA11). */
    @Query("""
            select p from PlanPreventivo p
            join fetch p.activo a join fetch a.tipo
            where a.id = :activoId""")
    List<PlanPreventivo> findDeActivo(@Param("activoId") Long activoId);

    /**
     * Planes que generan órdenes (spec-003): ACTIVO y con el activo no dado de baja; los de un
     * activo de baja quedan en suspenso (HU-02-CA13/CA14).
     */
    @Query("""
            select p from PlanPreventivo p
            join fetch p.activo a join fetch a.tipo
            where p.estado = es.ua.si12.mantenimiento.planes.dominio.EstadoPlan.ACTIVO
              and a.estado <> es.ua.si12.mantenimiento.activos.dominio.EstadoActivo.DE_BAJA
            order by p.id""")
    List<PlanPreventivo> findActivosNoDeBaja();

    long countByActivoIdAndEstado(Long activoId, EstadoPlan estado);

    boolean existsByActivoId(Long activoId);
}

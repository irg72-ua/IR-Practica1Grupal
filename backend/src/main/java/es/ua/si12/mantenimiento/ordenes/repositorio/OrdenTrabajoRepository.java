package es.ua.si12.mantenimiento.ordenes.repositorio;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;

/** Repositorio de OrdenTrabajo; solo se usa desde el módulo ordenes (principio II). */
public interface OrdenTrabajoRepository extends JpaRepository<OrdenTrabajo, Long> {

    /**
     * Órdenes abiertas de un técnico para «mis órdenes» (HU-04): fetch de activo→línea→planta
     * para la fila de lista y orden por prioridad CRITICA→BAJA, luego fecha programada asc.
     * `desde`/`hasta` acotan el rango de fechas (el servicio pasa fechas centinela cuando el
     * filtro no limita; no se usan nulos porque PostgreSQL no infiere su tipo).
     */
    @Query(value = """
            SELECT o FROM OrdenTrabajo o
            LEFT JOIN FETCH o.activo a
            LEFT JOIN FETCH a.linea l
            LEFT JOIN FETCH l.planta
            WHERE o.tecnico.id = :tecnicoId
              AND o.estado IN :estados
              AND o.fechaProgramada >= :desde
              AND o.fechaProgramada <= :hasta
            ORDER BY CASE o.prioridad
                WHEN CRITICA THEN 4
                WHEN ALTA THEN 3
                WHEN MEDIA THEN 2
                ELSE 1
            END DESC,
            o.fechaProgramada ASC,
            o.id ASC
            """, countQuery = """
            SELECT COUNT(o) FROM OrdenTrabajo o
            WHERE o.tecnico.id = :tecnicoId
              AND o.estado IN :estados
              AND o.fechaProgramada >= :desde
              AND o.fechaProgramada <= :hasta
            """)
    Page<OrdenTrabajo> buscarAbiertasDeTecnico(
            @Param("tecnicoId") Long tecnicoId,
            @Param("estados") Collection<EstadoOrden> estados,
            @Param("desde") LocalDate desde,
            @Param("hasta") LocalDate hasta,
            Pageable pageable);

    /** Detalle de una orden con su activo (→línea→planta) y avería ya cargados. */
    @Query("""
            SELECT o FROM OrdenTrabajo o
            LEFT JOIN FETCH o.activo a
            LEFT JOIN FETCH a.linea l
            LEFT JOIN FETCH l.planta
            LEFT JOIN FETCH o.averia
            WHERE o.id = :id
            """)
    Optional<OrdenTrabajo> buscarParaDetalle(@Param("id") Long id);
}

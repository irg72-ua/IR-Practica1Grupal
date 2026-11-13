package es.ua.si12.mantenimiento.averias.repositorio;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.averias.dominio.EstadoAveria;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;

/** Repositorio de Averia; solo se usa desde el módulo averias (principio II). */
public interface AveriaRepository extends JpaRepository<Averia, Long> {

    /** «Mis averías» (HU-06-CA10): la detección más reciente primero. */
    List<Averia> findByReportadaPorIdOrderByFechaDeteccionDescIdDesc(Long usuarioId);

    List<Averia> findByActivoIdAndEstadoOrderByFechaDeteccionAscIdAsc(Long activoId, EstadoAveria estado);

    boolean existsByActivoIdAndEstado(Long activoId, EstadoAveria estado);

    boolean existsByActivoId(Long activoId);

    /** Avería de la que nace una orden correctiva (resolución al cerrarla, HU-05-CA11). */
    @Query("select o.averia from OrdenTrabajo o where o.id = :ordenId")
    Optional<Averia> deOrden(@Param("ordenId") Long ordenId);

    /** Orden correctiva de cada avería (lado propietario de la relación 1:1). */
    @Query("select o from OrdenTrabajo o where o.averia.id in :averiaIds")
    List<OrdenTrabajo> ordenesDe(@Param("averiaIds") Collection<Long> averiaIds);

    @Query("""
            select a from Averia a
            where a.activo.id = :activoId and a.fechaDeteccion >= :desde and a.fechaDeteccion < :hasta
            order by a.fechaDeteccion, a.id""")
    List<Averia> deActivoEnPeriodo(@Param("activoId") Long activoId, @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta);

    @Query("""
            select a from Averia a join fetch a.activo ac join fetch ac.linea l join fetch l.planta
            where a.fechaDeteccion >= :desde and a.fechaDeteccion < :hasta
            order by a.fechaDeteccion, a.id""")
    List<Averia> enPeriodo(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    @Query("""
            select a from Averia a join fetch a.activo ac join fetch ac.linea l join fetch l.planta p
            where a.fechaDeteccion >= :desde and a.fechaDeteccion < :hasta and p.id = :plantaId
            order by a.fechaDeteccion, a.id""")
    List<Averia> enPeriodoDePlanta(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta,
            @Param("plantaId") Long plantaId);
}

package es.ua.si12.mantenimiento.ordenes.repositorio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;

/**
 * Consultas de gestión de órdenes de spec-003. Es un repositorio aparte de
 * OrdenTrabajoRepository (que amplía spec-004) para no chocar al fusionar (plan, decisión 13).
 * Solo se usa desde el módulo ordenes (principio II).
 */
public interface GestionOrdenesRepository extends Repository<OrdenTrabajo, Long> {

    /** Orden de prioridad CRITICA → BAJA para los ORDER BY. */
    String ORDEN_PRIORIDAD = """
            case o.prioridad
                when es.ua.si12.mantenimiento.comun.Prioridad.CRITICA then 0
                when es.ua.si12.mantenimiento.comun.Prioridad.ALTA then 1
                when es.ua.si12.mantenimiento.comun.Prioridad.MEDIA then 2
                else 3 end""";

    Optional<OrdenTrabajo> findById(Long id);

    OrdenTrabajo save(OrdenTrabajo orden);

    void flush();

    /** Orden con activo → línea → planta, técnico y avería ya cargados. */
    @Query("""
            select o from OrdenTrabajo o
            join fetch o.activo a join fetch a.linea l join fetch l.planta
            left join fetch o.tecnico left join fetch o.averia
            where o.id = :id""")
    Optional<OrdenTrabajo> buscarConActivo(@Param("id") Long id);

    /** Varias órdenes con sus datos de lista (resultado de la generación). */
    @Query("""
            select o from OrdenTrabajo o
            join fetch o.activo a join fetch a.linea l join fetch l.planta
            left join fetch o.tecnico
            where o.id in :ids
            order by o.id""")
    List<OrdenTrabajo> buscarVarias(@Param("ids") Collection<Long> ids);

    /** Planes que ya tienen una orden abierta (PENDIENTE o EN_CURSO). */
    @Query("select o.plan.id from OrdenTrabajo o where o.plan is not null and o.estado in :abiertas")
    List<Long> planesConOrdenAbierta(@Param("abiertas") Collection<EstadoOrden> abiertas);

    /**
     * Inserta la preventiva salvo que el plan ya tenga una orden abierta: el índice parcial
     * ux_orden_plan_abierta resuelve la concurrencia sin abortar la transacción (plan,
     * decisión 2). Devuelve el id, o vacío si otra generación se adelantó.
     */
    @Query(value = """
            insert into orden_trabajo (tipo, activo_id, plan_id, descripcion, prioridad, fecha_programada,
                duracion_estimada_horas, tecnico_id, estado, fecha_creacion, version)
            values ('PREVENTIVA', :activoId, :planId, :descripcion, :prioridad, :fecha, :duracion, :tecnicoId,
                'PENDIENTE', :creacion, 0)
            on conflict (plan_id) where estado in ('PENDIENTE', 'EN_CURSO') do nothing
            returning id""", nativeQuery = true)
    List<Long> insertarPreventivaSiNoHayAbierta(@Param("activoId") Long activoId, @Param("planId") Long planId,
            @Param("descripcion") String descripcion, @Param("prioridad") String prioridad,
            @Param("fecha") LocalDate fecha, @Param("duracion") BigDecimal duracion,
            @Param("tecnicoId") Long tecnicoId, @Param("creacion") LocalDateTime creacion);

    @Modifying
    @Query(value = """
            insert into orden_checklist (orden_id, posicion, texto, critico)
            values (:ordenId, :posicion, :texto, :critico)""", nativeQuery = true)
    int insertarPuntoChecklist(@Param("ordenId") Long ordenId, @Param("posicion") int posicion,
            @Param("texto") String texto, @Param("critico") boolean critico);

    /**
     * Carga por técnico en [desde, hasta]: EN_CURSO siempre y PENDIENTE solo si el activo no
     * está de baja (B1). Preventivas y correctivas.
     */
    @Query("""
            select new es.ua.si12.mantenimiento.ordenes.repositorio.CargaFila(
                o.tecnico.id, sum(o.duracionEstimadaHoras), count(o))
            from OrdenTrabajo o join o.activo a
            where o.tecnico is not null
              and o.fechaProgramada between :desde and :hasta
              and (o.estado = :enCurso or (o.estado = :pendiente and a.estado <> :deBaja))
            group by o.tecnico.id""")
    List<CargaFila> cargaPorTecnico(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta,
            @Param("enCurso") EstadoOrden enCurso, @Param("pendiente") EstadoOrden pendiente,
            @Param("deBaja") EstadoActivo deBaja);

    /**
     * Lista del planificador. Sin nulos en los parámetros (PostgreSQL no infiere su tipo): el
     * servicio pasa fechas centinela y banderas.
     */
    @Query(value = """
            select o from OrdenTrabajo o
            join fetch o.activo a join fetch a.linea l join fetch l.planta
            left join fetch o.tecnico t
            where o.estado in :estados
              and o.fechaProgramada between :desde and :hasta
              and (:filtrarTecnico = false or t.id = :tecnicoId)
              and (:sinTecnico = false or o.tecnico is null)
            order by o.fechaProgramada, """ + ORDEN_PRIORIDAD + ", o.id",
            countQuery = """
            select count(o) from OrdenTrabajo o left join o.tecnico t
            where o.estado in :estados
              and o.fechaProgramada between :desde and :hasta
              and (:filtrarTecnico = false or t.id = :tecnicoId)
              and (:sinTecnico = false or o.tecnico is null)""")
    Page<OrdenTrabajo> buscar(@Param("estados") Collection<EstadoOrden> estados,
            @Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta,
            @Param("filtrarTecnico") boolean filtrarTecnico, @Param("tecnicoId") Long tecnicoId,
            @Param("sinTecnico") boolean sinTecnico, Pageable pageable);

    long countByActivoIdAndEstadoIn(Long activoId, Collection<EstadoOrden> estados);

    boolean existsByActivoId(Long activoId);

    /**
     * Órdenes cerradas de un activo (histórico, spec-007), de la intervención más reciente a la más
     * antigua. Fecha de la intervención (contracts/07-historico.md): fin del registro de ejecución
     * (completadas) o fecha de cancelación; si una completada no tuviera registro (datos anómalos),
     * su fecha programada. Trae plan, avería y técnico para no hacer N+1 (analyze P1 de spec-007).
     */
    @Query(value = """
            select o from OrdenTrabajo o
            left join RegistroEjecucion r on r.orden = o
            left join fetch o.plan
            left join fetch o.averia
            left join fetch o.tecnico
            where o.activo.id = :activoId
              and o.estado in :cerradas
              and (:filtrarTipo = false or o.tipo = :tipo)
              and cast(coalesce(r.fin, o.fechaCancelacion, cast(o.fechaProgramada as LocalDateTime)) as LocalDate)
                  between :desde and :hasta
            order by coalesce(r.fin, o.fechaCancelacion, cast(o.fechaProgramada as LocalDateTime)) desc, o.id desc""",
            countQuery = """
            select count(o) from OrdenTrabajo o
            left join RegistroEjecucion r on r.orden = o
            where o.activo.id = :activoId
              and o.estado in :cerradas
              and (:filtrarTipo = false or o.tipo = :tipo)
              and cast(coalesce(r.fin, o.fechaCancelacion, cast(o.fechaProgramada as LocalDateTime)) as LocalDate)
                  between :desde and :hasta""")
    Page<OrdenTrabajo> cerradasDeActivo(@Param("activoId") Long activoId,
            @Param("cerradas") Collection<EstadoOrden> cerradas, @Param("filtrarTipo") boolean filtrarTipo,
            @Param("tipo") TipoOrden tipo, @Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta,
            Pageable pageable);
}

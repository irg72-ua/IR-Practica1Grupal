package es.ua.si12.mantenimiento.indicadores.historico.repositorio;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.ejecucion.dominio.ConsumoRepuesto;
import es.ua.si12.mantenimiento.ejecucion.dominio.RegistroEjecucion;

/**
 * Consultas de solo lectura del histórico (spec-007, plan decisión 3, B1) sobre las entidades
 * comunes. Es propio de indicadores.historico: no usa repositorios de otros módulos (principio II)
 * ni los servicios de ejecucion/averias, que son de spec-005/006.
 */
public interface HistoricoRepository extends Repository<RegistroEjecucion, Long> {

    /** Registros de ejecución de las órdenes de una página (orden_id es único). */
    @Query("select r from RegistroEjecucion r where r.orden.id in :ordenIds")
    List<RegistroEjecucion> registrosDeOrdenes(@Param("ordenIds") Collection<Long> ordenIds);

    @Query("select r from RegistroEjecucion r where r.orden.id = :ordenId")
    Optional<RegistroEjecucion> registroDeOrden(@Param("ordenId") Long ordenId);

    @Query("""
            select c from ConsumoRepuesto c join fetch c.repuesto rp
            where c.registro.id = :registroId
            order by rp.codigo asc, c.id asc""")
    List<ConsumoRepuesto> consumosDeRegistro(@Param("registroId") Long registroId);

    /**
     * Total consumido por repuesto en esas órdenes: cantidad desc. y, a igualdad, código (B2). Cada
     * fila es {Repuesto, BigDecimal}.
     */
    @Query("""
            select rp, sum(c.cantidad)
            from ConsumoRepuesto c join c.repuesto rp
            where c.registro.orden.id in :ordenIds
            group by rp
            order by sum(c.cantidad) desc, rp.codigo asc""")
    List<Object[]> totalesRepuestos(@Param("ordenIds") Collection<Long> ordenIds, Pageable pagina);

    /** Averías ABIERTAS de un activo, la más reciente primero. */
    @Query("""
            select a from Averia a join fetch a.reportadaPor
            where a.activo.id = :activoId and a.estado = es.ua.si12.mantenimiento.averias.dominio.EstadoAveria.ABIERTA
            order by a.fechaDeteccion desc, a.id desc""")
    List<Averia> averiasAbiertas(@Param("activoId") Long activoId);
}

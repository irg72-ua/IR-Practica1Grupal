package es.ua.si12.mantenimiento.ejecucion.repositorio;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.ua.si12.mantenimiento.ejecucion.dominio.ConsumoRepuesto;

/** Repositorio de ConsumoRepuesto; solo se usa desde el módulo ejecucion (principio II). */
public interface ConsumoRepuestoRepository extends JpaRepository<ConsumoRepuesto, Long> {

    /** Consumos de un registro en el orden en que se añadieron (HU-05-CA6, CA9). */
    @Query("select c from ConsumoRepuesto c join fetch c.repuesto where c.registro.id = :registroId order by c.id")
    List<ConsumoRepuesto> deRegistro(@Param("registroId") Long registroId);

    Optional<ConsumoRepuesto> findByIdAndRegistroId(Long id, Long registroId);

    /** ¿Algún consumo usa el repuesto? (UsoRepuestoVerificador, HU-01-CA17). */
    boolean existsByRepuestoId(Long repuestoId);

    /** Consumos de órdenes cerradas de un activo con fin en [desde, hasta) (HU-07-CA11). */
    @Query("""
            select c from ConsumoRepuesto c join fetch c.repuesto
            where c.registro.orden.activo.id = :activoId
              and c.registro.fin >= :desde and c.registro.fin < :hasta
            order by c.id""")
    List<ConsumoRepuesto> deActivoEnPeriodo(@Param("activoId") Long activoId,
            @Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}

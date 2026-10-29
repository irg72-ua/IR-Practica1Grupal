package es.ua.si12.mantenimiento.activos.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import es.ua.si12.mantenimiento.activos.dominio.Repuesto;

/** Repositorio de Repuesto; solo se usa desde el módulo activos (principio II). */
public interface RepuestoRepository extends JpaRepository<Repuesto, Long> {

    boolean existsByCodigo(String codigo);

    List<Repuesto> findAllByOrderByCodigoAsc();
}

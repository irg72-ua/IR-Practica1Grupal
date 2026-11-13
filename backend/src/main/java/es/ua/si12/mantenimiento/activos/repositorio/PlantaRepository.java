package es.ua.si12.mantenimiento.activos.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import es.ua.si12.mantenimiento.activos.dominio.Planta;

/** Repositorio de Planta; solo se usa desde el módulo activos (principio II). */
public interface PlantaRepository extends JpaRepository<Planta, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    List<Planta> findAllByOrderByNombreAsc();
}

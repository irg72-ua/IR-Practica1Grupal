package es.ua.si12.mantenimiento.activos.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import es.ua.si12.mantenimiento.activos.dominio.Linea;

/** Repositorio de Linea; solo se usa desde el módulo activos (principio II). */
public interface LineaRepository extends JpaRepository<Linea, Long> {

    List<Linea> findAllByOrderByNombreAsc();

    List<Linea> findByPlantaIdOrderByNombreAsc(Long plantaId);

    boolean existsByPlantaIdAndNombreIgnoreCase(Long plantaId, String nombre);

    boolean existsByPlantaIdAndNombreIgnoreCaseAndIdNot(Long plantaId, String nombre, Long id);

    boolean existsByPlantaId(Long plantaId);
}

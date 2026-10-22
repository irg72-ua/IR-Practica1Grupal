package es.ua.si12.mantenimiento.activos.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import es.ua.si12.mantenimiento.activos.dominio.Planta;

/** Repositorio de Planta; solo se usa desde el módulo activos (principio II). */
public interface PlantaRepository extends JpaRepository<Planta, Long> {
}

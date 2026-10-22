package es.ua.si12.mantenimiento.averias.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import es.ua.si12.mantenimiento.averias.dominio.Averia;

/** Repositorio de Averia; solo se usa desde el módulo averias (principio II). */
public interface AveriaRepository extends JpaRepository<Averia, Long> {
}

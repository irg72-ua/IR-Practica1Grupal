package es.ua.si12.mantenimiento.activos.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import es.ua.si12.mantenimiento.activos.dominio.Linea;

/** Repositorio de Linea; solo se usa desde el módulo activos (principio II). */
public interface LineaRepository extends JpaRepository<Linea, Long> {
}

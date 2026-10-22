package es.ua.si12.mantenimiento.activos.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import es.ua.si12.mantenimiento.activos.dominio.TipoActivo;

/** Repositorio de TipoActivo; solo se usa desde el módulo activos (principio II). */
public interface TipoActivoRepository extends JpaRepository<TipoActivo, Long> {
}

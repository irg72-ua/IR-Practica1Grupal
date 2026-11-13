package es.ua.si12.mantenimiento.averias.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import es.ua.si12.mantenimiento.averias.dominio.Aviso;

/** Repositorio de Aviso; solo se usa desde el módulo averias (principio II). */
public interface AvisoRepository extends JpaRepository<Aviso, Long> {

    /** Bandeja de avisos (HU-06-CA7): los más recientes primero. */
    List<Aviso> findAllByOrderByFechaHoraDescIdDesc();

    List<Aviso> findByLeidoFalseOrderByFechaHoraDescIdDesc();

    long countByLeidoFalse();
}

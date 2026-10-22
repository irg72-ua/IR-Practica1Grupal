package es.ua.si12.mantenimiento.planes.servicio;

import java.util.List;

import org.springframework.stereotype.Service;

import es.ua.si12.mantenimiento.planes.dominio.ChecklistItem;

/** Checklist por tipo de activo. Base común: solo la firma; la implementa spec-002. */
@Service
public class ChecklistService {

    /** Puntos vigentes del tipo, por posición (los copia spec-003 en cada orden). */
    public List<ChecklistItem> checklistVigente(Long tipoActivoId) {
        throw new UnsupportedOperationException("Pendiente de spec-002");
    }
}

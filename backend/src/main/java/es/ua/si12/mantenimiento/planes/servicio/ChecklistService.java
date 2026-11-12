package es.ua.si12.mantenimiento.planes.servicio;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.dominio.TipoActivo;
import es.ua.si12.mantenimiento.activos.servicio.CatalogoService;
import es.ua.si12.mantenimiento.comun.error.EntradaInvalidaException;
import es.ua.si12.mantenimiento.comun.error.NoEncontradoException;
import es.ua.si12.mantenimiento.planes.dominio.ChecklistItem;
import es.ua.si12.mantenimiento.planes.repositorio.ChecklistItemRepository;

/**
 * Checklist por tipo de activo (HU-02-CA7, CA8; plan §8). `checklistVigente` es público para
 * spec-003, que lo copia en cada orden; el resto lo usa el controlador del módulo.
 */
@Service
@Transactional(readOnly = true)
public class ChecklistService {

    private final ChecklistItemRepository puntos;
    private final CatalogoService catalogo;

    public ChecklistService(ChecklistItemRepository puntos, CatalogoService catalogo) {
        this.puntos = puntos;
        this.catalogo = catalogo;
    }

    /** Puntos vigentes del tipo, por posición (los copia spec-003 en cada orden). */
    public List<ChecklistItem> checklistVigente(Long tipoActivoId) {
        return puntos.findVigentes(tipoActivoId);
    }

    /** 404 si el tipo no existe. */
    public List<ChecklistItem> listar(Long tipoActivoId) {
        exigirTipo(tipoActivoId);
        return checklistVigente(tipoActivoId);
    }

    /** Se añade al final del checklist vigente. */
    @Transactional
    public ChecklistItem anadir(Long tipoActivoId, String texto, boolean critico) {
        TipoActivo tipo = exigirTipo(tipoActivoId);
        int posicion = checklistVigente(tipoActivoId).size() + 1;
        return puntos.save(new ChecklistItem(tipo, textoValido(texto), posicion, critico));
    }

    /** Cambia el punto en el sitio: las órdenes ya generadas tienen su copia (HU-02-CA8). */
    @Transactional
    public ChecklistItem modificar(Long tipoActivoId, Long puntoId, String texto, boolean critico) {
        ChecklistItem punto = exigirPunto(tipoActivoId, puntoId);
        punto.setTexto(textoValido(texto));
        punto.setCritico(critico);
        return punto;
    }

    /** Retirar = vigente a false (no se borra); los vigentes se renumeran 1…n (HU-02-CA8). */
    @Transactional
    public void retirar(Long tipoActivoId, Long puntoId) {
        ChecklistItem punto = exigirPunto(tipoActivoId, puntoId);
        punto.setVigente(false);
        renumerar(checklistVigente(tipoActivoId).stream().filter(p -> !p.getId().equals(puntoId)).toList());
    }

    /** La lista debe tener exactamente los ids vigentes del tipo; se reasigna posicion = 1…n. */
    @Transactional
    public List<ChecklistItem> reordenar(Long tipoActivoId, List<Long> ids) {
        exigirTipo(tipoActivoId);
        List<ChecklistItem> vigentes = checklistVigente(tipoActivoId);
        Map<Long, ChecklistItem> porId = vigentes.stream()
                .collect(Collectors.toMap(ChecklistItem::getId, Function.identity()));
        if (ids == null || ids.size() != vigentes.size() || new HashSet<>(ids).size() != ids.size()
                || !porId.keySet().containsAll(ids)) {
            throw new EntradaInvalidaException(
                    "La lista debe contener exactamente los puntos vigentes del tipo (faltan o sobran puntos).");
        }
        List<ChecklistItem> ordenados = ids.stream().map(porId::get).toList();
        renumerar(ordenados);
        return ordenados;
    }

    private void renumerar(List<ChecklistItem> ordenados) {
        for (int i = 0; i < ordenados.size(); i++) {
            ordenados.get(i).setPosicion(i + 1);
        }
    }

    private ChecklistItem exigirPunto(Long tipoActivoId, Long puntoId) {
        exigirTipo(tipoActivoId);
        return puntos.findById(puntoId)
                .filter(p -> p.isVigente() && p.getTipoActivo().getId().equals(tipoActivoId))
                .orElseThrow(() -> new NoEncontradoException("El punto no existe en el checklist de este tipo."));
    }

    /** Usa el servicio público de activos (no su repositorio, principio II; analyze I2). */
    private TipoActivo exigirTipo(Long tipoActivoId) {
        return catalogo.tipos().stream()
                .map(CatalogoService.TipoConUso::tipo)
                .filter(t -> t.getId().equals(tipoActivoId))
                .findFirst()
                .orElseThrow(() -> new NoEncontradoException("El tipo de activo no existe."));
    }

    private static String textoValido(String texto) {
        String limpio = texto == null ? "" : texto.trim();
        if (limpio.isEmpty() || limpio.length() > 255) {
            throw new EntradaInvalidaException("Hay campos con errores; revíselos e inténtelo de nuevo.",
                    Map.of("texto", limpio.isEmpty() ? "Es obligatorio" : "Como máximo 255 caracteres"));
        }
        return limpio;
    }
}

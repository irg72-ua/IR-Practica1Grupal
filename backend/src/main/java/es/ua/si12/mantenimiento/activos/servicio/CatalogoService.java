package es.ua.si12.mantenimiento.activos.servicio;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.Repuesto;
import es.ua.si12.mantenimiento.activos.dominio.TipoActivo;
import es.ua.si12.mantenimiento.activos.repositorio.ActivoRepository;
import es.ua.si12.mantenimiento.activos.repositorio.RepuestoRepository;
import es.ua.si12.mantenimiento.activos.repositorio.TipoActivoRepository;
import es.ua.si12.mantenimiento.comun.error.ConflictoEstadoException;
import es.ua.si12.mantenimiento.comun.error.EntradaInvalidaException;
import es.ua.si12.mantenimiento.comun.error.NoEncontradoException;

/**
 * Catálogos de tipos de activo y de repuestos, y vínculos repuesto–activo (spec-001,
 * escenarios 3 y 4). Solo la usa el propio módulo.
 */
@Service
@Transactional(readOnly = true)
public class CatalogoService {

    /** Tipo con el número de activos que lo usan (HU-01-CA8). */
    public record TipoConUso(TipoActivo tipo, long numActivos) {
    }

    /** Resultado de eliminar un repuesto (HU-01-CA18). */
    public record BorradoRepuesto(long activosAfectados, List<String> avisos) {
    }

    private final TipoActivoRepository tipos;
    private final RepuestoRepository repuestos;
    private final ActivoRepository activos;
    private final JerarquiaService jerarquia;
    private final List<UsoRepuestoVerificador> verificadoresConsumo;

    public CatalogoService(TipoActivoRepository tipos, RepuestoRepository repuestos, ActivoRepository activos,
            JerarquiaService jerarquia, List<UsoRepuestoVerificador> verificadoresConsumo) {
        this.tipos = tipos;
        this.repuestos = repuestos;
        this.activos = activos;
        this.jerarquia = jerarquia;
        this.verificadoresConsumo = verificadoresConsumo;
    }

    // ---------- Tipos de activo ----------

    public List<TipoConUso> tipos() {
        Map<Long, Long> usos = new HashMap<>();
        for (Object[] fila : activos.contarPorTipo()) {
            usos.put((Long) fila[0], (Long) fila[1]);
        }
        return tipos.findAllByOrderByNombreAsc().stream()
                .map(t -> new TipoConUso(t, usos.getOrDefault(t.getId(), 0L)))
                .toList();
    }

    /** HU-01-CA8: nombre único sin distinguir mayúsculas ni espacios (clarify Q5). */
    @Transactional
    public TipoConUso crearTipo(String nombre) {
        String limpio = nombreTipo(nombre);
        if (tipos.existsByNombreIgnoreCase(limpio)) {
            throw new ConflictoEstadoException("Ya existe un tipo de activo llamado «" + limpio + "».");
        }
        return new TipoConUso(tipos.save(new TipoActivo(limpio)), 0);
    }

    @Transactional
    public TipoConUso renombrarTipo(Long id, String nombre) {
        TipoActivo tipo = tipo(id);
        String limpio = nombreTipo(nombre);
        if (tipos.existsByNombreIgnoreCaseAndIdNot(limpio, id)) {
            throw new ConflictoEstadoException("Ya existe un tipo de activo llamado «" + limpio + "».");
        }
        tipo.setNombre(limpio);
        return new TipoConUso(tipo, activos.countByTipoId(id));
    }

    /**
     * HU-01-CA9: no se borra un tipo en uso. Si no tiene activos pero sí checklist (spec-002), la
     * clave ajena lo impide y se traduce a 409 (caso límite de la spec).
     */
    @Transactional
    public void borrarTipo(Long id) {
        tipo(id);
        long enUso = activos.countByTipoId(id);
        if (enUso > 0) {
            throw new ConflictoEstadoException("No se puede eliminar el tipo: lo usan " + enUso + " activo(s).");
        }
        try {
            tipos.borrar(id);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoEstadoException(
                    "No se puede eliminar el tipo: tiene un checklist asociado.");
        }
    }

    // ---------- Repuestos ----------

    public List<Repuesto> repuestos() {
        return repuestos.findAllByOrderByCodigoAsc();
    }

    /** HU-01-CA11: código normalizado y único. */
    @Transactional
    public Repuesto crearRepuesto(String codigo, String nombre, String unidadMedida) {
        String codigoLimpio = Normalizacion.codigo(codigo);
        Map<String, String> faltan = new LinkedHashMap<>();
        if (codigoLimpio == null) {
            faltan.put("codigo", "Es obligatorio");
        }
        validarRepuesto(Normalizacion.nombre(nombre), Normalizacion.nombre(unidadMedida), faltan);
        if (repuestos.existsByCodigo(codigoLimpio)) {
            throw new ConflictoEstadoException("Ya existe un repuesto con el código «" + codigoLimpio + "».");
        }
        return repuestos.save(new Repuesto(codigoLimpio, Normalizacion.nombre(nombre),
                Normalizacion.nombre(unidadMedida)));
    }

    @Transactional
    public Repuesto editarRepuesto(Long id, String nombre, String unidadMedida) {
        Repuesto repuesto = repuesto(id);
        validarRepuesto(Normalizacion.nombre(nombre), Normalizacion.nombre(unidadMedida), new LinkedHashMap<>());
        repuesto.setNombre(Normalizacion.nombre(nombre));
        repuesto.setUnidadMedida(Normalizacion.nombre(unidadMedida));
        return repuesto;
    }

    /**
     * HU-01-CA17/CA18 (clarify Q4): solo sin consumos; sus vínculos con activos se eliminan con él
     * y se avisa de a cuántos activos afectaba.
     */
    @Transactional
    public BorradoRepuesto borrarRepuesto(Long id) {
        Repuesto repuesto = repuesto(id);
        if (verificadoresConsumo.stream().anyMatch(v -> v.tieneConsumos(id))) {
            throw new ConflictoEstadoException(
                    "No se puede eliminar el repuesto: tiene consumos registrados en órdenes.");
        }
        List<Activo> vinculados = activos.findByRepuesto(id);
        vinculados.forEach(a -> a.getRepuestos().remove(repuesto));
        repuestos.delete(repuesto);
        List<String> avisos = vinculados.isEmpty() ? List.of()
                : List.of("Se ha quitado el repuesto de " + vinculados.size() + " activo(s).");
        return new BorradoRepuesto(vinculados.size(), avisos);
    }

    // ---------- Vínculos repuesto–activo ----------

    /** HU-01-CA10: idempotente (el conjunto y la clave compuesta impiden duplicados). */
    @Transactional
    public void vincular(Long activoId, Long repuestoId) {
        Activo activo = jerarquia.detalle(activoId);
        jerarquia.exigirModificable(activo);
        activo.getRepuestos().add(repuesto(repuestoId));
    }

    /** HU-01-CA12: los consumos ya registrados se conservan (apuntan al repuesto, no al vínculo). */
    @Transactional
    public void desvincular(Long activoId, Long repuestoId) {
        Activo activo = jerarquia.detalle(activoId);
        jerarquia.exigirModificable(activo);
        Repuesto repuesto = repuesto(repuestoId);
        activo.getRepuestos().remove(repuesto);
    }

    private static String nombreTipo(String nombre) {
        String limpio = Normalizacion.nombre(nombre);
        if (limpio == null) {
            throw new EntradaInvalidaException("El tipo de activo no se ha guardado: falta el nombre.",
                    Map.of("nombre", "Es obligatorio"));
        }
        return limpio;
    }

    private static void validarRepuesto(String nombre, String unidadMedida, Map<String, String> faltan) {
        if (nombre == null) {
            faltan.put("nombre", "Es obligatorio");
        }
        if (unidadMedida == null) {
            faltan.put("unidadMedida", "Es obligatoria");
        }
        if (!faltan.isEmpty()) {
            throw new EntradaInvalidaException("El repuesto no se ha guardado: faltan campos obligatorios.", faltan);
        }
    }

    private TipoActivo tipo(Long id) {
        return tipos.findById(id).orElseThrow(() -> new NoEncontradoException("El tipo de activo no existe."));
    }

    private Repuesto repuesto(Long id) {
        return repuestos.findById(id).orElseThrow(() -> new NoEncontradoException("El repuesto no existe."));
    }
}

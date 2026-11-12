package es.ua.si12.mantenimiento.activos.servicio;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.activos.dominio.Linea;
import es.ua.si12.mantenimiento.activos.dominio.Planta;
import es.ua.si12.mantenimiento.activos.dominio.TipoActivo;
import es.ua.si12.mantenimiento.activos.repositorio.ActivoRepository;
import es.ua.si12.mantenimiento.activos.repositorio.LineaRepository;
import es.ua.si12.mantenimiento.activos.repositorio.PlantaRepository;
import es.ua.si12.mantenimiento.activos.repositorio.TipoActivoRepository;
import es.ua.si12.mantenimiento.comun.error.ConflictoEstadoException;
import es.ua.si12.mantenimiento.comun.error.EntradaInvalidaException;
import es.ua.si12.mantenimiento.comun.error.NoEncontradoException;

/**
 * Jerarquía planta › línea › activo (spec-001, escenarios 1 y 2). Solo la usa el propio módulo;
 * los demás módulos pasan por {@link ActivosService}.
 */
@Service
@Transactional(readOnly = true)
public class JerarquiaService {

    /** Resultado de retirar un activo (HU-01-CA6/CA7). */
    public record Retirada(boolean borrado, List<String> avisos) {
    }

    /** Datos de alta o edición de un activo, ya validados por el controlador. */
    public record DatosActivo(String codigo, String nombre, Long tipoId, Long lineaId, String ubicacion) {
    }

    private final PlantaRepository plantas;
    private final LineaRepository lineas;
    private final ActivoRepository activos;
    private final TipoActivoRepository tipos;
    private final List<UsoActivoVerificador> verificadoresUso;
    private final List<OrdenesAbiertasDeActivo> ordenesAbiertas;
    private final List<PlanesActivosDeActivo> planesActivos;
    private final Clock reloj;

    public JerarquiaService(PlantaRepository plantas, LineaRepository lineas, ActivoRepository activos,
            TipoActivoRepository tipos, List<UsoActivoVerificador> verificadoresUso,
            List<OrdenesAbiertasDeActivo> ordenesAbiertas, List<PlanesActivosDeActivo> planesActivos,
            Clock reloj) {
        this.plantas = plantas;
        this.lineas = lineas;
        this.activos = activos;
        this.tipos = tipos;
        this.verificadoresUso = verificadoresUso;
        this.ordenesAbiertas = ordenesAbiertas;
        this.planesActivos = planesActivos;
        this.reloj = reloj;
    }

    // ---------- Plantas ----------

    public List<Planta> plantas() {
        return plantas.findAllByOrderByNombreAsc();
    }

    @Transactional
    public Planta crearPlanta(String nombre) {
        String limpio = obligatorio("nombre", Normalizacion.nombre(nombre), "La planta");
        if (plantas.existsByNombreIgnoreCase(limpio)) {
            throw new ConflictoEstadoException("Ya existe una planta con el nombre «" + limpio + "».");
        }
        return plantas.save(new Planta(limpio));
    }

    @Transactional
    public Planta renombrarPlanta(Long id, String nombre) {
        Planta planta = planta(id);
        String limpio = obligatorio("nombre", Normalizacion.nombre(nombre), "La planta");
        if (plantas.existsByNombreIgnoreCaseAndIdNot(limpio, id)) {
            throw new ConflictoEstadoException("Ya existe una planta con el nombre «" + limpio + "».");
        }
        planta.setNombre(limpio);
        return planta;
    }

    /** HU-01-CA5: no se borra una planta con líneas. */
    @Transactional
    public void borrarPlanta(Long id) {
        Planta planta = planta(id);
        if (lineas.existsByPlantaId(id)) {
            throw new ConflictoEstadoException(
                    "La planta tiene líneas: elimínelas antes de borrar la planta.");
        }
        plantas.delete(planta);
    }

    // ---------- Líneas ----------

    public List<Linea> lineas(Long plantaId) {
        return plantaId == null ? lineas.findAllByOrderByNombreAsc() : lineas.findByPlantaIdOrderByNombreAsc(plantaId);
    }

    @Transactional
    public Linea crearLinea(Long plantaId, String nombre) {
        String limpio = obligatorio("nombre", Normalizacion.nombre(nombre), "La línea");
        Planta planta = planta(plantaId);
        if (lineas.existsByPlantaIdAndNombreIgnoreCase(plantaId, limpio)) {
            throw new ConflictoEstadoException("La planta ya tiene una línea llamada «" + limpio + "».");
        }
        return lineas.save(new Linea(planta, limpio));
    }

    @Transactional
    public Linea renombrarLinea(Long id, String nombre) {
        Linea linea = linea(id);
        String limpio = obligatorio("nombre", Normalizacion.nombre(nombre), "La línea");
        if (lineas.existsByPlantaIdAndNombreIgnoreCaseAndIdNot(linea.getPlanta().getId(), limpio, id)) {
            throw new ConflictoEstadoException("La planta ya tiene una línea llamada «" + limpio + "».");
        }
        linea.setNombre(limpio);
        return linea;
    }

    /** HU-01-CA5: no se borra una línea con activos (de cualquier estado). */
    @Transactional
    public void borrarLinea(Long id) {
        Linea linea = linea(id);
        if (activos.existsByLineaId(id)) {
            throw new ConflictoEstadoException(
                    "La línea tiene activos: retírelos o muévalos a otra línea antes de borrarla.");
        }
        lineas.delete(linea);
    }

    // ---------- Activos ----------

    /** Árbol completo en una consulta (HU-01-CA1, SC-003): plantas › líneas › activos. */
    public Map<Planta, Map<Linea, List<Activo>>> arbol() {
        Map<Planta, Map<Linea, List<Activo>>> arbol = new LinkedHashMap<>();
        for (Planta planta : plantas.findAllByOrderByNombreAsc()) {
            arbol.put(planta, new LinkedHashMap<>());
        }
        for (Linea linea : lineas.findAllByOrderByNombreAsc()) {
            arbol.computeIfAbsent(linea.getPlanta(), p -> new LinkedHashMap<>()).put(linea, new ArrayList<>());
        }
        for (Activo activo : activos.findAllConJerarquia()) {
            arbol.computeIfAbsent(activo.getLinea().getPlanta(), p -> new LinkedHashMap<>())
                    .computeIfAbsent(activo.getLinea(), l -> new ArrayList<>())
                    .add(activo);
        }
        return arbol;
    }

    /** Búsqueda por código o nombre (sin distinguir mayúsculas), línea y planta; la usan 006 y 007. */
    public List<Activo> buscar(String texto, Long plantaId, Long lineaId, boolean incluirBaja) {
        String patron = Normalizacion.nombre(texto) == null ? null : texto.strip().toLowerCase(Locale.ROOT);
        return activos.findAllConJerarquia().stream()
                .filter(a -> incluirBaja || a.getEstado() != EstadoActivo.DE_BAJA)
                .filter(a -> lineaId == null || a.getLinea().getId().equals(lineaId))
                .filter(a -> plantaId == null || a.getLinea().getPlanta().getId().equals(plantaId))
                .filter(a -> patron == null || a.getCodigo().toLowerCase(Locale.ROOT).contains(patron)
                        || a.getNombre().toLowerCase(Locale.ROOT).contains(patron))
                .toList();
    }

    /** Activo con tipo, línea, planta y repuestos cargados (se convierten a DTO fuera de la transacción). */
    public Activo detalle(Long id) {
        Activo activo = activos.findDetalle(id)
                .orElseThrow(() -> new NoEncontradoException("El activo no existe."));
        Hibernate.initialize(activo.getLinea().getPlanta());
        Hibernate.initialize(activo.getTipo());
        Hibernate.initialize(activo.getRepuestos());
        return activo;
    }

    /** HU-01-CA1–CA3: alta con código normalizado y único; estado OPERATIVO. */
    @Transactional
    public Activo crearActivo(DatosActivo datos) {
        String codigo = Normalizacion.codigo(datos.codigo());
        String nombre = Normalizacion.nombre(datos.nombre());
        String ubicacion = Normalizacion.nombre(datos.ubicacion());
        Map<String, String> faltan = new LinkedHashMap<>();
        if (codigo == null) {
            faltan.put("codigo", "Es obligatorio");
        }
        validarComunes(nombre, datos.tipoId(), datos.lineaId(), ubicacion, faltan);
        if (!faltan.isEmpty()) {
            throw new EntradaInvalidaException("El activo no se ha guardado: faltan campos obligatorios.", faltan);
        }
        if (activos.existsByCodigo(codigo)) {
            throw new ConflictoEstadoException("Ya existe un activo con el código «" + codigo + "».");
        }
        Activo activo = new Activo(codigo, nombre, tipo(datos.tipoId()), linea(datos.lineaId()), ubicacion,
                LocalDateTime.now(reloj));
        Long id = activos.save(activo).getId();
        return detalle(id);
    }

    /**
     * HU-01-CA4 y CA15: edición (incluido el traslado de línea); un activo de baja es de solo
     * lectura. Si cambia el tipo y tiene planes activos, avisa sin bloquear (clarify Q3).
     */
    @Transactional
    public ConAvisos<Activo> editarActivo(Long id, DatosActivo datos) {
        Activo activo = detalle(id);
        exigirModificable(activo);
        String nombre = Normalizacion.nombre(datos.nombre());
        String ubicacion = Normalizacion.nombre(datos.ubicacion());
        Map<String, String> faltan = new LinkedHashMap<>();
        validarComunes(nombre, datos.tipoId(), datos.lineaId(), ubicacion, faltan);
        if (!faltan.isEmpty()) {
            throw new EntradaInvalidaException("El activo no se ha guardado: faltan campos obligatorios.", faltan);
        }
        List<String> avisos = new ArrayList<>();
        if (!activo.getTipo().getId().equals(datos.tipoId())) {
            long planes = planesActivos.stream().mapToLong(p -> p.contar(id)).sum();
            if (planes > 0) {
                avisos.add("El activo tiene " + planes + " plan(es) preventivo(s) activo(s): las próximas "
                        + "órdenes usarán el checklist del tipo nuevo.");
            }
            activo.setTipo(tipo(datos.tipoId()));
        }
        activo.setNombre(nombre);
        Linea linea = linea(datos.lineaId());
        Hibernate.initialize(linea.getPlanta());
        activo.setLinea(linea);
        activo.setUbicacion(ubicacion);
        return new ConAvisos<>(activo, avisos);
    }

    /**
     * HU-01-CA6/CA7 (clarify Q1): con datos asociados (o lecturas de contador) se da de baja y se
     * avisa de las órdenes abiertas; sin ellos se borra.
     */
    @Transactional
    public Retirada retirar(Long id) {
        Activo activo = detalle(id);
        if (activo.getEstado() == EstadoActivo.DE_BAJA) {
            throw new ConflictoEstadoException("El activo ya está dado de baja.");
        }
        boolean conDatos = !activo.getLecturas().isEmpty()
                || verificadoresUso.stream().anyMatch(v -> v.tieneDatosAsociados(id));
        if (!conDatos) {
            activo.getRepuestos().clear();
            activos.delete(activo);
            return new Retirada(true, List.of());
        }
        activo.setEstado(EstadoActivo.DE_BAJA);
        activo.setFechaBaja(LocalDateTime.now(reloj));
        List<String> avisos = new ArrayList<>();
        long abiertas = ordenesAbiertas.stream().mapToLong(o -> o.contar(id)).sum();
        if (abiertas > 0) {
            avisos.add("El activo queda dado de baja con " + abiertas
                    + " orden(es) abierta(s), que siguen su curso hasta cerrarse.");
        }
        return new Retirada(false, avisos);
    }

    /** HU-01-CA16 (clarify Q2): DE_BAJA → OPERATIVO, conservando el historial. */
    @Transactional
    public Activo reactivar(Long id) {
        Activo activo = detalle(id);
        if (activo.getEstado() != EstadoActivo.DE_BAJA) {
            throw new ConflictoEstadoException("Solo se puede reactivar un activo dado de baja.");
        }
        activo.setEstado(EstadoActivo.OPERATIVO);
        activo.setFechaBaja(null);
        return activo;
    }

    /** HU-01-CA15: un activo de baja no se modifica ni cambia sus repuestos. */
    void exigirModificable(Activo activo) {
        if (activo.getEstado() == EstadoActivo.DE_BAJA) {
            throw new ConflictoEstadoException(
                    "El activo está dado de baja: reactívelo antes de modificarlo.");
        }
    }

    private void validarComunes(String nombre, Long tipoId, Long lineaId, String ubicacion,
            Map<String, String> faltan) {
        if (nombre == null) {
            faltan.put("nombre", "Es obligatorio");
        }
        if (tipoId == null) {
            faltan.put("tipoId", "Es obligatorio");
        }
        if (lineaId == null) {
            faltan.put("lineaId", "Es obligatoria");
        }
        if (ubicacion == null) {
            faltan.put("ubicacion", "Es obligatoria");
        }
    }

    private static String obligatorio(String campo, String valor, String que) {
        if (valor == null) {
            throw new EntradaInvalidaException(que + " no se ha guardado: falta el nombre.",
                    Map.of(campo, "Es obligatorio"));
        }
        return valor;
    }

    private Planta planta(Long id) {
        return plantas.findById(id).orElseThrow(() -> new NoEncontradoException("La planta no existe."));
    }

    private Linea linea(Long id) {
        return lineas.findById(id).orElseThrow(() -> new NoEncontradoException("La línea no existe."));
    }

    private TipoActivo tipo(Long id) {
        return tipos.findById(id).orElseThrow(() -> new NoEncontradoException("El tipo de activo no existe."));
    }
}

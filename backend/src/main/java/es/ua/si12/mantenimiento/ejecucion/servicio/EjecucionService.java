package es.ua.si12.mantenimiento.ejecucion.servicio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.dominio.Repuesto;
import es.ua.si12.mantenimiento.activos.servicio.ActivosService;
import es.ua.si12.mantenimiento.activos.servicio.LecturasContadorService;
import es.ua.si12.mantenimiento.averias.servicio.AveriasService;
import es.ua.si12.mantenimiento.comun.error.AccesoDenegadoException;
import es.ua.si12.mantenimiento.comun.error.ConfirmacionRequeridaException;
import es.ua.si12.mantenimiento.comun.error.ConflictoEstadoException;
import es.ua.si12.mantenimiento.comun.error.EntradaInvalidaException;
import es.ua.si12.mantenimiento.comun.error.NoEncontradoException;
import es.ua.si12.mantenimiento.ejecucion.dominio.ConsumoRepuesto;
import es.ua.si12.mantenimiento.ejecucion.dominio.RegistroEjecucion;
import es.ua.si12.mantenimiento.ejecucion.dominio.ResultadoChecklist;
import es.ua.si12.mantenimiento.ejecucion.dominio.ResultadoPunto;
import es.ua.si12.mantenimiento.ejecucion.repositorio.ConsumoRepuestoRepository;
import es.ua.si12.mantenimiento.ejecucion.repositorio.RegistroEjecucionRepository;
import es.ua.si12.mantenimiento.ejecucion.web.ConsumoDto;
import es.ua.si12.mantenimiento.ejecucion.web.EjecucionDto;
import es.ua.si12.mantenimiento.ejecucion.web.EjecucionEntradas.CierreEntrada;
import es.ua.si12.mantenimiento.ejecucion.web.EjecucionEntradas.ConsumoEntrada;
import es.ua.si12.mantenimiento.ejecucion.web.EjecucionEntradas.PuntoEntrada;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.dominio.PuntoChecklistOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;
import es.ua.si12.mantenimiento.ordenes.servicio.OrdenesService;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.planes.dominio.TipoPeriodicidad;
import es.ua.si12.mantenimiento.planes.servicio.PlanesService;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import es.ua.si12.mantenimiento.usuarios.servicio.UsuariosService;

/**
 * Ejecución de órdenes (spec-005, contracts/05-ejecucion.md): iniciar, marcar el checklist,
 * registrar consumos y cerrar. Las transiciones de la orden van SOLO por {@link OrdenesService}
 * (principio II); el cierre es una única transacción con sus efectos en plan, lectura y avería.
 */
@Service
@Transactional(readOnly = true)
public class EjecucionService {

    /** Caso límite de la spec / clarify Q3: más del triple del estimado pide confirmación. */
    private static final BigDecimal FACTOR_EXCESO = new BigDecimal("3");

    private final RegistroEjecucionRepository registros;
    private final ConsumoRepuestoRepository consumos;
    private final OrdenesService ordenes;
    private final UsuariosService usuarios;
    private final ActivosService activos;
    private final PlanesService planes;
    private final LecturasContadorService lecturas;
    private final AveriasService averias;
    private final Clock reloj;

    public EjecucionService(RegistroEjecucionRepository registros, ConsumoRepuestoRepository consumos,
            OrdenesService ordenes, UsuariosService usuarios, ActivosService activos, PlanesService planes,
            LecturasContadorService lecturas, AveriasService averias, Clock reloj) {
        this.registros = registros;
        this.consumos = consumos;
        this.ordenes = ordenes;
        this.usuarios = usuarios;
        this.activos = activos;
        this.planes = planes;
        this.lecturas = lecturas;
        this.averias = averias;
        this.reloj = reloj;
    }

    // ---------------------------------------------------------------- servicios públicos (otros módulos)

    /** Registro de ejecución de una orden (detalle de intervención, spec-007). */
    public Optional<RegistroEjecucion> registroDeOrden(Long ordenId) {
        return registros.findByOrdenId(ordenId);
    }

    /** Consumos de órdenes cerradas de un activo con fin en [desde, hasta] (top 3 repuestos, HU-07-CA11). */
    public List<ConsumoRepuesto> consumosDeActivo(Long activoId, LocalDate desde, LocalDate hasta) {
        return consumos.deActivoEnPeriodo(activoId, desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay());
    }

    // ---------------------------------------------------------------- contracts/05 (técnico)

    /** `GET /api/ejecuciones/{ordenId}`: 403 si la orden es de otro técnico, 404 si no se ha iniciado. */
    public EjecucionDto consultar(Long ordenId) {
        ordenPropia(ordenId);
        return dto(registroIniciado(ordenId));
    }

    /** HU-05-CA1: PENDIENTE → EN_CURSO con la hora de inicio; 409 en cualquier otro estado (CA13). */
    @Transactional
    public EjecucionDto iniciar(Long ordenId) {
        OrdenTrabajo orden = ordenPropia(ordenId);
        if (cerrada(orden)) {
            throw ordenCerrada();
        }
        if (orden.getEstado() != EstadoOrden.PENDIENTE || registros.findByOrdenId(ordenId).isPresent()) {
            throw new ConflictoEstadoException("La orden ya está en curso.");
        }
        ordenes.marcarEnCurso(ordenId); // primero la transición: 409 si el activo está de baja (B4)
        Usuario tecnico = usuarios.usuarioActual();
        RegistroEjecucion registro = registros.save(
                new RegistroEjecucion(orden, tecnico, tecnico.getNombreCompleto(), LocalDateTime.now(reloj)));
        return dto(registro);
    }

    /** HU-05-CA4 / FR-002: HECHO, o NO_APLICA con observación y nunca en un punto crítico. */
    @Transactional
    public EjecucionDto marcarPunto(Long ordenId, int posicion, PuntoEntrada entrada) {
        RegistroEjecucion registro = registroEnCurso(ordenId);
        PuntoChecklistOrden punto = punto(registro.getOrden(), posicion);
        String observacion = normalizar(entrada.observacion());
        if (entrada.resultado() == ResultadoChecklist.NO_APLICA) {
            if (punto.isCritico()) {
                throw new EntradaInvalidaException("Un punto crítico no puede marcarse como «no aplica».",
                        Map.of("resultado", "Los puntos críticos solo pueden quedar como «hecho»."));
            }
            if (observacion == null) {
                throw new EntradaInvalidaException("Explique por qué el punto no aplica.",
                        Map.of("observacion", "La observación es obligatoria si el punto no aplica."));
            }
        }
        registro.getResultados().removeIf(marca -> marca.getPosicion() == posicion);
        registro.getResultados().add(new ResultadoPunto(posicion, entrada.resultado(), observacion));
        return dto(registro);
    }

    /** Desmarcar un punto mientras la orden está EN_CURSO (clarify Q4). */
    @Transactional
    public void desmarcarPunto(Long ordenId, int posicion) {
        RegistroEjecucion registro = registroEnCurso(ordenId);
        punto(registro.getOrden(), posicion);
        registro.getResultados().removeIf(marca -> marca.getPosicion() == posicion);
    }

    /** HU-05-CA6/CA8: solo repuestos vinculados al activo; la cantidad > 0 se valida en la entrada (CA7). */
    @Transactional
    public ConsumoDto registrarConsumo(Long ordenId, ConsumoEntrada entrada) {
        RegistroEjecucion registro = registroEnCurso(ordenId);
        Repuesto repuesto = activos.repuestosDe(registro.getOrden().getActivo().getId()).stream()
                .filter(vinculado -> vinculado.getId().equals(entrada.repuestoId()))
                .findFirst()
                .orElseThrow(() -> new EntradaInvalidaException("El repuesto no está vinculado al activo de la orden.",
                        Map.of("repuestoId", "Elija uno de los repuestos del activo; si usó otro, indíquelo en "
                                + "las observaciones.")));
        return ConsumoDto.de(consumos.save(new ConsumoRepuesto(registro, repuesto, entrada.cantidad())));
    }

    /** HU-05-CA9: quitar un consumo antes de cerrar; 404 si no es de esta orden. */
    @Transactional
    public void eliminarConsumo(Long ordenId, Long consumoId) {
        RegistroEjecucion registro = registroEnCurso(ordenId);
        ConsumoRepuesto consumo = consumos.findByIdAndRegistroId(consumoId, registro.getId())
                .orElseThrow(() -> new NoEncontradoException("El consumo no existe en esta orden."));
        consumos.delete(consumo);
    }

    /**
     * Cierre atómico (clarify Q2): valida estado (CA14, CA13), tiempo (CA5), checklist (CA3) y
     * exceso de tiempo (Q3); guarda fin, tiempo y observaciones (CA2), completa la orden y aplica
     * los efectos: plan y lectura en preventivas (CA10), avería en correctivas (CA11).
     */
    @Transactional
    public EjecucionDto cerrar(Long ordenId, CierreEntrada entrada) {
        OrdenTrabajo orden = ordenPropia(ordenId);
        if (cerrada(orden)) {
            throw ordenCerrada();
        }
        if (orden.getEstado() == EstadoOrden.PENDIENTE) {
            throw new ConflictoEstadoException("La orden no se ha iniciado; iníciela antes de cerrarla.");
        }
        RegistroEjecucion registro = registroIniciado(ordenId);
        Integer minutos = entrada.minutosEmpleados();
        if (minutos == null || minutos <= 0) {
            throw new EntradaInvalidaException("Indique el tiempo empleado.",
                    Map.of("minutosEmpleados", "El tiempo empleado debe ser un número de minutos mayor que 0."));
        }
        exigirChecklistCompleto(registro);
        BigDecimal lecturaHoras = lecturaDelCierre(orden, entrada.lecturaHoras());
        if (excedeEstimado(orden, minutos) && !Boolean.TRUE.equals(entrada.confirmarExceso())) {
            throw new ConfirmacionRequeridaException("El tiempo empleado (" + minutos
                    + " min) supera el triple de la duración estimada. ¿Desea cerrar la orden igualmente?");
        }

        LocalDateTime fin = LocalDateTime.now(reloj);
        registro.setFin(fin);
        registro.setMinutosEmpleados(minutos);
        registro.setObservaciones(normalizar(entrada.observaciones()));
        ordenes.marcarCompletada(ordenId);

        if (orden.getTipo() == TipoOrden.PREVENTIVA && orden.getPlan() != null) {
            if (lecturaHoras != null) {
                lecturas.registrar(orden.getActivo().getId(), lecturaHoras, registro.getTecnico());
            }
            planes.registrarEjecucion(orden.getPlan().getId(), fin.toLocalDate(), lecturaHoras);
        } else if (orden.getTipo() == TipoOrden.CORRECTIVA && orden.getAveria() != null) {
            averias.resolverPorOrden(ordenId, fin);
        }
        return dto(registro);
    }

    // ---------------------------------------------------------------- reglas internas

    /** HU-05-CA12: la orden debe existir (404) y estar asignada al técnico actual (403). */
    private OrdenTrabajo ordenPropia(Long ordenId) {
        OrdenTrabajo orden = ordenes.obtener(ordenId);
        Usuario actual = usuarios.usuarioActual();
        if (orden.getTecnico() == null || !orden.getTecnico().getId().equals(actual.getId())) {
            throw new AccesoDenegadoException("La orden no está asignada al técnico actual.");
        }
        return orden;
    }

    private RegistroEjecucion registroIniciado(Long ordenId) {
        return registros.findByOrdenId(ordenId)
                .orElseThrow(() -> new NoEncontradoException("La orden todavía no se ha iniciado."));
    }

    /** Checklist y consumos solo se modifican con la orden EN_CURSO (409 si no; CA13, CA14). */
    private RegistroEjecucion registroEnCurso(Long ordenId) {
        OrdenTrabajo orden = ordenPropia(ordenId);
        if (cerrada(orden)) {
            throw ordenCerrada();
        }
        if (orden.getEstado() != EstadoOrden.EN_CURSO) {
            throw new ConflictoEstadoException("La orden no se ha iniciado; iníciela antes.");
        }
        return registroIniciado(ordenId);
    }

    private static PuntoChecklistOrden punto(OrdenTrabajo orden, int posicion) {
        return orden.getChecklist().stream()
                .filter(punto -> punto.getPosicion() == posicion)
                .findFirst()
                .orElseThrow(() -> new NoEncontradoException("La orden no tiene el punto " + posicion + "."));
    }

    /** HU-05-CA3 / FR-004: todos los puntos marcados y los críticos como HECHO; `campos` dice cuáles faltan. */
    private static void exigirChecklistCompleto(RegistroEjecucion registro) {
        Map<Integer, ResultadoChecklist> marcas = new LinkedHashMap<>();
        registro.getResultados().forEach(marca -> marcas.put(marca.getPosicion(), marca.getResultado()));
        Map<String, String> pendientes = new LinkedHashMap<>();
        for (PuntoChecklistOrden punto : registro.getOrden().getChecklist()) {
            ResultadoChecklist marca = marcas.get(punto.getPosicion());
            if (punto.isCritico() && marca != ResultadoChecklist.HECHO) {
                pendientes.put("puntos[" + punto.getPosicion() + "]",
                        "Punto crítico sin hacer: " + punto.getTexto());
            } else if (marca == null) {
                pendientes.put("puntos[" + punto.getPosicion() + "]", "Punto sin marcar: " + punto.getTexto());
            }
        }
        if (!pendientes.isEmpty()) {
            boolean faltanCriticos = pendientes.values().stream().anyMatch(m -> m.startsWith("Punto crítico"));
            throw new EntradaInvalidaException(faltanCriticos
                    ? "No se puede cerrar: hay puntos críticos sin hacer."
                    : "No se puede cerrar: hay puntos del checklist sin marcar.", pendientes);
        }
    }

    /** Clarify Q1: lectura opcional, solo en preventivas de planes por horas. */
    private static BigDecimal lecturaDelCierre(OrdenTrabajo orden, BigDecimal lecturaHoras) {
        if (lecturaHoras == null) {
            return null;
        }
        PlanPreventivo plan = orden.getPlan();
        if (orden.getTipo() != TipoOrden.PREVENTIVA || plan == null
                || plan.getTipoPeriodicidad() != TipoPeriodicidad.HORAS) {
            throw new EntradaInvalidaException("La lectura del contador solo se registra en preventivas por horas.",
                    Map.of("lecturaHoras", "Esta orden no viene de un plan por horas."));
        }
        return lecturaHoras;
    }

    private static boolean excedeEstimado(OrdenTrabajo orden, int minutos) {
        BigDecimal estimadoMinutos = orden.getDuracionEstimadaHoras().multiply(new BigDecimal("60"));
        return BigDecimal.valueOf(minutos).compareTo(estimadoMinutos.multiply(FACTOR_EXCESO)
                .setScale(0, RoundingMode.HALF_UP)) > 0;
    }

    private static boolean cerrada(OrdenTrabajo orden) {
        return orden.getEstado() == EstadoOrden.COMPLETADA || orden.getEstado() == EstadoOrden.CANCELADA;
    }

    private static ConflictoEstadoException ordenCerrada() {
        return new ConflictoEstadoException("La orden está cerrada y no se puede modificar.");
    }

    private static String normalizar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    private EjecucionDto dto(RegistroEjecucion registro) {
        return EjecucionDto.de(registro, registro.getId() == null ? List.of() : consumos.deRegistro(registro.getId()));
    }
}

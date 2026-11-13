package es.ua.si12.mantenimiento.averias.servicio;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.activos.servicio.ActivosService;
import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.averias.dominio.Aviso;
import es.ua.si12.mantenimiento.averias.dominio.EstadoAveria;
import es.ua.si12.mantenimiento.averias.repositorio.AveriaRepository;
import es.ua.si12.mantenimiento.averias.repositorio.AvisoRepository;
import es.ua.si12.mantenimiento.averias.web.AveriasDtos.AveriaDto;
import es.ua.si12.mantenimiento.averias.web.AveriasDtos.AvisoDto;
import es.ua.si12.mantenimiento.averias.web.AveriasDtos.ReporteDto;
import es.ua.si12.mantenimiento.averias.web.AveriasDtos.ReporteEntrada;
import es.ua.si12.mantenimiento.comun.Gravedad;
import es.ua.si12.mantenimiento.comun.error.AccesoDenegadoException;
import es.ua.si12.mantenimiento.comun.error.EntradaInvalidaException;
import es.ua.si12.mantenimiento.comun.error.NoEncontradoException;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.servicio.OrdenesService;
import es.ua.si12.mantenimiento.usuarios.dominio.Rol;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import es.ua.si12.mantenimiento.usuarios.servicio.UsuariosService;

/**
 * Averías y avisos urgentes (spec-006, contracts/06-averias.md) y servicios públicos del módulo
 * (servicios-entre-modulos.md). El estado del activo cambia solo vía {@link ActivosService} y la
 * orden correctiva la crea {@link OrdenesService} (principio II), en la misma transacción.
 */
@Service
@Transactional(readOnly = true)
public class AveriasService {

    static final String YA_ABIERTA = "El activo ya tenía otra avería abierta; se registra igualmente.";

    private final AveriaRepository averias;
    private final AvisoRepository avisos;
    private final ActivosService activos;
    private final OrdenesService ordenes;
    private final UsuariosService usuarios;
    private final Clock reloj;

    public AveriasService(AveriaRepository averias, AvisoRepository avisos, ActivosService activos,
            OrdenesService ordenes, UsuariosService usuarios, Clock reloj) {
        this.averias = averias;
        this.avisos = avisos;
        this.activos = activos;
        this.ordenes = ordenes;
        this.usuarios = usuarios;
        this.reloj = reloj;
    }

    // ---------------------------------------------------------------- contracts/06 — averías

    /**
     * HU-06-CA1–CA6, CA9: avería ABIERTA, activo EN_AVERIA, orden correctiva para cualquier
     * gravedad (prioridad = gravedad) y aviso urgente solo si es CRITICA. Si el activo ya tenía
     * otra avería abierta, se registra igual y se avisa (clarify Q4).
     */
    @Transactional
    public ReporteDto reportar(ReporteEntrada entrada) {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        LocalDateTime deteccion = entrada.fechaDeteccion() != null ? entrada.fechaDeteccion() : ahora;
        if (deteccion.isAfter(ahora)) {
            throw new EntradaInvalidaException("La fecha de detección no puede ser futura.",
                    Map.of("fechaDeteccion", "Indique una fecha y hora que no sea posterior a la actual."));
        }
        Activo activo = activos.exigirNoDeBaja(entrada.activoId()); // 409 si está de baja (CA5)
        List<String> avisosRespuesta = new ArrayList<>();
        if (averias.existsByActivoIdAndEstado(activo.getId(), EstadoAveria.ABIERTA)) {
            avisosRespuesta.add(YA_ABIERTA);
        }

        Averia averia = averias.save(new Averia(activo, usuarios.usuarioActual(), entrada.descripcion().strip(),
                entrada.gravedad(), deteccion, ahora));
        if (activo.getEstado() == EstadoActivo.OPERATIVO) {
            activos.cambiarEstado(activo.getId(), EstadoActivo.EN_AVERIA);
        }
        OrdenTrabajo orden = ordenes.crearCorrectiva(averia);
        if (averia.getGravedad() == Gravedad.CRITICA) {
            avisos.save(new Aviso(averia, ahora));
        }
        return ReporteDto.de(AveriaDto.de(averia, orden), avisosRespuesta);
    }

    /** HU-06-CA10: las averías reportadas por el usuario actual, la más reciente primero. */
    public List<AveriaDto> mias() {
        return dtos(averias.findByReportadaPorIdOrderByFechaDeteccionDescIdDesc(usuarios.usuarioActual().getId()));
    }

    /** Detalle: el técnico solo ve las suyas (403); el planificador, cualquiera; 404 si no existe. */
    public AveriaDto obtener(Long id) {
        Averia averia = averias.findById(id).orElseThrow(() -> new NoEncontradoException("La avería no existe."));
        Usuario actual = usuarios.usuarioActual();
        if (actual.getRol() != Rol.PLANIFICADOR && !averia.getReportadaPor().getId().equals(actual.getId())) {
            throw new AccesoDenegadoException("La avería no la ha reportado usted.");
        }
        return dtos(List.of(averia)).get(0);
    }

    // ---------------------------------------------------------------- contracts/06 — avisos

    /** HU-06-CA7: avisos urgentes, los más recientes primero. */
    public List<AvisoDto> avisos(boolean soloNoLeidos) {
        List<Aviso> lista = soloNoLeidos ? avisos.findByLeidoFalseOrderByFechaHoraDescIdDesc()
                : avisos.findAllByOrderByFechaHoraDescIdDesc();
        Map<Long, OrdenTrabajo> ordenesPorAveria = ordenesPorAveria(lista.stream().map(Aviso::getAveria).toList());
        return lista.stream()
                .map(aviso -> AvisoDto.de(aviso, ordenesPorAveria.get(aviso.getAveria().getId())))
                .toList();
    }

    public long totalNoLeidos() {
        return avisos.countByLeidoFalse();
    }

    /** HU-06-CA8 / clarify Q5: idempotente; el estado de lectura es común a todos los planificadores. */
    @Transactional
    public AvisoDto marcarLeido(Long avisoId) {
        Aviso aviso = avisos.findById(avisoId).orElseThrow(() -> new NoEncontradoException("El aviso no existe."));
        if (!aviso.isLeido()) {
            aviso.setLeido(true);
            aviso.setLeidoPor(usuarios.usuarioActual());
            aviso.setFechaLectura(LocalDateTime.now(reloj));
        }
        return AvisoDto.de(aviso, ordenesPorAveria(List.of(aviso.getAveria())).get(aviso.getAveria().getId()));
    }

    // ---------------------------------------------------------------- servicios públicos (otros módulos)

    /** RESUELTA con fecha de fin y activo a OPERATIVO si no quedan abiertas (spec-005, HU-05-CA11). */
    @Transactional
    public void resolverPorOrden(Long ordenId, LocalDateTime fin) {
        averias.deOrden(ordenId).ifPresent(averia -> {
            if (averia.getEstado() == EstadoAveria.RESUELTA) {
                return;
            }
            averia.setEstado(EstadoAveria.RESUELTA);
            averia.setFechaResolucion(fin);
            averias.flush();
            Long activoId = averia.getActivo().getId();
            if (!averias.existsByActivoIdAndEstado(activoId, EstadoAveria.ABIERTA)) {
                activos.cambiarEstado(activoId, EstadoActivo.OPERATIVO); // no toca un activo DE_BAJA
            }
        });
    }

    /** Averías abiertas de un activo, la más antigua primero. */
    public List<Averia> abiertasDeActivo(Long activoId) {
        return averias.findByActivoIdAndEstadoOrderByFechaDeteccionAscIdAsc(activoId, EstadoAveria.ABIERTA);
    }

    /** Averías de un activo detectadas en [desde, hasta] (días completos). */
    public List<Averia> deActivoEnPeriodo(Long activoId, LocalDate desde, LocalDate hasta) {
        return averias.deActivoEnPeriodo(activoId, desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay());
    }

    /** Averías detectadas en [desde, hasta], opcionalmente de una planta (MTBF/MTTR, spec-008). */
    public List<Averia> averiasEnPeriodo(LocalDate desde, LocalDate hasta, Long plantaId) {
        LocalDateTime inicio = desde.atStartOfDay();
        LocalDateTime fin = hasta.plusDays(1).atStartOfDay();
        return plantaId == null ? averias.enPeriodo(inicio, fin) : averias.enPeriodoDePlanta(inicio, fin, plantaId);
    }

    // ---------------------------------------------------------------- utilidades

    private List<AveriaDto> dtos(List<Averia> lista) {
        Map<Long, OrdenTrabajo> ordenesPorAveria = ordenesPorAveria(lista);
        return lista.stream().map(averia -> AveriaDto.de(averia, ordenesPorAveria.get(averia.getId()))).toList();
    }

    private Map<Long, OrdenTrabajo> ordenesPorAveria(List<Averia> lista) {
        if (lista.isEmpty()) {
            return Map.of();
        }
        return averias.ordenesDe(lista.stream().map(Averia::getId).toList()).stream()
                .collect(Collectors.toMap(orden -> orden.getAveria().getId(), Function.identity()));
    }
}

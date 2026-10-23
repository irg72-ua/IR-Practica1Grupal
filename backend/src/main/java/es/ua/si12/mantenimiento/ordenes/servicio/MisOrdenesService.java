package es.ua.si12.mantenimiento.ordenes.servicio;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.servicio.ActivosService;
import es.ua.si12.mantenimiento.comun.PaginaDto;
import es.ua.si12.mantenimiento.comun.error.AccesoDenegadoException;
import es.ua.si12.mantenimiento.comun.error.EntradaInvalidaException;
import es.ua.si12.mantenimiento.comun.error.NoEncontradoException;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.repositorio.OrdenTrabajoRepository;
import es.ua.si12.mantenimiento.ordenes.web.OrdenDetalle;
import es.ua.si12.mantenimiento.ordenes.web.OrdenResumen;
import es.ua.si12.mantenimiento.usuarios.servicio.UsuariosService;

/**
 * Consulta de «mis órdenes» del técnico autenticado (HU-04): solo lectura (FR-001…FR-007).
 * La marca de retrasada se calcula aquí con el {@link Clock} de la base común, nunca se persiste.
 */
@Service
@Transactional(readOnly = true)
public class MisOrdenesService {

    /** Estados visibles en la lista y en el detalle (FR-001/FR-006). */
    private static final List<EstadoOrden> ABIERTAS = List.of(EstadoOrden.PENDIENTE, EstadoOrden.EN_CURSO);
    private static final Set<String> FILTROS = Set.of("TODAS", "HOY", "SEMANA");
    private static final int TAMANO_MAXIMO = 100;
    /** Centinelas de «sin límite» (la consulta no admite nulos: PostgreSQL no infiere su tipo). */
    private static final LocalDate SIN_LIMITE_INFERIOR = LocalDate.of(1900, 1, 1);
    private static final LocalDate SIN_LIMITE_SUPERIOR = LocalDate.of(3000, 1, 1);

    private final OrdenTrabajoRepository ordenes;
    private final ActivosService activos;
    private final UsuariosService usuarios;
    private final Clock reloj;

    public MisOrdenesService(OrdenTrabajoRepository ordenes, ActivosService activos, UsuariosService usuarios,
            Clock reloj) {
        this.ordenes = ordenes;
        this.activos = activos;
        this.usuarios = usuarios;
        this.reloj = reloj;
    }

    /** Página de órdenes abiertas del técnico: filtro Todas / Hoy / Semana (FR-005). */
    public PaginaDto<OrdenResumen> lista(String filtro, int pagina, int tamano) {
        if (!FILTROS.contains(filtro)) {
            throw new EntradaInvalidaException("Filtro no válido: use TODAS, HOY o SEMANA.",
                    Map.of("filtro", "Debe ser TODAS, HOY o SEMANA"));
        }
        if (pagina < 0) {
            throw new EntradaInvalidaException("Página no válida.", Map.of("pagina", "Debe ser 0 o mayor"));
        }
        if (tamano < 1 || tamano > TAMANO_MAXIMO) {
            throw new EntradaInvalidaException("Tamaño de página no válido.",
                    Map.of("tamano", "Debe estar entre 1 y 100"));
        }

        LocalDate hoy = LocalDate.now(reloj);
        LocalDate desde = SIN_LIMITE_INFERIOR;
        LocalDate hasta = SIN_LIMITE_SUPERIOR;
        switch (filtro) {
            // «Hoy»: lo de hoy y las retrasadas de cualquier semana (fechaProgramada <= hoy).
            case "HOY" -> hasta = hoy;
            // «Esta semana»: lunes–domingo de la semana en curso; excluye retrasadas previas.
            case "SEMANA" -> {
                LocalDate lunes = hoy.with(DayOfWeek.MONDAY);
                desde = lunes;
                hasta = lunes.plusDays(6);
            }
            default -> {
            }
        }

        Long tecnicoId = usuarios.usuarioActual().getId();
        Page<OrdenTrabajo> resultado = ordenes.buscarAbiertasDeTecnico(tecnicoId, ABIERTAS, desde, hasta,
                PageRequest.of(pagina, tamano));
        return PaginaDto.de(resultado, orden -> OrdenResumen.de(orden, retrasada(orden, hoy)));
    }

    /**
     * Detalle de una orden abierta del propio técnico (FR-006): de otro técnico → 403; cerrada
     * o inexistente → 404.
     */
    public OrdenDetalle detalle(Long id) {
        OrdenTrabajo orden = ordenes.buscarParaDetalle(id)
                .orElseThrow(() -> new NoEncontradoException("La orden no existe."));

        Long actualId = usuarios.usuarioActual().getId();
        if (orden.getTecnico() == null) {
            throw new NoEncontradoException("La orden no existe.");
        }
        if (!orden.getTecnico().getId().equals(actualId)) {
            throw new AccesoDenegadoException("La orden no está asignada al técnico actual.");
        }
        if (!ABIERTAS.contains(orden.getEstado())) {
            throw new NoEncontradoException("La orden ya está cerrada.");
        }

        List<OrdenDetalle.RepuestoDto> repuestos = repuestosDelActivo(orden.getActivo().getId());
        return OrdenDetalle.de(orden, retrasada(orden, LocalDate.now(reloj)), repuestos);
    }

    /**
     * Repuestos del activo para el detalle. D4: mientras spec-001 no implemente
     * {@code ActivosService.repuestosDe} (hoy lanza {@link UnsupportedOperationException}), el
     * detalle se sirve con la lista vacía en vez de fallar; al entrar 001 en {@code main} se
     * rellena solo.
     */
    private List<OrdenDetalle.RepuestoDto> repuestosDelActivo(Long activoId) {
        try {
            return activos.repuestosDe(activoId).stream()
                    .map(repuesto -> new OrdenDetalle.RepuestoDto(repuesto.getId(), repuesto.getCodigo(),
                            repuesto.getNombre(), repuesto.getUnidadMedida()))
                    .toList();
        } catch (UnsupportedOperationException pendienteSpec001) {
            return List.of();
        }
    }

    /** FR-004: abierta con fecha programada anterior a hoy. */
    private boolean retrasada(OrdenTrabajo orden, LocalDate hoy) {
        return orden.getFechaProgramada().isBefore(hoy);
    }
}

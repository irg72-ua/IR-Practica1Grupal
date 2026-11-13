package es.ua.si12.mantenimiento.ordenes.servicio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.ua.si12.mantenimiento.activos.dominio.EstadoActivo;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.repositorio.CargaFila;
import es.ua.si12.mantenimiento.ordenes.repositorio.GestionOrdenesRepository;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;
import es.ua.si12.mantenimiento.usuarios.servicio.UsuariosService;

/**
 * Carga semanal de cada técnico activo (spec-003; HU-03-CA6; plan, decisión 4; B1). Semana de
 * lunes a domingo; las PENDIENTE de activos de baja no cuentan.
 */
@Service
@Transactional(readOnly = true)
public class CargaService {

    private final GestionOrdenesRepository ordenes;
    private final UsuariosService usuarios;

    public CargaService(GestionOrdenesRepository ordenes, UsuariosService usuarios) {
        this.ordenes = ordenes;
        this.usuarios = usuarios;
    }

    /** Carga de un técnico en una semana. `ocupacion` es el cociente exacto (escala 4). */
    public record CargaTecnico(Usuario tecnico, BigDecimal horasProgramadas, BigDecimal capacidad,
            BigDecimal ocupacion, int porcentaje, long numOrdenes) {
    }

    /** Todos los técnicos activos de la semana de `fecha`, también los que no tienen carga. */
    public List<CargaTecnico> cargaSemana(LocalDate fecha) {
        Map<Long, CargaFila> filas = filas(AsignacionTecnicos.lunesDe(fecha));
        return usuarios.tecnicosActivos().stream().map(t -> carga(t, filas.get(t.getId()))).toList();
    }

    /** Filas de carga (por técnico) de la semana que empieza en `lunes`. */
    List<CargaFila> filasSemana(LocalDate lunes) {
        return ordenes.cargaPorTecnico(lunes, lunes.plusDays(6), EstadoOrden.EN_CURSO, EstadoOrden.PENDIENTE,
                EstadoActivo.DE_BAJA);
    }

    /** Carga de un técnico concreto en la semana de `fecha` (para el aviso del reajuste). */
    CargaTecnico cargaDe(Usuario tecnico, LocalDate fecha) {
        return carga(tecnico, filas(AsignacionTecnicos.lunesDe(fecha)).get(tecnico.getId()));
    }

    private Map<Long, CargaFila> filas(LocalDate lunes) {
        return filasSemana(lunes).stream().collect(Collectors.toMap(CargaFila::tecnicoId, Function.identity()));
    }

    private static CargaTecnico carga(Usuario tecnico, CargaFila fila) {
        BigDecimal horas = fila == null ? BigDecimal.ZERO : fila.horas();
        long numero = fila == null ? 0 : fila.numOrdenes();
        BigDecimal ocupacion = AsignacionTecnicos.ocupacion(horas, tecnico.getCapacidadSemanalHoras());
        return new CargaTecnico(tecnico, horas, tecnico.getCapacidadSemanalHoras(), ocupacion,
                AsignacionTecnicos.porcentaje(ocupacion), numero);
    }
}

package es.ua.si12.mantenimiento.ordenes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import es.ua.si12.mantenimiento.activos.dominio.Activo;
import es.ua.si12.mantenimiento.averias.dominio.Averia;
import es.ua.si12.mantenimiento.averias.repositorio.AveriaRepository;
import es.ua.si12.mantenimiento.comun.Gravedad;
import es.ua.si12.mantenimiento.comun.Prioridad;
import es.ua.si12.mantenimiento.comun.error.ConflictoEstadoException;
import es.ua.si12.mantenimiento.comun.error.NoEncontradoException;
import es.ua.si12.mantenimiento.ejecucion.dominio.RegistroEjecucion;
import es.ua.si12.mantenimiento.ejecucion.repositorio.RegistroEjecucionRepository;
import es.ua.si12.mantenimiento.ordenes.dominio.EstadoOrden;
import es.ua.si12.mantenimiento.ordenes.dominio.OrdenTrabajo;
import es.ua.si12.mantenimiento.ordenes.dominio.TipoOrden;
import es.ua.si12.mantenimiento.ordenes.servicio.OrdenesAbiertasActivoOrdenes;
import es.ua.si12.mantenimiento.ordenes.servicio.OrdenesService;
import es.ua.si12.mantenimiento.ordenes.servicio.VerificadorUsoActivoOrdenes;
import es.ua.si12.mantenimiento.planes.dominio.PlanPreventivo;
import es.ua.si12.mantenimiento.usuarios.dominio.Rol;
import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;

/** Servicios públicos de ordenes que usan spec-005, spec-006, spec-007 y spec-001 (plan, decisión 11). */
class ServiciosPublicosOrdenesTest extends PruebaOrdenes {

    @Autowired
    private OrdenesService servicio;
    @Autowired
    private OrdenesAbiertasActivoOrdenes abiertas;
    @Autowired
    private VerificadorUsoActivoOrdenes verificador;
    @Autowired
    private AveriaRepository averias;
    @Autowired
    private RegistroEjecucionRepository registros;

    @Test
    @DisplayName("HU-06-CA2: crearCorrectiva crea una correctiva pendiente, sin técnico, para hoy, de 2 h y con prioridad = gravedad")
    void hu06_ca2_crearCorrectiva() {
        Activo activo = activo("SP-01", "0");
        Usuario reporta = crearUsuario("t_reporta", "Reporta", Rol.TECNICO);
        Averia averia = averias.saveAndFlush(new Averia(activo, reporta, "Fuga de aceite", Gravedad.CRITICA,
                RelojFijoPruebas.AHORA, RelojFijoPruebas.AHORA));

        OrdenTrabajo orden = servicio.crearCorrectiva(averia);

        assertThat(orden.getId()).isNotNull();
        assertThat(orden.getTipo()).isEqualTo(TipoOrden.CORRECTIVA);
        assertThat(orden.getEstado()).isEqualTo(EstadoOrden.PENDIENTE);
        assertThat(orden.getPrioridad()).isEqualTo(Prioridad.CRITICA);
        assertThat(orden.getTecnico()).isNull();
        assertThat(orden.getFechaProgramada()).isEqualTo(HOY);
        assertThat(orden.getDuracionEstimadaHoras()).isEqualByComparingTo("2");
        assertThat(orden.getAveria().getId()).isEqualTo(averia.getId());
        assertThat(orden.getChecklist()).isEmpty();
    }

    @Test
    @DisplayName("obtener: 404 si la orden no existe")
    void obtenerInexistente() {
        assertThatThrownBy(() -> servicio.obtener(999_999L)).isInstanceOf(NoEncontradoException.class);
    }

    @Test
    @DisplayName("HU-05-CA1: marcarEnCurso pasa una pendiente a en curso y da 409 si no está pendiente")
    void hu05_ca1_marcarEnCurso() {
        PlanPreventivo plan = planTiempo(activo("SP-02", "0"), HOY);
        OrdenTrabajo orden = orden(plan, EstadoOrden.PENDIENTE, HOY, "2", null);

        servicio.marcarEnCurso(orden.getId());
        assertThat(ordenesRepo.findById(orden.getId()).orElseThrow().getEstado()).isEqualTo(EstadoOrden.EN_CURSO);
        assertThatThrownBy(() -> servicio.marcarEnCurso(orden.getId())).isInstanceOf(ConflictoEstadoException.class);
    }

    @Test
    @DisplayName("HU-03-CA22 (B4): marcarEnCurso da 409 si el activo de la orden está de baja")
    void hu03_ca22_noIniciarConActivoDeBaja() {
        Activo activo = activo("SP-03", "0");
        OrdenTrabajo orden = orden(planTiempo(activo, HOY), EstadoOrden.PENDIENTE, HOY, "2", null);
        darDeBaja(activo);

        assertThatThrownBy(() -> servicio.marcarEnCurso(orden.getId()))
                .isInstanceOf(ConflictoEstadoException.class)
                .hasMessageContaining("baja");
    }

    @Test
    @DisplayName("HU-05-CA2: marcarCompletada cierra una en curso y da 409 si no está en curso")
    void hu05_ca2_marcarCompletada() {
        PlanPreventivo plan = planTiempo(activo("SP-04", "0"), HOY);
        OrdenTrabajo pendiente = orden(plan, EstadoOrden.PENDIENTE, HOY, "2", null);
        assertThatThrownBy(() -> servicio.marcarCompletada(pendiente.getId())).isInstanceOf(ConflictoEstadoException.class);

        servicio.marcarEnCurso(pendiente.getId());
        servicio.marcarCompletada(pendiente.getId());
        assertThat(ordenesRepo.findById(pendiente.getId()).orElseThrow().getEstado()).isEqualTo(EstadoOrden.COMPLETADA);
    }

    @Test
    @DisplayName("cerradasDeActivo devuelve solo completadas y canceladas, filtradas por tipo y fechas")
    void cerradasDeActivo() {
        Activo activo = activo("SP-05", "0");
        PlanPreventivo plan = inactivo(planTiempo(activo, HOY));
        orden(plan, EstadoOrden.COMPLETADA, HOY.minusDays(30), "2", null);
        orden(plan, EstadoOrden.CANCELADA, HOY.minusDays(10), "2", null);
        orden(plan, EstadoOrden.PENDIENTE, HOY, "2", null);

        var todas = servicio.cerradasDeActivo(activo.getId(), null, null, null, PageRequest.of(0, 10));
        assertThat(todas.getContent()).extracting(OrdenTrabajo::getEstado)
                .containsExactly(EstadoOrden.CANCELADA, EstadoOrden.COMPLETADA);
        assertThat(servicio.cerradasDeActivo(activo.getId(), TipoOrden.CORRECTIVA, null, null, PageRequest.of(0, 10)))
                .isEmpty();
        assertThat(servicio.cerradasDeActivo(activo.getId(), TipoOrden.PREVENTIVA, HOY.minusDays(15), HOY,
                PageRequest.of(0, 10)).getContent()).hasSize(1);
    }

    @Test
    @DisplayName("HU-07-CA1/CA9: cerradasDeActivo ordena y filtra por la fecha de la intervención (fin del registro o cancelación)")
    void hu07_cerradasPorFechaDeIntervencion() {
        Activo activo = activo("SP-09", "0");
        PlanPreventivo plan = inactivo(planTiempo(activo, HOY));
        Usuario tecnico = tecnico("t_sp09", "Técnico SP-09", "40");
        // Programada hace 30 días, pero ejecutada hace 5: es la intervención más reciente.
        OrdenTrabajo completada = orden(plan, EstadoOrden.COMPLETADA, HOY.minusDays(30), "2", tecnico);
        RegistroEjecucion registro = new RegistroEjecucion(completada, tecnico, tecnico.getNombreCompleto(),
                HOY.minusDays(5).atTime(8, 0));
        registro.setFin(HOY.minusDays(5).atTime(10, 0));
        registro.setMinutosEmpleados(120);
        registros.saveAndFlush(registro);
        OrdenTrabajo cancelada = orden(plan, EstadoOrden.CANCELADA, HOY, "2", null);
        cancelada.setFechaCancelacion(HOY.minusDays(10).atTime(9, 0));
        ordenesRepo.saveAndFlush(cancelada);

        assertThat(servicio.cerradasDeActivo(activo.getId(), null, null, null, PageRequest.of(0, 10)).getContent())
                .extracting(OrdenTrabajo::getId).containsExactly(completada.getId(), cancelada.getId());
        assertThat(servicio.cerradasDeActivo(activo.getId(), null, HOY.minusDays(5), HOY.minusDays(5),
                PageRequest.of(0, 10)).getContent()).extracting(OrdenTrabajo::getId).containsExactly(completada.getId());
        assertThat(servicio.cerradasDeActivo(activo.getId(), null, HOY.minusDays(30), HOY.minusDays(30),
                PageRequest.of(0, 10)).getContent()).isEmpty();
    }

    @Test
    @DisplayName("HU-01-CA6: el conteo de órdenes abiertas de un activo es real (pendientes y en curso)")
    void hu01_ca6_contarAbiertas() {
        Activo activo = activo("SP-06", "0");
        PlanPreventivo plan = inactivo(planTiempo(activo, HOY));
        orden(plan, EstadoOrden.PENDIENTE, HOY, "2", null);
        orden(plan, EstadoOrden.COMPLETADA, HOY.minusDays(5), "2", null);
        assertThat(abiertas.contar(activo.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("HU-01-CA7: el verificador de ordenes es real: false sin órdenes y true con una cancelada")
    void hu01_ca7_verificador() {
        Activo sinOrdenes = activo("SP-07", "0");
        Activo conOrden = activo("SP-08", "0");
        orden(inactivo(planTiempo(conOrden, HOY)), EstadoOrden.CANCELADA, HOY, "2", null);

        assertThat(verificador.tieneDatosAsociados(sinOrdenes.getId())).isFalse();
        assertThat(verificador.tieneDatosAsociados(conOrden.getId())).isTrue();
        assertThat(new BigDecimal("2")).isEqualByComparingTo("2.00");
    }
}

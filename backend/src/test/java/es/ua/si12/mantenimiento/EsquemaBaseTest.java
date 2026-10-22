package es.ua.si12.mantenimiento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import es.ua.si12.mantenimiento.soporte.PruebaIntegracion;

class EsquemaBaseTest extends PruebaIntegracion {

    private static final List<String> TABLAS = List.of(
            "usuario", "planta", "linea", "tipo_activo", "repuesto", "activo", "activo_repuesto",
            "activo_lectura_contador", "checklist_item", "plan_preventivo", "averia", "aviso",
            "orden_trabajo", "orden_checklist", "registro_ejecucion", "ejecucion_resultado_punto",
            "consumo_repuesto");

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("Q13: existen las 17 tablas del modelo común")
    void q13_existenLas17Tablas() {
        List<String> existentes = jdbc.queryForList(
                "select table_name from information_schema.tables where table_schema = 'public'", String.class);
        assertThat(existentes).containsAll(TABLAS);
    }

    @Test
    @DisplayName("R11: una segunda orden PENDIENTE del mismo plan viola ux_orden_plan_abierta")
    void r11_segundaOrdenAbiertaDelMismoPlanSeRechaza() {
        long planId = crearPlan();
        insertarOrden(planId, "PENDIENTE");
        assertThatThrownBy(() -> insertarOrden(planId, "PENDIENTE"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ux_orden_plan_abierta");
    }

    @Test
    @DisplayName("R11: una orden COMPLETADA del mismo plan sí se admite junto a una abierta")
    void r11_ordenCompletadaDelMismoPlanSeAdmite() {
        long planId = crearPlan();
        insertarOrden(planId, "PENDIENTE");
        insertarOrden(planId, "COMPLETADA");
        Integer ordenes = jdbc.queryForObject(
                "select count(*) from orden_trabajo where plan_id = ?", Integer.class, planId);
        assertThat(ordenes).isEqualTo(2);
    }

    // Inserta por SQL lo mínimo para tener un plan: planta, línea, tipo, activo y plan por tiempo.
    private long crearPlan() {
        long plantaId = insertar("insert into planta (nombre) values ('Planta prueba') returning id");
        long lineaId = insertar("insert into linea (planta_id, nombre) values (" + plantaId + ", 'Línea prueba') returning id");
        long tipoId = insertar("insert into tipo_activo (nombre) values ('Tipo prueba') returning id");
        long activoId = insertar("insert into activo (codigo, nombre, tipo_id, linea_id, ubicacion, estado, fecha_alta) "
                + "values ('PRB-01', 'Activo prueba', " + tipoId + ", " + lineaId + ", 'Nave prueba', 'OPERATIVO', now()) returning id");
        return insertar("insert into plan_preventivo (activo_id, descripcion, tipo_periodicidad, intervalo, fecha_inicio, "
                + "duracion_estimada_horas, prioridad, estado) values (" + activoId
                + ", 'Plan prueba', 'TIEMPO', 30, current_date, 2, 'MEDIA', 'ACTIVO') returning id");
    }

    private void insertarOrden(long planId, String estado) {
        jdbc.update("insert into orden_trabajo (tipo, activo_id, plan_id, descripcion, prioridad, fecha_programada, "
                + "duracion_estimada_horas, estado, fecha_creacion) "
                + "select 'PREVENTIVA', activo_id, id, 'Orden prueba', 'MEDIA', current_date, 2, ?, now() "
                + "from plan_preventivo where id = ?", estado, planId);
    }

    private long insertar(String sql) {
        return jdbc.queryForObject(sql, Long.class);
    }
}

package es.ua.si12.mantenimiento.ordenes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.scheduling.annotation.Scheduled;

import es.ua.si12.mantenimiento.ordenes.servicio.GeneracionOrdenesService;
import es.ua.si12.mantenimiento.ordenes.servicio.GeneracionOrdenesService.ResultadoGeneracion;
import es.ua.si12.mantenimiento.ordenes.servicio.GeneracionProgramada;

/** Generación diaria programada (spec-003, FR-001; R8; plan, decisión 8). Sin base de datos. */
class GeneracionProgramadaTest {

    private final GeneracionOrdenesService generacion = mock(GeneracionOrdenesService.class);

    private ApplicationContextRunner contexto() {
        return new ApplicationContextRunner()
                .withBean(GeneracionOrdenesService.class, () -> generacion)
                .withUserConfiguration(GeneracionProgramada.class);
    }

    @Test
    @DisplayName("HU-03-CA1 (FR-001): con app.generacion.automatica=true existe la generación diaria a las 06:00 y llama a generar()")
    void hu03_ca1_generacionDiariaActiva() throws Exception {
        when(generacion.generar()).thenReturn(new ResultadoGeneracion(List.of(), 0, 0, List.of()));

        contexto().withPropertyValues("app.generacion.automatica=true").run(ctx -> {
            assertThat(ctx).hasSingleBean(GeneracionProgramada.class);
            ctx.getBean(GeneracionProgramada.class).generarDiariamente();
        });

        verify(generacion).generar();
        Method metodo = GeneracionProgramada.class.getMethod("generarDiariamente");
        Scheduled programacion = metodo.getAnnotation(Scheduled.class);
        assertThat(programacion.cron()).isEqualTo("0 0 6 * * *");
        assertThat(programacion.zone()).isEqualTo("Europe/Madrid");
    }

    @Test
    @DisplayName("HU-03-CA1 (FR-001): con la propiedad a false o sin ella no hay generación programada")
    void hu03_ca1_generacionDiariaInactiva() {
        contexto().withPropertyValues("app.generacion.automatica=false")
                .run(ctx -> assertThat(ctx).doesNotHaveBean(GeneracionProgramada.class));
        contexto().run(ctx -> assertThat(ctx).doesNotHaveBean(GeneracionProgramada.class));
    }
}

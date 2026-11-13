package es.ua.si12.mantenimiento.ordenes.servicio;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Generación diaria a las 06:00 (spec-003, FR-001; research R8; plan, decisión 8). Solo existe con
 * app.generacion.automatica=true (contenedor backend); en las pruebas está a false. Lleva aquí
 * @EnableScheduling para no tocar la clase principal ni la configuración común.
 */
@Component
@EnableScheduling
@ConditionalOnProperty(name = "app.generacion.automatica", havingValue = "true")
public class GeneracionProgramada {

    private static final Logger LOG = LoggerFactory.getLogger(GeneracionProgramada.class);

    private final GeneracionOrdenesService generacion;

    public GeneracionProgramada(GeneracionOrdenesService generacion) {
        this.generacion = generacion;
    }

    @Scheduled(cron = "0 0 6 * * *", zone = "Europe/Madrid")
    public void generarDiariamente() {
        GeneracionOrdenesService.ResultadoGeneracion resultado = generacion.generar();
        LOG.info("Generación diaria: {} órdenes creadas, {} planes ya con orden, {} avisos.",
                resultado.ordenesCreadas().size(), resultado.planesConOrdenAbierta(), resultado.avisos().size());
    }
}

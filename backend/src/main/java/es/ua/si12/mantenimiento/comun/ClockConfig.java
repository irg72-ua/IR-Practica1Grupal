package es.ua.si12.mantenimiento.comun;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Reloj único de la aplicación (research R7). Todos los servicios que necesiten «hoy» o «ahora»
 * lo inyectan, para que las pruebas puedan sustituirlo por un reloj fijo.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock reloj(@Value("${app.zona-horaria:Europe/Madrid}") String zona) {
        return Clock.system(ZoneId.of(zona));
    }
}

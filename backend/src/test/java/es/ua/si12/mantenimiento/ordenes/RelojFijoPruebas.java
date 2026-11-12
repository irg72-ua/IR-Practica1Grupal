package es.ua.si12.mantenimiento.ordenes;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Reloj fijo de las pruebas de spec-003 (plan, decisión 9; research R7): hoy es el miércoles
 * 2026-11-11 (semana del lunes 09 al domingo 15; hoy + 7 = 2026-11-18). Es una clase de primer
 * nivel que se importa con @Import: anidada en la clase base no se detectaría (analyze I3).
 * Otro nombre de bean y @Primary evitan sobrescribir el reloj común.
 */
@TestConfiguration(proxyBeanMethods = false)
public class RelojFijoPruebas {

    public static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    public static final LocalDate HOY = LocalDate.of(2026, 11, 11);
    public static final LocalDateTime AHORA = HOY.atTime(8, 0);

    @Bean
    @Primary
    Clock relojFijo() {
        return Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);
    }
}

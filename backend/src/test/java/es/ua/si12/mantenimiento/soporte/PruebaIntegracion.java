package es.ua.si12.mantenimiento.soporte;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Base de las pruebas de integración: contexto completo contra el PostgreSQL de db-test
 * (docker compose --profile test). Cada prueba se revierte al terminar (@Transactional) y crea
 * sus propios datos; los datos de ejemplo no se cargan (research R6).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public abstract class PruebaIntegracion {

    @Autowired
    protected MockMvc mockMvc;
}

package es.ua.si12.mantenimiento;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;

import es.ua.si12.mantenimiento.soporte.PruebaIntegracion;

class ArranqueContextoTest extends PruebaIntegracion {

    @Autowired
    private ApplicationContext contexto;

    @Test
    @DisplayName("Q13: el contexto arranca contra db-test con el esquema validado")
    void q13_contextoArrancaConEsquemaValidado() {
        // Si Flyway falla o Hibernate (ddl-auto=validate) no cuadra con el esquema, el contexto
        // no llega a cargar y esta prueba falla.
        assertThat(contexto).isNotNull();
    }
}

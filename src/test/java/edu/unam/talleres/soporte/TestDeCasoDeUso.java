package edu.unam.talleres.soporte;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Base de las pruebas de caso de uso: levanta el contexto real (H2 en memoria con el esquema
 * aplicado por Flyway) y deja la base sin datos antes de cada prueba.
 *
 * <p>La limpieza se hereda: cada clase de caso de uso no depende de otra clase de prueba para
 * arrancar con la base limpia.
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class TestDeCasoDeUso {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JdbcTemplate jdbc;

    @BeforeEach
    void dejaLaBaseSinDatos() {
        // El orden importa: primero las tablas que referencian a taller.
        jdbc.update("delete from inscripcion");
        jdbc.update("delete from taller");
    }
}

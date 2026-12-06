package edu.unam.talleres.controlador;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;

import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.ConflictoDeConcurrenciaException;
import edu.unam.talleres.servicio.CierreService;
import edu.unam.talleres.soporte.TestDeCasoDeUso;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * UC-005 A5: el taller cambió entre la elección y la confirmación. La carrera se reproduce con el
 * servicio real reemplazado: se prueba la respuesta del controlador cuando la confirmación no puede
 * decidirse sobre datos actualizados (bloqueo optimista, ADR-003 y ADR-011).
 */
class UC005CerrarInscripcionesCambioDeTallerTest extends TestDeCasoDeUso {

    private static final String TALLER_CAMBIO = "El taller cambió y el cierre no quedó hecho.";

    @MockitoBean
    private CierreService cierres;

    @Test
    @UseCase(id = "UC-005", scenario = "A5: El taller cambió durante la confirmación", businessRules = {})
    void avisaQueElTallerCambioYNoDejaElCierreHecho() throws Exception {
        when(cierres.talleres()).thenReturn(List.of());
        doThrow(new ConflictoDeConcurrenciaException(TALLER_CAMBIO))
                .when(cierres).cerrar(any());

        mockMvc.perform(post("/inscripciones/cerrar").param("tallerId", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(content().string(containsString(TALLER_CAMBIO)));

        assertEquals(0, cuentaTalleresCerrados());
    }

    private long cuentaTalleresCerrados() {
        return jdbc.queryForObject("select count(*) from taller where inscripcion_cerrada = TRUE", Long.class);
    }
}

package edu.unam.talleres.controlador;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.servicio.InscripcionService;
import edu.unam.talleres.soporte.TestDeCasoDeUso;
import org.junit.jupiter.api.Test;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * UC-002 A4: el taller cambió entre la elección y la confirmación. La carrera se reproduce
 * con el servicio real reemplazado: lo que se prueba es la respuesta del controlador cuando
 * la confirmación no puede decidirse sobre datos actualizados (bloqueo optimista).
 */
class UC002InscribirUnParticipanteCambioDeTallerTest extends TestDeCasoDeUso {

    private static final String TALLER_CAMBIO = "El taller cambió y la inscripción no quedó hecha.";

    @MockitoBean
    private InscripcionService inscripciones;

    @Test
    @UseCase(id = "UC-002", scenario = "A4: El taller cambió durante la confirmación", businessRules = {})
    void avisaQueElTallerCambioYNoDejaLaInscripcionHecha() throws Exception {
        doThrow(new ObjectOptimisticLockingFailureException(Taller.class, 1L))
                .when(inscripciones).inscribir(any(), any(), any());

        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", "1")
                        .param("nombre", "Ana Pérez")
                        .param("documento", "12345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString(TALLER_CAMBIO)));

        assertEquals(0, cuentaInscripciones());
    }

    private long cuentaInscripciones() {
        return jdbc.queryForObject("select count(*) from inscripcion", Long.class);
    }
}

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
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.servicio.CancelacionService;
import edu.unam.talleres.soporte.TestDeCasoDeUso;
import org.junit.jupiter.api.Test;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * UC-003 A1: la inscripción dejó de estar vigente entre la elección y la confirmación. La carrera
 * se reproduce con el servicio real reemplazado: se prueba la respuesta del controlador cuando la
 * confirmación no puede decidirse sobre datos actualizados (bloqueo optimista, ADR-003).
 */
class UC003CancelarUnaInscripcionCambioDeVigenciaTest extends TestDeCasoDeUso {

    private static final String YA_NO_VIGENTE = "La inscripción ya no está vigente.";

    @MockitoBean
    private CancelacionService cancelaciones;

    @Test
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente", businessRules = {"BR-001"})
    void avisaQueLaInscripcionYaNoEstaVigenteYNoPersisteLaCancelacion() throws Exception {
        when(cancelaciones.vigentes()).thenReturn(List.of());
        doThrow(new ObjectOptimisticLockingFailureException(Inscripcion.class, 1L))
                .when(cancelaciones).cancelar(any());

        mockMvc.perform(post("/inscripciones/cancelar").param("inscripcionId", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"))
                .andExpect(content().string(containsString(YA_NO_VIGENTE)));

        assertEquals(0, cuentaInscripciones());
    }

    private long cuentaInscripciones() {
        return jdbc.queryForObject("select count(*) from inscripcion", Long.class);
    }
}

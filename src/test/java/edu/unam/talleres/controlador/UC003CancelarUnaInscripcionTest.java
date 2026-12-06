package edu.unam.talleres.controlador;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.util.List;

import edu.unam.talleres.UseCase;
import edu.unam.talleres.dto.FormularioCancelacion;
import edu.unam.talleres.dto.InscripcionOpcion;
import edu.unam.talleres.soporte.TestDeCasoDeUso;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/**
 * UC-003 Cancelar una inscripción: flujo principal, A1 (la inscripción ya no está vigente)
 * y A2 (el bedel abandona la cancelación), contra la pantalla real.
 */
class UC003CancelarUnaInscripcionTest extends TestDeCasoDeUso {

    private static final String YA_NO_VIGENTE = "La inscripción ya no está vigente.";

    // Las pruebas insertan con id explícito; el offset queda lejos del rango que alcanza la
    // secuencia de Hibernate en una corrida (arranca en 1 y no se reinicia entre pruebas).
    private long siguienteTaller = 1_000_000;

    private long siguienteInscripcion = 1_000_000;

    @Test
    @UseCase(id = "UC-003", businessRules = {"BR-001", "BR-002", "BR-003"})
    void muestraLasVigentesYCancelaLaElegida() throws Exception {
        long taller = tallerAbierto("Yoga", 1);
        long ana = inscripcionVigente(taller, "Ana Pérez", "12345678");
        inscripcionCancelada(taller, "Beto Gómez", "20111222");

        // Step 2: la pantalla muestra las inscripciones vigentes con taller, nombre y documento.
        mockMvc.perform(get("/inscripciones/cancelar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"))
                .andExpect(content().string(containsString("Yoga - Ana Pérez - 12345678")))
                .andExpect(content().string(not(containsString("Beto Gómez"))));

        // Steps 3 y 4: el bedel elige la inscripción, confirma y el sistema confirma la cancelación.
        confirmar(String.valueOf(ana))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/cancelar"))
                .andExpect(flash().attribute("mensaje", "Inscripción cancelada."));

        // BR-002: la inscripción cancelada se conserva como constancia sin vigencia.
        assertEquals(List.of(new InscripcionGuardada("Ana Pérez", "CANCELADA"),
                new InscripcionGuardada("Beto Gómez", "CANCELADA")), inscripcionesGuardadas());

        // BR-003: el lugar vuelve al cupo; el taller (cupo 1) admite una nueva inscripción.
        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", String.valueOf(taller))
                        .param("nombre", "Carla Ruiz")
                        .param("documento", "30123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("mensaje", "Participante inscripto."));
        assertEquals("VIGENTE", estadoDe("Carla Ruiz"));
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente", businessRules = {"BR-001"})
    void avisaQueLaInscripcionYaNoEstaVigenteYNoCambiaNada() throws Exception {
        long taller = tallerAbierto("Yoga", 2);
        inscripcionVigente(taller, "Ana Pérez", "12345678");
        long beto = inscripcionCancelada(taller, "Beto Gómez", "20111222");

        FormularioCancelacion formulario = formularioDevuelto(confirmar(String.valueOf(beto))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"))
                .andExpect(content().string(containsString(YA_NO_VIGENTE))));

        assertEquals(YA_NO_VIGENTE, formulario.error());
        // Failure postcondition: ninguna inscripción cambia de estado.
        assertEquals(List.of(new InscripcionGuardada("Ana Pérez", "VIGENTE"),
                new InscripcionGuardada("Beto Gómez", "CANCELADA")), inscripcionesGuardadas());
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A2: El bedel abandona la cancelación", businessRules = {})
    void abandonarLaCancelacionNoCambiaNingunaInscripcion() throws Exception {
        long taller = tallerAbierto("Yoga", 2);
        long ana = inscripcionVigente(taller, "Ana Pérez", "12345678");

        FormularioCancelacion formulario = formularioDevuelto(mockMvc.perform(get("/inscripciones/cancelar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario")));

        // La pantalla ofrece la inscripción vigente sin ninguna elegida de antemano.
        assertEquals(List.of(new InscripcionOpcion(ana, "Yoga", "Ana Pérez", "12345678")),
                formulario.inscripciones());
        assertEquals("", formulario.inscripcionId());
        // Al abandonar, la inscripción sigue vigente.
        assertEquals(List.of(new InscripcionGuardada("Ana Pérez", "VIGENTE")), inscripcionesGuardadas());
    }

    private long tallerAbierto(String nombre, int cupo) {
        long id = siguienteTaller++;
        jdbc.update("insert into taller (id, nombre, fecha, fecha_limite, cupo, version) values (?, ?, ?, ?, ?, 0)",
                id, nombre, LocalDate.now().plusDays(30), LocalDate.now().plusDays(15), cupo);
        return id;
    }

    private long inscripcionVigente(long taller, String nombre, String documento) {
        return inscripcion(taller, nombre, documento, "VIGENTE");
    }

    private long inscripcionCancelada(long taller, String nombre, String documento) {
        return inscripcion(taller, nombre, documento, "CANCELADA");
    }

    private long inscripcion(long taller, String nombre, String documento, String estado) {
        long id = siguienteInscripcion++;
        jdbc.update("insert into inscripcion (id, taller_id, nombre, documento, estado) values (?, ?, ?, ?, ?)",
                id, taller, nombre, documento, estado);
        return id;
    }

    private ResultActions confirmar(String inscripcionId) throws Exception {
        return mockMvc.perform(post("/inscripciones/cancelar").param("inscripcionId", inscripcionId));
    }

    private FormularioCancelacion formularioDevuelto(ResultActions acciones) throws Exception {
        return (FormularioCancelacion) acciones.andReturn().getModelAndView().getModel().get("formulario");
    }

    private List<InscripcionGuardada> inscripcionesGuardadas() {
        return jdbc.query("select nombre, estado from inscripcion order by nombre",
                (rs, fila) -> new InscripcionGuardada(rs.getString("nombre"), rs.getString("estado")));
    }

    private String estadoDe(String nombre) {
        return jdbc.queryForObject("select estado from inscripcion where nombre = ?", String.class, nombre);
    }

    private record InscripcionGuardada(String nombre, String estado) {
    }
}

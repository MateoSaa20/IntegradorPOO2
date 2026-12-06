package edu.unam.talleres.controlador;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.util.List;

import edu.unam.talleres.UseCase;
import edu.unam.talleres.dto.ConsultaFormulario;
import edu.unam.talleres.dto.InscriptoOpcion;
import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.soporte.TestDeCasoDeUso;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/**
 * UC-004 Consultar inscriptos: flujo principal, A1 (taller sin inscriptos vigentes) y
 * A2 (el bedel abandona la consulta), contra la pantalla real.
 */
class UC004ConsultarInscriptosTest extends TestDeCasoDeUso {

    private static final String SIN_INSCRIPTOS = "El taller no tiene inscriptos vigentes.";

    // Las pruebas insertan con id explícito; el offset queda lejos del rango que alcanza la
    // secuencia de Hibernate en una corrida (arranca en 1 y no se reinicia entre pruebas).
    private long siguienteTaller = 2_000_000;

    private long siguienteInscripcion = 2_000_000;

    @Test
    @UseCase(id = "UC-004", businessRules = {"BR-001", "BR-002"})
    void muestraLosInscriptosVigentesDelTallerElegido() throws Exception {
        long yoga = tallerAbierto("Yoga", 3);
        long tango = tallerAbierto("Tango", 2);
        inscripcionVigente(yoga, "Ana Pérez", "12345678");
        inscripcionVigente(yoga, "Beto Gómez", "20111222");
        inscripcionCancelada(yoga, "Carla Ruiz", "30123456");

        // Step 2: la pantalla ofrece todos los talleres y todavía no consultó ninguno.
        ConsultaFormulario inicial = formularioDevuelto(mockMvc.perform(get("/talleres"))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos")));
        assertEquals(List.of(new TallerOpcion(yoga, "Yoga"), new TallerOpcion(tango, "Tango")),
                inicial.talleres());
        assertFalse(inicial.consultado());

        // Steps 3 y 4: el bedel elige el taller y el sistema muestra los vigentes con nombre y documento.
        ConsultaFormulario consulta = formularioDevuelto(mockMvc.perform(get("/talleres")
                        .param("tallerId", String.valueOf(yoga)))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andExpect(content().string(containsString("Inscriptos de Yoga")))
                .andExpect(content().string(containsString("Ana Pérez")))
                .andExpect(content().string(containsString("12345678")))
                .andExpect(content().string(containsString("Beto Gómez")))
                .andExpect(content().string(containsString("20111222")))
                .andExpect(content().string(not(containsString("Carla Ruiz")))));

        assertEquals(String.valueOf(yoga), consulta.tallerId());
        assertEquals("Yoga", consulta.tallerNombre());
        assertTrue(consulta.consultado());
        // BR-001: solo las inscripciones vigentes. BR-002: de cada inscripto, nombre y documento.
        assertEquals(List.of(new InscriptoOpcion("Ana Pérez", "12345678"),
                new InscriptoOpcion("Beto Gómez", "20111222")), consulta.inscriptos());
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A1: Taller sin inscriptos vigentes", businessRules = {"BR-001"})
    void avisaQueElTallerNoTieneInscriptosVigentes() throws Exception {
        long yoga = tallerAbierto("Yoga", 2);
        inscripcionCancelada(yoga, "Carla Ruiz", "30123456");
        List<InscripcionGuardada> antes = inscripcionesGuardadas();

        ConsultaFormulario consulta = formularioDevuelto(mockMvc.perform(get("/talleres")
                        .param("tallerId", String.valueOf(yoga)))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andExpect(content().string(containsString(SIN_INSCRIPTOS))));

        assertEquals(List.of(), consulta.inscriptos());
        // Failure postcondition: la consulta no crea, modifica ni elimina ningún dato.
        assertEquals(antes, inscripcionesGuardadas());
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A2: El bedel abandona la consulta", businessRules = {"BR-001"})
    void abandonarLaConsultaNoMuestraInscriptosNiCambiaDatos() throws Exception {
        long yoga = tallerAbierto("Yoga", 2);
        inscripcionVigente(yoga, "Ana Pérez", "12345678");
        List<InscripcionGuardada> antes = inscripcionesGuardadas();

        ConsultaFormulario consulta = formularioDevuelto(mockMvc.perform(get("/talleres"))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos")));

        // Sin taller elegido la pantalla solo ofrece los talleres y no muestra inscriptos.
        assertEquals(List.of(new TallerOpcion(yoga, "Yoga")), consulta.talleres());
        assertEquals("", consulta.tallerId());
        assertFalse(consulta.consultado());
        assertEquals(List.of(), consulta.inscriptos());
        // Failure postcondition: no se crea, modifica ni elimina ningún dato.
        assertEquals(antes, inscripcionesGuardadas());
    }

    private long tallerAbierto(String nombre, int cupo) {
        long id = siguienteTaller++;
        jdbc.update("insert into taller (id, nombre, fecha, fecha_limite, cupo, version) values (?, ?, ?, ?, ?, 0)",
                id, nombre, LocalDate.now().plusDays(30), LocalDate.now().plusDays(15), cupo);
        return id;
    }

    private void inscripcionVigente(long taller, String nombre, String documento) {
        inscripcion(taller, nombre, documento, "VIGENTE");
    }

    private void inscripcionCancelada(long taller, String nombre, String documento) {
        inscripcion(taller, nombre, documento, "CANCELADA");
    }

    private void inscripcion(long taller, String nombre, String documento, String estado) {
        jdbc.update("insert into inscripcion (id, taller_id, nombre, documento, estado) values (?, ?, ?, ?, ?)",
                siguienteInscripcion++, taller, nombre, documento, estado);
    }

    private ConsultaFormulario formularioDevuelto(ResultActions acciones) throws Exception {
        return (ConsultaFormulario) acciones.andReturn().getModelAndView().getModel().get("formulario");
    }

    private List<InscripcionGuardada> inscripcionesGuardadas() {
        return jdbc.query("select id, taller_id, nombre, documento, estado from inscripcion order by id",
                (rs, fila) -> new InscripcionGuardada(rs.getLong("id"), rs.getLong("taller_id"),
                        rs.getString("nombre"), rs.getString("documento"), rs.getString("estado")));
    }

    private record InscripcionGuardada(long id, long tallerId, String nombre, String documento, String estado) {
    }
}

package edu.unam.talleres.controlador;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import edu.unam.talleres.dto.FormularioCierre;
import edu.unam.talleres.soporte.TestDeCasoDeUso;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/**
 * UC-005 Cerrar inscripciones: flujo principal, A1 (no hay talleres para cerrar), A2 (datos
 * faltantes o inválidos), A3 (el taller ya está cerrado), A4 (la fecha límite ya pasó) y A6 (el
 * bedel abandona el cierre), contra la pantalla real. A5 (el taller cambió durante la confirmación)
 * se cubre en {@code UC005CerrarInscripcionesCambioDeTallerTest}.
 */
class UC005CerrarInscripcionesTest extends TestDeCasoDeUso {

    private static final String TALLER_OBLIGATORIO = "El taller es obligatorio.";

    private static final String TALLER_INEXISTENTE = "El taller elegido no es válido.";

    private static final String YA_CERRADO = "La inscripción del taller ya está cerrada.";

    private static final String FECHA_LIMITE_VENCIDA = "La fecha límite de inscripción del taller ya pasó.";

    private static final String SIN_TALLERES = "No hay talleres para cerrar.";

    // Las pruebas insertan con id explícito; el offset queda lejos del rango que alcanza la
    // secuencia de Hibernate en una corrida (arranca en 1 y no se reinicia entre pruebas).
    private long siguienteTaller = 2_000_000;

    private long siguienteInscripcion = 2_000_000;

    @Test
    @UseCase(id = "UC-005", businessRules = {"BR-001", "BR-002", "BR-004"})
    void cierraElTallerElegidoYConservaLasInscripcionesVigentes() throws Exception {
        long taller = tallerAbierto("Yoga");
        inscripcionVigente(taller, "Ana Pérez", "12345678");

        // Step 2: la pantalla ofrece los talleres con inscripción abierta.
        FormularioCierre formulario = formularioDevuelto(mockMvc.perform(get("/inscripciones/cerrar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(content().string(containsString("Yoga"))));
        assertEquals(List.of("Yoga"),
                formulario.talleres().stream().map(opcion -> opcion.nombre()).toList());

        // Steps 3 y 4: el bedel elige el taller, confirma y el sistema registra el cierre.
        confirmar(String.valueOf(taller))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/cerrar"))
                .andExpect(flash().attribute("mensaje", "Inscripción del taller cerrada."));

        assertTrue(estaCerrado(taller));
        // BR-004: las inscripciones vigentes se conservan y siguen vigentes.
        assertEquals(List.of(new InscripcionGuardada(taller, "Ana Pérez", "12345678", "VIGENTE")),
                inscripcionesGuardadas());
        // BR-002: el taller cerrado deja de ofrecerse y de admitir inscripciones.
        mockMvc.perform(get("/inscripciones/cerrar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(SIN_TALLERES)));
        mockMvc.perform(post("/inscripciones")
                        .param("tallerId", String.valueOf(taller))
                        .param("nombre", "Beto Gómez")
                        .param("documento", "20111222"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(YA_CERRADO)));
        assertEquals(1, cuentaInscripciones());
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A1: No hay talleres para cerrar",
            businessRules = {"BR-002", "BR-005"})
    void avisaQueNoHayTalleresParaCerrar() throws Exception {
        tallerCerradoPorElBedel("Yoga");
        tallerVencido("Inglés");

        FormularioCierre formulario = formularioDevuelto(mockMvc.perform(get("/inscripciones/cerrar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(content().string(containsString(SIN_TALLERES))));

        assertEquals(List.of(), formulario.talleres());
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A2: Datos faltantes o inválidos", businessRules = {"BR-001"})
    void exigeElTaller() throws Exception {
        tallerAbierto("Yoga");

        FormularioCierre formulario = formularioDevuelto(confirmar("")
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(content().string(containsString(TALLER_OBLIGATORIO))));

        assertEquals(TALLER_OBLIGATORIO, formulario.error());
        assertFalse(estaCerrado(tallerGuardado("Yoga")));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A2: Datos faltantes o inválidos", businessRules = {"BR-001"})
    void rechazaUnTallerInexistente() throws Exception {
        tallerAbierto("Yoga");

        FormularioCierre formulario = formularioDevuelto(confirmar("999")
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(content().string(containsString(TALLER_INEXISTENTE))));

        assertEquals(TALLER_INEXISTENTE, formulario.error());
        assertFalse(estaCerrado(tallerGuardado("Yoga")));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A3: El taller ya está cerrado", businessRules = {"BR-003"})
    void avisaQueElTallerYaEstaCerradoYNoCambiaNada() throws Exception {
        long taller = tallerCerradoPorElBedel("Yoga");

        FormularioCierre formulario = formularioDevuelto(confirmar(String.valueOf(taller))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(content().string(containsString(YA_CERRADO))));

        assertEquals(YA_CERRADO, formulario.error());
        assertTrue(estaCerrado(taller));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A4: La fecha límite de inscripción ya pasó",
            businessRules = {"BR-002"})
    void avisaQueLaFechaLimiteYaPasoYNoCambiaNada() throws Exception {
        long taller = tallerVencido("Yoga");

        FormularioCierre formulario = formularioDevuelto(confirmar(String.valueOf(taller))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(content().string(containsString(FECHA_LIMITE_VENCIDA))));

        assertEquals(FECHA_LIMITE_VENCIDA, formulario.error());
        assertFalse(estaCerrado(taller));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A6: El bedel abandona el cierre", businessRules = {})
    void abandonarElCierreNoCambiaElTaller() throws Exception {
        long taller = tallerAbierto("Yoga");

        FormularioCierre formulario = formularioDevuelto(mockMvc.perform(get("/inscripciones/cerrar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario")));

        // La pantalla ofrece el taller sin ninguna elección de antemano.
        assertEquals(List.of("Yoga"),
                formulario.talleres().stream().map(opcion -> opcion.nombre()).toList());
        assertEquals("", formulario.tallerId());
        assertFalse(estaCerrado(taller));
    }

    private long tallerAbierto(String nombre) {
        return taller(nombre, LocalDate.now().plusDays(15), false);
    }

    private long tallerVencido(String nombre) {
        return taller(nombre, LocalDate.now().minusDays(1), false);
    }

    private long tallerCerradoPorElBedel(String nombre) {
        return taller(nombre, LocalDate.now().plusDays(15), true);
    }

    private long taller(String nombre, LocalDate fechaLimite, boolean inscripcionCerrada) {
        long id = siguienteTaller++;
        jdbc.update("insert into taller (id, nombre, fecha, fecha_limite, cupo, inscripcion_cerrada, version)"
                + " values (?, ?, ?, ?, 5, ?, 0)",
                id, nombre, LocalDate.now().plusDays(30), fechaLimite, inscripcionCerrada);
        return id;
    }

    private long tallerGuardado(String nombre) {
        return jdbc.queryForObject("select id from taller where nombre = ?", Long.class, nombre);
    }

    private void inscripcionVigente(long taller, String nombre, String documento) {
        jdbc.update("insert into inscripcion (id, taller_id, nombre, documento, estado)"
                + " values (?, ?, ?, ?, 'VIGENTE')", siguienteInscripcion++, taller, nombre, documento);
    }

    private ResultActions confirmar(String tallerId) throws Exception {
        return mockMvc.perform(post("/inscripciones/cerrar").param("tallerId", tallerId));
    }

    private FormularioCierre formularioDevuelto(ResultActions acciones) throws Exception {
        return (FormularioCierre) acciones.andReturn().getModelAndView().getModel().get("formulario");
    }

    private boolean estaCerrado(long taller) {
        return jdbc.queryForObject("select inscripcion_cerrada from taller where id = ?", Boolean.class, taller);
    }

    private long cuentaInscripciones() {
        return jdbc.queryForObject("select count(*) from inscripcion", Long.class);
    }

    private List<InscripcionGuardada> inscripcionesGuardadas() {
        return jdbc.query("select taller_id, nombre, documento, estado from inscripcion order by id",
                (rs, fila) -> new InscripcionGuardada(rs.getLong("taller_id"), rs.getString("nombre"),
                        rs.getString("documento"), rs.getString("estado")));
    }

    private record InscripcionGuardada(long tallerId, String nombre, String documento, String estado) {
    }
}

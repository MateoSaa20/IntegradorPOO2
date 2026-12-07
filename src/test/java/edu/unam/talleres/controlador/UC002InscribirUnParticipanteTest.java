package edu.unam.talleres.controlador;

import static org.hamcrest.Matchers.containsString;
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
import edu.unam.talleres.dto.FormularioInscripcion;
import edu.unam.talleres.soporte.TestDeCasoDeUso;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/**
 * UC-002 Inscribir un participante: flujo principal, A1 (no hay talleres con inscripción abierta),
 * A2 (datos faltantes o inválidos), A3 (cupo completo), A4 (documento ya inscripto), A5 (el bedel
 * cerró la inscripción del taller), A6 (la fecha límite ya pasó) y A8 (el bedel abandona la
 * inscripción), contra la pantalla real. A7 (el taller cambió durante la confirmación) se cubre en
 * {@code UC002InscribirUnParticipanteCambioDeTallerTest}.
 */
class UC002InscribirUnParticipanteTest extends TestDeCasoDeUso {

    private static final String TALLER_OBLIGATORIO = "El taller es obligatorio.";

    private static final String TALLER_INEXISTENTE = "El taller elegido no es válido.";

    private static final String NOMBRE_OBLIGATORIO = "El nombre es obligatorio.";

    private static final String DOCUMENTO_OBLIGATORIO = "El documento es obligatorio.";

    private static final String DOCUMENTO_DEMASIADO_LARGO = "El documento no puede tener más de 9 caracteres.";

    private static final String NOMBRE_DEMASIADO_LARGO = "El nombre no puede tener más de 100 caracteres.";

    private static final String SIN_LUGAR ="El taller ya no tiene lugar.";

    private static final String YA_INSCRIPTO = "La persona ya está inscripta en el taller.";

    private static final String INSCRIPCION_CERRADA = "La inscripción del taller ya está cerrada.";

    private static final String FECHA_LIMITE_VENCIDA = "La fecha límite de inscripción del taller ya pasó.";

    private static final String SIN_TALLERES = "No hay talleres con inscripción abierta.";

    private long siguienteTaller = 100;

    private long siguienteInscripcion = 500;

    @Test
    @UseCase(id = "UC-002", businessRules = {"BR-004"})
    void inscribeAlParticipanteComoVigente() throws Exception {
        long taller = tallerAbierto("Yoga", 2);

        alta(String.valueOf(taller), "Ana Pérez", "12345678")
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/nueva"))
                .andExpect(flash().attribute("mensaje", "Participante inscripto."));

        // BR-004: la inscripción creada queda en estado vigente, con el taller elegido.
        assertEquals(List.of(new InscripcionGuardada(taller, "Ana Pérez", "12345678", "VIGENTE")),
                inscripcionesGuardadas());
    }

    @Test
    @UseCase(id = "UC-002", businessRules = {"BR-006"})
    void ofreceSoloLosTalleresConInscripcionAbierta() throws Exception {
        long abierto = tallerAbierto("Yoga", 2);
        tallerCerradoPorElBedel("Cerrado por el bedel", 2);
        tallerVencido("Vencido", 2);

        FormularioInscripcion formulario = formularioDevuelto(mockMvc.perform(get("/inscripciones/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario")));

        // BR-006: ni el taller cerrado por el bedel ni el vencido se ofrecen para elegir.
        assertEquals(List.of(String.valueOf(abierto)),
                formulario.talleres().stream().map(taller -> taller.id().toString()).toList());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: No hay talleres con inscripción abierta",
            businessRules = {"BR-005", "BR-006"})
    void avisaQueNoHayTalleresConInscripcionAbierta() throws Exception {
        tallerCerradoPorElBedel("Yoga", 2);

        FormularioInscripcion formulario = formularioDevuelto(mockMvc.perform(get("/inscripciones/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString(SIN_TALLERES))));

        assertEquals(List.of(), formulario.talleres());
        assertSinInscripciones();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Datos faltantes o inválidos", businessRules = {"BR-001"})
    void exigeElTallerYConservaLoIngresado() throws Exception {
        tallerAbierto("Yoga", 2);

        FormularioInscripcion formulario = formularioDevuelto(alta("", "Ana Pérez", "12345678")
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString(TALLER_OBLIGATORIO))));

        assertEquals("Ana Pérez", formulario.nombre());
        assertEquals("12345678", formulario.documento());
        assertEquals(TALLER_OBLIGATORIO, formulario.error());
        assertSinInscripciones();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Datos faltantes o inválidos", businessRules = {"BR-001"})
    void exigeElNombreYConservaLoIngresado() throws Exception {
        long taller = tallerAbierto("Yoga", 2);

        FormularioInscripcion formulario = formularioDevuelto(alta(String.valueOf(taller), "   ", "12345678")
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString(NOMBRE_OBLIGATORIO))));

        assertEquals(String.valueOf(taller), formulario.tallerId());
        assertEquals("12345678", formulario.documento());
        assertEquals(NOMBRE_OBLIGATORIO, formulario.error());
        assertSinInscripciones();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Datos faltantes o inválidos", businessRules = {"BR-001"})
    void exigeElDocumentoYConservaLoIngresado() throws Exception {
        long taller = tallerAbierto("Yoga", 2);

        FormularioInscripcion formulario = formularioDevuelto(alta(String.valueOf(taller), "Ana Pérez", "")
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString(DOCUMENTO_OBLIGATORIO))));

        assertEquals(String.valueOf(taller), formulario.tallerId());
        assertEquals("Ana Pérez", formulario.nombre());
        assertEquals(DOCUMENTO_OBLIGATORIO, formulario.error());
        assertSinInscripciones();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Datos faltantes o inválidos", businessRules = {"BR-001"})
    void rechazaUnTallerInexistente() throws Exception {
        tallerAbierto("Yoga", 2);

        FormularioInscripcion formulario = formularioDevuelto(alta("999", "Ana Pérez", "12345678")
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString(TALLER_INEXISTENTE))));

        assertEquals("Ana Pérez", formulario.nombre());
        assertEquals("12345678", formulario.documento());
        assertEquals(TALLER_INEXISTENTE, formulario.error());
        assertSinInscripciones();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Datos faltantes o inválidos", businessRules = {"BR-001"})
    void rechazaUnDocumentoDeMasDeNueveCaracteresYConservaLoIngresado() throws Exception {
        long taller = tallerAbierto("Yoga", 2);
        String documento = "1".repeat(10);

        FormularioInscripcion formulario = formularioDevuelto(alta(String.valueOf(taller), "Ana Pérez", documento)
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString(DOCUMENTO_DEMASIADO_LARGO))));

        assertEquals(String.valueOf(taller), formulario.tallerId());
        assertEquals("Ana Pérez", formulario.nombre());
        assertEquals(documento, formulario.documento());
        assertEquals(DOCUMENTO_DEMASIADO_LARGO, formulario.error());
        assertSinInscripciones();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Datos faltantes o inválidos", businessRules = {"BR-001"})
    void rechazaUnNombreDeMasDeCienCaracteresYConservaLoIngresado() throws Exception {
        long taller = tallerAbierto("Yoga", 2);
        String nombre = "a".repeat(101);

        FormularioInscripcion formulario = formularioDevuelto(alta(String.valueOf(taller), nombre, "12345678")
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString(NOMBRE_DEMASIADO_LARGO))));

        assertEquals(String.valueOf(taller), formulario.tallerId());
        assertEquals(nombre, formulario.nombre());
        assertEquals("12345678", formulario.documento());
        assertEquals(NOMBRE_DEMASIADO_LARGO, formulario.error());
        assertSinInscripciones();
    }

    @Test
    @UseCase(id = "UC-002", businessRules = {"BR-001", "BR-004"})
    void aceptaUnDocumentoDeNueveCaracteresYUnNombreDeCien() throws Exception {
        long taller = tallerAbierto("Yoga", 2);
        String nombre = "a".repeat(100);
        String documento = "1".repeat(9);

        alta(String.valueOf(taller), nombre, documento)
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/nueva"))
                .andExpect(flash().attribute("mensaje", "Participante inscripto."));

        // BR-001: los límites son inclusivos; 9 caracteres de documento y 100 de nombre se aceptan.
        assertEquals(List.of(new InscripcionGuardada(taller, nombre, documento, "VIGENTE")),
                inscripcionesGuardadas());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A3: Cupo completo", businessRules = {"BR-002"})
    void rechazaLaInscripcionSiElCupoEstaCompleto() throws Exception {
        long taller = tallerAbierto("Yoga", 1);
        inscripcionVigente(taller, "Beto Gómez", "20111222");

        FormularioInscripcion formulario = formularioDevuelto(alta(String.valueOf(taller), "Ana Pérez", "12345678")
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString(SIN_LUGAR))));

        assertEquals(SIN_LUGAR, formulario.error());
        // La inscripción vigente existente no se modifica y no se crea otra.
        assertEquals(List.of(new InscripcionGuardada(taller, "Beto Gómez", "20111222", "VIGENTE")),
                inscripcionesGuardadas());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A4: Documento ya inscripto", businessRules = {"BR-003"})
    void rechazaElDocumentoQueYaTieneUnaInscripcionVigente() throws Exception {
        long taller = tallerAbierto("Yoga", 5);
        inscripcionVigente(taller, "Ana Pérez", "12345678");

        FormularioInscripcion formulario = formularioDevuelto(alta(String.valueOf(taller), "Ana Pérez", "12345678")
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString(YA_INSCRIPTO))));

        assertEquals(YA_INSCRIPTO, formulario.error());
        assertEquals(List.of(new InscripcionGuardada(taller, "Ana Pérez", "12345678", "VIGENTE")),
                inscripcionesGuardadas());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A5: El taller ya fue cerrado por el bedel",
            businessRules = {"BR-005"})
    void rechazaLaInscripcionSiElBedelCerroElTaller() throws Exception {
        long taller = tallerCerradoPorElBedel("Yoga", 5);

        FormularioInscripcion formulario = formularioDevuelto(alta(String.valueOf(taller), "Ana Pérez", "12345678")
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString(INSCRIPCION_CERRADA))));

        assertEquals(INSCRIPCION_CERRADA, formulario.error());
        assertSinInscripciones();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A6: La fecha límite de inscripción ya pasó",
            businessRules = {"BR-005"})
    void rechazaLaInscripcionSiLaFechaLimiteYaPaso() throws Exception {
        long taller = tallerVencido("Yoga", 5);

        FormularioInscripcion formulario = formularioDevuelto(alta(String.valueOf(taller), "Ana Pérez", "12345678")
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(content().string(containsString(FECHA_LIMITE_VENCIDA))));

        assertEquals(FECHA_LIMITE_VENCIDA, formulario.error());
        assertSinInscripciones();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A8: El bedel abandona la inscripción", businessRules = {})
    void abandonarLaInscripcionDescartaLosDatos() throws Exception {
        long taller = tallerAbierto("Yoga", 2);

        FormularioInscripcion formulario = formularioDevuelto(mockMvc.perform(get("/inscripciones/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario")));

        assertEquals(String.valueOf(taller), formulario.talleres().get(0).id().toString());
        assertEquals("", formulario.nombre());
        assertEquals("", formulario.documento());
        assertSinInscripciones();
    }

    private long tallerAbierto(String nombre, int cupo) {
        return taller(nombre, cupo, LocalDate.now().plusDays(15), false);
    }

    private long tallerVencido(String nombre, int cupo) {
        return taller(nombre, cupo, LocalDate.now().minusDays(1), false);
    }

    private long tallerCerradoPorElBedel(String nombre, int cupo) {
        return taller(nombre, cupo, LocalDate.now().plusDays(15), true);
    }

    private long taller(String nombre, int cupo, LocalDate fechaLimite, boolean inscripcionCerrada) {
        long id = siguienteTaller++;
        jdbc.update("insert into taller (id, nombre, fecha, fecha_limite, cupo, inscripcion_cerrada, version)"
                + " values (?, ?, ?, ?, ?, ?, 0)",
                id, nombre, LocalDate.now().plusDays(30), fechaLimite, cupo, inscripcionCerrada);
        return id;
    }

    private void inscripcionVigente(long taller, String nombre, String documento) {
        jdbc.update("insert into inscripcion (id, taller_id, nombre, documento, estado) values (?, ?, ?, ?, 'VIGENTE')",
                siguienteInscripcion++, taller, nombre, documento);
    }

    private ResultActions alta(String tallerId, String nombre, String documento) throws Exception {
        return mockMvc.perform(post("/inscripciones")
                .param("tallerId", tallerId)
                .param("nombre", nombre)
                .param("documento", documento));
    }

    private FormularioInscripcion formularioDevuelto(ResultActions acciones) throws Exception {
        return (FormularioInscripcion) acciones.andReturn().getModelAndView().getModel().get("formulario");
    }

    private void assertSinInscripciones() {
        assertEquals(List.of(), inscripcionesGuardadas());
    }

    private List<InscripcionGuardada> inscripcionesGuardadas() {
        return jdbc.query("select taller_id, nombre, documento, estado from inscripcion order by id",
                (rs, fila) -> new InscripcionGuardada(rs.getLong("taller_id"), rs.getString("nombre"),
                        rs.getString("documento"), rs.getString("estado")));
    }

    private record InscripcionGuardada(long tallerId, String nombre, String documento, String estado) {
    }
}

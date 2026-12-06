package edu.unam.talleres.controlador;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.SelectOption;
import edu.unam.talleres.UseCase;
import edu.unam.talleres.soporte.TestDeCasoDeUso;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * UC-003 Cancelar una inscripción en el navegador: el flujo principal y los flujos alternativos
 * que se ven en la pantalla (A1 y A2), contra el servidor Spring Boot en un puerto aleatorio.
 * Las precondiciones se arman por las pantallas de UC-001 y UC-002.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UC003CancelarUnaInscripcionIT extends TestDeCasoDeUso {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private static Playwright playwright;

    private static Browser navegador;

    @LocalServerPort
    private int puerto;

    private Page pagina;

    @BeforeAll
    static void abreElNavegador() {
        playwright = Playwright.create();
        navegador = playwright.chromium().launch();
    }

    @AfterAll
    static void cierraElNavegador() {
        navegador.close();
        playwright.close();
    }

    @BeforeEach
    void abreLaPagina() {
        pagina = navegador.newPage();
    }

    @AfterEach
    void cierraLaPagina() {
        pagina.close();
    }

    @Test
    @UseCase(id = "UC-003", businessRules = {"BR-001", "BR-002", "BR-003"})
    void cancelaLaInscripcionElegidaYDevuelveElLugarAlCupo() {
        darDeAltaUnTaller("Yoga", 1);
        long taller = tallerGuardado("Yoga");
        inscribir("Yoga", "Ana Pérez", "12345678");

        irACancelar(pagina);

        // Step 2: la pantalla muestra las inscripciones vigentes con taller, nombre y documento.
        assertThat(pagina.getByLabel("Inscripción").locator("option"))
                .hasText("Yoga - Ana Pérez - 12345678");

        // Steps 3 y 4: el bedel elige la inscripción, confirma y el sistema muestra la confirmación.
        pagina.getByLabel("Inscripción")
                .selectOption(new SelectOption().setLabel("Yoga - Ana Pérez - 12345678"));
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Cancelar")).click();

        assertThat(pagina.getByText("Inscripción cancelada.")).isVisible();
        // BR-002: la cancelada deja de figurar entre las vigentes y se conserva como constancia.
        assertThat(pagina.getByText("No hay inscripciones vigentes.")).isVisible();
        assertEquals(List.of(new InscripcionGuardada(taller, "Ana Pérez", "12345678", "CANCELADA")),
                inscripcionesGuardadas());

        // BR-003: el lugar vuelve al cupo; el taller (cupo 1) admite una nueva inscripción.
        inscribir("Yoga", "Carla Ruiz", "30123456");
        assertEquals(List.of(new InscripcionGuardada(taller, "Ana Pérez", "12345678", "CANCELADA"),
                new InscripcionGuardada(taller, "Carla Ruiz", "30123456", "VIGENTE")),
                inscripcionesGuardadas());
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente", businessRules = {"BR-001"})
    void avisaCuandoLaInscripcionDejoDeEstarVigenteAntesDeConfirmar() {
        darDeAltaUnTaller("Yoga", 2);
        long taller = tallerGuardado("Yoga");
        inscribir("Yoga", "Ana Pérez", "12345678");

        irACancelar(pagina);
        assertThat(pagina.getByLabel("Inscripción").locator("option"))
                .hasText("Yoga - Ana Pérez - 12345678");

        // Otra pestaña cancela la misma inscripción antes de que el bedel confirme.
        cancelaEnOtraPestania("Yoga - Ana Pérez - 12345678");

        pagina.getByLabel("Inscripción")
                .selectOption(new SelectOption().setLabel("Yoga - Ana Pérez - 12345678"));
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Cancelar")).click();

        assertThat(pagina.locator(".alert-danger")).containsText("La inscripción ya no está vigente.");
        // Failure postcondition: ninguna inscripción cambia de estado.
        assertEquals(List.of(new InscripcionGuardada(taller, "Ana Pérez", "12345678", "CANCELADA")),
                inscripcionesGuardadas());
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A2: El bedel abandona la cancelación", businessRules = {})
    void abandonarLaCancelacionDejaLaInscripcionVigente() {
        darDeAltaUnTaller("Yoga", 2);
        long taller = tallerGuardado("Yoga");
        inscribir("Yoga", "Ana Pérez", "12345678");

        irACancelar(pagina);
        pagina.getByLabel("Inscripción")
                .selectOption(new SelectOption().setLabel("Yoga - Ana Pérez - 12345678"));
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();
        irACancelar(pagina);

        // La cancelación se descartó: la inscripción sigue vigente y se vuelve a ofrecer.
        assertThat(pagina.getByLabel("Inscripción").locator("option"))
                .hasText("Yoga - Ana Pérez - 12345678");
        assertEquals(List.of(new InscripcionGuardada(taller, "Ana Pérez", "12345678", "VIGENTE")),
                inscripcionesGuardadas());
    }

    private void irACancelar(Page pantalla) {
        pantalla.navigate(url("/"));
        pantalla.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Cancelar una inscripción")).click();
        assertThat(pantalla.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Cancelar una inscripción"))).isVisible();
    }

    private void cancelaEnOtraPestania(String etiqueta) {
        Page otra = navegador.newPage();
        try {
            irACancelar(otra);
            otra.getByLabel("Inscripción").selectOption(new SelectOption().setLabel(etiqueta));
            otra.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Cancelar")).click();
            assertThat(otra.getByText("Inscripción cancelada.")).isVisible();
        } finally {
            otra.close();
        }
    }

    private void darDeAltaUnTaller(String nombre, int cupo) {
        pagina.navigate(url("/talleres/nuevo"));
        pagina.getByLabel("Nombre").fill(nombre);
        pagina.getByLabel("Fecha de inicio").fill(fechaFutura());
        pagina.getByLabel("Fecha límite de inscripción").fill(fechaLimiteFutura());
        pagina.getByLabel("Cupo").fill(String.valueOf(cupo));
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Dar de alta")).click();
        assertThat(pagina.getByText("Taller dado de alta.")).isVisible();
    }

    private void inscribir(String taller, String nombre, String documento) {
        pagina.navigate(url("/"));
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inscribir un participante"))
                .click();
        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel(taller));
        pagina.getByLabel("Nombre").fill(nombre);
        pagina.getByLabel("Documento").fill(documento);
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();
        assertThat(pagina.getByText("Participante inscripto.")).isVisible();
    }

    private String url(String ruta) {
        return "http://localhost:" + puerto + ruta;
    }

    private long tallerGuardado(String nombre) {
        return jdbc.queryForObject("select id from taller where nombre = ?", Long.class, nombre);
    }

    private List<InscripcionGuardada> inscripcionesGuardadas() {
        return jdbc.query("select taller_id, nombre, documento, estado from inscripcion order by id",
                (rs, fila) -> new InscripcionGuardada(rs.getLong("taller_id"), rs.getString("nombre"),
                        rs.getString("documento"), rs.getString("estado")));
    }

    private static String fechaFutura() {
        return LocalDate.now().plusDays(30).format(FORMATO);
    }

    private static String fechaLimiteFutura() {
        return LocalDate.now().plusDays(15).format(FORMATO);
    }

    private record InscripcionGuardada(long tallerId, String nombre, String documento, String estado) {
    }
}

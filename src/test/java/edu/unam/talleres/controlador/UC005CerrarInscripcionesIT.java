package edu.unam.talleres.controlador;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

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
 * UC-005 Cerrar inscripciones en el navegador: el flujo principal y los flujos alternativos que se
 * ven en la pantalla (A1, A3, A4 y A6), contra el servidor Spring Boot en un puerto aleatorio. El
 * taller de la precondición se da de alta por su propia pantalla (UC-001).
 *
 * <p>A2 (datos faltantes) no se recorre acá: con talleres ofrecidos, el formulario siempre envía una
 * opción elegida. A5 (el taller cambió durante la confirmación) exige una escritura concurrente y
 * está cubierto por {@code UC005CerrarInscripcionesCambioDeTallerTest}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UC005CerrarInscripcionesIT extends TestDeCasoDeUso {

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
    @UseCase(id = "UC-005", businessRules = {"BR-001", "BR-002", "BR-004"})
    void cierraElTallerDesdeLaPantalla() {
        darDeAltaUnTaller("Yoga");
        long taller = tallerGuardado("Yoga");

        irACerrar();

        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel("Yoga"));
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Cerrar inscripción")).click();

        assertThat(pagina.getByText("Inscripción del taller cerrada.")).isVisible();
        assertTrue(estaCerrado(taller));

        // BR-002: el taller cerrado deja de ofrecerse para inscribir.
        pagina.navigate(url("/inscripciones/nueva"));
        assertThat(pagina.getByText("No hay talleres con inscripción abierta.")).isVisible();
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A1: No hay talleres para cerrar",
            businessRules = {"BR-002", "BR-005"})
    void avisaQueNoHayTalleresParaCerrar() {
        tallerCerradoPorElBedel("Yoga");
        tallerVencido("Inglés");

        irACerrar();

        assertThat(pagina.getByText("No hay talleres para cerrar.")).isVisible();
        assertEquals(0, pagina.getByLabel("Taller").count());
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A3: El taller ya está cerrado", businessRules = {"BR-003"})
    void avisaCuandoElTallerYaEstaCerrado() {
        darDeAltaUnTaller("Yoga");
        long taller = tallerGuardado("Yoga");

        irACerrar();
        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel("Yoga"));

        // El taller se cierra entre la elección y la confirmación.
        jdbc.update("update taller set inscripcion_cerrada = TRUE where id = ?", taller);
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Cerrar inscripción")).click();

        assertThat(pagina.locator(".alert-danger"))
                .containsText("La inscripción del taller ya está cerrada.");
        assertTrue(estaCerrado(taller));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A4: La fecha límite de inscripción ya pasó",
            businessRules = {"BR-002"})
    void avisaCuandoLaFechaLimiteYaPaso() {
        darDeAltaUnTaller("Yoga");
        long taller = tallerGuardado("Yoga");

        irACerrar();
        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel("Yoga"));

        // La fecha límite vence entre la elección y la confirmación.
        jdbc.update("update taller set fecha_limite = ? where id = ?", LocalDate.now().minusDays(1),
                taller);
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Cerrar inscripción")).click();

        assertThat(pagina.locator(".alert-danger"))
                .containsText("La fecha límite de inscripción del taller ya pasó.");
        assertFalse(estaCerrado(taller));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A6: El bedel abandona el cierre", businessRules = {})
    void abandonarElCierreNoCambiaElTaller() {
        darDeAltaUnTaller("Yoga");
        long taller = tallerGuardado("Yoga");

        irACerrar();
        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel("Yoga"));
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();
        irACerrar();

        // Al abandonar el cierre, el taller sigue con la inscripción abierta.
        assertFalse(estaCerrado(taller));
    }

    private void irACerrar() {
        pagina.navigate(url("/"));
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Cerrar inscripciones"))
                .click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Cerrar inscripciones"))).isVisible();
    }

    private void darDeAltaUnTaller(String nombre) {
        pagina.navigate(url("/talleres/nuevo"));
        pagina.getByLabel("Nombre").fill(nombre);
        pagina.getByLabel("Fecha de inicio").fill(fechaFutura());
        pagina.getByLabel("Fecha límite de inscripción").fill(fechaLimiteFutura());
        pagina.getByLabel("Cupo").fill("5");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Dar de alta")).click();
        assertThat(pagina.getByText("Taller dado de alta.")).isVisible();
    }

    private void tallerCerradoPorElBedel(String nombre) {
        // Un taller cerrado por el bedel no se puede dar de alta por la pantalla de UC-001.
        jdbc.update("insert into taller (nombre, fecha, fecha_limite, cupo, inscripcion_cerrada, version)"
                + " values (?, ?, ?, 5, TRUE, 0)",
                nombre, LocalDate.now().plusDays(30), LocalDate.now().plusDays(15));
    }

    private void tallerVencido(String nombre) {
        // Un taller con la fecha límite pasada tampoco se puede dar de alta por UC-001.
        jdbc.update("insert into taller (nombre, fecha, fecha_limite, cupo, version)"
                + " values (?, ?, ?, 5, 0)",
                nombre, LocalDate.now().plusDays(30), LocalDate.now().minusDays(1));
    }

    private long tallerGuardado(String nombre) {
        return jdbc.queryForObject("select id from taller where nombre = ?", Long.class, nombre);
    }

    private boolean estaCerrado(long taller) {
        return jdbc.queryForObject("select inscripcion_cerrada from taller where id = ?", Boolean.class, taller);
    }

    private String url(String ruta) {
        return "http://localhost:" + puerto + ruta;
    }

    private static String fechaFutura() {
        return LocalDate.now().plusDays(30).format(FORMATO);
    }

    private static String fechaLimiteFutura() {
        return LocalDate.now().plusDays(15).format(FORMATO);
    }
}

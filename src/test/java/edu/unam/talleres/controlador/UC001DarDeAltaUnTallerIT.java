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
 * UC-001 Dar de alta un taller en el navegador: el flujo principal y los flujos alternativos que
 * se ven en la pantalla (A1, A2 y A3), contra el servidor Spring Boot en un puerto aleatorio.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UC001DarDeAltaUnTallerIT extends TestDeCasoDeUso {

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
    @UseCase(id = "UC-001", businessRules = {"BR-001", "BR-002", "BR-003", "BR-004"})
    void daDeAltaElTallerDesdeLaPantalla() {
        String fecha = fechaFutura();
        String fechaLimite = fechaLimiteFutura();

        pagina.navigate(url("/"));
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Dar de alta un taller"))
                .click();

        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Dar de alta un taller"))).isVisible();

        pagina.getByLabel("Nombre").fill("Yoga");
        pagina.getByLabel("Fecha de inicio").fill(fecha);
        pagina.getByLabel("Fecha límite de inscripción").fill(fechaLimite);
        pagina.getByLabel("Cupo").fill("20");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Dar de alta"))
                .click();

        assertThat(pagina.getByText("Taller dado de alta.")).isVisible();

        // BR-004: el taller queda dado de alta abierto, con su nombre, fechas y cupo.
        assertEquals(List.of(new TallerGuardado("Yoga", LocalDate.parse(fecha, FORMATO),
                LocalDate.parse(fechaLimite, FORMATO), 20)), talleresGuardados());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = {"BR-002"})
    void muestraElErrorYConservaLosDatosIngresados() {
        pagina.navigate(url("/talleres/nuevo"));

        pagina.getByLabel("Nombre").fill("Yoga");
        pagina.getByLabel("Fecha de inicio").fill("31/02/2027");
        pagina.getByLabel("Fecha límite de inscripción").fill(fechaLimiteFutura());
        pagina.getByLabel("Cupo").fill("20");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Dar de alta"))
                .click();

        assertThat(pagina.locator(".alert-danger")).isVisible();
        assertThat(pagina.locator(".alert-danger"))
                .containsText("La fecha de inicio se carga con formato dd/mm/aaaa.");
        assertEquals("Yoga", pagina.getByLabel("Nombre").inputValue());
        assertEquals("31/02/2027", pagina.getByLabel("Fecha de inicio").inputValue());
        assertEquals("20", pagina.getByLabel("Cupo").inputValue());
        assertEquals(List.of(), talleresGuardados());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A2: Fechas incoherentes", businessRules = {"BR-001"})
    void muestraElErrorDeFechasIncoherentesYConservaLosDatos() {
        String fechaInicio = fechaFutura();
        String fechaLimite = LocalDate.now().plusDays(45).format(FORMATO);

        pagina.navigate(url("/talleres/nuevo"));

        pagina.getByLabel("Nombre").fill("Yoga");
        pagina.getByLabel("Fecha de inicio").fill(fechaInicio);
        pagina.getByLabel("Fecha límite de inscripción").fill(fechaLimite);
        pagina.getByLabel("Cupo").fill("20");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Dar de alta"))
                .click();

        assertThat(pagina.locator(".alert-danger")).isVisible();
        assertThat(pagina.locator(".alert-danger")).containsText(
                "La fecha límite de inscripción debe ser posterior a la fecha de alta y no posterior a la fecha de inicio.");
        assertEquals("Yoga", pagina.getByLabel("Nombre").inputValue());
        assertEquals(fechaInicio, pagina.getByLabel("Fecha de inicio").inputValue());
        assertEquals(fechaLimite, pagina.getByLabel("Fecha límite de inscripción").inputValue());
        assertEquals("20", pagina.getByLabel("Cupo").inputValue());
        assertEquals(List.of(), talleresGuardados());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A3: El bedel abandona el alta", businessRules = {})
    void abandonarElAltaDescartaLosDatos() {
        pagina.navigate(url("/talleres/nuevo"));

        pagina.getByLabel("Nombre").fill("Yoga");
        pagina.getByLabel("Fecha de inicio").fill(fechaFutura());
        pagina.getByLabel("Fecha límite de inscripción").fill(fechaLimiteFutura());
        pagina.getByLabel("Cupo").fill("20");
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Dar de alta un taller"))
                .click();

        assertEquals("", pagina.getByLabel("Nombre").inputValue());
        assertEquals("", pagina.getByLabel("Fecha de inicio").inputValue());
        assertEquals("", pagina.getByLabel("Fecha límite de inscripción").inputValue());
        assertEquals("", pagina.getByLabel("Cupo").inputValue());
        assertEquals(List.of(), talleresGuardados());
    }

    private String url(String ruta) {
        return "http://localhost:" + puerto + ruta;
    }

    private List<TallerGuardado> talleresGuardados() {
        return jdbc.query("select nombre, fecha, fecha_limite, cupo from taller",
                (rs, fila) -> new TallerGuardado(rs.getString("nombre"),
                        rs.getDate("fecha").toLocalDate(), rs.getDate("fecha_limite").toLocalDate(),
                        rs.getInt("cupo")));
    }

    private static String fechaFutura() {
        return LocalDate.now().plusDays(30).format(FORMATO);
    }

    private static String fechaLimiteFutura() {
        return LocalDate.now().plusDays(15).format(FORMATO);
    }

    private record TallerGuardado(String nombre, LocalDate fecha, LocalDate fechaLimite, int cupo) {
    }
}

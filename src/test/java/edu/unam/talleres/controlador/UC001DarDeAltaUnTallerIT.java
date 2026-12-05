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
 * se ven en la pantalla (A1 y A2), contra el servidor Spring Boot en un puerto aleatorio.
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
    @UseCase(id = "UC-001", businessRules = {"BR-001", "BR-002", "BR-003"})
    void daDeAltaElTallerDesdeLaPantalla() {
        String fecha = fechaFutura();

        pagina.navigate(url("/"));
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Dar de alta un taller"))
                .click();

        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Dar de alta un taller"))).isVisible();

        pagina.getByLabel("Nombre").fill("Yoga");
        pagina.getByLabel("Fecha").fill(fecha);
        pagina.getByLabel("Cupo").fill("20");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Dar de alta"))
                .click();

        assertThat(pagina.getByText("Taller dado de alta.")).isVisible();

        // BR-003: el taller queda dado de alta abierto, con su nombre, fecha y cupo.
        assertEquals(List.of(new TallerGuardado("Yoga", LocalDate.parse(fecha, FORMATO), 20)),
                talleresGuardados());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = {"BR-001"})
    void muestraElErrorYConservaLosDatosIngresados() {
        pagina.navigate(url("/talleres/nuevo"));

        pagina.getByLabel("Nombre").fill("Yoga");
        pagina.getByLabel("Fecha").fill("31/02/2027");
        pagina.getByLabel("Cupo").fill("20");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Dar de alta"))
                .click();

        assertThat(pagina.locator(".alert-danger")).isVisible();
        assertThat(pagina.locator(".alert-danger"))
                .containsText("La fecha se carga con formato dd/mm/aaaa.");
        assertEquals("Yoga", pagina.getByLabel("Nombre").inputValue());
        assertEquals("31/02/2027", pagina.getByLabel("Fecha").inputValue());
        assertEquals("20", pagina.getByLabel("Cupo").inputValue());
        assertEquals(List.of(), talleresGuardados());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A2: El bedel abandona el alta", businessRules = {})
    void abandonarElAltaDescartaLosDatos() {
        pagina.navigate(url("/talleres/nuevo"));

        pagina.getByLabel("Nombre").fill("Yoga");
        pagina.getByLabel("Fecha").fill(fechaFutura());
        pagina.getByLabel("Cupo").fill("20");
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Dar de alta un taller"))
                .click();

        assertEquals("", pagina.getByLabel("Nombre").inputValue());
        assertEquals("", pagina.getByLabel("Fecha").inputValue());
        assertEquals("", pagina.getByLabel("Cupo").inputValue());
        assertEquals(List.of(), talleresGuardados());
    }

    private String url(String ruta) {
        return "http://localhost:" + puerto + ruta;
    }

    private List<TallerGuardado> talleresGuardados() {
        return jdbc.query("select nombre, fecha, cupo from taller",
                (rs, fila) -> new TallerGuardado(rs.getString("nombre"),
                        rs.getDate("fecha").toLocalDate(), rs.getInt("cupo")));
    }

    private static String fechaFutura() {
        return LocalDate.now().plusDays(30).format(FORMATO);
    }

    private record TallerGuardado(String nombre, LocalDate fecha, int cupo) {
    }
}

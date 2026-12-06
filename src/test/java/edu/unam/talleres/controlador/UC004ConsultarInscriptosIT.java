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
 * UC-004 Consultar inscriptos en el navegador: el flujo principal y los flujos alternativos
 * que se ven en la pantalla (A1 y A2), contra el servidor Spring Boot en un puerto aleatorio.
 * Las precondiciones se arman por las pantallas de UC-001, UC-002 y UC-003.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UC004ConsultarInscriptosIT extends TestDeCasoDeUso {

    private static final String SIN_INSCRIPTOS = "El taller no tiene inscriptos vigentes.";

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
    @UseCase(id = "UC-004", businessRules = {"BR-001", "BR-002"})
    void muestraLosInscriptosVigentesDelTallerElegido() {
        darDeAltaUnTaller("Yoga", 3);
        darDeAltaUnTaller("Tango", 2);
        inscribir("Yoga", "Ana Pérez", "12345678");
        inscribir("Yoga", "Beto Gómez", "20111222");
        inscribir("Yoga", "Carla Ruiz", "30123456");
        cancelar("Yoga - Carla Ruiz - 30123456");
        List<InscripcionGuardada> antes = inscripcionesGuardadas();

        irAConsultar(pagina);

        // Step 2: la pantalla ofrece los talleres y todavía no consultó ninguno.
        assertEquals(List.of("Yoga", "Tango"), pagina.getByLabel("Taller").locator("option").allInnerTexts());
        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Inscriptos de Yoga")))
                .hasCount(0);

        // Steps 3 y 4: el bedel elige el taller y el sistema muestra los vigentes con nombre y documento.
        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel("Yoga"));
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Consultar")).click();

        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Inscriptos de Yoga")))
                .isVisible();
        assertThat(pagina.getByRole(AriaRole.CELL, new Page.GetByRoleOptions().setName("Ana Pérez"))).isVisible();
        assertThat(pagina.getByRole(AriaRole.CELL, new Page.GetByRoleOptions().setName("12345678"))).isVisible();
        assertThat(pagina.getByRole(AriaRole.CELL, new Page.GetByRoleOptions().setName("Beto Gómez"))).isVisible();
        assertThat(pagina.getByRole(AriaRole.CELL, new Page.GetByRoleOptions().setName("20111222"))).isVisible();
        // BR-001: la inscripción cancelada no aparece entre los vigentes.
        assertThat(pagina.getByText("Carla Ruiz")).hasCount(0);
        // Failure postcondition: la consulta no crea, modifica ni elimina ningún dato.
        assertEquals(antes, inscripcionesGuardadas());
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A1: Taller sin inscriptos vigentes", businessRules = {"BR-001"})
    void avisaQueElTallerNoTieneInscriptosVigentes() {
        darDeAltaUnTaller("Yoga", 2);
        inscribir("Yoga", "Carla Ruiz", "30123456");
        cancelar("Yoga - Carla Ruiz - 30123456");
        List<InscripcionGuardada> antes = inscripcionesGuardadas();

        irAConsultar(pagina);
        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel("Yoga"));
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Consultar")).click();

        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Inscriptos de Yoga")))
                .isVisible();
        assertThat(pagina.getByText(SIN_INSCRIPTOS)).isVisible();
        assertThat(pagina.getByRole(AriaRole.CELL, new Page.GetByRoleOptions().setName("Carla Ruiz"))).hasCount(0);
        assertEquals(antes, inscripcionesGuardadas());
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A2: El bedel abandona la consulta", businessRules = {})
    void abandonarLaConsultaNoMuestraInscriptosNiCambiaDatos() {
        darDeAltaUnTaller("Yoga", 2);
        inscribir("Yoga", "Ana Pérez", "12345678");
        List<InscripcionGuardada> antes = inscripcionesGuardadas();

        irAConsultar(pagina);

        // Step 3: el bedel elige un taller pero no confirma la consulta.
        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel("Yoga"));
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();
        irAConsultar(pagina);

        // A2: la consulta se descartó; la pantalla vuelve a ofrecer los talleres sin inscriptos.
        assertThat(pagina.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Inscriptos de Yoga")))
                .hasCount(0);
        assertThat(pagina.getByText(SIN_INSCRIPTOS)).hasCount(0);
        assertThat(pagina.getByRole(AriaRole.CELL, new Page.GetByRoleOptions().setName("Ana Pérez"))).hasCount(0);
        assertEquals(antes, inscripcionesGuardadas());
    }

    private void irAConsultar(Page pantalla) {
        pantalla.navigate(url("/"));
        pantalla.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Consultar inscriptos")).click();
        assertThat(pantalla.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Consultar inscriptos"))).isVisible();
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
        pagina.navigate(url("/inscripciones/nueva"));
        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel(taller));
        pagina.getByLabel("Nombre").fill(nombre);
        pagina.getByLabel("Documento").fill(documento);
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();
        assertThat(pagina.getByText("Participante inscripto.")).isVisible();
    }

    private void cancelar(String etiqueta) {
        pagina.navigate(url("/inscripciones/cancelar"));
        pagina.getByLabel("Inscripción").selectOption(new SelectOption().setLabel(etiqueta));
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Cancelar")).click();
        assertThat(pagina.getByText("Inscripción cancelada.")).isVisible();
    }

    private String url(String ruta) {
        return "http://localhost:" + puerto + ruta;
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

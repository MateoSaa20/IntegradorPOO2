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
 * UC-002 Inscribir un participante en el navegador: el flujo principal y los flujos alternativos
 * que se ven en la pantalla (A1, A2, A3, A4, A5, A6 y A8), contra el servidor Spring Boot en un
 * puerto aleatorio. El taller de la precondición se da de alta por su propia pantalla (UC-001).
 *
 * <p>A7 (el taller cambió durante la confirmación) no se recorre acá: exige una escritura
 * concurrente sobre el mismo taller y ninguna sesión de navegador puede producirla de forma
 * determinista. Ese camino ya está cubierto por {@code UC002InscribirUnParticipanteCambioDeTallerTest}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UC002InscribirUnParticipanteIT extends TestDeCasoDeUso {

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
    @UseCase(id = "UC-002", businessRules = {"BR-004"})
    void inscribeAlParticipanteDesdeLaPantalla() {
        darDeAltaUnTaller("Yoga", 2);
        long taller = tallerGuardado("Yoga");

        irAInscribir();

        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel("Yoga"));
        pagina.getByLabel("Nombre").fill("Ana Pérez");
        pagina.getByLabel("Documento").fill("12345678");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();

        assertThat(pagina.getByText("Participante inscripto.")).isVisible();

        // BR-004: la inscripción queda vigente en el taller elegido.
        assertEquals(List.of(new InscripcionGuardada(taller, "Ana Pérez", "12345678", "VIGENTE")),
                inscripcionesGuardadas());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: No hay talleres con inscripción abierta",
            businessRules = {"BR-005", "BR-006"})
    void avisaQueNoHayTalleresConInscripcionAbierta() {
        tallerCerradoPorElBedel("Yoga", 2);

        irAInscribir();

        assertThat(pagina.getByText("No hay talleres con inscripción abierta.")).isVisible();
        assertEquals(0, pagina.getByLabel("Taller").count());
        assertEquals(List.of(), inscripcionesGuardadas());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Datos faltantes o inválidos", businessRules = {"BR-001"})
    void muestraElErrorYConservaLosDatosIngresados() {
        darDeAltaUnTaller("Yoga", 2);
        long taller = tallerGuardado("Yoga");

        irAInscribir();

        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel("Yoga"));
        pagina.getByLabel("Documento").fill("12345678");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();

        assertThat(pagina.locator(".alert-danger")).containsText("El nombre es obligatorio.");
        assertEquals("12345678", pagina.getByLabel("Documento").inputValue());
        assertEquals(String.valueOf(taller), pagina.getByLabel("Taller").inputValue());

        pagina.getByLabel("Nombre").fill("Ana Pérez");
        pagina.getByLabel("Documento").fill("");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();

        assertThat(pagina.locator(".alert-danger")).containsText("El documento es obligatorio.");
        assertEquals("Ana Pérez", pagina.getByLabel("Nombre").inputValue());
        assertEquals(String.valueOf(taller), pagina.getByLabel("Taller").inputValue());
        assertEquals(List.of(), inscripcionesGuardadas());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A3: Cupo completo", businessRules = {"BR-002"})
    void avisaCuandoElTallerYaNoTieneLugar() {
        darDeAltaUnTaller("Yoga", 1);
        inscribir("Yoga", "Beto Gómez", "20111222");

        irAInscribir();

        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel("Yoga"));
        pagina.getByLabel("Nombre").fill("Ana Pérez");
        pagina.getByLabel("Documento").fill("12345678");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();

        assertThat(pagina.locator(".alert-danger")).containsText("El taller ya no tiene lugar.");

        // La inscripción vigente existente no se modifica y no se crea otra.
        assertEquals(List.of(new InscripcionGuardada(tallerGuardado("Yoga"), "Beto Gómez", "20111222",
                "VIGENTE")), inscripcionesGuardadas());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A4: Documento ya inscripto", businessRules = {"BR-003"})
    void avisaCuandoElDocumentoYaTieneUnaInscripcionVigente() {
        darDeAltaUnTaller("Yoga", 5);
        inscribir("Yoga", "Ana Pérez", "12345678");

        irAInscribir();

        // BR-003: la persona se reconoce por el documento, no por el nombre.
        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel("Yoga"));
        pagina.getByLabel("Nombre").fill("Ana P.");
        pagina.getByLabel("Documento").fill("12345678");
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();

        assertThat(pagina.locator(".alert-danger")).containsText("La persona ya está inscripta en el taller.");
        assertEquals(List.of(new InscripcionGuardada(tallerGuardado("Yoga"), "Ana Pérez", "12345678",
                "VIGENTE")), inscripcionesGuardadas());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A5: El taller ya fue cerrado por el bedel",
            businessRules = {"BR-005"})
    void avisaCuandoElBedelCerroLaInscripcionDelTaller() {
        darDeAltaUnTaller("Yoga", 5);
        long taller = tallerGuardado("Yoga");

        irAInscribir();

        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel("Yoga"));
        pagina.getByLabel("Nombre").fill("Ana Pérez");
        pagina.getByLabel("Documento").fill("12345678");

        // El bedel cierra la inscripción del taller entre la elección y la confirmación.
        jdbc.update("update taller set inscripcion_cerrada = TRUE where id = ?", taller);

        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();

        assertThat(pagina.locator(".alert-danger"))
                .containsText("La inscripción del taller ya está cerrada.");
        assertEquals(List.of(), inscripcionesGuardadas());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A6: La fecha límite de inscripción ya pasó",
            businessRules = {"BR-005"})
    void avisaCuandoLaFechaLimiteDeInscripcionYaPaso() {
        darDeAltaUnTaller("Yoga", 5);
        long taller = tallerGuardado("Yoga");

        irAInscribir();

        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel("Yoga"));
        pagina.getByLabel("Nombre").fill("Ana Pérez");
        pagina.getByLabel("Documento").fill("12345678");

        // La fecha límite vence entre la elección y la confirmación.
        jdbc.update("update taller set fecha_limite = ? where id = ?", LocalDate.now().minusDays(1),
                taller);

        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();

        assertThat(pagina.locator(".alert-danger"))
                .containsText("La fecha límite de inscripción del taller ya pasó.");
        assertEquals(List.of(), inscripcionesGuardadas());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A8: El bedel abandona la inscripción", businessRules = {})
    void abandonarLaInscripcionDescartaLosDatos() {
        darDeAltaUnTaller("Yoga", 2);

        irAInscribir();

        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel("Yoga"));
        pagina.getByLabel("Nombre").fill("Ana Pérez");
        pagina.getByLabel("Documento").fill("12345678");
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();
        irAInscribir();

        assertEquals("", pagina.getByLabel("Nombre").inputValue());
        assertEquals("", pagina.getByLabel("Documento").inputValue());
        assertEquals(List.of(), inscripcionesGuardadas());
    }

    private void irAInscribir() {
        pagina.navigate(url("/"));
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inscribir un participante"))
                .click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscribir un participante"))).isVisible();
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

    private void tallerCerradoPorElBedel(String nombre, int cupo) {
        // Un taller cerrado por el bedel no se puede dar de alta por la pantalla de UC-001.
        jdbc.update("insert into taller (nombre, fecha, fecha_limite, cupo, inscripcion_cerrada, version)"
                + " values (?, ?, ?, ?, TRUE, 0)",
                nombre, LocalDate.now().plusDays(30), LocalDate.now().plusDays(15), cupo);
    }

    private void inscribir(String taller, String nombre, String documento) {
        irAInscribir();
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

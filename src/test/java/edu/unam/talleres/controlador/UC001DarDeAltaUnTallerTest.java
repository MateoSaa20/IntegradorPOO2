package edu.unam.talleres.controlador;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import edu.unam.talleres.UseCase;
import edu.unam.talleres.dto.FormularioAltaTaller;
import edu.unam.talleres.soporte.TestDeCasoDeUso;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/**
 * UC-001 Dar de alta un taller: flujo principal, A1 (datos faltantes o inválidos), A2 (fechas
 * incoherentes) y A3 (el bedel abandona el alta), contra la pantalla real.
 */
class UC001DarDeAltaUnTallerTest extends TestDeCasoDeUso {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private static final String CUPO_INVALIDO =
            "El cupo debe ser un número entero mayor que cero y menor o igual a cien.";

    private static final String FECHAS_INCOHERENTES =
            "La fecha límite de inscripción debe ser posterior a la fecha de alta"
                    + " y no posterior a la fecha de inicio.";

    private static final String NOMBRE_DEMASIADO_LARGO = "El nombre no puede tener más de 100 caracteres.";

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-001", "BR-002", "BR-003", "BR-004"})
    void daDeAltaElTallerAbierto() throws Exception {
        String fecha = fechaFutura();
        String fechaLimite = fechaLimiteFutura();

        alta("Yoga", fecha, fechaLimite, "20")
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/talleres/nuevo"))
                .andExpect(flash().attribute("mensaje", "Taller dado de alta."));

        // BR-004: el taller queda dado de alta abierto, con su nombre, fechas y cupo.
        assertEquals(List.of(new TallerGuardado("Yoga", LocalDate.parse(fecha, FORMATO),
                LocalDate.parse(fechaLimite, FORMATO), 20)), talleresGuardados());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A3: El bedel abandona el alta", businessRules = {})
    void abandonarElAltaNoDaDeAltaNingunTaller() throws Exception {
        mockMvc.perform(get("/talleres/nuevo"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario", FormularioAltaTaller.vacio()));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = {"BR-001"})
    void exigeElNombreYConservaLoIngresado() throws Exception {
        String fecha = fechaFutura();
        String fechaLimite = fechaLimiteFutura();

        alta("   ", fecha, fechaLimite, "20")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("   ", fecha, fechaLimite, "20",
                                "El nombre es obligatorio.")))
                .andExpect(content().string(containsString("El nombre es obligatorio.")));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = {"BR-001"})
    void exigeLaFecha() throws Exception {
        String fechaLimite = fechaLimiteFutura();

        alta("Yoga", "", fechaLimite, "20")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Yoga", "", fechaLimite, "20",
                                "La fecha de inicio se carga con formato dd/mm/aaaa.")))
                .andExpect(content().string(containsString("La fecha de inicio se carga con formato dd/mm/aaaa.")));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = {"BR-001", "BR-002"})
    void exigeLaFechaLimiteDeInscripcion() throws Exception {
        String fecha = fechaFutura();

        alta("Yoga", fecha, "", "20")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Yoga", fecha, "", "20",
                                "La fecha límite de inscripción se carga con formato dd/mm/aaaa.")))
                .andExpect(content().string(
                        containsString("La fecha límite de inscripción se carga con formato dd/mm/aaaa.")));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = {"BR-001", "BR-003"})
    void exigeElCupo() throws Exception {
        String fecha = fechaFutura();
        String fechaLimite = fechaLimiteFutura();

        alta("Yoga", fecha, fechaLimite, "")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Yoga", fecha, fechaLimite, "", CUPO_INVALIDO)))
                .andExpect(content().string(containsString(CUPO_INVALIDO)));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = {"BR-002"})
    void rechazaLaFechaConFormatoInvalido() throws Exception {
        String fechaLimite = fechaLimiteFutura();

        alta("Yoga", "31/02/2027", fechaLimite, "20")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Yoga", "31/02/2027", fechaLimite, "20",
                                "La fecha de inicio se carga con formato dd/mm/aaaa.")))
                .andExpect(content().string(containsString("La fecha de inicio se carga con formato dd/mm/aaaa.")));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A2: Fechas incoherentes", businessRules = {"BR-001"})
    void rechazaLaFechaDeInicioDeHoy() throws Exception {
        String hoy = LocalDate.now().format(FORMATO);

        alta("Yoga", hoy, hoy, "20")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Yoga", hoy, hoy, "20", FECHAS_INCOHERENTES)))
                .andExpect(content().string(containsString(FECHAS_INCOHERENTES)));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A2: Fechas incoherentes", businessRules = {"BR-001"})
    void rechazaLaFechaLimitePosteriorALaFechaDeInicio() throws Exception {
        String fecha = fechaFutura();
        String fechaLimite = LocalDate.now().plusDays(40).format(FORMATO);

        alta("Yoga", fecha, fechaLimite, "20")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Yoga", fecha, fechaLimite, "20", FECHAS_INCOHERENTES)))
                .andExpect(content().string(containsString(FECHAS_INCOHERENTES)));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = {"BR-003"})
    void rechazaElCupoNoNumerico() throws Exception {
        String fecha = fechaFutura();
        String fechaLimite = fechaLimiteFutura();

        alta("Yoga", fecha, fechaLimite, "diez")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Yoga", fecha, fechaLimite, "diez", CUPO_INVALIDO)))
                .andExpect(content().string(containsString(CUPO_INVALIDO)));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = {"BR-003"})
    void rechazaElCupoMayorQueCien() throws Exception {
        String fecha = fechaFutura();
        String fechaLimite = fechaLimiteFutura();

        alta("Yoga", fecha, fechaLimite, "101")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Yoga", fecha, fechaLimite, "101", CUPO_INVALIDO)))
                .andExpect(content().string(containsString(CUPO_INVALIDO)));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = {"BR-003"})
    void rechazaElCupoCero() throws Exception {
        String fecha = fechaFutura();
        String fechaLimite = fechaLimiteFutura();

        alta("Yoga", fecha, fechaLimite, "0")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Yoga", fecha, fechaLimite, "0", CUPO_INVALIDO)))
                .andExpect(content().string(containsString(CUPO_INVALIDO)));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = {"BR-003"})
    void rechazaElCupoNegativo() throws Exception {
        String fecha = fechaFutura();
        String fechaLimite = fechaLimiteFutura();

        alta("Yoga", fecha, fechaLimite, "-5")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Yoga", fecha, fechaLimite, "-5", CUPO_INVALIDO)))
                .andExpect(content().string(containsString(CUPO_INVALIDO)));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = {"BR-001"})
    void rechazaElNombreDeMasDeCienCaracteresYConservaLoIngresado() throws Exception {
        String fecha = fechaFutura();
        String fechaLimite = fechaLimiteFutura();
        String nombre = "a".repeat(101);

        alta(nombre, fecha, fechaLimite, "20")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError(nombre, fecha, fechaLimite, "20", NOMBRE_DEMASIADO_LARGO)))
                .andExpect(content().string(containsString(NOMBRE_DEMASIADO_LARGO)));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-001"})
    void aceptaElNombreDeCienCaracteres() throws Exception {
        String fecha = fechaFutura();
        String fechaLimite = fechaLimiteFutura();
        String nombre = "a".repeat(100);

        alta(nombre, fecha, fechaLimite, "20")
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/talleres/nuevo"))
                .andExpect(flash().attribute("mensaje", "Taller dado de alta."));

        assertEquals(List.of(new TallerGuardado(nombre, LocalDate.parse(fecha, FORMATO),
                LocalDate.parse(fechaLimite, FORMATO), 20)), talleresGuardados());
    }

    private ResultActions alta(String nombre, String fecha, String fechaLimite, String cupo) throws Exception {
        return mockMvc.perform(post("/talleres")
                .param("nombre", nombre)
                .param("fecha", fecha)
                .param("fechaLimite", fechaLimite)
                .param("cupo", cupo));
    }

    private void assertSinTalleres() {
        assertEquals(List.of(), talleresGuardados());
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

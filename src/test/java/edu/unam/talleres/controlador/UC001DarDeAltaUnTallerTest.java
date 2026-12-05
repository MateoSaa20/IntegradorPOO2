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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * UC-001 Dar de alta un taller: flujo principal, A1 (datos faltantes o inválidos) y A2
 * (el bedel abandona el alta), contra la pantalla real.
 */
@SpringBootTest
@AutoConfigureMockMvc
class UC001DarDeAltaUnTallerTest {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private static final String CUPO_INVALIDO =
            "El cupo debe ser un número entero mayor que cero y menor o igual a cien.";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void dejaLaBaseSinTalleres() {
        jdbc.update("delete from inscripcion");
        jdbc.update("delete from taller");
    }

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-001", "BR-002", "BR-003"})
    void daDeAltaElTallerAbierto() throws Exception {
        String fecha = fechaFutura();

        alta("Yoga", fecha, "20")
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/talleres/nuevo"))
                .andExpect(flash().attribute("mensaje", "Taller dado de alta."));

        // BR-003: el taller queda dado de alta abierto, con su nombre, fecha y cupo.
        assertEquals(List.of(new TallerGuardado("Yoga", LocalDate.parse(fecha, FORMATO), 20)),
                talleresGuardados());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A2: El bedel abandona el alta", businessRules = {})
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

        alta("   ", fecha, "20")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("   ", fecha, "20", "El nombre es obligatorio.")))
                .andExpect(content().string(containsString("El nombre es obligatorio.")));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = {"BR-001"})
    void exigeLaFecha() throws Exception {
        alta("Yoga", "", "20")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Yoga", "", "20",
                                "La fecha se carga con formato dd/mm/aaaa.")))
                .andExpect(content().string(containsString("La fecha se carga con formato dd/mm/aaaa.")));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = {"BR-001"})
    void rechazaLaFechaConFormatoInvalido() throws Exception {
        alta("Yoga", "31/02/2027", "20")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Yoga", "31/02/2027", "20",
                                "La fecha se carga con formato dd/mm/aaaa.")))
                .andExpect(content().string(containsString("La fecha se carga con formato dd/mm/aaaa.")));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = {"BR-001"})
    void rechazaLaFechaDeHoy() throws Exception {
        String hoy = LocalDate.now().format(FORMATO);

        alta("Yoga", hoy, "20")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Yoga", hoy, "20",
                                "La fecha debe ser posterior a la fecha actual.")))
                .andExpect(content().string(containsString("La fecha debe ser posterior a la fecha actual.")));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = {"BR-002"})
    void rechazaElCupoNoNumerico() throws Exception {
        String fecha = fechaFutura();

        alta("Yoga", fecha, "diez")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Yoga", fecha, "diez", CUPO_INVALIDO)))
                .andExpect(content().string(containsString(CUPO_INVALIDO)));

        assertSinTalleres();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = {"BR-002"})
    void rechazaElCupoMayorQueCien() throws Exception {
        String fecha = fechaFutura();

        alta("Yoga", fecha, "101")
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Yoga", fecha, "101", CUPO_INVALIDO)))
                .andExpect(content().string(containsString(CUPO_INVALIDO)));

        assertSinTalleres();
    }

    private ResultActions alta(String nombre, String fecha, String cupo) throws Exception {
        return mockMvc.perform(post("/talleres")
                .param("nombre", nombre)
                .param("fecha", fecha)
                .param("cupo", cupo));
    }

    private void assertSinTalleres() {
        assertEquals(List.of(), talleresGuardados());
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

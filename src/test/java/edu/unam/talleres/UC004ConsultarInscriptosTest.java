package edu.unam.talleres;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;

import edu.unam.talleres.dto.ConsultaFormulario;
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.repositorio.InscripcionRepository;
import edu.unam.talleres.repositorio.TallerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UC004ConsultarInscriptosTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TallerRepository talleres;

    @Autowired
    private InscripcionRepository inscripciones;

    @BeforeEach
    void limpiar() {
        inscripciones.deleteAll();
        talleres.deleteAll();
    }

    private Taller taller(String nombre) {
        return talleres.save(new Taller(nombre, LocalDate.now().plusDays(10), 10));
    }

    @Test
    @UseCase(id = "UC-004", businessRules = { "BR-001", "BR-002" })
    void muestraSoloLosInscriptosVigentesConNombreYDocumento() throws Exception {
        Taller ceramica = taller("Cerámica");
        Taller dibujo = taller("Dibujo");

        Inscripcion ana = inscripciones.save(new Inscripcion(ceramica, "Ana Pérez", "30111222"));
        Inscripcion luis = inscripciones.save(new Inscripcion(ceramica, "Luis Gómez", "28999888"));
        luis.cancelar();
        inscripciones.save(luis);
        inscripciones.save(new Inscripcion(dibujo, "Mara Soto", "27123456"));

        long inscripcionesAntes = inscripciones.count();
        long talleresAntes = talleres.count();

        mockMvc.perform(get("/talleres").param("tallerId", ceramica.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andExpect(model().attributeExists("formulario"))
                .andExpect(result -> {
                    ConsultaFormulario formulario = (ConsultaFormulario) result.getModelAndView().getModel().get("formulario");
                    assertTrue(formulario.consultado());
                    assertEquals("Cerámica", formulario.tallerNombre());
                    assertEquals(1, formulario.inscriptos().size());
                    assertEquals("Ana Pérez", formulario.inscriptos().get(0).nombre());
                    assertEquals("30111222", formulario.inscriptos().get(0).documento());
                });

        assertEquals(inscripcionesAntes, inscripciones.count());
        assertEquals(talleresAntes, talleres.count());
        Inscripcion luisPersistida = inscripciones.findById(luis.getId()).orElseThrow();
        Inscripcion anaPersistida = inscripciones.findById(ana.getId()).orElseThrow();
        assertEquals(Inscripcion.CANCELADA, estadoDe(luisPersistida));
        assertEquals(Inscripcion.VIGENTE, estadoDe(anaPersistida));
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A1: Taller sin inscriptos vigentes", businessRules = { "BR-001" })
    void muestraMensajeCuandoElTallerNoTieneInscriptosVigentes() throws Exception {
        Taller ceramica = taller("Cerámica");
        Inscripcion luis = inscripciones.save(new Inscripcion(ceramica, "Luis Gómez", "28999888"));
        luis.cancelar();
        inscripciones.save(luis);

        long inscripcionesAntes = inscripciones.count();

        mockMvc.perform(get("/talleres").param("tallerId", ceramica.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andExpect(model().attributeExists("formulario"))
                .andExpect(result -> {
                    ConsultaFormulario formulario = (ConsultaFormulario) result.getModelAndView().getModel().get("formulario");
                    assertTrue(formulario.consultado());
                    assertEquals("Cerámica", formulario.tallerNombre());
                    assertTrue(formulario.inscriptos().isEmpty());
                    String cuerpo = result.getResponse().getContentAsString();
                    if (!cuerpo.contains("El taller no tiene inscriptos vigentes.")) {
                        throw new AssertionError("Falta el mensaje de taller sin inscriptos vigentes");
                    }
                });

        assertEquals(inscripcionesAntes, inscripciones.count());
        assertEquals(Inscripcion.CANCELADA, estadoDe(inscripciones.findById(luis.getId()).orElseThrow()));
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A2: El bedel abandona la consulta", businessRules = {})
    void muestraElFormularioSinConsultarNiModificarDatos() throws Exception {
        Taller ceramica = taller("Cerámica");
        inscripciones.save(new Inscripcion(ceramica, "Ana Pérez", "30111222"));

        long inscripcionesAntes = inscripciones.count();
        long talleresAntes = talleres.count();

        mockMvc.perform(get("/talleres"))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andExpect(model().attributeExists("formulario"))
                .andExpect(result -> {
                    ConsultaFormulario formulario = (ConsultaFormulario) result.getModelAndView().getModel().get("formulario");
                    assertFalse(formulario.consultado());
                    assertNull(formulario.tallerNombre());
                    assertTrue(formulario.inscriptos().isEmpty());
                    assertEquals("", formulario.tallerId());
                });

        assertEquals(inscripcionesAntes, inscripciones.count());
        assertEquals(talleresAntes, talleres.count());
    }

    private String estadoDe(Inscripcion inscripcion) {
        if (inscripciones.findByTallerAndEstadoOrderByIdAsc(inscripcion.getTaller(), Inscripcion.VIGENTE)
                .stream().anyMatch(vigente -> vigente.getId().equals(inscripcion.getId()))) {
            return Inscripcion.VIGENTE;
        }
        if (inscripciones.findByTallerAndEstadoOrderByIdAsc(inscripcion.getTaller(), Inscripcion.CANCELADA)
                .stream().anyMatch(cancelada -> cancelada.getId().equals(inscripcion.getId()))) {
            return Inscripcion.CANCELADA;
        }
        throw new AssertionError("No se pudo determinar el estado de la inscripción " + inscripcion.getId());
    }
}

package edu.unam.talleres.modelo;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

/**
 * Reglas de negocio de Taller: UC-001 BR-001 (datos obligatorios), UC-001 BR-002 (cupo) y
 * UC-002 BR-002 (cupo lleno) y BR-003 (sin duplicados).
 */
class TallerTest {

    private static final String CUPO_INVALIDO =
            "El cupo debe ser un número entero mayor que cero y menor o igual a cien.";

    private static Taller tallerDeCupo(int cupo) {
        return new Taller("Yoga", LocalDate.now().plusDays(1), cupo);
    }

    // UC-001 BR-002: el cupo es un entero mayor que cero y menor o igual a cien.
    @Test
    void aceptaElCupoMinimo() {
        assertDoesNotThrow(() -> tallerDeCupo(1));
    }

    @Test
    void aceptaElCupoMaximo() {
        assertDoesNotThrow(() -> tallerDeCupo(100));
    }

    @Test
    void rechazaElCupoCero() {
        TallerException error = assertThrows(TallerException.class, () -> tallerDeCupo(0));

        assertEquals(CUPO_INVALIDO, error.getMessage());
    }

    @Test
    void rechazaElCupoNegativo() {
        TallerException error = assertThrows(TallerException.class, () -> tallerDeCupo(-1));

        assertEquals(CUPO_INVALIDO, error.getMessage());
    }

    @Test
    void rechazaElCupoMayorQueCien() {
        TallerException error = assertThrows(TallerException.class, () -> tallerDeCupo(101));

        assertEquals(CUPO_INVALIDO, error.getMessage());
    }

    // UC-001 BR-001: la fecha debe ser posterior a la fecha actual.
    @Test
    void aceptaLaFechaDeManana() {
        assertDoesNotThrow(() -> new Taller("Yoga", LocalDate.now().plusDays(1), 10));
    }

    @Test
    void rechazaLaFechaDeHoy() {
        TallerException error = assertThrows(TallerException.class,
                () -> new Taller("Yoga", LocalDate.now(), 10));

        assertEquals("La fecha debe ser posterior a la fecha actual.", error.getMessage());
    }

    @Test
    void rechazaLaFechaPasada() {
        TallerException error = assertThrows(TallerException.class,
                () -> new Taller("Yoga", LocalDate.now().minusDays(1), 10));

        assertEquals("La fecha debe ser posterior a la fecha actual.", error.getMessage());
    }

    // UC-001 BR-001: el nombre es obligatorio.
    @Test
    void rechazaElNombreNulo() {
        TallerException error = assertThrows(TallerException.class,
                () -> new Taller(null, LocalDate.now().plusDays(1), 10));

        assertEquals("El nombre es obligatorio.", error.getMessage());
    }

    @Test
    void rechazaElNombreEnBlanco() {
        TallerException error = assertThrows(TallerException.class,
                () -> new Taller("   ", LocalDate.now().plusDays(1), 10));

        assertEquals("El nombre es obligatorio.", error.getMessage());
    }

    // UC-002 BR-002: no se inscribe si las inscripciones vigentes ya cubren el cupo.
    @Test
    void inscribeMientrasQuedeLugar() {
        Taller taller = tallerDeCupo(2);

        Inscripcion inscripcion = taller.inscribir("Ana Pérez", "12345678", 1, false);

        assertSame(taller, inscripcion.getTaller());
    }

    @Test
    void rechazaLaInscripcionConElCupoLleno() {
        Taller taller = tallerDeCupo(2);

        InscripcionException error = assertThrows(InscripcionException.class,
                () -> taller.inscribir("Ana Pérez", "12345678", 2, false));

        assertEquals("El taller ya no tiene lugar.", error.getMessage());
    }

    // UC-002 BR-003: la misma persona no queda dos veces vigente en el mismo taller.
    @Test
    void rechazaLaInscripcionDuplicada() {
        Taller taller = tallerDeCupo(2);

        InscripcionException error = assertThrows(InscripcionException.class,
                () -> taller.inscribir("Ana Pérez", "12345678", 0, true));

        assertEquals("La persona ya está inscripta en el taller.", error.getMessage());
    }
}

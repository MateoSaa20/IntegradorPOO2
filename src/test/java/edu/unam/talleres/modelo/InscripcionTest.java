package edu.unam.talleres.modelo;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

/**
 * Reglas de negocio de Inscripcion: UC-002 BR-004 (nace vigente) y UC-003 BR-001 (solo las
 * vigentes pasan a canceladas).
 *
 * <p>Inscripcion no expone su estado con un getter, así que el estado se observa a través de
 * {@link Inscripcion#cancelar()}: solo una inscripción vigente puede cancelarse.
 */
class InscripcionTest {

    private static Inscripcion vigente() {
        LocalDate hoy = LocalDate.now();
        Taller taller = new Taller("Yoga", hoy.plusDays(1), hoy.plusDays(1), 10, hoy);
        return new Inscripcion(taller, "Ana Pérez", "12345678");
    }

    // UC-002 BR-004: toda inscripción creada queda en estado vigente.
    @Test
    void naceVigente() {
        Inscripcion inscripcion = vigente();

        assertDoesNotThrow(inscripcion::cancelar);
    }

    // UC-003 BR-001: solo una inscripción en estado vigente puede pasar a cancelada.
    @Test
    void rechazaCancelarUnaYaCancelada() {
        Inscripcion inscripcion = vigente();
        inscripcion.cancelar();

        InscripcionException error = assertThrows(InscripcionException.class, inscripcion::cancelar);

        assertEquals("La inscripción ya no está vigente.", error.getMessage());
    }
}

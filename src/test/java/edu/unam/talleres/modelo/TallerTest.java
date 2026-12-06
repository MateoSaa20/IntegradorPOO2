package edu.unam.talleres.modelo;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

/**
 * Reglas de negocio de Taller: UC-001 BR-001 (datos obligatorios y fechas coherentes),
 * UC-001 BR-003 (cupo), UC-002 BR-002 (cupo lleno), UC-002 BR-003 (sin duplicados),
 * UC-002 BR-005 (inscripción abierta hasta la fecha límite inclusive) y
 * UC-005 BR-002/BR-003 (cierre del taller y sus límites).
 */
class TallerTest {

    private static final String CUPO_INVALIDO =
            "El cupo debe ser un número entero mayor que cero y menor o igual a cien.";

    private static final String FECHAS_INCOHERENTES =
            "La fecha límite de inscripción debe ser posterior a la fecha de alta"
                    + " y no posterior a la fecha de inicio.";

    private static Taller tallerDeCupo(int cupo) {
        LocalDate hoy = LocalDate.now();
        return new Taller("Yoga", hoy.plusDays(10), hoy.plusDays(5), cupo, hoy);
    }

    // UC-001 BR-003: el cupo es un entero mayor que cero y menor o igual a cien.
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

    // UC-001 BR-001: fecha de alta < fecha límite <= fecha de inicio.
    @Test
    void aceptaLaFechaDeManana() {
        LocalDate hoy = LocalDate.now();

        assertDoesNotThrow(() -> new Taller("Yoga", hoy.plusDays(1), hoy.plusDays(1), 10, hoy));
    }

    @Test
    void rechazaLaFechaDeInicioDeHoy() {
        LocalDate hoy = LocalDate.now();

        TallerException error = assertThrows(TallerException.class,
                () -> new Taller("Yoga", hoy, hoy, 10, hoy));

        assertEquals(FECHAS_INCOHERENTES, error.getMessage());
    }

    @Test
    void rechazaLaFechaDeInicioPasada() {
        LocalDate hoy = LocalDate.now();

        TallerException error = assertThrows(TallerException.class,
                () -> new Taller("Yoga", hoy.minusDays(1), hoy.minusDays(1), 10, hoy));

        assertEquals(FECHAS_INCOHERENTES, error.getMessage());
    }

    @Test
    void rechazaLaFechaLimitePosteriorALaFechaDeInicio() {
        LocalDate hoy = LocalDate.now();

        TallerException error = assertThrows(TallerException.class,
                () -> new Taller("Yoga", hoy.plusDays(10), hoy.plusDays(20), 10, hoy));

        assertEquals(FECHAS_INCOHERENTES, error.getMessage());
    }

    // UC-001 BR-001: el nombre es obligatorio.
    @Test
    void rechazaElNombreNulo() {
        LocalDate hoy = LocalDate.now();

        TallerException error = assertThrows(TallerException.class,
                () -> new Taller(null, hoy.plusDays(10), hoy.plusDays(5), 10, hoy));

        assertEquals("El nombre es obligatorio.", error.getMessage());
    }

    @Test
    void rechazaElNombreEnBlanco() {
        LocalDate hoy = LocalDate.now();

        TallerException error = assertThrows(TallerException.class,
                () -> new Taller("   ", hoy.plusDays(10), hoy.plusDays(5), 10, hoy));

        assertEquals("El nombre es obligatorio.", error.getMessage());
    }

    // UC-002 BR-002: no se inscribe si las inscripciones vigentes ya cubren el cupo.
    @Test
    void inscribeMientrasQuedeLugar() {
        Taller taller = tallerDeCupo(2);

        Inscripcion inscripcion = taller.inscribir("Ana Pérez", "12345678", 1, false, LocalDate.now());

        assertSame(taller, inscripcion.getTaller());
    }

    @Test
    void rechazaLaInscripcionConElCupoLleno() {
        Taller taller = tallerDeCupo(2);

        InscripcionException error = assertThrows(InscripcionException.class,
                () -> taller.inscribir("Ana Pérez", "12345678", 2, false, LocalDate.now()));

        assertEquals("El taller ya no tiene lugar.", error.getMessage());
    }

    // UC-002 BR-003: la misma persona no queda dos veces vigente en el mismo taller.
    @Test
    void rechazaLaInscripcionDuplicada() {
        Taller taller = tallerDeCupo(2);

        InscripcionException error = assertThrows(InscripcionException.class,
                () -> taller.inscribir("Ana Pérez", "12345678", 0, true, LocalDate.now()));

        assertEquals("La persona ya está inscripta en el taller.", error.getMessage());
    }


    @Test
    void permiteAltaCuandoFechaLimiteEsIgualAFechaInicio() {
        Clock reloj = Clock.fixed(
                Instant.parse("2026-12-06T12:00:00Z"),
                ZoneId.of("America/Argentina/Buenos_Aires"));
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate inicio = hoy.plusDays(10);

        Taller taller = new Taller("Java Avanzado", inicio, inicio, 20, hoy);

        assertEquals("Java Avanzado", taller.getNombre());
        assertTrue(taller.estaAbierta(hoy));
    }

    @Test
    void rechazaAltaCuandoFechaLimiteEsPosteriorAFechaInicio() {
        Clock reloj = Clock.fixed(
                Instant.parse("2026-12-06T12:00:00Z"),
                ZoneId.of("America/Argentina/Buenos_Aires"));
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate inicio = hoy.plusDays(10);
        LocalDate limiteInvalido = inicio.plusDays(1);

        assertThrows(TallerException.class, () ->
                new Taller("Java Avanzado", inicio, limiteInvalido, 20, hoy));
    }

    @Test
    void permiteInscribirElMismoDiaDeLaFechaLimite() {
        Clock relojLimite = Clock.fixed(
                Instant.parse("2026-12-16T12:00:00Z"),
                ZoneId.of("America/Argentina/Buenos_Aires"));
        LocalDate hoy = LocalDate.now(relojLimite);
        Taller taller = new Taller("Java Avanzado", hoy.plusDays(5), hoy, 20, hoy.minusDays(10));

        Inscripcion inscripcion = taller.inscribir("Ana Pérez", "12345678", 0, false, hoy);

        assertNotNull(inscripcion);
    }

    @Test
    void rechazaInscribirElDiaSiguienteALaFechaLimite() {
        Clock relojVencido = Clock.fixed(
                Instant.parse("2026-12-17T12:00:00Z"),
                ZoneId.of("America/Argentina/Buenos_Aires"));
        LocalDate hoy = LocalDate.now(relojVencido);
        LocalDate limiteAyer = hoy.minusDays(1);
        Taller taller = new Taller("Java Avanzado", hoy.plusDays(5), limiteAyer, 20, hoy.minusDays(10));

        InscripcionException error = assertThrows(InscripcionException.class, () ->
                taller.inscribir("Ana Pérez", "12345678", 0, false, hoy));

        // UC-002 A6: la fecha límite vencida tiene su propio mensaje.
        assertEquals("La fecha límite de inscripción del taller ya pasó.", error.getMessage());
    }

    // UC-002 BR-005: con el taller cerrado y antes de la fecha límite, la inscripción no se ofrece.
    @Test
    void estaAbiertaAntesDeLaFechaLimiteSiNoSeCerro() {
        Clock reloj = relojDel("2026-12-06T12:00:00Z");
        LocalDate hoy = LocalDate.now(reloj);

        assertTrue(tallerConLimite(hoy, hoy.plusDays(5)).estaAbierta(hoy));
    }

    @Test
    void estaAbiertaElDiaDeLaFechaLimiteSiNoSeCerro() {
        Clock reloj = relojDel("2026-12-06T12:00:00Z");
        LocalDate hoy = LocalDate.now(reloj);

        assertTrue(tallerConLimite(hoy, hoy).estaAbierta(hoy));
    }

    @Test
    void noEstaAbiertaDespuesDeLaFechaLimite() {
        Clock reloj = relojDel("2026-12-06T12:00:00Z");
        LocalDate hoy = LocalDate.now(reloj);

        assertFalse(tallerConLimite(hoy, hoy.minusDays(1)).estaAbierta(hoy));
    }

    // UC-005 BR-002: el cierre deja el taller con la inscripción cerrada.
    @Test
    void cierraElTallerAntesDeLaFechaLimite() {
        Clock reloj = relojDel("2026-12-06T12:00:00Z");
        LocalDate hoy = LocalDate.now(reloj);
        Taller taller = tallerConLimite(hoy, hoy.plusDays(5));

        taller.cerrar(hoy);

        assertTrue(taller.isInscripcionCerrada());
        assertFalse(taller.estaAbierta(hoy));
    }

    @Test
    void cierraElTallerElDiaDeLaFechaLimite() {
        Clock reloj = relojDel("2026-12-06T12:00:00Z");
        LocalDate hoy = LocalDate.now(reloj);
        Taller taller = tallerConLimite(hoy, hoy);

        taller.cerrar(hoy);

        assertTrue(taller.isInscripcionCerrada());
    }

    // UC-005 BR-002: no se cierra un taller cuya fecha límite ya pasó.
    @Test
    void rechazaCerrarDespuesDeLaFechaLimite() {
        Clock reloj = relojDel("2026-12-06T12:00:00Z");
        LocalDate hoy = LocalDate.now(reloj);
        Taller taller = tallerConLimite(hoy, hoy.minusDays(1));

        InscripcionException error = assertThrows(InscripcionException.class, () -> taller.cerrar(hoy));

        assertEquals("La fecha límite de inscripción del taller ya pasó.", error.getMessage());
        assertFalse(taller.isInscripcionCerrada());
    }

    // UC-005 BR-003: un taller con la inscripción cerrada no se vuelve a cerrar.
    @Test
    void rechazaCerrarDosVeces() {
        Clock reloj = relojDel("2026-12-06T12:00:00Z");
        LocalDate hoy = LocalDate.now(reloj);
        Taller taller = tallerConLimite(hoy, hoy.plusDays(5));

        taller.cerrar(hoy);
        InscripcionException error = assertThrows(InscripcionException.class, () -> taller.cerrar(hoy));

        assertEquals("La inscripción del taller ya está cerrada.", error.getMessage());
    }

    // UC-002 A5: un taller cerrado por el bedel no admite inscripciones aunque la fecha límite no haya pasado.
    @Test
    void rechazaInscribirEnUnTallerCerradoAntesDeLaFechaLimite() {
        Clock reloj = relojDel("2026-12-06T12:00:00Z");
        LocalDate hoy = LocalDate.now(reloj);
        Taller taller = tallerConLimite(hoy, hoy.plusDays(5));
        taller.cerrar(hoy);

        InscripcionException error = assertThrows(InscripcionException.class, () ->
                taller.inscribir("Ana Pérez", "12345678", 0, false, hoy));

        assertEquals("La inscripción del taller ya está cerrada.", error.getMessage());
    }

    private static Clock relojDel(String instante) {
        return Clock.fixed(Instant.parse(instante), ZoneId.of("America/Argentina/Buenos_Aires"));
    }

    private static Taller tallerConLimite(LocalDate hoy, LocalDate fechaLimite) {
        return new Taller("Java Avanzado", hoy.plusDays(10), fechaLimite, 20, hoy.minusDays(10));
    }
}

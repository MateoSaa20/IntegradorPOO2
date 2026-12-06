package edu.unam.talleres.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import edu.unam.talleres.UseCase;
import edu.unam.talleres.modelo.ConflictoDeConcurrenciaException;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.repositorio.InscripcionRepository;
import edu.unam.talleres.repositorio.TallerRepository;
import edu.unam.talleres.soporte.TestDeCasoDeUso;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Prueba de concurrencia real, sin mocks: varias transacciones operan a la vez sobre el mismo
 * taller. Las que leen la misma versión compiten al confirmar; el bloqueo optimista de ADR-003
 * hace fallar a las perdedoras y ADR-008 las traduce a una excepción del dominio.
 */
class ConflictoDeConcurrenciaIT extends TestDeCasoDeUso {

    private static final int INTENTOS = 20;

    private static final int OPERACIONES = 8;

    @Autowired
    private TallerRepository talleres;

    @Autowired
    private InscripcionRepository inscripciones;

    @Autowired
    private InscripcionService inscribirService;

    @Autowired
    private CancelacionService cancelarService;

    @Test
    @UseCase(id = "UC-002", scenario = "A4: El taller cambió durante la confirmación", businessRules = {})
    void inscribirTraduceElConflictoDeVersionALaExcepcionDeDominio() throws Exception {
        long conflictos = 0;
        for (int intento = 0; intento < INTENTOS; intento++) {
            Taller taller = taller("Yoga " + intento);
            List<Runnable> operaciones = new ArrayList<>();
            for (int numero = 0; numero < OPERACIONES; numero++) {
                String nombre = "Persona " + numero;
                String documento = String.format("%08d", numero);
                operaciones.add(() -> inscribirService.inscribir(taller.getId(), nombre, documento));
            }

            List<Boolean> resultados = enParalelo(operaciones);
            long exitos = resultados.stream().filter(Boolean::booleanValue).count();
            conflictos += resultados.size() - exitos;
            assertEquals(exitos, inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
        }
        assertTrue(conflictos > 0, "No se observó ningún conflicto de versión real");
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente", businessRules = {"BR-001"})
    void cancelarTraduceElConflictoDeVersionALaExcepcionDeDominio() throws Exception {
        long conflictos = 0;
        for (int intento = 0; intento < INTENTOS; intento++) {
            Taller taller = taller("Yoga " + intento);
            for (int numero = 0; numero < OPERACIONES; numero++) {
                inscribirService.inscribir(taller.getId(), "Persona " + numero, String.format("%08d", numero));
            }
            List<Long> inscripcionesDelTaller = inscripciones.findAll().stream()
                    .filter(inscripcion -> inscripcion.getTaller().getId().equals(taller.getId()))
                    .map(Inscripcion::getId)
                    .toList();
            List<Runnable> operaciones = inscripcionesDelTaller.stream()
                    .map(id -> (Runnable) () -> cancelarService.cancelar(id))
                    .toList();

            List<Boolean> resultados = enParalelo(operaciones);
            long exitos = resultados.stream().filter(Boolean::booleanValue).count();
            conflictos += resultados.size() - exitos;
            assertEquals(exitos,
                    inscripciones.findByTallerAndEstadoOrderByIdAsc(taller, EstadoInscripcion.CANCELADA).size());
            assertEquals(OPERACIONES - exitos,
                    inscripciones.findByTallerAndEstadoOrderByIdAsc(taller, EstadoInscripcion.VIGENTE).size());
        }
        assertTrue(conflictos > 0, "No se observó ningún conflicto de versión real");
    }

    private Taller taller(String nombre) {
        LocalDate hoy = LocalDate.now();
        return talleres.saveAndFlush(new Taller(nombre, hoy.plusDays(30), hoy.plusDays(15), 100, hoy));
    }

    private List<Boolean> enParalelo(List<Runnable> operaciones) throws Exception {
        CyclicBarrier barrera = new CyclicBarrier(operaciones.size());
        ExecutorService ejecutor = Executors.newFixedThreadPool(operaciones.size());
        try {
            List<Future<Boolean>> futuros = new ArrayList<>();
            for (Runnable operacion : operaciones) {
                futuros.add(ejecutor.submit(() -> {
                    barrera.await();
                    try {
                        operacion.run();
                        return true;
                    } catch (ConflictoDeConcurrenciaException ex) {
                        return false;
                    }
                }));
            }
            List<Boolean> resultados = new ArrayList<>();
            for (Future<Boolean> futuro : futuros) {
                resultados.add(futuro.get());
            }
            return resultados;
        } catch (ExecutionException ex) {
            throw new AssertionError("Una operación perdedora no recibió la excepción del dominio", ex.getCause());
        } finally {
            ejecutor.shutdownNow();
        }
    }
}

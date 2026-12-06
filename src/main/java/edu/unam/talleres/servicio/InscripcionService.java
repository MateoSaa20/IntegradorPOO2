package edu.unam.talleres.servicio;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.modelo.ConflictoDeConcurrenciaException;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.repositorio.InscripcionRepository;
import edu.unam.talleres.repositorio.TallerRepository;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class InscripcionService {

    private final TallerRepository talleres;

    private final InscripcionRepository inscripciones;

    private final TransactionTemplate transacciones;

    private final Clock clock;

    public InscripcionService(TallerRepository talleres, InscripcionRepository inscripciones,
            PlatformTransactionManager transactionManager, Clock clock) {
        this.talleres = talleres;
        this.inscripciones = inscripciones;
        this.transacciones = new TransactionTemplate(transactionManager);
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TallerOpcion> talleres() {
        // UC-002 BR-006: la pantalla de inscripción muestra solo los talleres con inscripción abierta.
        LocalDate hoy = LocalDate.now(clock);
        return talleres.findAllByOrderByIdAsc().stream()
                .filter(taller -> taller.estaAbierta(hoy))
                .map(taller -> new TallerOpcion(taller.getId(), taller.getNombre()))
                .toList();
    }

    public void inscribir(Long tallerId, String nombre, String documento) {
        try {
            // ADR-008: la transacción se confirma dentro del servicio para traducir el
            // conflicto de versión que aparece al confirmar (ADR-003).
            transacciones.executeWithoutResult(estado -> inscribirEnTransaccion(tallerId, nombre, documento));
        } catch (ObjectOptimisticLockingFailureException ex) {
            // UC-002 A7: el taller cambió durante la confirmación.
            throw new ConflictoDeConcurrenciaException("El taller cambió y la inscripción no quedó hecha.");
        }
    }

    private void inscribirEnTransaccion(Long tallerId, String nombre, String documento) {
        // UC-002 BR-001: el taller es obligatorio.
        if (tallerId == null) {
            throw new InscripcionException("El taller es obligatorio.");
        }
        Taller taller = talleres.buscarParaInscribir(tallerId)
                .orElseThrow(() -> new InscripcionException("El taller elegido no es válido."));
        String documentoLimpio = documento == null ? "" : documento.strip();
        long vigentes = inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE);
        boolean duplicado = !documentoLimpio.isEmpty() && inscripciones
                .existsByTallerAndDocumentoAndEstado(taller, documentoLimpio, EstadoInscripcion.VIGENTE);
        inscripciones.save(taller.inscribir(nombre, documentoLimpio, vigentes, duplicado, LocalDate.now(clock)));
    }
}

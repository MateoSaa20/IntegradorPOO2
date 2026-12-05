package edu.unam.talleres.servicio;

import java.util.List;

import edu.unam.talleres.dto.InscripcionOpcion;
import edu.unam.talleres.modelo.ConflictoDeConcurrenciaException;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.repositorio.InscripcionRepository;
import edu.unam.talleres.repositorio.TallerRepository;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class CancelacionService {

    private final TallerRepository talleres;

    private final InscripcionRepository inscripciones;

    private final TransactionTemplate transacciones;

    public CancelacionService(TallerRepository talleres, InscripcionRepository inscripciones,
            PlatformTransactionManager transactionManager) {
        this.talleres = talleres;
        this.inscripciones = inscripciones;
        this.transacciones = new TransactionTemplate(transactionManager);
    }

    @Transactional(readOnly = true)
    public List<InscripcionOpcion> vigentes() {
        return inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE).stream()
                .map(inscripcion -> new InscripcionOpcion(inscripcion.getId(),
                        inscripcion.getTaller().getNombre(), inscripcion.getNombre(),
                        inscripcion.getDocumento()))
                .toList();
    }

    public void cancelar(Long inscripcionId) {
        try {
            // ADR-008: la transacción se confirma dentro del servicio para traducir el
            // conflicto de versión que aparece al confirmar (ADR-003).
            transacciones.executeWithoutResult(estado -> cancelarEnTransaccion(inscripcionId));
        } catch (ObjectOptimisticLockingFailureException ex) {
            // UC-003 A1: al confirmar, la inscripción ya no está vigente por conflicto de concurrencia.
            throw new ConflictoDeConcurrenciaException("La inscripción ya no está vigente.");
        }
    }

    private void cancelarEnTransaccion(Long inscripcionId) {
        Inscripcion inscripcion = inscripcionId == null ? null
                : inscripciones.findById(inscripcionId).orElse(null);
        if (inscripcion == null) {
            throw new InscripcionException("La inscripción ya no está vigente.");
        }
        // La cancelación toca el taller en la misma transacción: si otro movimiento
        // lo cambió, la confirmación falla con bloqueo optimista (ADR-003).
        talleres.buscarParaInscribir(inscripcion.getTaller().getId());
        inscripcion.cancelar();
        inscripciones.save(inscripcion);
        // UC-003 BR-003: el lugar vuelve al cupo; la disponibilidad sale de contar
        // las vigentes, sin contador almacenado.
    }
}

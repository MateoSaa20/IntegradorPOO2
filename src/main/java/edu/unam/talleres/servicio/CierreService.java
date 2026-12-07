package edu.unam.talleres.servicio;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.modelo.ConflictoDeConcurrenciaException;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.repositorio.TallerRepository;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class CierreService {

    private final TallerRepository talleres;

    private final TransactionTemplate transacciones;

    private final Clock clock;

    public CierreService(TallerRepository talleres, PlatformTransactionManager transactionManager, Clock clock) {
        this.talleres = talleres;
        this.transacciones = new TransactionTemplate(transactionManager);
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TallerOpcion> talleres() {
        // UC-005 BR-005: la pantalla muestra solo los talleres con inscripción abierta.
        LocalDate hoy = LocalDate.now(clock);
        return talleres.findAllByOrderByIdAsc().stream()
                .filter(taller -> taller.estaAbierta(hoy))
                .map(taller -> new TallerOpcion(taller.getId(), taller.getNombre()))
                .toList();
    }

    public void cerrar(Long tallerId) {
        try {
            // ADR-008 y ADR-011: la transacción se confirma dentro del servicio para
            // traducir el conflicto de versión que aparece al confirmar (ADR-003).
            transacciones.executeWithoutResult(estado -> cerrarEnTransaccion(tallerId));
        } catch (ObjectOptimisticLockingFailureException ex) {
            // UC-005 A5: el taller cambió durante la confirmación.
            throw new ConflictoDeConcurrenciaException("El taller cambió y el cierre no quedó hecho.");
        }
    }

    private void cerrarEnTransaccion(Long tallerId) {
        // UC-005 BR-001: el taller es obligatorio.
        if (tallerId == null) {
            throw new InscripcionException("El taller es obligatorio.");
        }
        Taller taller = talleres.buscarParaCerrar(tallerId)
                .orElseThrow(() -> new InscripcionException("El taller elegido no es válido."));
        taller.cerrar(LocalDate.now(clock));
        // UC-005 BR-004: el cierre no modifica las inscripciones vigentes del taller.
        talleres.save(taller);
    }
}

package edu.unam.talleres.modelo;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Version;

@Entity
public class Taller {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "taller_seq")
    @SequenceGenerator(name = "taller_seq", sequenceName = "taller_seq", allocationSize = 1)
    private Long id;

    @Column(length = 100, nullable = false)
    private String nombre;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(name = "fecha_limite", nullable = false)
    private LocalDate fechaLimite;

    @Column(nullable = false)
    private int cupo;

    @Column(name = "inscripcion_cerrada", nullable = false)
    private boolean inscripcionCerrada;

    @Version
    private long version;

    protected Taller() {
    }

    // UC-001 BR-004: todo taller dado de alta queda abierto y puede cerrarse por UC-005.
    public Taller(String nombre, LocalDate fecha, LocalDate fechaLimite, int cupo, LocalDate fechaAlta) {
        // UC-001 BR-001: el nombre, la fecha de inicio, la fecha límite y el cupo son obligatorios.
        if (nombre == null || nombre.isBlank()) {
            throw new TallerException("El nombre es obligatorio.");
        }
        // UC-001 BR-001: el nombre del taller no puede superar los 100 caracteres.
        if (nombre.strip().length() > 100) {
            throw new TallerException("El nombre no puede tener más de 100 caracteres.");
        }
        if (fecha == null) {
            throw new TallerException("La fecha de inicio es obligatoria.");
        }
        if (fechaLimite == null) {
            throw new TallerException("La fecha límite de inscripción es obligatoria.");
        }
        // UC-001 BR-001: fecha de alta < fecha límite de inscripción <= fecha de inicio.
        if (!fechaAlta.isBefore(fechaLimite) || fechaLimite.isAfter(fecha)) {
            throw new TallerException("La fecha límite de inscripción debe ser posterior a la fecha de alta"
                    + " y no posterior a la fecha de inicio.");
        }
        // UC-001 BR-003: el cupo es un entero mayor que cero y menor o igual a cien.
        if (cupo < 1 || cupo > 100) {
            throw new TallerException("El cupo debe ser un número entero mayor que cero y menor o igual a cien.");
        }
        this.nombre = nombre.strip();
        this.fecha = fecha;
        this.fechaLimite = fechaLimite;
        this.cupo = cupo;
        this.inscripcionCerrada = false;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public boolean isInscripcionCerrada() {
        return inscripcionCerrada;
    }

    public boolean estaAbierta(LocalDate hoy) {
        // UC-002 BR-006: solo se ofrecen los talleres con inscripción abierta a la fecha de hoy.
        // UC-005 BR-005: un taller cerrado o con la fecha límite vencida no se ofrece.
        // UC-002 BR-005: la inscripción está abierta hasta la fecha límite inclusive.
        return !inscripcionCerrada && !hoy.isAfter(this.fechaLimite);
    }

    public void cerrar(LocalDate hoy) {
        // UC-005 BR-003: un taller con la inscripción cerrada no se vuelve a cerrar.
        if (inscripcionCerrada) {
            throw new InscripcionException("La inscripción del taller ya está cerrada.");
        }
        // UC-005 BR-002: el cierre solo se permite hasta la fecha límite inclusive.
        if (hoy.isAfter(this.fechaLimite)) {
            throw new InscripcionException("La fecha límite de inscripción del taller ya pasó.");
        }
        this.inscripcionCerrada = true;
    }

    public Inscripcion inscribir(String nombre, String documento, long vigentes, boolean duplicado,
            LocalDate hoy) {
        // UC-002 A5: no se inscribe si el bedel cerró la inscripción del taller.
        if (inscripcionCerrada) {
            throw new InscripcionException("La inscripción del taller ya está cerrada.");
        }
        // UC-002 A6: no se inscribe si la fecha actual es posterior a la fecha límite.
        if (hoy.isAfter(this.fechaLimite)) {
            throw new InscripcionException("La fecha límite de inscripción del taller ya pasó.");
        }
        // UC-002 BR-002: no se inscribe si las inscripciones vigentes ya cubren el cupo.
        if (vigentes >= this.cupo) {
            throw new InscripcionException("El taller ya no tiene lugar.");
        }
        // UC-002 BR-003: la misma persona no queda dos veces vigente en el mismo taller.
        if (duplicado) {
            throw new InscripcionException("La persona ya está inscripta en el taller.");
        }
        return new Inscripcion(this, nombre, documento);
    }
}

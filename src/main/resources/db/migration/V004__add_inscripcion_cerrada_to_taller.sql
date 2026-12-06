ALTER TABLE taller ADD COLUMN inscripcion_cerrada BOOLEAN;

UPDATE taller SET inscripcion_cerrada = FALSE WHERE inscripcion_cerrada IS NULL;

ALTER TABLE taller ALTER COLUMN inscripcion_cerrada SET NOT NULL;
ALTER TABLE taller ALTER COLUMN inscripcion_cerrada SET DEFAULT FALSE;

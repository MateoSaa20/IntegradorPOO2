# Entity Model

## Entity Relationship Diagram

```mermaid
erDiagram
    TALLER ||--o{ INSCRIPCION : "recibe"
```

### TALLER

Actividad de extensión con nombre, fecha, fecha límite de inscripción y cupo que recibe inscripciones hasta que el bedel cierra su inscripción.

| Attribute | Description | Data Type | Length/Precision | Validation Rules |
|-----------|-------------|-----------|------------------|------------------|
| id | Identificador único del taller | Long | 19 | Primary Key, Sequence |
| nombre | Nombre del taller | String | 100 | Not Null, Max length: 100 |
| fecha | Fecha de inicio del taller | Date | - | Not Null |
| fecha_limite | Fecha límite de inscripción al taller | Date | - | Not Null |
| cupo | Cantidad máxima de inscripciones vigentes | Integer | 10 | Not Null, Min: 1, Max: 100 |
| inscripcion_cerrada | Indica si el bedel cerró la inscripción del taller | Boolean | 1 | Not Null |
| version | Versión para bloqueo optimista | Long | 19 | Not Null |

**Constraints:** La fecha límite de inscripción no puede ser posterior a la fecha de inicio del taller.

### INSCRIPCION

Vínculo entre un participante y un taller, vigente hasta su cancelación.

| Attribute | Description | Data Type | Length/Precision | Validation Rules |
|-----------|-------------|-----------|------------------|------------------|
| id | Identificador único de la inscripción | Long | 19 | Primary Key, Sequence |
| taller_id | Taller al que pertenece la inscripción | Long | 19 | Not Null, Foreign Key (TALLER.id) |
| nombre | Nombre del participante | String | 100 | Not Null, Max length: 100 |
| documento | Documento que identifica al participante | String | 9 | Not Null, Max length: 9 |
| estado | Vigencia de la inscripción | String | 20 | Not Null, Values: VIGENTE, CANCELADA |

**Constraints:** La cantidad de inscripciones en estado VIGENTE de un taller no supera su cupo. El par taller y documento es único entre inscripciones en estado VIGENTE. Solo una inscripción en estado VIGENTE puede pasar a CANCELADA. Un taller con la inscripción cerrada no admite nuevas inscripciones y conserva sus inscripciones vigentes. Un taller solo se cierra hasta su fecha límite de inscripción, inclusive.

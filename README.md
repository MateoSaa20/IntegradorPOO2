# Integrantes del Grupo
Aegerter Valentino

Firka Nicolás 

Mencia Juan Pablo

Saavedra Fabio Mateo

# Talleres — inscripción a talleres de extensión

Aplicación web para la bedelía de la facultad. Reemplaza la planilla de papel: registra cada
taller y cada inscripción, impide superar el cupo y anotar dos veces a la misma persona, y
permite cerrar la inscripción de un taller.

El sistema tiene un solo actor, el **bedel**. No hay usuarios, contraseñas, roles ni inicio de
sesión (`docs/vision.md`, `C-004`).

## Requisitos

- **Java 21**. El `pom.xml` fija `java.version` en 21, así que compila con 21 aunque el JDK
  instalado sea más nuevo.
- No hace falta instalar Maven: el proyecto trae el wrapper `./mvnw`.

## Cómo correrlo

```bash
./mvnw spring-boot:run
```

La aplicación queda en <http://localhost:8080>. La base es **H2 en memoria**: los datos existen
mientras el proceso corre y se pierden al reiniciarlo. El esquema lo crean las migraciones de
Flyway al arrancar (`src/main/resources/db/migration`).

## Cómo probarlo

```bash
./mvnw test      # unitarias del dominio + controladores con MockMvc
./mvnw verify    # lo anterior + las *IT, que levantan el servidor y manejan un navegador real
```

`./mvnw verify` es el comando de referencia: es el que usa la cátedra y el que tiene que quedar en
verde antes de integrar un cambio. Estado actual: **71 pruebas unitarias/MockMvc y 25 de
integración**, todas en verde.

Las `*IT` usan Playwright; la primera corrida descarga el navegador que necesita. Las pruebas
de integración comparten la misma base en memoria, y cada clase limpia sus datos en un
`@BeforeEach` (borra inscripciones y después talleres), así que cada clase se puede correr sola.

## Pantallas

Todas las pantallas se dibujan dentro del marco compartido `layout/marco.jte`, con la barra
lateral de ADR-010.

| Acción | Ruta | Caso de uso |
|--------|------|-------------|
| Inicio | `/` | — |
| Dar de alta un taller | `/talleres/nuevo` | UC-001 |
| Inscribir un participante | `/inscripciones/nueva` | UC-002 |
| Cancelar una inscripción | `/inscripciones/cancelar` | UC-003 |
| Cerrar inscripciones | `/inscripciones/cerrar` | UC-005 |
| Consultar inscriptos | `/talleres` | UC-004 |

## Extensión elegida: UC-005 Cerrar inscripciones

El bedel puede **cerrar** la inscripción de un taller antes de que venza su fecha límite, por
ejemplo cuando ya reunió los participantes que buscaba. Un taller cerrado no recibe nuevas
inscripciones, pero **conserva las inscripciones vigentes**: se siguen consultando por UC-004 y
se pueden cancelar por UC-003. El cierre no se revierte en esta versión.

El cierre es distinto de que venza la fecha límite: son dos motivos para que un taller deje de
aceptar inscripciones. Por eso el sistema los distingue (`inscripcion_cerrada` frente a
`fecha_limite`) y la pantalla muestra el mensaje que corresponde.

La regla que atraviesa todo: **un taller acepta inscripciones solo si no está cerrado y la fecha
de hoy no es posterior a su fecha límite** (`Taller.estaAbierta(hoy)`).

## Decisiones de diseño

Las decisiones están en `docs/adr/` y son vinculantes. Resumen:

| ADR | Decisión |
|-----|----------|
| ADR-001 | La transacción se declara en el servicio de aplicación |
| ADR-002 | El dominio es rico: las reglas de negocio viven en las entidades |
| ADR-003 | El control de concurrencia es optimista (versión en el taller) |
| ADR-004 | Toda pantalla usa el marco compartido — **reemplazada por ADR-010** |
| ADR-005 | Paquetes por capa: `controlador`, `servicio`, `modelo`, `repositorio`, `dto` |
| ADR-006 | La consulta de inscriptos devuelve `Optional`, nunca `null` |
| ADR-007 | El estado de la inscripción es un `enum` persistido como `STRING` |
| ADR-008 | El conflicto de concurrencia se traduce a una excepción del dominio |
| ADR-009 | La fecha actual viene de un `Clock` inyectado, en `America/Argentina/Buenos_Aires` |
| ADR-010 | La barra lateral incorpora "Cerrar inscripciones" |
| ADR-011 | El cierre de inscripción del taller es un booleano |

Tres de ellas merecen una línea extra porque explican código que a primera vista sorprende:

- **ADR-008**: con JPA el conflicto de versión aparece **al confirmar la transacción**, después de
  que termina el método del servicio. Por eso `InscripcionService.inscribir`,
  `CancelacionService.cancelar` y `CierreService.cerrar` manejan su transacción con un
  `TransactionTemplate` en lugar de `@Transactional`: así la confirmación ocurre dentro del método
  y el servicio puede capturar la excepción y lanzar `ConflictoDeConcurrenciaException`. Es la
  única excepción deliberada a ADR-001.
- **ADR-009**: entidades y servicios no llaman a `LocalDate.now()`. La fecha entra como parámetro
  (`LocalDate.now(clock)`) desde los servicios, que reciben el `Clock` por inyección. Eso permite
  probar los bordes de la fecha límite con un `Clock.fixed(...)`.
- **ADR-011**: el cierre es un booleano y no un `enum` (a diferencia de `Inscripcion.estado`,
  ADR-007) porque tiene dos valores y ninguna transición adicional en esta versión. Si algún día
  se agrega la reapertura, la decisión se revisa con una ADR nueva.

## Documentación

`docs/` es la fuente de verdad: el código se deriva de ahí, no al revés.

| Archivo | Contenido |
|---------|-----------|
| `docs/vision.md` | Qué debe hacer el sistema y quién lo usa |
| `docs/requirements.md` | Requisitos funcionales, no funcionales y restricciones |
| `docs/glossary.md` | Términos del dominio, con los sinónimos que no se usan |
| `docs/use_cases.puml` | Diagrama de actores y casos de uso |
| `docs/use_cases/UC-*.md` | Especificación de cada caso de uso: flujos, reglas, poscondiciones |
| `docs/entity_model.md` | Modelo de entidades y reglas de validación |
| `docs/pantalla.md` | Título, logo y estilo del marco |
| `docs/adr/ADR-*.md` | Decisiones de arquitectura |

## Registro de corridas

Los skills de AIUP se ejecutan con `./ejecutar.sh` (ver `Uso_Correcto_Del_(Ejecutar.sh).md`). Cada
corrida deja su salida y su sesión completa en `registro/` y se commitea con el comando en el
mensaje, por ejemplo `/implement UC-002`. `TAREAS.md` es el tablero del trabajo: qué se hizo, con
qué skill y en qué commit.

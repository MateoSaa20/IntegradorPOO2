# Integrador POO II — Lista de tareas

**Proyecto base:** `talleres_clase` — UC-001 a UC-004, ADR-001 a ADR-004, migraciones V001–V002, sin pruebas.

**Extensión elegida:** Cerrar inscripciones (chica) → nuevo **UC-005**
> El bedel cierra la inscripción de un taller antes de la fecha límite; un taller cerrado no recibe inscripciones.

**Por qué esta:** la visión ya dice que el taller "nace abierto", así que "cerrado" es el estado opuesto natural. Se apoya en la fecha límite de la parte 4: *inscripción abierta = no cerrada y hoy ≤ fecha límite*, y se prueba con el mismo `Clock` fijo.

---

## Convenciones

- **Un cambio por vez**, en el orden de esta lista. El siguiente no empieza hasta mergear el anterior.
- **Ciclo de cada cambio:**
  1. 📝 **Commit de docs** (manual): los archivos de `docs/`, `AGENTS.md` o el skill que originan el cambio.
  2. 🤖 **Commit del skill**: con `ejecutar.sh`, que guarda la corrida en `registro/` y commitea con el comando en el mensaje (ej.: `/implement UC-002`). **Un commit por corrida.**
  3. 🔧 **Commit manual**: pruebas o configuración que no sale de un skill.
  4. 🔀 `./mvnw verify` en verde y **merge**.
- **Compuerta de Status:** `/implement` y `/spring-boot-test` frenan si el UC está en `Draft` o `Reviewed`, y ningún skill cambia esa línea. Después de `/use-case-spec`: correr `/spec-review`, corregir y pasar a mano `**Status:** Approved` (📝).
- **Hecha por / Fecha:** completar al terminar cada tarea (`AAAA-MM-DD`).

Íconos de commit: 📝 docs · 🤖 skill (`ejecutar.sh`) · 🔧 manual · 🔀 merge

### Numeración prevista

| Ítem | Número |
|------|--------|
| ADR paquetes por capa | ADR-005 |
| ADR consulta con `Optional` | ADR-006 |
| ADR estado como `enum` | ADR-007 |
| ADR conflicto de concurrencia (complementa ADR-003) | ADR-008 |
| ADR `Clock` inyectado | ADR-009 |
| ADR barra lateral con "Cerrar inscripciones" (reemplaza ADR-004) | ADR-010 |
| ADR cierre de inscripción como booleano y concurrencia de UC-005 | ADR-011 |
| Migración fecha límite | `V003__...sql` |
| Migración cierre de inscripción | `V004__...sql` |
| Caso de uso nuevo | UC-005 Cerrar inscripciones |
| Requisito nuevo | FR-005 |

---

## Semana 1

### Fase 0 — Preparación

| # | Tarea | Skill AIUP | Commit | Hecha por | Fecha |
|---|-------|-----------|--------|-----------|-------|
| 0.1 | Leer `ejecutar.md` y probar `ejecutar.sh` (ver qué argumento lleva `/implement`) | — | — |Saavedra Mateo|2026-12-02|
| 0.2 | Crear `registro/` | — | 🔧 `chore: carpeta registro` |Saavedra Mateo|2026-12-02|
| 0.3 | `pom.xml`: agregar `maven-failsafe-plugin` (para las `*IT`) y la dependencia `archunit-junit5` (test) | — (los skills no tocan el pom) | 🔧 `build: failsafe y archunit` |Saavedra Mateo|2026-12-02 |
| 0.4 | `./mvnw verify` (compila, todavía sin pruebas) + merge | — | 🔀 |Saavedra Mateo |2026-12-02|

### Fase 1 — Paquetes por capa

Hoy: `alta`, `inscribir`, `cancelar`, `consultar`, `inicio`. Ciclo: `alta.Taller` ↔ `inscribir.Inscripcion`.

| # | Tarea | Skill AIUP | Commit | Hecha por | Fecha |
|---|-------|-----------|--------|-----------|-------|
| 1.1 | Escribir `docs/adr/ADR-005.md`: paquetes `controlador`, `servicio`, `modelo`, `repositorio`, `dto` | — (ADR a mano) | 📝 junto con 1.2–1.3 | Saavedra Mateo |2026-12-02|
| 1.2 | `AGENTS.md`: reemplazar "Un paquete por caso de uso" | — | 📝 junto con 1.1 |Saavedra Mateo |2026-12-02|
| 1.3 | `.opencode/skills/implement/SKILL.md`: reemplazar "Un paquete por caso de uso" (sección Backend) y "seguí sus paquetes" | — | 📝 `docs: ADR-005 paquetes por capa` |Saavedra Mateo |2026-12-02|
| 1.4 | Reorganizar el código | `/implement` | 🤖 `/implement` |Saavedra Mateo |2026-12-02|
| 1.5 | Revisar que el diff tenga **solo** clases movidas e imports | — | — |Saavedra Mateo |2026-12-02|
| 1.6 | Prueba ArchUnit: sin ciclos y cada capa usa solo las que le corresponden | — (a mano) | 🔧 `test: ArchUnit capas y ciclos` |Saavedra Mateo |2026-12-02|
| 1.7 | `./mvnw verify` + merge | — | 🔀 |Saavedra Mateo |2026-12-02|

### Fase 2 — Red de pruebas

| # | Tarea | Skill AIUP | Commit | Hecha por | Fecha |
|---|-------|-----------|--------|-----------|-------|
| 2.1 | Unitarias de `Taller`: cupo 1–100, fecha posterior a hoy, inscribir con cupo lleno, documento repetido | — (a mano) | 🔧 `test: unitarias Taller` | Juan Pablo Mencia | 2026-12-05 |
| 2.2 | Unitarias de `Inscripcion`: nace vigente, cancelar vigente, cancelar ya cancelada | — (a mano) | 🔧 `test: unitarias Inscripcion` | Juan Pablo Mencia | 2026-12-05 |
| 2.3 | MockMvc UC-001 (principal, A1, A2) — crea `@UseCase` en `src/main/java` | `/spring-boot-test` | 🤖 `/spring-boot-test UC-001` | Juan Pablo Mencia | 2026-12-05 |
| 2.4 | MockMvc UC-002 (principal, A1–A5) | `/spring-boot-test` | 🤖 `/spring-boot-test UC-002` | Juan Pablo Mencia | 2026-12-05 |
| 2.5 | MockMvc UC-003 (principal, A1, A2) | `/spring-boot-test` | 🤖 `/spring-boot-test UC-003` | Juan Pablo Mencia | 2026-12-05 |
| 2.6 | MockMvc UC-004 (principal, A1, A2) | `/spring-boot-test` | 🤖 `/spring-boot-test UC-004` | Juan Pablo Mencia | 2026-12-05 |
| 2.7 | Playwright UC-001 | `/playwright-test` | 🤖 `/playwright-test UC-001` | Juan Pablo Mencia | 2026-12-05 |
| 2.8 | Playwright UC-002 | `/playwright-test` | 🤖 `/playwright-test UC-002` | Juan Pablo Mencia | 2026-12-05 |
| 2.9 | Playwright UC-003 | `/playwright-test` | 🤖 `/playwright-test UC-003` | Juan Pablo Mencia | 2026-12-05 |
| 2.10 | Playwright UC-004 | `/playwright-test` | 🤖 `/playwright-test UC-004` | Juan Pablo Mencia | 2026-12-05 |
| 2.11 | Limpieza en cada clase (`@BeforeEach`): borrar **inscripciones → talleres**, sin depender de otras clases | — | 🔧 `test: limpieza de datos por clase` (si hubo que ajustar) | Juan Pablo Mencia | 2026-12-05 |
| 2.12 | Si ArchUnit marca `@UseCase` (quedó en `src/main/java`), ajustar la regla | — | — (no aplica: ArchUnit en verde) | Juan Pablo Mencia | 2026-12-05 |
| 2.13 | Auditoría opcional de cobertura de cada UC | `/coverage-check` | — (no escribe archivos) | Juan Pablo Mencia | 2026-12-05 |
| 2.14 | `./mvnw verify` con **todas** las pruebas juntas en verde + merge | — | 🔀 | Juan Pablo Mencia | 2026-12-05 |

> 🏁 **Hito semana 1:** partes 1 y 2 completas.

---

## Semana 2

### Fase 3 — Mejoras del diseño (no cambian la especificación)

**3A — Consulta con `Optional`** (UC-004)

| # | Tarea | Skill AIUP | Commit | Hecha por | Fecha |
|---|-------|-----------|--------|-----------|-------|
| 3A.1 | `ADR-006`: la consulta devuelve `Optional` si el taller no existe | — | 📝 `docs: ADR-006 Optional en consulta` | Valentino | 2026-12-05 |
| 3A.2 | Aplicar | `/implement` | 🤖 `/implement UC-004` | Valentino | 2026-12-05 |
| 3A.3 | Regenerar pruebas afectadas | `/spring-boot-test` | 🤖 `/spring-boot-test UC-004` | Valentino | 2026-12-05 |
| 3A.4 | `./mvnw verify` + merge | — | 🔀 | Valentino | 2026-12-05 |

**3B — Estado como `enum`** (UC-002, UC-003, UC-004 usan `Inscripcion.VIGENTE`)

| # | Tarea | Skill AIUP | Commit | Hecha por | Fecha |
|---|-------|-----------|--------|-----------|-------|
| 3B.1 | `ADR-007`: `enum` con `@Enumerated(EnumType.STRING)`; la columna `estado` no cambia | — | 📝 `docs: ADR-007 estado como enum` | Valentino | 2026-12-05 |
| 3B.2 | Aplicar en inscribir | `/implement` | 🤖 `/implement UC-002` | Valentino | 2026-12-05 |
| 3B.3 | Aplicar en cancelar | `/implement` | 🤖 `/implement UC-003` | Valentino | 2026-12-05 |
| 3B.4 | Aplicar en consultar | `/implement` | 🤖 `/implement UC-004` | Valentino | 2026-12-05 |
| 3B.5 | Verificar que no apareció ninguna migración nueva | — | — (sin migración nueva) | Valentino | 2026-12-05 |
| 3B.6 | Regenerar pruebas que no compilen | `/spring-boot-test` | — (compilaban sin cambios) | Valentino | 2026-12-05 |
| 3B.7 | `./mvnw verify` + merge | — | 🔀 | Valentino | 2026-12-05 |

**3C — Conflicto de concurrencia como excepción del dominio** (controladores de UC-002 y UC-003 capturan `ObjectOptimisticLockingFailureException`)

| # | Tarea | Skill AIUP | Commit | Hecha por | Fecha |
|---|-------|-----------|--------|-----------|-------|
| 3C.1 | `ADR-008` (complementa ADR-003): traducir a una excepción del dominio; el conflicto aparece **al confirmar la transacción**, después de que termina el método del servicio | — | 📝 `docs: ADR-008 conflicto de concurrencia` | Valentino | 2026-12-05 |
| 3C.2 | Aplicar en inscribir | `/implement` | 🤖 `/implement UC-002` | Valentino | 2026-12-05 |
| 3C.3 | Aplicar en cancelar | `/implement` | 🤖 `/implement UC-003` | Valentino | 2026-12-05 |
| 3C.4 | Regenerar las pruebas que simulaban la excepción de Spring (UC-002 A4, UC-003) | `/spring-boot-test` | 🤖 `/spring-boot-test UC-002`, `UC-003` | Valentino | 2026-12-05 |
| 3C.5 | Prueba de concurrencia **real**: dos operaciones simultáneas sobre el mismo taller y verificar qué excepción llega (sin mock) | — (a mano) | 🔧 `test: conflicto de concurrencia real` | Valentino | 2026-12-05 |
| 3C.6 | `./mvnw verify` + merge | — | 🔀 | Valentino | 2026-12-05 |

### Fase 4 — Fecha límite de inscripción

| # | Tarea | Skill AIUP | Commit | Hecha por | Fecha |
|---|-------|-----------|--------|-----------|-------|
| 4.1 | UC-001: fecha de alta < fecha límite ≤ fecha de inicio (BR-001 y formulario) | `/use-case-spec` | 🤖 `/use-case-spec UC-001` |Saavedra Mateo |2026-12-06|
| 4.2 | UC-002: inscribir hasta la fecha límite inclusive; paso 2 muestra solo talleres con inscripción abierta | `/use-case-spec` | 🤖 `/use-case-spec UC-002` |Saavedra Mateo |2026-12-06|
| 4.3 | Agregar `fecha_limite` a TALLER | `/entity-model` | 🤖 `/entity-model` |Saavedra Mateo |2026-12-06|
| 4.4 | Revisar UC-001, UC-002 y el modelo | `/spec-review` | — (solo informa) |Saavedra Mateo |2026-12-06|
| 4.5 | Corregir lo que marque y dejar UC-001/UC-002 en `Approved` | — | 📝 `docs: UC-001 y UC-002 aprobados` |Saavedra Mateo |2026-12-06|
| 4.6 | `ADR-009`: `Clock` inyectado (`America/Argentina/Buenos_Aires`), sin `LocalDate.now()` en entidades (hoy está en `Taller`) | — | 📝 `docs: ADR-009 Clock inyectado` |Saavedra Mateo |2026-12-06|
| 4.7 | Implementar alta (migración `V003` nueva, con valor para los talleres existentes) | `/implement` | 🤖 `/implement UC-001` |Saavedra Mateo |2026-12-06|
| 4.8 | Implementar inscribir | `/implement` | 🤖 `/implement UC-002` |Saavedra Mateo |2026-12-06|
| 4.9 | Revisar: V001/V002 intactas y sin `LocalDate.now()` en entidades | — | — |Saavedra Mateo |2026-12-06|
| 4.10 | Regenerar MockMvc (cambió el constructor de `Taller`) | `/spring-boot-test` | 🤖 `/spring-boot-test UC-001` … `UC-004` (los que no compilen) |Saavedra Mateo |2026-12-06|
| 4.11 | Regenerar Playwright afectadas | `/playwright-test` | 🤖 `/playwright-test UC-001`, `UC-002` |Saavedra Mateo |2026-12-06|
| 4.12 | Unitarias con `Clock` fijo: límite = inicio, inscribir el día del límite y el día siguiente | — (a mano) | 🔧 `test: bordes de fecha límite` |Saavedra Mateo |2026-12-06|
| 4.13 | `./mvnw verify` + merge | — | 🔀 |Saavedra Mateo |2026-12-06|

### Fase 5 — Extensión: Cerrar inscripciones (UC-005)

| # | Tarea | Skill AIUP | Commit | Hecha por | Fecha |
|---|-------|-----------|--------|-----------|-------|
| 5.1 | `docs/vision.md`: sección "El cierre de inscripciones" y el bedel con la acción nueva | — | 📝 `docs: visión — cerrar inscripciones` | Nicolas Firka | 2026-12-06 |
| 5.2 | Requisito FR-005 y glosario (taller cerrado) | `/requirements` | 🤖 `/requirements` | Nicolas Firka | 2026-12-06 |
| 5.3 | Agregar UC-005 al diagrama (`use_cases.puml`); de ahí sale el nombre del archivo | `/use-case-diagram` | 🤖 `/use-case-diagram` | Nicolas Firka | 2026-12-06 |
| 5.4 | Nuevo UC-005: solo antes de la fecha límite, no se cierra dos veces | `/use-case-spec` | 🤖 `/use-case-spec UC-005` | Nicolas Firka | 2026-12-06 |
| 5.5 | UC-002: un taller cerrado no se ofrece ni recibe inscripciones | `/use-case-spec` | 🤖 `/use-case-spec UC-002` | Nicolas Firka | 2026-12-06 |
| 5.6 | Agregar el cierre a TALLER (ej. `inscripcion_cerrada`) | `/entity-model` | 🤖 `/entity-model` | Nicolas Firka | 2026-12-06 |
| 5.7 | Revisar | `/spec-review` | — (solo informa) | Nicolas Firka | 2026-12-06 |
| 5.8 | Corregir y dejar UC-005/UC-002 en `Approved` | — | 📝 `docs: UC-005 y UC-002 aprobados` | Nicolas Firka | 2026-12-06 |
| 5.9 | `ADR-010` (reemplaza ADR-004): tabla de la barra lateral con "Cerrar inscripciones" (ruta y `activo` nuevos); marcar ADR-004 como reemplazada | — | 📝 `docs: ADR-010 barra lateral` | Nicolas Firka | 2026-12-06 |
| 5.10 | Implementar UC-005 (migración `V004` nueva, valor por defecto "abierto") | `/implement` | 🤖 `/implement UC-005` | Nicolas Firka | 2026-12-06 |
| 5.11 | Implementar UC-002 modificado | `/implement` | 🤖 `/implement UC-002` | Nicolas Firka | 2026-12-06 |
| 5.12 | Unitarias de "inscripción abierta" (cerrado/abierto × antes/después del límite) | — (a mano) | 🔧 `test: unitarias cierre de inscripción` | Nicolas Firka | 2026-12-06 |
| 5.13 | MockMvc UC-005 y UC-002 | `/spring-boot-test` | 🤖 `/spring-boot-test UC-005`, `UC-002` | Nicolas Firka | 2026-12-06 |
| 5.14 | Playwright UC-005 y UC-002 | `/playwright-test` | 🤖 `/playwright-test UC-005`, `UC-002` | Nicolas Firka | 2026-12-06 |
| 5.15 | Si se aplica un patrón de diseño, justificarlo (README o ADR) | — | 📝 (si corresponde) | Nicolas Firka | 2026-12-06 |
| 5.16 | `./mvnw verify` + merge | — | 🔀 | Nicolas Firka | 2026-12-06 |

### Fase 6 — Cierre y entrega

| # | Tarea | Skill AIUP | Commit | Hecha por | Fecha |
|---|-------|-----------|--------|-----------|-------|
| 6.1 | `README.md`: descripción, cómo correrlo y probarlo, extensión elegida, decisiones de diseño (links a ADR-005…010) | — | 🔧 `docs: README` | Juan Pablo Mencia | 2026-12-06 |
| 6.2 | `./mvnw verify` completo, incluidas las `*IT`, sin errores | — | — | Juan Pablo Mencia | 2026-12-06 |
| 6.3 | Control como el del docente: `/implement` en UC-001…UC-005; que no haya diferencias de comportamiento con `docs/` (descartar el diff si es solo formato) | `/implement` | 🤖 UC-001…005: solo UC-002 (binding de A2) y UC-005 (marcas) cambiaron | Juan Pablo Mencia | 2026-12-06 |
| 6.4 | Auditoría final de cobertura por UC | `/coverage-check` | — | Juan Pablo Mencia | 2026-12-06 |
| 6.5 | `registro/` tiene salida y sesión de cada corrida | — | — | Juan Pablo Mencia | 2026-12-06 |
| 6.6 | Historial: cada 🤖 tiene su 📝 anterior | — | — | Juan Pablo Mencia | 2026-12-06 |
| 6.7 | UC-001: el nombre del taller no supera los 100 caracteres (BR-001 y A1, mensaje exacto) | `/use-case-spec` | 🤖 `/use-case-spec UC-001` (`1f90d9c`) | Juan Pablo Mencia | 2026-12-06 |
| 6.8 | UC-002: documento ≤ 9 y nombre ≤ 100 caracteres (BR-001 y A2, mensajes exactos) | `/use-case-spec` | 🤖 `/use-case-spec UC-002` (`8626c7e`) | Juan Pablo Mencia | 2026-12-06 |
| 6.9 | Modelo de entidades: largos máximos como regla de validación, sin perder Length/Precision | `/entity-model` | 🤖 `/entity-model` (`f8276fc`, `7cb932b`) | Juan Pablo Mencia | 2026-12-06 |
| 6.10 | Revisar UC-001, UC-002 y el modelo, y corregir los warnings (C-005 en UC-001, validación en el paso 5 de UC-002) | `/spec-review`, `/use-case-spec` | 🤖 `cc5a84c`, `505727c`, `07b3864`; revisión final `c3f644b`: Ready for Approved, lint en 0 | Juan Pablo Mencia | 2026-12-07 |
| 6.11 | Implementar el largo máximo en `Taller` | `/implement` | 🤖 `/implement UC-001` (`b04f2f3`) | Juan Pablo Mencia | 2026-12-07 |
| 6.12 | Implementar el largo máximo en `Inscripcion` | `/implement` | 🤖 `/implement UC-002` (`e9a59e6`) | Juan Pablo Mencia | 2026-12-07 |
| 6.13 | MockMvc de los bordes de largo (100/101 y 9/10) | `/spring-boot-test` | 🤖 `/spring-boot-test UC-001` (`8aa167b`), `UC-002` (`d5db106`) | Juan Pablo Mencia | 2026-12-07 |
| 6.14 | `./mvnw verify` completo: 76 pruebas + 25 IT en verde | — | — | Juan Pablo Mencia | 2026-12-07 |
| 6.15 | Corrida de OpenCode del mismo `/spec-review` de 6.10, que se creyó cortada y terminó después: agregó su salida al final de `registro/060-…txt` (el archivo quedó con las dos corridas) y su `.export.json` | `/spec-review` | 🤖 `eb486f2` (sin cambios en el proyecto) | Juan Pablo Mencia | 2026-12-07 |
| 6.16 | Corrida 067: `maxlength="100"` en el nombre del formulario de alta | `/implement` | 🤖 `/implement UC-001` (`baa9697`) | Juan Pablo Mencia | 2026-12-07 |
| 6.17 | Corrida 068: `maxlength="100"` en el nombre y `maxlength="9"` en el documento del formulario de inscripción | `/implement` | 🤖 `/implement UC-002` (`0e5f9a3`) | Juan Pablo Mencia | 2026-12-07 |
| 6.18 | Corridas 069 y 070: pruebas de largo de UC-001 y UC-002 (ya estaban desde 6.13) | `/spring-boot-test` | 🤖 `/spring-boot-test UC-001` (`4c86dd8`), `UC-002` (`c7edcf6`), ambas sin cambios en el proyecto | Juan Pablo Mencia | 2026-12-07 |
| 6.19 | Merge final y entrega | — | 🔀 push de `main` a `origin` | Juan Pablo Mencia | 2026-12-07 |

> 🏁 **Hito semana 2:** partes 3, 4 y 5 completas y entregadas.

# Use Case: Cerrar inscripciones

## Overview

**Use Case ID:** UC-005  
**Use Case Name:** Cerrar inscripciones  
**Primary Actor:** Bedel  
**Goal:** Cerrar la inscripción de un taller hasta la fecha límite para que no reciba nuevas inscripciones  
**Trigger:** El bedel solicita cerrar la inscripción de un taller de extensión  
**Status:** Approved  

**Requirements:** [FR-005, NFR-001, NFR-002, C-001, C-002, C-003, C-004, C-005, C-006](../requirements.md)

## Preconditions

- Existe al menos un taller dado de alta por UC-001.

## Main Success Scenario

1. El bedel solicita cerrar la inscripción de un taller.
2. El sistema muestra solo los talleres con inscripción abierta a la fecha de hoy, es decir, los que no están cerrados y cuya fecha límite de inscripción es hoy o posterior.
3. El bedel elige el taller y confirma el cierre.
4. El sistema verifica que el taller siga con inscripción abierta, registra el cierre y muestra la confirmación.

## Alternative Flows

### A1: No hay talleres para cerrar

**Trigger:** Ningún taller tiene la inscripción abierta a la fecha de hoy (step 2)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que no hay talleres para cerrar.
2. Use case ends.

### A2: Datos faltantes o inválidos

**Trigger:** Falta el taller o el taller elegido no es válido (step 3)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que el taller es obligatorio o que el taller elegido no es válido, sin perder los datos ingresados.
2. Use case continues at step 3.

### A3: El taller ya está cerrado

**Trigger:** El taller elegido ya tiene la inscripción cerrada al confirmar (step 4)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que la inscripción del taller ya está cerrada.
2. Use case ends.

### A4: La fecha límite de inscripción ya pasó

**Trigger:** La fecha actual ya es posterior a la fecha límite de inscripción del taller (step 4)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que la fecha límite de inscripción del taller ya pasó.
2. Use case ends.

### A5: El taller cambió durante la confirmación

**Trigger:** El taller cambió entre la elección y la confirmación y el cierre no puede decidirse sobre datos actualizados (step 4)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que el taller cambió y el cierre no quedó hecho.
2. Use case ends.

### A6: El bedel abandona el cierre

**Trigger:** El bedel decide no cerrar la inscripción de ningún taller (step 3)  
**Flow:**

1. El sistema descarta el cierre.
2. Use case ends.

## Postconditions

### Success Postconditions

- El taller queda con la inscripción cerrada.
- El taller no admite nuevas inscripciones.
- Las inscripciones vigentes del taller se conservan.

### Failure Postconditions

- Ningún taller cambia de estado.
- Las inscripciones vigentes existentes no se modifican.

## Business Rules

### BR-001: Datos obligatorios

El taller es obligatorio para cerrar su inscripción.

### BR-002: Cierre hasta la fecha límite inclusive

Un taller puede cerrarse mientras su inscripción esté abierta, es decir, mientras no esté cerrado y la fecha actual sea anterior o igual a su fecha límite de inscripción. Si la fecha actual es posterior, el taller no se cierra.

### BR-003: No se cierra dos veces

Un taller con la inscripción cerrada no se vuelve a cerrar.

### BR-004: El cierre no modifica las inscripciones vigentes

Las inscripciones vigentes del taller siguen vigentes después del cierre y se siguen consultando y cancelando por UC-003 y UC-004.

### BR-005: Talleres ofrecidos para cerrar

La pantalla de cierre muestra solo los talleres con inscripción abierta a la fecha de hoy. Un taller cerrado o con la fecha límite vencida no se ofrece para elegir.

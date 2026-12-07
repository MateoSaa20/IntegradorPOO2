# Use Case: Inscribir un participante

## Overview

**Use Case ID:** UC-002  
**Use Case Name:** Inscribir un participante  
**Primary Actor:** Bedel  
**Goal:** Inscribir a un participante en un taller para que quede como inscripto vigente  
**Trigger:** Un participante pide inscribirse en un taller de extensión  
**Status:** Approved  

**Requirements:** [FR-002, NFR-001, NFR-002, C-001, C-002, C-003, C-004, C-005, C-006](../requirements.md)

## Preconditions

- Existe al menos un taller dado de alta por UC-001.

## Main Success Scenario

1. El bedel solicita inscribir un participante.
2. El sistema muestra solo los talleres con inscripción abierta, es decir, aquellos que no están cerrados y cuya fecha límite de inscripción es hoy o posterior.
3. El bedel elige el taller e ingresa el nombre y el documento del participante.
4. El bedel confirma la inscripción.
5. El sistema verifica que el taller siga con inscripción abierta, valida que el nombre y el documento estén completos, que el nombre no tenga más de 100 caracteres y que el documento no tenga más de 9 caracteres, deja la inscripción en estado vigente y muestra la confirmación.

## Alternative Flows

### A1: No hay talleres con inscripción abierta

**Trigger:** Ningún taller tiene la inscripción abierta a la fecha de hoy (step 2)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que no hay talleres con inscripción abierta.
2. Use case ends.

### A2: Datos faltantes o inválidos

**Trigger:** Faltan datos o algún dato es inválido, incluido un documento de más de 9 caracteres o un nombre de participante de más de 100 caracteres (step 5)  
**Flow:**

1. El sistema muestra un mensaje en español que indica qué dato falta o es inválido, sin perder los datos ingresados. Cuando el documento supera los 9 caracteres, el mensaje es: «El documento no puede tener más de 9 caracteres.» Cuando el nombre del participante supera los 100 caracteres, el mensaje es: «El nombre no puede tener más de 100 caracteres.»
2. Use case continues at step 3.

### A3: Cupo completo

**Trigger:** Las inscripciones vigentes ya cubren el cupo del taller (step 5)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que el taller ya no tiene lugar.
2. Use case ends.

### A4: Documento ya inscripto

**Trigger:** El documento ya tiene una inscripción vigente en el taller (step 5)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que la persona ya está inscripta en el taller.
2. Use case ends.

### A5: El taller ya fue cerrado por el bedel

**Trigger:** El taller elegido ya tiene la inscripción cerrada al confirmar (step 5)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que la inscripción del taller ya está cerrada.
2. Use case ends.

### A6: La fecha límite de inscripción ya pasó

**Trigger:** La fecha actual ya es posterior a la fecha límite de inscripción del taller (step 5)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que la fecha límite de inscripción del taller ya pasó.
2. Use case ends.

### A7: El taller cambió durante la confirmación

**Trigger:** El taller cambió entre la elección y la confirmación y la inscripción no puede decidirse sobre datos actualizados (step 5)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que el taller cambió y la inscripción no quedó hecha.
2. Use case ends.

### A8: El bedel abandona la inscripción

**Trigger:** El bedel decide no inscribir al participante (step 3)  
**Flow:**

1. El sistema descarta los datos ingresados.
2. Use case ends.

## Postconditions

### Success Postconditions

- El participante queda como inscripto vigente en el taller elegido.
- El taller tiene un lugar disponible menos.

### Failure Postconditions

- No se crea ninguna inscripción.
- Las inscripciones vigentes existentes no se modifican.

## Business Rules

### BR-001: Datos obligatorios

El taller, el nombre y el documento son obligatorios para inscribir un participante. El documento no puede tener más de 9 caracteres; si los supera, el sistema rechaza la inscripción con el mensaje «El documento no puede tener más de 9 caracteres.» El nombre del participante no puede tener más de 100 caracteres; si los supera, el sistema rechaza la inscripción con el mensaje «El nombre no puede tener más de 100 caracteres.»

### BR-002: Cupo

No se inscribe si las inscripciones vigentes ya cubren el cupo del taller.

### BR-003: Sin duplicados

La misma persona no queda dos veces vigente en el mismo taller. La persona se reconoce por el documento.

### BR-004: La inscripción nace vigente

Toda inscripción creada queda en estado vigente.

### BR-005: Inscripción abierta hasta la fecha límite inclusive

Un taller admite inscripciones mientras no esté cerrado y la fecha actual sea anterior o igual a su fecha límite de inscripción. Si el taller está cerrado o la fecha actual es posterior, el taller no admite inscripciones. El cierre de la inscripción se rige por UC-005.

### BR-006: Talleres ofrecidos para inscribir

La pantalla de inscripción muestra solo los talleres con inscripción abierta a la fecha de hoy. Un taller cerrado o con la fecha límite vencida no se ofrece para elegir.

# Use Case: Dar de alta un taller

## Overview

**Use Case ID:** UC-001  
**Use Case Name:** Dar de alta un taller  
**Primary Actor:** Bedel  
**Goal:** Dar de alta un taller abierto para que pueda recibir inscripciones  
**Trigger:** El bedel solicita dar de alta un taller de extensión  
**Status:** Approved  

**Requirements:** [FR-001, NFR-001, NFR-002, C-001, C-002, C-003, C-004, C-005](../requirements.md)

## Preconditions

_Ninguna — el bedel puede dar de alta un taller en cualquier momento._

## Main Success Scenario

1. El bedel solicita dar de alta un taller.
2. El sistema muestra el formulario de alta con nombre, fecha de inicio, fecha límite de inscripción y cupo.
3. El bedel ingresa el nombre, la fecha de inicio, la fecha límite de inscripción y el cupo del taller.
4. El bedel confirma el alta.
5. El sistema valida los datos y la coherencia de las fechas, da de alta el taller en estado abierto y muestra la confirmación.

## Alternative Flows

### A1: Datos faltantes o inválidos

**Trigger:** Faltan datos o algún dato es inválido, incluido un nombre de taller de más de 100 caracteres (step 5)  
**Flow:**

1. El sistema muestra un mensaje en español que indica qué dato falta o es inválido, sin perder los datos ingresados. Cuando el nombre del taller supera los 100 caracteres, el mensaje es: «El nombre no puede tener más de 100 caracteres.»
2. Use case continues at step 3.

### A2: Fechas incoherentes

**Trigger:** No se cumple que la fecha de alta < la fecha límite de inscripción <= la fecha de inicio (step 5)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que la fecha límite de inscripción debe ser posterior a la fecha de alta y no posterior a la fecha de inicio, sin perder los datos ingresados.
2. Use case continues at step 3.

### A3: El bedel abandona el alta

**Trigger:** El bedel decide no dar de alta el taller (step 3)  
**Flow:**

1. El sistema descarta los datos ingresados.
2. Use case ends.

## Postconditions

### Success Postconditions

- El taller queda dado de alta en estado abierto con su nombre, fecha de inicio, fecha límite de inscripción y cupo.
- El taller puede recibir inscripciones.

### Failure Postconditions

- No se crea ningún taller.
- Los talleres ya existentes no se modifican.

## Business Rules

### BR-001: Datos obligatorios y fechas coherentes

El nombre, la fecha de inicio, la fecha límite de inscripción y el cupo son obligatorios para dar de alta un taller. El nombre del taller no puede superar los 100 caracteres; si los supera, el sistema rechaza el alta con el mensaje «El nombre no puede tener más de 100 caracteres.» Debe cumplirse que la fecha de alta < la fecha límite de inscripción <= la fecha de inicio, donde la fecha de alta es el día en que se da de alta el taller.

### BR-002: Formato de las fechas

La fecha de inicio y la fecha límite de inscripción se cargan con formato dd/mm/aaaa.

### BR-003: Cupo

El cupo es un número entero mayor que cero y menor o igual a cien.

### BR-004: El taller nace abierto

Todo taller dado de alta queda en estado abierto y puede recibir inscripciones. El bedel puede cerrar su inscripción por UC-005.

# Analyze final de spec-005 (`/speckit-analyze`, segunda pasada)

**Fecha**: 2026-11-21 · **Ámbito**: `specs/005-registro-ejecucion-orden/` (`spec.md`, `plan.md`,
`tasks.md`) frente a la constitución 1.2.0 · **Responsable**: Francisco Torres (con Claude Code,
siguiendo `.claude/skills/speckit-analyze`, Spec Kit 1.0.7) · **Revisor**: Izan Ruzafa.

Primera pasada: `memoria/03-analyze-spec-005.md` (2026-10-23, commit `4400986`). Esta segunda
pasada se hace sobre `main` (`e06e058`) después de la implementación (PR #5) y de los dos
converge (2026-11-12 y 2026-11-19, acuerdo R4), como pide el enunciado (§5.2).

## Comando utilizado

```text
/speckit-analyze spec-005 (registro de la ejecución), pasada final tras la implementación y los
converge del 12 y el 19 de noviembre: comprobar que spec.md, plan.md y tasks.md siguen
describiendo la misma solución, en especial las decisiones del plan escritas cuando 002, 003 y
006 aún no estaban en main.
```

## Procedimiento

1. Cobertura mecánica con un script (criterios `HU-05-CAm` frente a los bloques de tarea y a los
   identificadores de las pruebas; FR/SC; rutas citadas; marcadores pendientes).
2. Lectura de lo que ha cambiado desde la primera pasada (`git diff 4400986 HEAD`): `plan.md` no
   se ha modificado desde el 23 de octubre; `spec.md` solo en su línea de estado; `tasks.md`
   recoge las fases de implementación y dos de convergencia.
3. Contraste de cada decisión del plan con el código actual (`EjecucionService`,
   `EjecucionDto`, `EjecucionOrdenPagina.jsx`, `EjecucionTest`).

## Hallazgos

| ID | Categoría | Gravedad | Ubicación | Resumen | Recomendación |
|---|---|---|---|---|---|
| I1 | Desfase | MEDIA | `plan.md` decisión 8 | Describe `@MockitoBean` de `OrdenesService`, `PlanesService`, `LecturasContadorService` y `AveriasService` y la tolerancia a `UnsupportedOperationException`. Se retiraron en el primer converge (T032–T034) y con T022 de spec-006: no queda ningún simulacro ni tolerancia en `ejecucion` | Reescribir la decisión como histórica y decir que las pruebas usan los servicios reales |
| I2 | Inconsistencia | MEDIA | `spec.md` (casos límite); `plan.md` decisión 1; prueba `hu05_ca13_activoDeBajaNoSeInicia` | Una orden de un activo dado de baja no se puede iniciar (409, B4 de spec-003; F1 del primer converge, T033, que además movió `marcarEnCurso` antes de guardar el registro). Está probado bajo CA13, pero ni la spec ni el plan lo dicen | Añadir el caso límite a la spec y el orden de las operaciones al plan |
| I3 | Inconsistencia | MEDIA | `plan.md` decisión 7 | El campo de lectura de horas se muestra «si el plan es por horas», pero el plan no dice de dónde lo sabe la pantalla. Desde el acuerdo R4 (2026-11-19) lo dice `EjecucionDto.planPorHoras` (contrato 05) | Nombrar `planPorHoras` en la decisión 7 y en la fila CA10 de la trazabilidad |
| G1 | Cobertura | BAJA | `spec.md` SC-001; `tasks.md` | SC-001 («registra y cierra una orden de 5 puntos y 2 repuestos en menos de 3 minutos») no tiene tarea de medición; se valoró en el recorrido del quickstart (T030) | Aceptado: es un tiempo de uso de una persona, no una obligación técnica medible por prueba |
| I4 | Desfase | BAJA | `spec.md`, línea de estado | Solo menciona el converge del 12 de noviembre; falta el del 19 (R4) | Completar la línea de estado |

No se han encontrado duplicidades, ambigüedades sin medida, marcadores pendientes ni conflictos
con la constitución.

### Hallazgos de la primera pasada

| ID | Estado |
|---|---|
| H1, H2, H3 | Resueltos (H1: `hu05_ca5_tripleExactoSinConfirmacion`; H2: `UsoRepuestoVerificador` en `ejecucion`; H3: aplicado en `tasks.md`) |

## Cobertura

| Clave | ¿Tarea? | Tareas | Prueba |
|---|---|---|---|
| HU-05-CA1…CA14 | Sí (14/14) | T004–T028, T031–T036 | Backend 14/14 (`EjecucionTest`), frontend 11/14 (CA12–CA14 son reglas del servidor) |
| FR-001…FR-008 | Sí (8/8, a través de sus criterios: FR-001→CA1, FR-002→CA2–CA4, FR-003→CA6–CA9, FR-004/FR-005→CA2/CA5/CA14, FR-006→CA10, FR-007→CA11, FR-008→CA12/CA13) | — | — |
| SC-001…SC-003 | SC-002 → CA3/CA5 y SC-003 → CA13 (con sus tareas y pruebas); SC-001 (tiempo de una persona) sin tarea de medición, ver G1 | T007, T009, T010, T014, T028, T033 | `hu05_ca3_*`, `hu05_ca5_*`, `hu05_ca13_*` |

**Tareas sin requisito**: ninguna. **Rutas de código citadas**: 12, todas existen.

## Métricas

- Requisitos: 14 criterios, 8 FR y 3 SC · Tareas: 36 (36 cerradas).
- Cobertura: 100 % de los criterios con tarea y con prueba automática.
- Ambigüedades: 0 · Duplicidades: 0 · Críticos: 0 · Altos: 0.
- Hallazgos: 5 (3 MEDIA, 2 BAJA); 4 corregidos y 1 aceptado (G1). Todos son documentales: el código ya hace lo correcto.

## Remediación aplicada (2026-11-21)

- I1: `plan.md`, decisión 8.
- I2: `spec.md`, caso límite nuevo; `plan.md`, decisión 1.
- I3: `plan.md`, decisión 7 y fila CA10.
- I4: `spec.md`, línea de estado.
- G1: aceptado, con la justificación de la tabla.

**Comprobación tras los ajustes**: la cobertura mecánica se repite y sigue limpia (14/14
criterios con tarea y prueba, 0 rutas inexistentes, 0 marcadores). No queda ningún hallazgo
abierto. Resultado final: **sin hallazgos pendientes**.

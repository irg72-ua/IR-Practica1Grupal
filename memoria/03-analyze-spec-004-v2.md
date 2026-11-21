# Analyze final de spec-004 (`/speckit-analyze`, segunda pasada)

**Fecha**: 2026-11-21 · **Ámbito**: `specs/004-consulta-ordenes-tecnico/` (`spec.md`, `plan.md`,
`tasks.md`) frente a la constitución 1.2.0 · **Responsable**: Francisco Torres (con Claude Code,
siguiendo `.claude/skills/speckit-analyze`, Spec Kit 1.0.7) · **Revisor**: Izan Ruzafa.

Primera pasada: `memoria/03-analyze-spec-004.md` (2026-10-23, commit `1d8533d`). Esta segunda
pasada se hace sobre `main` (`e06e058`) después de los dos converge (2026-11-12 y 2026-11-19),
como pide el enunciado (§5.2: repetir analyze tras los ajustes y conservar el informe inicial y
el final).

## Comando utilizado

```text
/speckit-analyze spec-004 (consulta de órdenes del técnico), pasada final tras los converge del
12 y el 19 de noviembre: comprobar que spec.md, plan.md y tasks.md siguen describiendo la misma
solución (criterios sin tareas, tareas sin requisito, reglas contradictorias, decisiones del plan
desfasadas y dependencias con spec-003 y spec-005).
```

## Procedimiento

1. Cobertura mecánica con un script (criterios `HU-04-CAm` de `spec.md` frente a los bloques de
   tarea de `tasks.md`, con rangos «CA6–CA8» expandidos, y frente a los identificadores de las
   pruebas del backend y del frontend; FR/SC; rutas de código citadas; marcadores pendientes).
2. Lectura de lo que ha cambiado desde la primera pasada (`git diff 1d8533d HEAD` sobre la
   carpeta de la spec) y contraste de cada cambio con los otros dos documentos y con el código.
3. Revisión de los hallazgos de la primera pasada (A1–A4).

## Hallazgos

| ID | Categoría | Gravedad | Ubicación | Resumen | Recomendación |
|---|---|---|---|---|---|
| I1 | Inconsistencia | MEDIA | `spec.md` (casos límite); `plan.md` (decisiones 4 y 6, trazabilidad CA3); `tasks.md` T038 | El segundo converge añadió `activoDeBaja` en la lista y el detalle, la marca «Activo de baja» y el botón «Iniciar» desactivado (T038, prueba `hu04_ca3_activoDeBaja`), pero la spec solo dice que la orden «se sigue mostrando con su ubicación» y el plan no lo menciona | Completar el caso límite de la spec y las decisiones del plan con lo ya acordado (B3 de spec-003, R6) |
| I2 | Inconsistencia | BAJA | `plan.md` decisión 8 | Dice que la interfaz muestra el `mensaje` del backend; el cliente lo expone en `ErrorApi.message`. Esa confusión fue el origen de F1 del primer converge (alerta vacía) | Nombrar el campo que se lee en el frontend |
| G1 | Cobertura | BAJA | `spec.md` SC-001; `tasks.md` | SC-001 («identifica su siguiente orden en menos de 10 s») no tiene tarea de medición; se valoró en el recorrido V1 del quickstart (T034) | Aceptado: es un tiempo de uso de una persona, no una obligación técnica medible por prueba |
| I3 | Desfase | BAJA | `plan.md` decisión 6 | «Si la ruta de 005 aún no existe, React Router muestra su página estándar»: spec-005 está en `main` desde la PR #5 | Actualizar la frase |

No se han encontrado duplicidades, ambigüedades sin medida, marcadores pendientes ni conflictos
con la constitución.

### Hallazgos de la primera pasada

| ID | Estado |
|---|---|
| A1 (ALTA) | Resuelto: prueba `hu04_ca4_detalleDeOrdenCerradaDevuelve404` en verde |
| A2, A3, A4 (BAJA) | Aceptados en su día sin cambio; siguen siendo válidos |

## Cobertura

| Clave | ¿Tarea? | Tareas | Prueba |
|---|---|---|---|
| HU-04-CA1…CA10 | Sí (10/10) | T006–T030, T037–T038 | Backend 10/10 (`MisOrdenesTest`), frontend 9/10 (CA1 solo en backend: el orden lo decide el servidor) |
| FR-001…FR-008 | Sí (8/8, a través de sus criterios: FR-001→CA1/CA4, FR-002→CA1/CA2, FR-003→CA3, FR-004→CA5, FR-005→CA6, FR-006→CA4/CA7, FR-007→CA9/CA10, FR-008→T024/T025) | — | — |
| SC-001…SC-003 | SC-002 → CA3 y SC-003 → CA9 (con sus tareas y pruebas); SC-001 (tiempo de una persona) sin tarea de medición, ver G1 | T009, T029 | `hu04_ca3_*`, `hu04_ca9_*` |

**Tareas sin requisito**: ninguna (T036 y T039 vienen del converge: plan D4 y puertas de calidad
de la constitución). **Rutas de código citadas**: 14, todas existen.

## Métricas

- Requisitos: 10 criterios, 8 FR y 3 SC · Tareas: 39 (39 cerradas).
- Cobertura: 100 % de los criterios con tarea y con prueba automática.
- Ambigüedades: 0 · Duplicidades: 0 · Críticos: 0 · Altos: 0.
- Hallazgos: 4 (1 MEDIA, 3 BAJA); 3 corregidos y 1 aceptado (G1).

## Remediación aplicada (2026-11-21)

I1, I2 e I3 se corrigen en sus documentos de origen, sin tocar el código (ya cumple); G1 se acepta con la justificación de la tabla:

- I1: `spec.md`, caso límite del activo de baja; `plan.md`, decisiones 4 y 6 y fila CA3 de la
  trazabilidad.
- I2: `plan.md`, decisión 8 (`ErrorApi.message`).
- I3: `plan.md`, decisión 6.

**Comprobación tras los ajustes**: la cobertura mecánica se repite y sigue limpia (10/10
criterios con tarea y prueba, 0 rutas inexistentes, 0 marcadores). No queda ningún hallazgo
abierto. Resultado final: **sin hallazgos pendientes**.

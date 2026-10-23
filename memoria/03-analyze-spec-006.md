# Análisis de consistencia de spec-006 (`/speckit-analyze`)

**Fecha**: 2026-10-23 · **Ámbito**: `specs/006-reporte-averias/` (`spec.md`, `plan.md`,
`tasks.md`) cruzado con la base común (`contracts/06-averias.md`, `data-model.md`,
`servicios-entre-modulos.md`) y la constitución v1.2.0.

## Resultado

Sin ambigüedades, contradicciones ni vacíos de trazabilidad que bloqueen la implementación.
Todos los criterios `HU-06-CA1…CA13` tienen al menos una tarea de prueba (T003–T008, T011–T014,
T016–T017) y los 4 endpoints del contrato 06 tienen tarea de implementación (T009, T010, T015,
T018–T019).

## Comprobaciones

| # | Comprobación | Resultado |
|---|---|---|
| A1 | CAs ↔ endpoints del contrato 06 | OK: 4 rutas con tareas; errores 400/401/403 cubiertos |
| A2 | Entidades: no se crean nuevas | OK: `Averia`/`Aviso` y sus tablas ya en V1 (Fase 0) |
| A3 | Cambios de estado del activo solo vía `ActivosService` | OK: T009 usa `cambiarEstado`/`exigirNoDeBaja`; principio II respetado |
| A4 | Unicidad de avería abierta y de aviso 1:1 | OK: clarify Q4/Q5 + data-model; T008/T012 lo comprueban |
| A5 | Clarify Q1–Q6 ↔ FR/CA | OK: Q1→FR-007; Q2→FR-001/CA11; Q3→FR-004; Q4→FR-003/CA8; Q5→FR-008/CA12; Q6→CA4 |
| A6 | Dependencias con specs de Izan (001/003) | OK: mocks `@MockitoBean` + tolerancia solo a `crearCorrectiva`; plan y tasks documentados |
| A7 | Principio V (id de criterio en pruebas) | OK: todas las tareas de prueba nombran su `HU-06-CAm` |
| A8 | Sin cambios de base común | OK: contratos 00/06, data-model y datos de ejemplo intactos |

## Hallazgos menores (no bloqueantes)

- **H1**: si `crearCorrectiva` aún es stub de Fase 0, la CRITICA no puede crear la orden; la
  tolerancia (T015) deja la avería + aviso y avisa en `avisos` — se retira al entrar spec-003
  en `main`.
- **H2**: el polling de 30 s del contador de no leídos es frontend-only (T021); el backend no
  tiene websockets (fuera de alcance constitucional).

## Siguiente fase

`/speckit-implement` sobre spec-006 respetando el orden de `tasks.md` y ejecutando siempre en
contenedores.

# Análisis de consistencia de spec-005 (`/speckit-analyze`)

**Fecha**: 2026-10-23 · **Ámbito**: `specs/005-registro-ejecucion-orden/` (`spec.md`,
`plan.md`, `tasks.md`) cruzado con la base común (`contracts/05-ejecucion.md`,
`data-model.md`, `servicios-entre-modulos.md`) y la constitución v1.2.0.

## Resultado

Sin ambigüedades, contradicciones ni vacíos de trazabilidad que bloqueen la implementación.
Todos los criterios `HU-05-CA1…CA14` tienen al menos una tarea de prueba (T004–T011, T016–T019,
T021–T022) y todos los endpoints del contrato 05 tienen tarea de implementación (T012–T015,
T020, T023).

## Comprobaciones

| # | Comprobación | Resultado |
|---|---|---|
| A1 | CAs ↔ endpoints del contrato 05 | OK: 7 rutas con tareas; errores 400/403/404/409 cubiertos por CA explícitas |
| A2 | Entidades: no se crean nuevas | OK: `RegistroEjecucion`, `ConsumoRepuesto` y sus tablas ya están en V1 (Fase 0); tareas solo añaden repositorios/servicio/controlador |
| A3 | Transiciones de orden vía `OrdenesService` | OK: T012/T014 usan `marcarEnCurso`/`marcarCompletada`; la nota final prohíbe escribir el estado directamente |
| A4 | Dependencias con specs de Izan (001/002/003) y con 006 | OK: documentadas en plan y tasks; mocks `@MockitoBean` + tolerancia solo a efectos secundarios (plan/lectura); al entrar en `main` se retiran |
| A5 | Clarify Q1–Q5 ↔ FR/CA | OK: Q1→FR-006/FR-010 y CA10; Q2→FR-004/FR-005; Q3→CA5; Q4→FR-002; Q5→CA12/FR-008 |
| A6 | Frontend: ruta enlazada desde spec-004 | OK: `/ejecucion/ordenes/:id` coincide con el botón «Iniciar» de la HU-04 (FR-008 de spec-004) |
| A7 | Principio V (id de criterio en pruebas) | OK: todas las tareas de prueba nombran su `HU-05-CAm` |
| A8 | Sin cambios de base común | OK: contratos 00/05, `data-model.md` y datos de ejemplo intactos |

## Hallazgos menores (no bloqueantes)

- **H1**: el caso límite «tiempo muy superior al triple» está en la spec como «se pide
  confirmación»; clarify Q3 y el contrato lo fijan como 400 `CONFIRMACION_REQUERIDA` +
  `confirmarExceso`. Reflejado en plan y tasks (T009).
- **H2**: `UsoRepuestoVerificador` (interfaz de `activos`) se implementa en `ejecucion`
  (servicios-entre-modulos); queda como nota en T028 y «Notas» para no olvidarlo al cerrar la
  historia.
- **H3**: la lectura de horas (clarify Q1) hace que `PlanesService.registrarEjecucion` reciba
  `horasActivo` distintos según se haya registrado lectura o no; las pruebas T021 fijan ambos
  caminos con el Clock de prueba.

## Siguiente fase

`/speckit-implement` sobre spec-005 respetando el orden de `tasks.md` y ejecutando siempre en
contenedores.

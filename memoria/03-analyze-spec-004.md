# Analyze de spec-004 (`/speckit-analyze`)

**Fecha**: 2026-10-23 · **Ámbito**: `specs/004-consulta-ordenes-tecnico/` (`spec.md` clarificado,
`plan.md`, `tasks.md`, `quickstart.md`) + constitución v1.2.0 + base común (`contracts/00`,
`contracts/03`, `servicios-entre-modulos.md`, `data-model.md`) ·
**Responsable**: Francisco Torres (con opencode)

## Comando utilizado

```text
/speckit-analyze
```

Análisis de solo lectura sobre los tres artefactos tras `/speckit-tasks`. El script
`check-prerequisites.ps1` no funciona fuera de Claude Code (resuelve la feature desde
`.specify/feature.json`); se revisaron los ficheros directamente.

## Métricas

- 10 criterios `HU-04-CA1…CA10` + FR-008 (botón «Iniciar») · 35 tareas (T001–T035) ·
  cobertura de criterios: 10/10 con al menos una tarea que los cita · 11 pruebas nombradas con
  su id de criterio · 0 contradicciones con la constitución · 1 hallazgo ALTA, 3 BAJA.

## Matriz de trazabilidad (resumen)

| CA | Prueba(s) | Tarea(s) de implementación |
|---|---|---|
| HU-04-CA1 | T007 | T012, T013, T015 |
| HU-04-CA2 | T008 | T012 |
| HU-04-CA3 | T009 | T002, T012, T015 |
| HU-04-CA4 | T010 (lista) — **falta detalle 404** | T012 (estados), T021 (detalle) |
| HU-04-CA5 | T011 | T012, T015 |
| HU-04-CA6 | T018 | T021, T026, T027 |
| HU-04-CA7 | T019, T025 | T003, T021, T022, T024 |
| HU-04-CA8 | T020 | T026, T027 |
| HU-04-CA9 | T029 | T006, T021, T022, T031 |
| HU-04-CA10 | T030 | T006, T031, T032 |
| FR-008 | T025 | T024 |

## Hallazgos

| ID | Categoría | Gravedad | Dónde | Problema | Recomendación |
|---|---|---|---|---|---|
| A1 | Cobertura | **ALTA** | tasks.md T010/T019; spec HU-04-CA4 | CA4 exige que las órdenes cerradas «ni son consultables por el detalle (devuelven no encontrada)», pero la prueba T010 solo verifica la lista; ninguna prueba verifica el 404 del detalle para una orden cerrada propia | Añadir a T019 (o a T010) la comprobación: `GET /api/mis-ordenes/{id}` de una orden COMPLETADA propia → 404 |
| A2 | Subespecificación | BAJA | tasks.md T015 | No fija cómo se dibujan la insignia «Retrasada» y las etiquetas de prioridad/estado (Ant Design `Tag`/`Badge`; `EtiquetaPrioridad` y `EtiquetaEstado` del plan común aún no existen) | Decisión de implementación válida: usar `Tag` de Ant Design en T015; si después se crean etiquetas compartidas, refactor en Polish |
| A3 | Subespecificación | BAJA | tasks.md T007–T011, T018–T020, T029–T030 | Las pruebas de integración necesitan sesión de técnico; no se indica el mecanismo (login por MockMvc como `AutenticacionTest` o `@WithMockUser`) | Dejado al implementador; la base común ya tiene el patrón en `AutenticacionTest` (Q3). Sin cambio |
| A4 | Contrato | BAJA | contracts/03 (base común) vs quickstart de 004 | `filtro` opcional con por defecto `TODAS` se usa en el quickstart y en T013, pero el contrato 03 no lo escribe literalmente (solo lista los valores) | Aceptado: coherente con la convención de por defecto de `contracts/00` §3; si Izan quiere, se acuerda un PATCH del contrato al revisar la PR (principio VIII) |

## Comprobación de constitución

| Principio | Resultado |
|---|---|
| I. Español | ✅ tareas, textos y DTO en español |
| II. Pila / módulos | ✅ solo clases en `ordenes` (+ `FE/modulos/mis-ordenes`); repuestos vía `ActivosService.repuestosDe`; sin repositorios ajenos |
| III. Capas | ✅ lógica en `MisOrdenesService`; controlador delega |
| IV. SDD | ✅ spec → plan → tareas con trazabilidad CA → tarea → prueba |
| V. Pruebas por CA | ⚠️ A1 (un hueco en CA4-detalle); el resto 10/10 |
| VI. Roles | ✅ `@PreAuthorize("hasRole('TECNICO')")` + 401/403/404 probados (T029, T030) |
| VII. Rama/PR | ✅ trabajo en `spec-004`, PR revisada por Izan (T035) |
| VIII. Base común | ✅ sin entidades nuevas, sin migraciones, sin cambios de contrato (A4 es solo documental) |
| Docker/pruebas en contenedores | ✅ T001, T033 y reglas del fichero |

**Resultado**: sin violaciones críticas. Pendiente corregir A1 antes de considerar el diseño
cerrado; A2–A4 no bloquean.

## Acción tomada

- **A1**: corregido en `tasks.md` T019 (añadida la prueba del 404 en el detalle para órdenes
  cerradas, id `HU-04-CA4`). Es un requisito de la constitución (principio V), no una decisión
  de diseño, así que se aplicó de inmediato. A2–A4 quedan como notas sin cambio.

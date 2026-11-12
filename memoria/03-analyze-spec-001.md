# Análisis de consistencia de spec-001 (`/speckit-analyze`)

**Fecha**: 2026-10-29 · **Ámbito**: `specs/001-jerarquia-activos-repuestos/` (`spec.md`,
`plan.md`, `tasks.md`) cruzado con la base común (`contracts/01-activos.md`,
`contracts/00-convenciones-api.md`, `data-model.md`, `servicios-entre-modulos.md`) y la
constitución v1.2.0. **Responsable**: Izan Ruzafa (con Claude Code).

## Resultado

Trazabilidad completa: los 10 FR y los 18 criterios `HU-01-CA1…CA18` tienen al menos una
tarea de prueba y una de implementación (cobertura 100 %), y los 26 endpoints de spec-001 del
contrato 01 tienen tarea. El único hallazgo crítico (C1, principio VIII: cambios de base común
sin acordar) quedó resuelto por acuerdo con Francisco el 2026-10-29, y los medios (I1, U1–U3,
G1) están corregidos. E1 (aviso a Francisco sobre spec-006) también está cerrado.

## Comprobaciones

| # | Comprobación | Resultado |
|---|---|---|
| A1 | CAs ↔ endpoints del contrato 01 | OK: plantas/líneas (T014, T026), activos (T014, T026), tipos (T034), repuestos y vínculos (T041); errores 400/404/409 con CA explícita |
| A2 | Entidades: no se crean nuevas | OK: las 6 tablas del módulo ya están en V1; sin migraciones nuevas; la unicidad de nombres de Q5 la comprueba el servicio |
| A3 | Transiciones del activo (`data-model.md`) | OK: alta, baja, borrado y reactivación en T013/T025; EN_AVERIA → DE_BAJA cubierto en T021 |
| A4 | Métodos públicos usados por 004, 005, 006 y 008 | OK: T006–T007 en la Fase 2 (antes que los escenarios) para desbloquear a Francisco |
| A5 | Clarify Q1–Q5 ↔ FR/CA/tareas | OK: Q1→CA6/FR-005/T021; Q2→CA15–CA16/FR-005/T023–T024; Q3→CA4/T011; Q4→CA17–CA18/FR-007/T039–T040; Q5→casos límite/T012, T032 |
| A6 | Principio II (sin repositorios ajenos, grafo de módulos) | OK: lo que necesita de 002/003/005/006 llega por interfaces definidas en `activos`; T044 ejecuta `ArquitecturaModularTest` |
| A7 | Principio V (id de criterio en pruebas) | OK: todas las tareas de prueba nombran su `HU-01-CAm` |
| A8 | Principio VI (`@PreAuthorize` en cada endpoint) | OK: T014, T026, T031; CA13/CA14 en T029–T030 con los cuatro roles |
| A9 | Principio VIII (cambios de base común acordados y revisados por ambos) | OK tras el acuerdo del 2026-10-29: ver C1 |

## Hallazgos

| Id | Categoría | Gravedad | Evidencia | Decisión | Responsable | Estado |
|---|---|---|---|---|---|---|
| C1 | Constitución (VIII) | CRÍTICA | `data-model.md` y `contracts/01-activos.md` (reactivación, `DELETE /api/repuestos/{id}`, 409 en vínculos de activos de baja) y `servicios-entre-modulos.md` (`OrdenesAbiertasDeActivo`, `PlanesActivosDeActivo`) se cambiaron el 2026-10-29 sin acuerdo de Francisco; el principio VIII exige «acordarse entre los dos integrantes… y revisarse por ambos», y el flujo (punto 1) sube la base común directamente a `main`. Además, `plan.md` marca VIII como ✅ | Antes de implementar: Francisco revisa y acepta los cambios; subirlos a `main` en un commit propio de base común (no mezclados con la rama `spec-001`) y cambiar la fila VIII del plan a ✅ cuando esté aceptado | Izan + Francisco | Cerrado: acordado con Francisco el 2026-10-29 (todos los cambios de base común, incluida I1); fila VIII del plan en ✅ |
| I1 | Inconsistencia | MEDIA | `plan.md` §Decisiones 5: `cambiarEstado` no modifica activos DE_BAJA. No figura en `servicios-entre-modulos.md` (se descartó editarlo) ni en la spec; spec-005/006 pueden esperar otro comportamiento | Incluirlo en el acuerdo de C1 (anotarlo en la fila de `cambiarEstado`) o, si no, dejarlo como comportamiento interno documentado y comunicado (T046) | Izan | Resuelto: aceptada por Francisco y anotada en la fila de `cambiarEstado` de `servicios-entre-modulos.md` |
| U1 | Infraespecificación | MEDIA | CA16: reactivar pasa a OPERATIVO aunque el activo se hubiera dado de baja estando EN_AVERIA con una avería aún abierta; `activos` no puede consultar `averias` (grafo de módulos) | Aceptar y documentar como caso límite («al reactivar queda operativo; la avería abierta se resolverá con su orden») o añadir una interfaz de conteo de averías abiertas en el acuerdo de C1 | Izan | Resuelto: caso límite en `spec.md` (queda operativo; la avería se resuelve con su orden), sin interfaces nuevas |
| U2 | Infraespecificación | MEDIA | `plan.md` §7 y T033: borrar un tipo sin activos pero con checklist (spec-002) → 409; la spec (CA9, FR-006) solo habla de activos | Añadir el caso a «Casos límite» de la spec | Izan | Resuelto: caso límite en `spec.md` |
| U3 | Infraespecificación | BAJA | `plan.md` §3 y T022: un activo con lecturas de contador se da de baja en vez de borrarse; CA7 dice «sin ningún dato asociado» sin aclarar si las lecturas cuentan | Añadir a «Casos límite»: las lecturas cuentan como historial | Izan | Resuelto: caso límite en `spec.md` |
| G1 | Cobertura | MEDIA | SC-003 (árbol de 200 activos en < 2 s) y SC-001 (alta completa en < 2 min) no tienen tarea de verificación; el diseño (consulta única con `JOIN FETCH`, T005) lo apunta pero no se mide | Añadir a T045 la medición del árbol con 200 activos y el cronometraje del alta | Izan | Resuelto: medición de SC-001 y SC-003 añadida a T045 |
| E1 | Inconsistencia externa | BAJA | `specs/006-reporte-averias/plan.md` dice que `exigirNoDeBaja` da 400 con `campos`; el contrato y `servicios-entre-modulos.md` dicen 409 (plan §10) | Comunicar a Francisco (T046); lo corrige él en spec-006 | Francisco | Cerrado: aviso enviado a Francisco el 2026-10-29 |
| E2 | Dependencia | BAJA | Con los verificadores provisionales (siempre `true`), CA7 y CA18 no se pueden ver en navegador hasta que 002/003/005/006 implementen los suyos (quickstart V7, V14, V15) | Aceptado: las pruebas cubren ambos caminos con `@MockitoBean` (T022, T040) | Izan | Aceptado |

## Matriz de cobertura (requisitos → tareas)

| Requisito | Tareas | Notas |
|---|---|---|
| FR-001 plantas y líneas | T013, T014, T020, T025, T026 | |
| FR-002 activos | T008–T011, T013, T014, T016, T017 | |
| FR-003 árbol | T008, T013, T016, T019 | |
| FR-004 sin borrar con dependientes | T020, T025 | |
| FR-005 baja, solo lectura, reactivación | T021–T025, T027, T028 | |
| FR-006 tipos | T032–T035 | U2 |
| FR-007 repuestos (con eliminación) | T037, T039–T043 | |
| FR-008 vínculos | T036, T038, T041, T042 | |
| FR-009 permisos | T029–T031 | |
| FR-010 validación y mensajes | T010, T017, T037 | |
| SC-001 / SC-003 | T045 | G1 resuelto |
| SC-002 ningún activo huérfano | T010 (+ `NOT NULL` de V1) | |
| SC-004 sin órdenes/planes/averías huérfanos | T021, T022 | |

**Métricas**: 10 FR + 4 SC · 18 CA · 47 tareas · cobertura de FR 100 % (SC 4/4 con tarea tras G1) · ambigüedades 0 · duplicados 0 · críticos 1 (resuelto).

## Siguiente fase

1. Commit (la base común, idealmente aparte, a `main`).
2. `/speckit-implement` sobre spec-001 en el orden de `tasks.md`, ejecutando siempre en
   contenedores.

# Análisis de consistencia de spec-003 (`/speckit-analyze`)

**Fecha**: 2026-11-12 · **Ámbito**: `specs/003-generacion-ordenes-trabajo/` (`spec.md`, `plan.md`,
`tasks.md` y `quickstart.md`), cruzado con la base común (`contracts/03-ordenes.md`,
`contracts/00-convenciones-api.md`, `data-model.md`, `servicios-entre-modulos.md`, `research.md`
R7, R8, R9 y R11), el código de la Fase 0 del módulo `ordenes`, los servicios reales de
spec-002, la rama `origin/spec-004` y los planes de spec-005 y spec-006 de Francisco, y la
constitución v1.2.0. **Responsable**: Izan Ruzafa (con Claude Code).

## Resultado

La trazabilidad es completa:
- los 10 FR, los 3 SC y los 25 criterios `HU-03-CA1…CA25` tienen al menos una tarea de prueba y
  una de implementación (cobertura del 100 %);
- los 6 endpoints de `contracts/03-ordenes.md` §«Gestión» tienen tarea (T017, T029, T031, T041);
- los 5 servicios públicos de `OrdenesService` que usan 005, 006 y 007 y las dos interfaces de
  spec-001 (`OrdenesAbiertasDeActivo`, `UsoActivoVerificador` de `ordenes`) se implementan en la
  Fase 2, antes que los escenarios;
- los 7 detalles que pidió el usuario están en el plan y en las tareas: errores del `PATCH`
  (decisión 5, T030), concurrencia (decisión 2, T012/T015), prueba «sin técnico activo» (T011),
  `@Scheduled` + `Clock` con fronteras de fecha fija (decisiones 8–9, T005/T010/T013), servicios
  reales de spec-002 y datos PL-6/OT-a y OT-f (decisión 15, quickstart V1–V3), pruebas solo en
  Docker con id de criterio e interfaz Ant Design (decisión 14) y ficheros comunes (tabla del
  plan, T021, T046).

No hay hallazgos críticos:
- los hallazgos que dependían solo de spec-003 (10) **se han corregido** en `spec.md`,
  `plan.md` y `tasks.md`;
- C1 (diseño con B1–B6 provisionales) está aceptado por el usuario, con la condición de que la
  PR no se abra sin el acuerdo (T049 antes de T052);
- quedan **pendientes de Francisco** BC1 (base común) y E1–E4 (sus specs). Solo se han
  apuntado; no se ha tocado `specs/000-base-comun/` ni ninguna spec suya.

## Comprobaciones

| # | Comprobación | Resultado |
|---|---|---|
| A1 | CA ↔ endpoints de `contracts/03-ordenes.md` | OK. Generación T017; listado, detalle y carga T029; `PATCH` T031; cancelación T041. Los 400/404/409 y `avisos` aparecen en T010–T012, T024, T037 y T038 |
| A2 | Entidades y migraciones | OK. `orden_trabajo`, `orden_checklist` y `ux_orden_plan_abierta` ya están en V1; no hay migraciones. El tope de 40 h (B6) lo comprueba el servicio |
| A3 | Valores calculados | OK. `retrasada` y `activoDeBaja` se calculan en el DTO (T002); la carga y la ocupación, en `CargaService`/`AsignacionTecnicos` (T014, T027), sin guardarse |
| A4 | Servicios consumidos de spec-002 | OK. `planesActivos()` (excluye suspendidos), `proximaIntervencion(plan)` y `checklistVigente(tipoId)` con sus firmas reales (`ProximaIntervencion(fecha, horas, horasRestantes)`) en T015 |
| A5 | Servicios publicados e interfaces | OK. T006–T008; regresión de `activos/*Test` en T009 |
| A6 | Clarify Q1–Q5 ↔ FR/CA/tareas | OK. Q1 → CA14/FR-003/T010. Q2 → CA5, CA15–CA17/FR-004/T011, T014. Q3 → CA10, CA18–CA20/FR-002, FR-006/T004, T010, T024. Q4 → CA21–CA23/FR-010/T010, T024, T037. Q5 → CA24, CA25/FR-001/T010 |
| A7 | Principio II (grafo y repositorios) | OK. `ordenes` usa `PlanesService`, `ChecklistService`, `ActivosService` y `UsuariosService`; la validación del técnico usa `tecnicosActivos()` (sin método nuevo); T044 ejecuta `ArquitecturaModularTest` |
| A8 | Principio V (id de criterio en las pruebas; Docker) | OK. Todas las tareas de prueba nombran su `HU-03-CAn` o el criterio consumidor (`HU-05`, `HU-06`, `HU-01`) |
| A9 | Principio VI (`@PreAuthorize` en cada endpoint) | OK. T017, T029, T031, T041 (revisión de los 6) y T038 con los cuatro roles y sin sesión |
| A10 | Principio VII (PR y commits) | OK. Commit de spec-003 (T048) y después el de base común (T052), y PR revisada por Francisco |
| A11 | Principio VIII (base común) | OK con C1: B1–B6 sin aplicar y listados en el plan como pendientes; Fase 7 con responsable y revisor |
| A12 | Ficheros comunes / conflicto con spec-004 | OK. Solo `PaginaDeOpcion.jsx` (2 líneas). No se tocan `App.jsx`, `test/setup.js`, `OrdenTrabajoRepository.java` ni se crean `OrdenResumen.java`/`OrdenDetalle.java`, que sí cambia o crea `origin/spec-004`. T046 lo comprueba con una fusión de prueba |
| A13 | Criterios de éxito | OK tras G1. SC-001 en T010/T012 y V3; SC-002 en T011; SC-003 en T045 |

## Hallazgos

| Id | Categoría | Gravedad | Evidencia | Decisión | Responsable | Estado |
|---|---|---|---|---|---|---|
| I2 | Inconsistencia / prueba no ejecutable | ALTA | `tasks.md` T024 pedía probar «el `version` obsoleto da 409», pero el `PATCH` no recibe la versión (`contracts/03`), así que esa prueba no se puede escribir; el plan §5 prometía detectar ediciones concurrentes de pantalla | Quitar la prueba; el plan aclara que `@Version` solo protege frente a transacciones simultáneas (409 del manejador común) y se acepta el riesgo (un planificador) | Izan | Resuelto: plan §5 y T024 |
| I3 | Inconsistencia técnica | ALTA | Plan §9 y T005 ponían el `@TestConfiguration` del reloj **anidado** en la clase base abstracta `PruebaOrdenes`. Spring solo detecta las configuraciones anidadas de la propia clase de prueba, así que todas las pruebas de fronteras usarían el reloj real | Clase de primer nivel `RelojFijoPruebas` importada con `@Import` en `PruebaOrdenes` y `ConcurrenciaGeneracionTest` | Izan | Resuelto: plan §9 y estructura, T005, T012 |
| E1 | Dependencia (spec de Francisco) | ALTA | `specs/006-reporte-averias/plan.md` §2 llama a `OrdenesService.crearCorrectiva(averiaId, prioridad=gravedad)` y parece crearla solo si la gravedad es CRITICA. La base común firma `crearCorrectiva(Averia a)` con prioridad = gravedad, y HU-06-CA2 crea correctiva también para gravedad media | spec-003 mantiene la firma de la base común (T006). Avisar a Francisco para que alinee su plan: firma `(Averia)`, correctiva para toda gravedad y aviso urgente solo si es CRITICA | Francisco | Avisado el 2026-11-12 (T047); pendiente de Francisco en su spec-006 |
| I1 | Inconsistencia | MEDIA | `spec.md` FR-006 y el Escenario 2 solo hablaban de cambiar fecha y técnico, pero el contrato (`PATCH {…, duracionEstimadaHoras?}`), HU-03-CA18 y el plan §5 permiten cambiar también la duración | Añadir la duración a FR-006 y al Escenario 2 | Izan | Resuelto: `spec.md` |
| U1 | Infraespecificación / seguridad | MEDIA | HU-03-CA13 solo citaba reajustar, cancelar y generar; el plan y el contrato también niegan los `GET` (órdenes y carga) a los demás roles | Añadir «consultar las órdenes o la carga» a CA13 | Izan | Resuelto: `spec.md` |
| U3 | Caso límite sin cubrir | MEDIA | Si un técnico se desactiva con órdenes pendientes, la carga (solo técnicos activos) no las muestra y la spec no decía qué pasa | Conservan su técnico y siguen en la lista; no salen en la carga; la generación no le asigna más; el planificador las reasigna | Izan | Resuelto: caso límite en `spec.md`, plan §4, prueba en T024 |
| G1 | Cobertura | MEDIA | SC-002 («diferencia de carga ≤ duración de la orden más larga») no tenía ninguna prueba | Añadir un caso SC-002 a `AsignacionCargaTest` | Izan | Resuelto: T011 |
| C1 | Proceso / principio VIII | MEDIA | El plan y las tareas se diseñan con B1–B6 aplicados antes de que Francisco los acepte (petición del usuario) | Aceptado por el usuario como provisional: `specs/000-base-comun/` no se toca; la Fase 7 exige el acuerdo (T049) antes del commit de base común y de la PR (T052); si rechaza algo, se ajusta el código antes | Izan + Francisco | **Cerrado**: acordado con Francisco el 2026-11-12 y aplicado en la base común (T049–T052) |
| BC1 | Base común | MEDIA | `data-model.md` §OrdenTrabajo: «`tecnico`: si no es nulo, debe tener rol TECNICO y estar activo». Al desactivar un técnico (U3), sus pendientes incumplirían la regla | Proponer redactarla como «al asignar». Llevarla al acuerdo de la Fase 7 (T049, T050) | Izan + Francisco | **Cerrado**: aceptado por Francisco el 2026-11-12 y aplicado en `data-model.md` (T050) |
| E2 | Dependencia (spec-004) | MEDIA | `origin/spec-004` crea `ordenes/web/OrdenResumen.java` y `OrdenDetalle.java` y modifica `OrdenTrabajoRepository`; spec-003 necesita el mismo JSON más `activoDeBaja` (B3) | spec-003 no crea esos ficheros ni toca el repositorio (usa `OrdenesDtos` y `GestionOrdenesRepository`). Al fusionar 004 se unifican los DTO en uno solo con `activoDeBaja` | Francisco + Izan | Avisado el 2026-11-12 (T047); pendiente de Francisco al fusionar spec-004 |
| E3 | Dependencia (spec-005) | MEDIA | B4: `marcarEnCurso` da 409 si el activo está de baja. Cambia lo que espera `specs/005-registro-ejecucion-orden/plan.md` §1 (solo «409 si no PENDIENTE») | Lo decide Francisco en el acuerdo de la Fase 7; si no lo acepta, se quita de T006/T008 | Francisco | **Cerrado en la base común**: B4 aceptado el 2026-11-12 y aplicado; adaptar spec-005 le toca a Francisco |
| U2 | Infraespecificación | BAJA | El caso límite «en curso» solo prohibía reasignar; el plan prohíbe cualquier `PATCH` | El caso límite dice ahora «ni cambiar de fecha o duración» | Izan | Resuelto: `spec.md`, T024 |
| L1 | Prueba frágil | BAJA | T011/CA17 esperaba un reparto «2 y 1» sin fijar las duraciones | Fijar duraciones iguales en la prueba | Izan | Resuelto: T011 |
| L2 | Riesgo técnico | BAJA | El `INSERT … ON CONFLICT … RETURNING` como `@Query` nativa puede no admitirse en Hibernate | Alternativa documentada con `JdbcTemplate` en un fragmento del repositorio, sin cambiar el diseño | Izan | Resuelto: plan §2 |
| I4 | Inconsistencia de registro | BAJA | `memoria/02-clarify-spec-003.md` B5 solo citaba `avisos`; el plan añade `planesConOrdenAbierta` | Completar la fila B5 del registro del clarify | Izan | Resuelto |
| E4 | Dependencia (aviso) | BAJA | spec-005 y spec-006 simulan `OrdenesService` con `@MockitoBean` | Avisar a Francisco de que ya puede quitarlos (T047) | Francisco | Avisado el 2026-11-12 (T047); pendiente de Francisco |

## Matriz de trazabilidad (requisitos → criterios → tareas)

| Requisito | Criterios | Tareas de prueba | Tareas de implementación | Notas |
|---|---|---|---|---|
| FR-001 generación diaria y manual; la lectura no genera | CA1, CA24, CA25 | T010, T013 | T015, T016, T017, T020 | R8 |
| FR-002 horizonte (7 días / 50 h, fronteras incluidas), sin duplicados | CA1–CA4, CA19, CA20 | T010, T012 | T003, T015 | Concurrencia (decisión 2) |
| FR-003 herencia del plan; prioridad fija | CA1, CA14 | T010, T008 | T006, T015 | Q1 |
| FR-004 asignación por ocupación, desempates y aviso | CA5, CA15–CA17 | T011, T022 | T014 | Q2, B1 |
| FR-005 carga semanal | CA6 | T024, T025 | T027, T029, T032 | U3 |
| FR-006 reajuste de fecha, técnico y duración | CA7–CA10, CA18 | T024, T026 | T004, T030, T031, T034, T035 | I1, B2, B6 |
| FR-007 cancelación con motivo | CA12 | T037, T039 | T040–T042 | |
| FR-008 órdenes cerradas inmodificables | CA11 | T037, T039 | T030 | |
| FR-009 solo planificador | CA13 | T038 | T017, T029, T031, T041 | U1 |
| FR-010 planes en suspenso y órdenes de activo de baja | CA21–CA23 | T010, T024, T037, T039 | T003, T030, T035, T042 | Q4, B1–B3 |
| SC-001 100 % sin duplicados | CA3 | T010, T012, T045 (V3) | T015 | |
| SC-002 reparto equilibrado | CA17 | T011 | T014 | G1 |
| SC-003 reasignar y ver la carga en < 30 s | CA7 | T045 | T031, T034 | |
| Servicios públicos (005, 006, 007) e interfaces de spec-001 | HU-05-CA1/CA2, HU-06-CA2, HU-01-CA6/CA7 | T008, T009 | T006, T007 | E1, E3, E4 |
| Base común B1–B6 (+BC1) | — | — | T049–T052 | C1, BC1 |

**Métricas**:
- 10 FR, 3 SC y 25 CA; 52 tareas (48 de spec-003 y 4 de la Fase 7 de base común).
- Cobertura de FR del 100 % y de SC 3/3 (tras G1).
- Ambigüedades: 3 (U1, U2, U3; resueltas). Duplicados: 0. Críticos: 0.
- Hallazgos: 16 (ALTA 3, MEDIA 8, BAJA 5). Resueltos: 10 (I1–I4, U1–U3, G1, L1, L2).
  Aceptados: 1 (C1, con el acuerdo pendiente). Pendientes de Francisco: 5 (BC1, E1, E2, E3,
  E4).
- **Actualización 2026-11-12 (Fase 7)**: Francisco aceptó B1–B6 y BC1 tal como se propusieron;
  C1 y BC1 quedan cerrados y aplicados en la base común. E3 queda cerrado en la base común (B4
  en `servicios-entre-modulos.md`); adaptar su `plan.md` de spec-005 le toca a Francisco. E1,
  E2 y E4 se le avisaron el 2026-11-12 y siguen en sus manos.

## Siguiente fase

1. Llevar a Francisco: el acuerdo de B1–B6 y BC1 (Fase 7), E1 (firma de `crearCorrectiva` en
   su spec-006), E3 (B4 en spec-005) y E2 (unificar DTO al fusionar spec-004).
2. `/speckit-implement` sobre spec-003 en el orden de `tasks.md`, siempre en contenedores y sin
   tocar `specs/000-base-comun/` hasta la Fase 7.

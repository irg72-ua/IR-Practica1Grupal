# Análisis de consistencia de spec-002 (`/speckit-analyze`)

**Fecha**: 2026-11-05 · **Ámbito**: `specs/002-planes-preventivos/` (`spec.md`, `plan.md`,
`tasks.md` y `quickstart.md`), cruzado con la base común (`contracts/02-planes.md`,
`contracts/01-activos.md` §«Lecturas de contador», `contracts/00-convenciones-api.md`,
`data-model.md`, `servicios-entre-modulos.md`), el código de la Fase 0 del módulo `planes` y
la constitución v1.2.0. **Responsable**: Izan Ruzafa (con Claude Code).

## Resultado

La trazabilidad es completa:
- los 9 FR y los 22 criterios `HU-02-CA1…CA22` tienen al menos una tarea de prueba y una de
  implementación (cobertura del 100 %);
- los 13 endpoints de spec-002 (6 de planes, 5 de checklist y 2 de lecturas) tienen tarea;
- los 5 servicios públicos de los que dependen spec-003 y spec-005 se implementan en la Fase 2,
  antes que los escenarios, igual que las dos interfaces que pedía el usuario
  (`PlanesActivosDeActivo` y el `UsoActivoVerificador` de `planes`).

No hay hallazgos críticos:
- los cambios de base común del clarify ya estaban aceptados por Francisco;
- los hallazgos que dependían solo de Izan (I1, I2, I3, U2) **se han corregido** en `spec.md`,
  `plan.md` y `tasks.md`;
- queda **pendiente de Francisco** U1: un método nuevo en `UsuariosService`, de base común,
  que no se ha aplicado. También el aviso de E2, que se hará en la PR.

## Comprobaciones

| # | Comprobación | Resultado |
|---|---|---|
| A1 | CA ↔ endpoints de los contratos 02 y 01 §Lecturas | OK. Planes: T017 y T047. Checklist: T053. Lecturas: T031. Los errores 400/404/409 y los `avisos` del contrato aparecen en las pruebas (T012–T015, T026, T044) |
| A2 | Entidades: no se crean nuevas | OK. `plan_preventivo`, `checklist_item` y `activo_lectura_contador` ya están en V1 con sus `CHECK`; no hay migraciones. Los máximos (Q3) los comprueba el servicio y caben en `numeric(10,2)` |
| A3 | Valores calculados y estados de `data-model.md` | OK. `proximaFecha`, `proximasHoras`, `horasRestantes` y `suspendido` se calculan (T008, T016) y no se guardan. La suspensión no es un estado guardado (entidad PlanPreventivo de la spec) |
| A4 | Servicios públicos usados por 003 y 005 | OK. `planesActivos`, `proximaIntervencion`, `registrarEjecucion`, `checklistVigente` y `LecturasContadorService.registrar` en T007–T009 y T030, con las mismas firmas que la Fase 0 |
| A5 | Interfaces de spec-001 (pedido expreso) | OK. T010 sustituye las provisionales: `contar` = planes ACTIVO; verificador = existe algún plan. T007 las prueba y T011 hace la regresión de `activos/*Test` |
| A6 | Clarify Q1–Q5 ↔ FR/CA/tareas | OK. Q1 → CA13/CA14/FR-009/T044–T046. Q2 → CA15/CA16/FR-003/FR-004/T027–T030. Q3 → CA17/CA18/T015/T029/T003. Q4 → CA19/CA20/FR-007/T040–T041/T046. Q5 → CA21/CA22/FR-008/T036–T037 |
| A7 | Principio II (grafo de módulos, sin repositorios ajenos) | OK tras I2 e I3. `planes` usa `ActivosService` y `CatalogoService.tipos()`; las lecturas validan dentro de `activos`. T056 ejecuta `ArquitecturaModularTest` |
| A8 | Principio V (id de criterio en las pruebas) | OK. Todas las tareas de prueba nombran su `HU-02-CAm` |
| A9 | Principio VI (`@PreAuthorize` en cada endpoint) | OK. T017, T031, T047 y T053, y T038 de revisión. CA12/CA21/CA22 se prueban con los cuatro roles (T035–T037) |
| A10 | Principio VIII (base común acordada) | OK con un pendiente. Los cambios del clarify ya los aceptó Francisco el 2026-11-05. U1 queda listado como pendiente y no se aplica |
| A11 | Criterios de éxito | OK. SC-001 y SC-002 se miden en T057 (cronómetro y planes PL-1…PL-8 de ejemplo). SC-003 se prueba en T051 |

## Hallazgos

| Id | Categoría | Gravedad | Evidencia | Decisión | Responsable | Estado |
|---|---|---|---|---|---|---|
| U1 | Infraespecificación / base común | MEDIA | `contracts/01-activos.md`: `GET /api/activos/{id}/lecturas` devuelve `usuario`, pero `LecturaContador` solo guarda `usuarioId` y `UsuariosService` solo tiene `usuarioActual()` y `tecnicosActivos()`. `activos` no puede leer la tabla `usuario` sin pasar por el servicio de `usuarios` (principio II) | Proponer a Francisco un método de lectura en `UsuariosService` (`nombresPorId(Collection<Long>)` o `obtener(Long)`), con su fila en `servicios-entre-modulos.md`. No cambia firmas existentes ni afecta a sus specs. Mientras no se acuerde, `usuario: {id}` (anotado en plan §4, §«Cambios de base común» y T031) | Izan + Francisco | **Pendiente de acordar con Francisco** |
| I1 | Inconsistencia | MEDIA | `spec.md`: el Escenario 1, HU-02-CA3 («indica que el activo no está operativo») y FR-001 («activo operativo») dicen que solo se planifica un activo operativo. Pero `data-model.md` solo prohíbe `DE_BAJA`, `exigirNoDeBaja` da 409 «está dado de baja» y el plan §1 admite activos EN_AVERIA | Alinear la spec con la base común: se admite cualquier activo que no esté de baja (operativo o en avería), y el mensaje es «está dado de baja» | Izan | Resuelto: Escenario 1, CA3 y FR-001 corregidos en `spec.md` |
| I2 | Inconsistencia / principio II | BAJA | `tasks.md` T052 y Notas dejaban abierto cómo comprobar que existe un tipo de activo sin usar `TipoActivoRepository`, y proponían un posible cambio de base común (`ActivosService.obtenerTipo`) | Usar el método público ya existente `CatalogoService.tipos()` (servicio de `activos`, del mismo responsable; permitido por `ArquitecturaModularTest`). No hace falta cambiar la base común | Izan | Resuelto: T052, Notas y plan §«Cambios de base común» |
| I3 | Inconsistencia / principio II | BAJA | `tasks.md` T003 ponía la validación de lecturas en `ReglasPlan` (`planes`) y T030 decía que se compartiría «si no rompe el grafo»; `activos` no puede usar `planes` (R9) | La validación de lecturas vive solo en `LecturasContadorService` (`activos`) | Izan | Resuelto: T003, T030 y plan §4 |
| U2 | Infraespecificación | BAJA | FR-004: «registrar lecturas … con fecha y valor» no dice quién pone la fecha; el contrato (`POST {valorHoras}`) no la recibe | La fecha es la del momento del registro y la pone el sistema | Izan | Resuelto: FR-004 en `spec.md` |
| G1 | Cobertura / concurrencia | BAJA | `PlanPreventivo` no tiene `@Version`; con dos planificadores (datos de ejemplo `planificador` y `planificador2`), dos ediciones simultáneas del mismo plan: gana la última. En las lecturas sí se bloquea (T005, T030), porque la regla «≥ última» lo exige | Aceptado: el riesgo es bajo y no viola ningún criterio. Añadir `@Version` sería una migración (base común) | Izan | Aceptado |
| E1 | Dependencia | BAJA | CA16 (nueva referencia al cerrar), FR-006 (copia del checklist en la orden) y el efecto de CA13/CA14 sobre la generación los hacen de punta a punta spec-005 (Francisco) y spec-003 (Izan) | Aceptado: spec-002 lo prueba con sus servicios (T007, T028, T044, T045) y con `JdbcTemplate` (T041, T051). La comprobación de punta a punta se hará al fusionar 003 y 005 (quickstart §3, nota final) | Izan | Aceptado |
| E2 | Dependencia externa | BAJA | spec-005 simula con `@MockitoBean` `PlanesService` y `LecturasContadorService`; con las reales, una `lecturaHoras` inferior a la última o fuera de límites dará 400 en su cierre | Avisar a Francisco (T058, en `memoria/cambios-base-comun-izan.md` y en la PR) | Francisco | Pendiente (se avisa al implementar) |

## Matriz de trazabilidad (requisitos → criterios → tareas)

| Requisito | Criterios | Tareas de prueba | Tareas de implementación | Notas |
|---|---|---|---|---|
| FR-001 alta de plan (activo no de baja, límites) | CA1, CA2, CA3, CA17 | T012–T015 | T002, T003, T016, T017, T020–T022 | I1 |
| FR-002 próxima intervención por tiempo | CA1, CA9 | T007, T012, T039 | T008, T016, T019 | |
| FR-003 próxima intervención por horas y referencia tras ejecutar | CA4, CA15, CA16 | T007, T024, T027, T028 | T008, T033 | Q2 |
| FR-004 lecturas de contador | CA5, CA6, CA18, CA22 | T025, T026, T029, T037 | T005, T030–T032, T034 | U1 pendiente, U2 |
| FR-005 checklist ordenado por tipo | CA7 | T050 | T009, T052–T055 | I2 |
| FR-006 copia del checklist en la orden | CA8 | T051 | T009 (la copia es de spec-003) | E1 |
| FR-007 modificar y desactivar sin perder historial | CA9, CA10, CA19, CA20 | T039–T042 | T046–T049 | Q4 |
| FR-008 permisos | CA12, CA21, CA22 | T035–T037 | T017, T031, T038, T047, T053 | Q5 |
| FR-009 suspensión con el activo de baja | CA13, CA14 | T007, T044, T045 | T004, T008, T046, T048 | Q1 |
| Consulta de planes | CA11 | T043 | T016, T017, T021 | |
| SC-001 plan en < 2 min | — | T057 (cronómetro) | T020, T021 | |
| SC-002 próxima intervención correcta | — | T007, T057 (PL-1…PL-8) | T008 | |
| SC-003 órdenes conservan su checklist | CA8 | T051 | T052 | |
| Interfaces de spec-001 (HU-01-CA4, CA6/CA7) | — | T007, T011 | T010 | Pedido del usuario |

**Métricas**:
- 9 FR, 3 SC y 22 CA; 59 tareas.
- Cobertura de FR del 100 % y de SC 3/3.
- Ambigüedades: 1 (U2, resuelta). Duplicados: 0. Críticos: 0.
- Hallazgos: 8. Resueltos: 4 (I1, I2, I3, U2). Aceptados: 2 (G1, E1). Pendientes de Francisco:
  2 (U1, cambio de base común; E2, aviso).

## Siguiente fase

1. Acordar U1 con Francisco. Si lo acepta, aplicar el método en `UsuariosService` y su fila en
   `servicios-entre-modulos.md` en un commit de base común, y quitar de T031 el valor
   provisional `usuario: {id}`.
2. Commits (base común del clarify aparte) y `/speckit-implement` sobre spec-002 en el orden
   de `tasks.md`, ejecutando siempre en contenedores.

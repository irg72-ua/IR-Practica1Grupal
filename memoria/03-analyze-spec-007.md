# Análisis de consistencia de spec-007 (`/speckit-analyze`)

**Fecha**: 2026-11-12 · **Ámbito**: `specs/007-historico-intervenciones/` (`spec.md`, `plan.md`,
`tasks.md` y `quickstart.md`). **Responsable**: Izan Ruzafa (con Claude Code). Se ha cruzado
con:
- la base común: `contracts/07-historico.md`, `00-convenciones-api.md`, `01-activos.md`,
  `05-ejecucion.md`, `06-averias.md`, `data-model.md` (transiciones de la orden, §Averia),
  `servicios-entre-modulos.md` y `research.md` R2, R3, R9 y R10;
- el código de `main` (`OrdenesService.cerradasDeActivo`, `GestionOrdenesRepository`, entidades
  de `ejecucion` y `averias`, `EjecucionService`/`AveriasService` aún sin implementar,
  `ArquitecturaModularTest`);
- la rama `origin/spec-004`, la PR #3 (`spec-001-pruebas-intermitentes`) y los planes de
  spec-005, spec-006 y spec-008 de Francisco;
- la constitución v1.2.0.

> Las respuestas del clarify las eligió Claude con la opción recomendada y están pendientes de
> confirmar por Izan (ver `memoria/02-clarify-spec-007.md`).

## Resultado

La trazabilidad es completa:
- los 7 FR, los 3 SC y los 21 criterios `HU-07-CA1…CA21` tienen al menos una tarea de prueba y
  una de implementación (cobertura del 100 % tras G1);
- los 3 endpoints de `contracts/07-historico.md` tienen tarea (T012, T018, T023), con los
  400/403/404/409;
- ninguna tarea implementa código de Francisco: `EjecucionService` y `AveriasService` no se
  tocan (B1);
- los ficheros comunes se limitan a `PaginaDeOpcion.jsx` (2 líneas).

No hay hallazgos críticos:
- los 6 hallazgos que dependían solo de Izan **se han corregido** en `spec.md`, `plan.md` y
  `tasks.md`;
- C1 (diseño con B1–B5 provisionales) queda aceptado por encargo del usuario, con la condición
  de que la PR no se abra sin el acuerdo (T034 antes de T037). Al final, la PR se abrió antes,
  por decisión de Izan, y el acuerdo llegó el 2026-11-19;
- E1–E3 quedan **pendientes de Francisco** (sus specs). Solo se han apuntado; no se ha tocado
  `specs/000-base-comun/` ni ninguna spec suya.

## Comprobaciones

| # | Comprobación | Resultado |
|---|---|---|
| A1 | CA ↔ endpoints de `contracts/07-historico.md` | OK. Lista T012, detalle T018, resumen T023; 400 en T021 (CA10, CA16), 404 en T010/T017 (CA18), 409 en T017 (CA21), 403/401 en T026 (CA13) |
| A2 | Entidades y migraciones | OK. Todo existe en V1 (`registro_ejecucion.orden_id` único, índices de consumo y avería). Sin migraciones ni entidades nuevas (principio VIII) |
| A3 | Principio II y R9 | OK. `indicadores.historico` usa solo `ActivosService`, `OrdenesService` y su propio repositorio; ArchUnit Q13 solo prohíbe los paquetes `<modulo>.repositorio` ajenos, y R2 permite las referencias JPA entre módulos. Nadie depende de `indicadores` |
| A4 | Principio VI | OK. `hasAnyRole('PLANIFICADOR','RESPONSABLE_FIABILIDAD')` en los 3 métodos (T012, T018, T023); el frontend oculta la opción (menú ya limitado) y el enlace (T027) |
| A5 | Orden y fecha de la intervención | El contrato manda `fin`/`fechaCancelacion`; `main` ordenaba por `fechaProgramada`. Lo corrigen T002/T003 sin cambiar la firma. Según `data-model.md`, solo se cancela una PENDIENTE, así que una cancelada nunca tiene registro: no hay caso «cancelada con ejecución a medias» |
| A6 | Activo de baja | OK. Q3 y CA5/CA17. El buscador usa `incluirBaja=true` (contrato 01), sin endpoint nuevo |
| A7 | Ficheros comunes y spec-004 | OK. `origin/spec-004` toca `App.jsx`, `test/setup.js`, `OrdenTrabajoRepository` y `OrdenResumen`/`OrdenDetalle`: spec-007 no toca ninguno. La PR #3 toca `ArbolActivosPagina.test.jsx`: ver I1 |
| A8 | Errores intermitentes del frontend | El histórico no usa `message` (errores en `Alert`, plan decisión 12), así que sus pruebas no tienen el temporizador que causa `window is not defined`. La corrección de `modulos/activos` sigue en la PR #3 y no se repite aquí |

## Hallazgos

| Id | Categoría | Gravedad | Evidencia | Decisión | Responsable | Estado |
|---|---|---|---|---|---|---|
| P1 | Rendimiento (SC-003) | MEDIA | `cerradasDeActivo` devuelve `OrdenTrabajo` con `plan`, `averia` y `tecnico` perezosos. La lista (≤ 100 por página) y, sobre todo, el resumen (todas las cerradas, `Pageable.unpaged()`) harían una consulta por orden y relación (N+1) | `left join fetch` de plan, avería y técnico en la consulta (no en la `countQuery`) | Izan | Resuelto: plan decisión 2, T003 |
| I1 | Riesgo de conflicto | MEDIA | T028 añadía la prueba CA19 a `FE/modulos/activos/ArbolActivosPagina.test.jsx`, que la PR #3 (aún sin fusionar) también modifica | Prueba en un fichero nuevo, `FichaActivoHistorico.test.jsx`; esperar a que la ficha termine de cargar | Izan | Resuelto: plan (estructura), T028 |
| C1 | Proceso / principio VIII | MEDIA | El plan y las tareas se diseñan con B1–B5 aplicados antes de que Francisco los acepte (encargo del usuario). B1 cambia de hecho quién consume cuatro métodos de `servicios-entre-modulos.md` | Aceptado como provisional: `specs/000-base-comun/` no se toca. La Fase 8 exige el acuerdo (T034) antes del commit de base común y de la PR (T037). Si Francisco rechaza B1, el histórico tiene que esperar a sus métodos | Izan + Francisco | Aceptado; acuerdo de Francisco el 2026-11-19 (T034) |
| E1 | Dependencia (spec-005) | MEDIA | `specs/005-registro-ejecucion-orden/plan.md` y `tasks.md` no planifican `EjecucionService.registroDeOrden` ni `consumosDeActivo`; en `main` lanzan `UnsupportedOperationException` y su único consumidor previsto era 007 | Con B1, 007 ya no los necesita. Francisco decide si los implementa, los deja o los quita (cambio de base común, en el acuerdo de la Fase 8) | Francisco | Resuelto el 2026-11-19: 007 no los usa y Francisco los conserva (R3) |
| E2 | Dependencia (spec-005) | MEDIA | El histórico lee tal cual lo que deja spec-005: registro con `tecnicoNombre` (copia al iniciar), `fin`, `minutosEmpleados`, observaciones y resultados por **posición** (R10), consumos, y la avería RESUELTA con `fechaResolucion = fin` (`contracts/05-ejecucion.md`). Si una completada no tuviera registro, saldría con la fecha programada y sin tiempo (plan, decisión 4) | Recordar a Francisco que esas reglas del contrato son las que consume el histórico | Francisco | Pendiente de avisar (T032) |
| E3 | Dependencia (spec-006 / 008) | BAJA | spec-006 implementa `AveriasService.abiertasDeActivo`/`deActivoEnPeriodo` para 008; 007 tiene su propia consulta de averías abiertas (`estado = ABIERTA`) | Mantener la misma definición de «avería abierta» en las dos; si cambia en 006, avisar a Izan | Francisco | Pendiente de avisar (T032) |
| G1 | Cobertura | BAJA | SC-001 (< 20 s localizar y abrir) y SC-002 (100 % de las cerradas en el histórico) no tenían tarea explícita | SC-001 se mide en el recorrido en el navegador (T030); SC-002 lo cubre la prueba de paginación sin repeticiones (T010) | Izan | Resuelto: T030 |
| L1 | Riesgo técnico | BAJA | La consulta corregida usa una unión por entidad (`left join RegistroEjecucion r on r.orden = o`) y `cast(… as LocalDateTime)` en JPQL; Hibernate 7 debería admitirlos, pero sin comprobar | Alternativa documentada: consulta nativa equivalente con la misma firma | Izan | Resuelto: plan decisión 2, T003 |
| I2 | Redacción | BAJA | El Escenario 1 decía «o desde el árbol», pero tras Q4 el acceso es la ficha del activo (que se abre desde el árbol) | Redactado «o desde su ficha en el árbol» | Izan | Resuelto: `spec.md` |
| U1 | Infraespecificación | BAJA | No se decía qué pasa con una completada sin registro (no ocurre con spec-005, pero sí en datos de pruebas antiguos de spec-003) | Fecha = programada, técnico de la orden, sin tiempo; documentado como caso anómalo | Izan | Resuelto: plan decisiones 2 y 4 |
| L2 | Riesgo de pruebas | BAJA | Los errores intermitentes `window is not defined` de `modulos/activos` pueden salir en la batería de spec-007 porque la rama no tiene la PR #3 | No se corrigen aquí (encargo del usuario); si salen, se anotan (T029). Las pruebas nuevas de 007 no usan `message` | Izan | Aceptado |

## Matriz de trazabilidad (requisitos → criterios → tareas)

| Requisito | Criterios | Tareas de prueba | Tareas de implementación | Notas |
|---|---|---|---|---|
| FR-001 localizar (incluidos los de baja) y acceso desde menú y ficha | CA17, CA19 | T016, T028 | T008, T014, T015, T027 | Q3, Q4 |
| FR-002 orden por fecha de intervención; datos de cada una; averías abiertas | CA1–CA4, CA20 | T002, T010, T016 | T003, T011, T013, T014 | Q5, B4, P1 |
| FR-003 detalle | CA6, CA7, CA21 | T017, T020 | T018, T019 | B4 |
| FR-004 filtros y validación | CA8–CA10, CA15, CA16 | T021, T025 | T006, T024 | Q2, B3 |
| FR-005 resumen | CA11, CA14 | T022, T025 | T005, T023, T024 | Q1, B2 |
| FR-006 solo lectura, PLAN y RF | CA12, CA13 | T026 | T012, T018, T023 | |
| FR-007 activo de baja igual que operativo | CA5, CA17, CA18 | T010, T016 | T004, T011, T014 | Q3, B5 |
| SC-001 localizar y abrir < 20 s | — | T030 (navegador) | T014 | G1 |
| SC-002 100 % de las cerradas | CA1, CA2 | T010 (paginación) | T003, T011 | G1 |
| SC-003 < 2 s por página con 500 | — | T030 (converge) | T003, T005 | P1 |
| Base común B1–B5 | — | — | T034–T037 | C1 |

**Métricas**:
- 7 FR, 3 SC y 21 CA; 37 tareas (33 de spec-007 y 4 de la Fase 8 de base común).
- Cobertura de FR del 100 % y de SC 3/3 (tras G1).
- Ambigüedades: 1 (U1, resuelta). Duplicados: 0. Críticos: 0.
- Hallazgos: 11 (MEDIA 5, BAJA 6). Resueltos: 6 (P1, I1, G1, L1, I2, U1). Aceptados: 2 (C1,
  con el acuerdo pendiente; L2). Pendientes de Francisco: 3 (E1, E2, E3).

## Siguiente fase

1. Llevar a Francisco: el acuerdo de B1–B5 (Fase 8) y E1–E3 (texto en T032; lo envía el
   usuario).
2. `/speckit-implement` sobre spec-007 en el orden de `tasks.md`, siempre en contenedores y sin
   tocar `specs/000-base-comun/` hasta la Fase 8.

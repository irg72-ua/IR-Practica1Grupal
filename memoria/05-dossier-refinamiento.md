# Dossier de refinamiento (apartados 5.1–5.4 del enunciado)

**Fecha**: 2026-11-21 · **Estado del código**: rama `main` · **Responsables**: Izan Ruzafa
(HU-01, 02, 03 y 07) y Francisco Torres (HU-04, 05, 06 y 08); cada uno revisa las historias del otro.

Este documento reúne en un solo sitio las evidencias del refinamiento que pide el enunciado
(clarify, analyze, converge y verificación integrada) y las enlaza con los informes completos de
`memoria/`. Se ha elaborado a partir de esos informes, de `specs/00N-*/{spec,plan,tasks}.md`, del
`git log` y de una búsqueda de los identificadores de criterio en las pruebas
(`backend/src/test`, `frontend/src`). Los informes originales no se han reescrito: conservan cada
iteración tal como se hizo, y lo que cambió después se anota en el [§7](#7-notas-posteriores-a-los-informes).

## Índice

1. [Dónde está cada evidencia](#1-dónde-está-cada-evidencia)
2. [Balance de la iteración](#2-balance-de-la-iteración)
3. [Registro mínimo](#3-registro-mínimo)
4. [Matriz de trazabilidad de las ocho historias](#4-matriz-de-trazabilidad-de-las-ocho-historias)
5. [Revisión cruzada entre integrantes](#5-revisión-cruzada-entre-integrantes)
6. [Verificación integrada y regresión](#6-verificación-integrada-y-regresión)
7. [Notas posteriores a los informes](#7-notas-posteriores-a-los-informes)

## 1. Dónde está cada evidencia

| Actividad del enunciado | Evidencia pedida | Dónde está |
|---|---|---|
| 5.1 clarify | Registro de decisiones (pregunta, respuesta, justificación, historia) | `memoria/02-clarify-spec-001.md` … `02-clarify-spec-008.md`, apartado «Preguntas y decisiones» |
| 5.1 clarify | Diferencia entre la spec anterior y la revisada | Apartado «Diff de `spec.md` (antes → después)» de cada `02-clarify-spec-00N.md` (en 004, 005, 006 y 008 se añadió el 2026-11-21 a partir de `git diff`) |
| 5.2 analyze | Informes inicial y final | Inicial: `memoria/03-analyze-spec-00N.md`; final: `03-analyze-spec-00N-v2.md` de las 8 specs (006 y 008, antes de implementar; las otras seis, el 2026-11-21 tras implementar y converger); base común: `01-analyze-base-comun.md` |
| 5.2 analyze | Registro de hallazgos | Tabla «Hallazgos» de cada informe y el [§3](#3-registro-mínimo) de este documento |
| 5.2 analyze | Matriz de trazabilidad de las 8 historias | [§4](#4-matriz-de-trazabilidad-de-las-ocho-historias) |
| 5.3 converge | Informes, tareas añadidas, commits y pruebas antes/después | `memoria/04-converge-spec-00N.md`: todas con una segunda iteración tras implementar sus tareas de convergencia (004 y 005 el 2026-11-19; 001, 002, 003, 006 y 007 el 2026-11-21; 008 salió limpio a la primera); tareas añadidas al final de cada `tasks.md` |
| 5.4 | Recorridos completos entre historias de distintos integrantes | `memoria/integracion-main.md` §9 y `memoria/recorridos/recorrido_integracion.py` |
| 5.4 | Regresión | Baterías completas en Docker tras cada fusión (`integracion-main.md` §2, §6 y §11; `docs/memoria.md` §7.2) |
| 5.4 | Balance de la iteración | [§2](#2-balance-de-la-iteración) |
| 5.4 | Registro mínimo | [§3](#3-registro-mínimo) |

## 2. Balance de la iteración

Comparación entre la primera versión de cada spec (esqueleto común `73c8314`, 2026-10-22) y la
versión final de `main`.

### 2.1 Totales

| Indicador | HU de Izan (001, 002, 003, 007) | HU de Francisco (004, 005, 006, 008) | Total |
|---|---:|---:|---:|
| Ambigüedades resueltas por clarify (preguntas resueltas / formuladas) | 20/20 | 23/23 | **43/43** |
| Hallazgos de analyze vigentes | 43 | 41 (+4 de primeras pasadas, superados por la segunda) | **84** |
| — resueltos o cerrados | 38 | 38 | 76 |
| — aceptados con justificación | 4 | 3 | 7 |
| — abiertos | 1 (E2 de 003, parcial; E2 de 007 se cerró en el analyze final) | 0 | **1** |
| Hallazgos del analyze final (2026-11-21): corregidos / aceptados / abiertos | 8 / 3 / 0 de 11 | 7 / 2 / 0 de 9 | **15 / 5 / 0** de 20 |
| — críticos o altos sin resolver | 0 | 0 | **0** |
| Brechas de converge cerradas / detectadas | 7/8 (1 aceptada sin tarea; además T051) | 11/11 | **18/19** |
| Criterios de aceptación con prueba automática | 86/86 | 48/48 | **134/134** |
| Tareas cerradas / totales | 203/203 | 131/131 | **396/396** (con las 62/62 de la base común) |

El único hallazgo abierto no bloquea ningún criterio: E2 de 003 (DTO de órdenes duplicados)
queda como deuda técnica acordada el 2026-11-19 (`docs/memoria.md` §10.4) después de añadir
`activoDeBaja`. E2 de 007, un aviso a Francisco sobre los datos de spec-005 que lee el
histórico, se cerró en el analyze final del 2026-11-21 con la evidencia del paso A10 de
`recorrido_integracion.py`. Los 20 hallazgos del analyze final son documentales (texto desfasado
tras la implementación y el converge) y no cambian el código; los 5 aceptados son tiempos de uso
de una persona (SC-001 de 001, 002, 004, 005 y 007). La brecha aceptada sin tarea es F2 de 003 (`testTimeout` en
`vite.config.js`, avisado a Francisco).

### 2.2 Por especificación

#### HU de Izan

| Spec | Clarify (resueltas/total) | Analyze (total; por gravedad; estado actual) | Converge (brechas cerradas/total) | CA con prueba automática | Recorrido de verificación | Tareas cerradas/total | ¿Analyze repetido (inicial y final)? |
|---|---|---|---|---|---|---|---|
| 001 | 5/5 | 8 (CRÍTICA 1, MEDIA 4, BAJA 3): 7 resueltos/cerrados, 1 aceptado (E2), 0 abiertos | 3/3 (F1–F3 → T048–T050), más T051 posterior | 18/18 | API V1–V17 17/17 (el script no está en `memoria/recorridos/`); navegador N1–N10 10/10 (usuario, 2026-10-29) | 51/51 | Sí: inicial y final (`03-analyze-spec-001-v2.md`, 2026-11-21) |
| 002 | 5/5 | 8 (MEDIA 2, BAJA 6): 6 resueltos/cerrados (I1, I2, I3, U2; U1 el 2026-11-19; E2 avisado con T058), 2 aceptados (G1, E1), 0 abiertos. El documento de analyze sigue diciendo 4 resueltos / 2 aceptados / 2 pendientes | 2/2 (F1–F2 → T060–T061) | 22/22 | API `recorrido_spec002.py` V1–V20 20/20; navegador N1–N12 (Playwright, 2026-11-19) 11/12, N10 OK tras la PR #13 → 12/12 | 61/61 | Sí: inicial y final (`03-analyze-spec-002-v2.md`, 2026-11-21) |
| 003 | 5/5 | 16 (ALTA 3, MEDIA 8, BAJA 5): 15 resueltos/cerrados (C1, BC1, E1, E3 y E4 se cerraron después del analyze), 0 aceptados, 1 abierto parcial (E2: `activoDeBaja` añadido en la PR #14; la unificación de DTO queda como deuda técnica) | 2 brechas: F1 cerrada (T053); F2 aceptada sin tarea | 25/25 | API `recorrido_spec003.py` 19/19 (V1–V18 + V9b); navegador N1–N17 17/17 (usuario, 2026-11-12) | 53/53 | Sí: inicial y final (`03-analyze-spec-003-v2.md`, 2026-11-21) |
| 007 | 5/5 (las eligió Claude y las confirmó Izan) | 11 (MEDIA 5, BAJA 6): 9 resueltos/cerrados, 1 aceptado (L2), 1 avisado sin cierre explícito (E2) | 1/1 (F1 → T038) | 21/21 (CA17 solo con prueba de frontend) | API `recorrido_spec007.py` 18/18 (V4, V18 y V20 solo se ven en la interfaz); navegador N1–N20 **no realizado, por decisión de Izan** (T030 cerrada con nota) | 38/38 | Sí: inicial y final (`03-analyze-spec-007-v2.md`, 2026-11-21) |

#### HU de Francisco

| Concepto | spec-004 | spec-005 | spec-006 | spec-008 |
|---|---|---|---|---|
| Preguntas de clarify (resueltas/total) | 4/4 (2026-10-23) | 5/5 (2026-10-23) | 7/7 (6 el 2026-10-23 + 1 el 2026-11-19) | 7/7 (6 el 2026-10-23 + 1 el 2026-11-13; Q5 corregida) |
| Hallazgos de analyze (resueltos/aceptados/abiertos sobre total) | 1/3/0 sobre 4 (1 ALTA resuelta; 3 BAJA aceptadas) | 3/0/0 sobre 3 (H1–H3 menores, sin gravedad; 8 comprobaciones OK) | v1: 0/0/0 sobre 2 (superados por v2) · v2: 17/0/0 sobre 17 (4 CRÍTICA, 4 ALTA, 6 MEDIA, 3 BAJA) | v1: 0/0/0 sobre 2 (superados por v2) · v2: 17/0/0 sobre 17 (4 CRÍTICA, 5 ALTA, 5 MEDIA, 3 BAJA; L1–L3 agrupados) |
| Brechas de converge (cerradas/total) | 4/4 (F1–F2 el 2026-11-12; F3–F4 el 2026-11-19) | 5/5 (F1–F4 el 2026-11-12; F5 el 2026-11-19) | 2/2 (F1 por aclaración de spec; F2); 2.ª iteración el 2026-11-21: converged | 0/0 («Converged») |
| Criterios con prueba automática (n/total) | 10/10 (BE 10, FE 9) | 14/14 (BE 14, FE 13) | 12/12 (BE 12, FE 11) | 12/12 (BE 12, FE 10 con id) |
| Recorrido de verificación | V1–V11 navegador (2026-11-12; V5 parcial por datos, V8 tras T037) + comprobación de `activoDeBaja` (2026-11-19) | V1–V10 navegador/API/SQL (2026-11-12); V11 con V12 de 006 | V1–V12 navegador, API y SQL (2026-11-12) | V1–V11 navegador, API y SQL (2026-11-13; fallo V4 corregido, D2) |
| Tareas cerradas/total | 39/39 | 36/36 | 32/32 | 24/24 |
| Analyze inicial y final | Sí: inicial 2026-10-23 y final 2026-11-21 (`03-analyze-spec-004-v2.md`) | Sí: inicial 2026-10-23 y final 2026-11-21 (`03-analyze-spec-005-v2.md`) | Sí: inicial 2026-10-23 y segunda pasada 2026-11-12 | Sí: inicial 2026-10-23 y segunda pasada 2026-11-13 |
| Baterías finales | Backend 232/232 y frontend 125/125 sobre `main` (2026-11-21; 124/124 el 2026-11-20 y 123/123 en el cierre de Francisco del 2026-11-19) | igual | igual | igual |

## 3. Registro mínimo

Campos que pide el apartado 5.4 del enunciado. Una fila por decisión de clarify, hallazgo de
analyze o brecha de converge. «Comando» indica la skill de Spec Kit utilizada; el texto exacto
está en el apartado «Comando utilizado» de cada informe. «—» = no registrado.

### 3.1 HU de Izan Ruzafa (revisor: Francisco Torres)

#### spec-001 (HU-01 Jerarquía de activos y repuestos)

| Historia y criterio | Hallazgo o decisión | Comando | Documentos o código afectados | Tarea y commit | Prueba y resultado | Responsable | Revisor | Estado |
|---|---|---|---|---|---|---|---|---|
| HU-01-CA6 | Q1: se permite retirar con OT abiertas, con `avisos` (opción A) | clarify | spec.md (CA6, FR-005); `servicios-entre-modulos.md` (`OrdenesAbiertasDeActivo`) | T021 · `28d9477`, `a0ce6be` | `JerarquiaTest.hu01_ca6_bajaConAviso` OK; API V6 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| HU-01-CA15, CA16 | Q2: activo de baja solo lectura y reactivable (B; se recomendaba A) | clarify | spec.md (CA15–16 nuevos, FR-005); `data-model.md`, `contracts/01-activos.md` (`POST …/reactivacion`) | T023, T024 · `28d9477`, `a0ce6be` | `hu01_ca15_bajaSoloLectura`, `hu01_ca16_reactivacion` OK; V8–V9 OK | Izan Ruzafa | Francisco Torres | Cerrado (base común aceptada el 2026-10-29) |
| HU-01-CA4 | Q3: cambiar el tipo con planes activos se permite con aviso (A) | clarify | spec.md (CA4, casos límite) | T011 · `28d9477` | `hu01_ca4_edicionConAviso` OK; V4 OK (aviso real en la V16 de spec-002) | Izan Ruzafa | Francisco Torres | Cerrado |
| HU-01-CA17, CA18 | Q4: se elimina un repuesto sin consumos; con consumos, 409 (A) | clarify | spec.md (CA17–18, FR-007); `contracts/01-activos.md` (`DELETE /api/repuestos/{id}`) | T039, T040 · `28d9477`, `a0ce6be` | `hu01_ca17_repuestoConConsumos`, `hu01_ca18_repuestoSinConsumos` OK; V14–V15 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| Casos límite (CA8, nombres) | Q5: nombres comparados sin mayúsculas ni espacios y guardados con `trim` (A; al principio C) | clarify | spec.md (casos límite, entidades) | T012, T032 · `28d9477` | `hu01_casosLimite_nombresNormalizados` OK; V10 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| Principio VIII | C1 (CRÍTICA): base común cambiada sin acuerdo | analyze | `data-model.md`, `contracts/01-activos.md`, `servicios-entre-modulos.md`; plan (fila VIII) | — · `a0ce6be` | — | Izan + Francisco | — | Cerrado (acuerdo del 2026-10-29) |
| HU-01 (`cambiarEstado`) | I1 (MEDIA): `cambiarEstado` no toca activos DE_BAJA | analyze | plan §5; `servicios-entre-modulos.md` | T046 · `a0ce6be` | `ActivosServiceTest.cambiarEstado` OK | Izan Ruzafa | Francisco Torres | Resuelto |
| HU-01-CA16 | U1 (MEDIA): al reactivar con una avería abierta, queda operativo | analyze | spec.md (caso límite) | — · `28d9477` | — | Izan Ruzafa | Francisco Torres | Resuelto |
| HU-01-CA9 | U2 (MEDIA): un tipo con checklist no se borra | analyze | spec.md (caso límite) | T033 · `28d9477` | `CatalogoTest.hu01_ca9_tipoConChecklist` OK | Izan Ruzafa | Francisco Torres | Resuelto |
| HU-01-CA7 | U3 (BAJA): las lecturas cuentan como historial | analyze | spec.md (caso límite) | T022 · `28d9477` | `JerarquiaTest.hu01_ca7_borradoSinDatos` (caso con lecturas) OK | Izan Ruzafa | Francisco Torres | Resuelto |
| SC-001, SC-003 | G1 (MEDIA): no había tarea de medición | analyze | tasks.md T045 | T045 · `28d9477` | Árbol con 209 activos: máx. 23 ms; alta: media 14 ms; N8–N9 OK | Izan Ruzafa | Francisco Torres | Resuelto |
| (spec-006) | E1 (BAJA): `exigirNoDeBaja` da 400 en el plan de 006 y 409 en el contrato | analyze | `specs/006-*/plan.md` | T046 · — | integracion-main §7: 409 por API (B8) | Francisco Torres | — | Cerrado (aviso del 2026-10-29) |
| HU-01-CA7, CA18 | E2 (BAJA): con los verificadores provisionales no se puede ver en el navegador | analyze | — | T022, T040 · — | `@MockitoBean` en `PruebaActivos`: cubre los dos caminos | Izan Ruzafa | Francisco Torres | Aceptado |
| FR-001 | F1 (MEDIA, partial): renombrar planta y línea no tenía interfaz | converge | `ArbolActivosPagina.jsx` | T048 · `28d9477` | `ArbolActivosPagina.test` «FR-001: … renombra …» OK (frontend 20/20) | Izan Ruzafa | Francisco Torres | Hecha |
| plan (ficheros comunes) | F2 (MEDIA): conflicto de `App.jsx` y `setup.js` con spec-004 | converge | `App.jsx`, `test/setup.js`; `cambios-base-comun-izan.md` | T049 · `28d9477` | `git merge-file` con `origin/spec-004` sin conflictos | Izan Ruzafa | Francisco Torres | Hecha |
| CA9, CA18 (quickstart) | F3 (BAJA): V11 y V15 del quickstart estaban mal | converge | `quickstart.md` | T050 · `28d9477` | V11 y V15 OK | Izan Ruzafa | Francisco Torres | Hecha |
| Pruebas del frontend | Nota posterior: `window is not defined` intermitente | converge (§7) | pruebas de `modulos/activos`, `entornoPruebas.js` | T051 · `8fe16bf` (PR #3) | Pasadas con exit 1: 2/8 antes, 0/10 después | Izan Ruzafa | Francisco Torres | Hecha |

#### spec-002 (HU-02 Planes preventivos)

| Historia y criterio | Hallazgo o decisión | Comando | Documentos o código afectados | Tarea y commit | Prueba y resultado | Responsable | Revisor | Estado |
|---|---|---|---|---|---|---|---|---|
| HU-02-CA13, CA14 | Q1 (obligatoria): los planes de un activo de baja quedan en suspenso y se reanudan al reactivarlo (A) | clarify | spec.md (CA13–14, FR-009); `contracts/02-planes.md` (`suspendido`, 409), `servicios-entre-modulos.md`, `data-model.md` | T044–T046 · `93d036f`, `d64a15e` | `EstadoPlanesTest.hu02_ca13_suspension`, `hu02_ca14_reactivacion` OK; V14–V15 OK | Izan Ruzafa | Francisco Torres | Cerrado (base común aceptada el 2026-11-05) |
| HU-02-CA15, CA16 | Q2: las horas las registran PLAN y TEC; recálculo y referencia tras ejecutar (A) | clarify | spec.md (Escenario 2, CA15–16, FR-003/004) | T027–T030 · `93d036f` | `LecturasContadorTest.hu02_ca15_todosLosPlanes`, `hu02_ca16_referenciaTrasEjecucion` OK; V12 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| HU-02-CA2, CA17, CA18 | Q3: límites (1–3.650 días o 1–100.000 h; ≤ 40 h; lectura ≤ 9.999.999 h) (A) | clarify | spec.md (CA17–18); `data-model.md` (máximos) | T003, T015, T029 · `93d036f`, `d64a15e` | `hu02_ca17_limites`, `hu02_ca18_limitesLectura` OK; V4 y V13 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| HU-02-CA19, CA20 | Q4: se puede modificar todo salvo el activo; la orden abierta no cambia (A) | clarify | spec.md (CA19–20, FR-007) | T040, T041 · `93d036f` | `hu02_ca19_cambiarPeriodicidad`, `hu02_ca20_ordenGeneradaIntacta` OK; V7–V8 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| HU-02-CA21, CA22 | Q5: solo PLAN consulta planes y checklists (A) | clarify | spec.md (CA21–22, FR-008) | T036, T037 · `93d036f` | `PermisosPlanesTest.hu02_ca21_soloPlanificadorConsulta`, `hu02_ca22_lecturas` OK; V19–V20 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| HU-02-CA5 (lecturas) | U1 (MEDIA): las lecturas devuelven `usuario` sin nombre; hace falta un método en `UsuariosService` | analyze | `UsuariosService.java`, `servicios-entre-modulos.md`, `contracts/01` | T031, T060 · `875fc01`, `ef0e456` (merge `369d782`) | `LecturasContadorTest` (`usuario.nombre`) y `LecturasActivo.test` (T060) OK | Izan + Francisco | Francisco Torres | Cerrado el 2026-11-19 (el analyze aún lo marca «pendiente») |
| HU-02-CA3, FR-001 | I1 (MEDIA): «operativo» frente a «no de baja» | analyze | spec.md (Escenario 1, CA3, FR-001) | T014 · `93d036f` | `hu02_ca3_activoDeBaja` OK; V5 OK | Izan Ruzafa | Francisco Torres | Resuelto |
| FR-005 | I2 (BAJA): comprobar el tipo sin `TipoActivoRepository` → `CatalogoService.tipos()` | analyze | tasks.md T052, plan | T052 · `93d036f` | `ArquitecturaModularTest` OK | Izan Ruzafa | Francisco Torres | Resuelto |
| HU-02-CA6, CA18 | I3 (BAJA): la validación de lecturas va solo en `activos` | analyze | tasks.md T003 y T030; plan §4 | T003, T030 · `93d036f` | `ArquitecturaModularTest` OK | Izan Ruzafa | Francisco Torres | Resuelto |
| FR-004 | U2 (BAJA): la fecha de la lectura la pone el sistema | analyze | spec.md (FR-004) | — · `93d036f` | — | Izan Ruzafa | Francisco Torres | Resuelto |
| HU-02 (edición) | G1 (BAJA): `PlanPreventivo` no tiene `@Version` | analyze | — | — | — | Izan Ruzafa | Francisco Torres | Aceptado |
| HU-02-CA16, FR-006 | E1 (BAJA): la prueba de punta a punta depende de 003 y 005 | analyze | quickstart §3 | T007, T028, T041, T044, T045, T051 · — | `ServiciosPublicosPlanesTest` OK | Izan Ruzafa | Francisco Torres | Aceptado |
| (spec-005) | E2 (BAJA): con los servicios reales, una lectura inválida da 400 en el cierre | analyze | `cambios-base-comun-izan.md` (T058) | T058 · `93d036f` | integracion-main §7 R1: `EjecucionTest` sin `@MockitoBean` | Francisco Torres | — | Avisado (T058); el analyze no está actualizado |
| contrato 01 §Lecturas | F1 (MEDIA, partial): `usuario: {id}` | converge | `UsuariosService`, ficha de lecturas | T060 · `ef0e456`, `369d782` | `LecturasActivo.test` OK | Izan Ruzafa | Francisco Torres | Hecha el 2026-11-19 |
| plan §5 | F2 (BAJA, partial): `horasUltimaEjecucion` se descarta al cambiar la periodicidad | converge | plan.md §5 | T061 · `ef0e456`, `369d782` | `hu02_ca19_cambiarPeriodicidad` OK | Izan Ruzafa | Francisco Torres | Hecha el 2026-11-19 |

#### spec-003 (HU-03 Generación de órdenes de trabajo)

| Historia y criterio | Hallazgo o decisión | Comando | Documentos o código afectados | Tarea y commit | Prueba y resultado | Responsable | Revisor | Estado |
|---|---|---|---|---|---|---|---|---|
| HU-03-CA14 | Q1 (obligatoria): la prioridad se copia del plan y queda fija (A) | clarify | spec.md (CA14, FR-003) | T010 · `98b359c` | `GeneracionOrdenesTest.hu03_ca14_prioridadFija` OK; V5 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| HU-03-CA5, CA15–CA17 | Q2 (obligatoria): asignación por menor % de ocupación, con desempates y aviso (A) | clarify | spec.md (CA5, CA6, CA15–17, FR-004, SC-002); `data-model.md` (B1), `contracts/03` (B5) | T011, T014 · `98b359c`, `9c17dc0` | `AsignacionCargaTest` (`hu03_ca5_menosCarga`, `ca15`, `ca16`, `ca17`, `sc002_repartoEquilibrado`) OK; V2 OK | Izan Ruzafa | Francisco Torres | Cerrado (B1 y B5 aceptados el 2026-11-12) |
| HU-03-CA10, CA18–CA20 | Q3: rangos del reajuste y fronteras incluidas (A) | clarify | spec.md (CA10, CA18–20, FR-002, FR-006); `data-model.md`, `contracts/03` (B6) | T004, T010, T024 · `98b359c`, `9c17dc0` | `hu03_ca10_fechaFueraDeRango`, `hu03_ca18_entradasInvalidas`, `hu03_ca19_fronteras`, `hu03_ca20_vencidosHoy` OK; V9 y V9b OK | Izan Ruzafa | Francisco Torres | Cerrado |
| HU-03-CA21–CA23 | Q4: con el activo de baja no se genera; las pendientes quedan marcadas y solo se pueden cancelar (A) | clarify | spec.md (CA21–23, FR-010); B1–B4 en `data-model.md`, `contracts/03` y `servicios-entre-modulos.md` | T010, T024, T037 · `98b359c`, `9c17dc0` | `hu03_ca21_suspendidoNoGenera`, `hu03_ca22_activoDeBaja`, `hu03_ca23_reactivacion` OK; V14–V16 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| HU-03-CA24, CA25 | Q5: la lectura no genera en el momento; la orden abierta no cambia (A) | clarify | spec.md (CA24–25, FR-001) | T010 · `98b359c` | `hu03_ca24_lecturaNoGenera`, `hu03_ca25_ordenAbiertaNoCambia` OK; V17 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| HU-03 (`PATCH`) | I2 (ALTA): la prueba del `version` obsoleto no se podía ejecutar | analyze | plan §5, tasks T024 | T024 · `98b359c` | — (prueba retirada) | Izan Ruzafa | Francisco Torres | Resuelto |
| CA19, CA20 (reloj) | I3 (ALTA): la `@TestConfiguration` anidada no se detecta → `RelojFijoPruebas` | analyze | plan §9, T005, T012 | T005, T012 · `98b359c` | `RelojFijoPruebas` con `@Import` en `PruebaOrdenes` OK | Izan Ruzafa | Francisco Torres | Resuelto |
| HU-06-CA2 (spec-006) | E1 (ALTA): firma de `crearCorrectiva` en el plan de 006 | analyze | `specs/006-*/plan.md` | T047 · — | `ServiciosPublicosOrdenesTest.hu06_ca2_crearCorrectiva` OK; integracion-main R5 cerrado | Francisco Torres | — | Cerrado |
| FR-006 | I1 (MEDIA): faltaba la duración en FR-006 y en el Escenario 2 | analyze | spec.md | — · `98b359c` | — | Izan Ruzafa | Francisco Torres | Resuelto |
| HU-03-CA13 | U1 (MEDIA): a CA13 le faltaban los `GET` | analyze | spec.md (CA13) | T038 · `98b359c` | `PermisosOrdenesTest.hu03_ca13_soloPlanificador` OK; V18 OK | Izan Ruzafa | Francisco Torres | Resuelto |
| Caso límite: técnico desactivado | U3 (MEDIA): pendientes de un técnico desactivado | analyze | spec.md, plan §4 | T024 · `98b359c` | `CargaReajusteTest.casoLimite_tecnicoDesactivado` OK | Izan Ruzafa | Francisco Torres | Resuelto |
| SC-002 | G1 (MEDIA): no tenía prueba | analyze | tasks T011 | T011 · `98b359c` | `AsignacionCargaTest.sc002_repartoEquilibrado` OK | Izan Ruzafa | Francisco Torres | Resuelto |
| Principio VIII | C1 (MEDIA): diseño con B1–B6 provisionales | analyze | Fase 7 de tasks.md | T049–T052 · `9c17dc0` | — | Izan + Francisco | — | Cerrado el 2026-11-12 |
| Regla del técnico | BC1 (MEDIA): «rol TECNICO y activo» pasa a valer «al asignar» | analyze | `data-model.md` | T050 · `9c17dc0` | — | Izan + Francisco | — | Cerrado el 2026-11-12 |
| DTO compartidos | E2 (MEDIA): DTO duplicados con spec-004 | analyze | `ordenes/web/OrdenResumen.java`, `OrdenDetalle.java`, `OrdenesDtos` | T047 · `614035f` (PR #14, `activoDeBaja`) | — | Francisco + Izan | — | Parcial: `activoDeBaja` añadido; la unificación queda como deuda técnica (integracion-main §12) |
| HU-05 (B4) | E3 (MEDIA): `marcarEnCurso` da 409 con el activo de baja | analyze | `servicios-entre-modulos.md`, `data-model.md` | T006, T008 · `9c17dc0` | `ServiciosPublicosOrdenesTest.hu03_ca22_noIniciarConActivoDeBaja` y `EjecucionTest.hu05_ca13_activoDeBajaNoSeInicia` OK | Francisco Torres | — | Cerrado |
| Caso límite: en curso | U2 (BAJA): una orden en curso no admite ningún `PATCH` | analyze | spec.md, T024 | T024 · `98b359c` | `CargaReajusteTest.casoLimite_enCurso` OK; V13 OK | Izan Ruzafa | Francisco Torres | Resuelto |
| HU-03-CA17 | L1 (BAJA): prueba frágil (duraciones sin fijar) | analyze | T011 | T011 · `98b359c` | `hu03_ca17_acumuladoDeLaEjecucion` OK | Izan Ruzafa | Francisco Torres | Resuelto |
| HU-03-CA3 | L2 (BAJA): `INSERT … ON CONFLICT … RETURNING` nativo | analyze | plan §2 | T015 · `98b359c` | `ConcurrenciaGeneracionTest` OK (la consulta nativa funcionó) | Izan Ruzafa | Francisco Torres | Resuelto |
| Registro del clarify (B5) | I4 (BAJA): faltaba `planesConOrdenAbierta` | analyze | `memoria/02-clarify-spec-003.md` | — · `98b359c` | — | Izan Ruzafa | Francisco Torres | Resuelto |
| (spec-005/006) | E4 (BAJA): quitar los `@MockitoBean` de `OrdenesService` | analyze | `EjecucionTest` | T047 · — | integracion-main §7: R1 cerrado | Francisco Torres | — | Cerrado |
| HU-03-CA1 (V4) | F1 (MEDIA, partial): el detalle no se veía en la interfaz | converge | `DetalleOrden.jsx` | T053 · `98b359c` | `DetalleOrden.test` (3 casos) OK; N4 OK | Izan Ruzafa | Francisco Torres | Hecha |
| Ficheros comunes | F2 (BAJA, unrequested): `testTimeout` en `vite.config.js` | converge | `frontend/vite.config.js`, `entornoPruebas.js` | — (aviso en T047) · `98b359c` | frontend 53/53 en 3 pasadas | Izan Ruzafa | Francisco Torres | Aceptado (sin tarea) |

#### spec-007 (HU-07 Histórico de intervenciones)

Las cinco respuestas del clarify las eligió Claude (opción A) y las confirmó Izan el 2026-11-12.

| Historia y criterio | Hallazgo o decisión | Comando | Documentos o código afectados | Tarea y commit | Prueba y resultado | Responsable | Revisor | Estado |
|---|---|---|---|---|---|---|---|---|
| HU-07-CA11, CA14 | Q1: el resumen cuenta solo las COMPLETADAS; top 3 con desempate por código (A) | clarify | spec.md (CA11, CA14, FR-005); `contracts/07-historico.md` (B2) | T022 · `5e1d2e2`, `7d6dda8` | `ResumenHistoricoTest.hu07_ca11_resumen`, `hu07_ca14_*` OK; V3 OK | Izan Ruzafa | Francisco Torres | Cerrado (B2 aceptado el 2026-11-19) |
| HU-07-CA10, CA15, CA16 | Q2: filtros opcionales, fronteras incluidas y 400 con entradas inválidas (A) | clarify | spec.md (CA10, CA15–16, FR-004); `contracts/07` (B3) | T021 · `5e1d2e2`, `7d6dda8` | `FiltrosHistoricoTest` (`ca10`, `ca15`, `ca16`) OK; V11–V13 y §4 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| HU-07-CA5, CA17, CA18 | Q3 (obligatoria): los activos de baja se ven, marcados (A) | clarify | spec.md (CA5, CA17–18, FR-007); `contracts/07` (B5) | T010, T016 · `5e1d2e2`, `7d6dda8` | `hu07_ca5_activoDeBaja`, `hu07_ca18_*`, `HistoricoPagina.test` (CA17) OK; V1 y V17 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| HU-07-CA13, CA19 | Q4: acceso por el menú y por la ficha, solo para PLAN y RF (A) | clarify | spec.md (CA13, CA19, FR-001, FR-006) | T026, T027, T028 · `5e1d2e2` | `PermisosHistoricoTest.hu07_ca13_resto403` y `FichaActivoHistorico.test` OK; V21 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| HU-07-CA2, CA20, CA21 | Q5: canceladas con motivo y sin checklist; 409 si la orden no está cerrada (A) | clarify | spec.md (CA2, CA20–21, FR-002); `contracts/07` (B4) | T010, T017 · `5e1d2e2`, `7d6dda8` | `hu07_ca2_cancelada`, `hu07_ca20_*`, `hu07_ca21_detalleCancelada`, `hu07_ca21_noCerrada` OK; V8 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| SC-003 | P1 (MEDIA): N+1 en `cerradasDeActivo` | analyze | plan D2; `GestionOrdenesRepository` | T003 · `5e1d2e2` | SC-003 con 500 cerradas: 20–22 ms de media | Izan Ruzafa | Francisco Torres | Resuelto |
| HU-07-CA19 | I1 (MEDIA): conflicto con la PR #3 en `ArbolActivosPagina.test.jsx` | analyze | `FichaActivoHistorico.test.jsx` (nuevo) | T028 · `5e1d2e2` | `FichaActivoHistorico.test` OK | Izan Ruzafa | Francisco Torres | Resuelto |
| Principio VIII | C1 (MEDIA): diseño con B1–B5 provisionales; la PR se abrió antes del acuerdo (decisión de Izan) | analyze | `servicios-entre-modulos.md`, `plan.md` común, `contracts/07` | T034–T037 · `7d6dda8`, `6a3555f` | — | Izan + Francisco | — | Cerrado (acuerdo del 2026-11-19) |
| (spec-005) | E1 (MEDIA): `registroDeOrden` y `consumosDeActivo` sin planificar | analyze | `servicios-entre-modulos.md` (B1) | T034 · `6a3555f` | — | Francisco Torres | — | Resuelto el 2026-11-19 (007 no los usa; R3 cerrado) |
| (spec-005) | E2 (MEDIA): reglas del cierre que consume el histórico | analyze | `cambios-base-comun-izan.md` | T032 · — | — | Francisco Torres | — | Avisado (T032); no hay cierre explícito registrado |
| (spec-006/008) | E3 (BAJA): la misma definición de «avería abierta» | analyze | `cambios-base-comun-izan.md` | T032 · — | integracion-main §7: A10 y A11 OK | Francisco Torres | — | Cerrado (integracion-main §7) |
| SC-001, SC-002 | G1 (BAJA): no tenían tarea explícita | analyze | tasks T010, T030 | T010, T030 · `5e1d2e2` | `HistoricoListaTest.paginacion` OK; SC-001 sin medir (N3 en el navegador no se hizo) | Izan Ruzafa | Francisco Torres | Resuelto (parcial: SC-001 sin medir) |
| HU-07-CA1 | L1 (BAJA): JPQL con unión por entidad y `cast` | analyze | plan D2, T003 | T003 · `5e1d2e2` | `ServiciosPublicosOrdenesTest.hu07_cerradasPorFechaDeIntervencion` OK | Izan Ruzafa | Francisco Torres | Resuelto |
| Escenario 1 | I2 (BAJA): «desde el árbol» pasa a «desde su ficha» | analyze | spec.md | — · `5e1d2e2` | — | Izan Ruzafa | Francisco Torres | Resuelto |
| HU-07 (completada sin registro) | U1 (BAJA): caso anómalo documentado | analyze | plan D2 y D4 | — · `5e1d2e2` | — | Izan Ruzafa | Francisco Torres | Resuelto |
| Pruebas del frontend | L2 (BAJA): errores intermitentes de `modulos/activos` sin la PR #3 | analyze | — | T029 · — | Batería final 71/71 sin `window is not defined` | Izan Ruzafa | Francisco Torres | Aceptado |
| Quickstart §4 | F1 (BAJA, partial): el script llamaba «V22» a la §4 | converge | `memoria/recorridos/recorrido_spec007.py` | T038 · `5e1d2e2` | `recorrido_spec007.py` 18/18 | Izan Ruzafa | Francisco Torres | Hecha |

### 3.2 HU de Francisco Torres (revisor: Izan Ruzafa)

#### spec-004 (HU-04, consulta de órdenes del técnico)

| Historia y criterio | Hallazgo o decisión | Comando | Documentos o código afectados | Tarea y commit | Prueba y resultado | Responsable | Revisor | Estado |
|---|---|---|---|---|---|---|---|---|
| HU-04-CA6 | Q1: «esta semana» = lunes–domingo, sin retrasadas previas (opción A) | clarify | spec (`Clarifications`, FR-005, CA6) | T018, T021 · `1d8533d` | BE `hu04_ca6_filtrosHoyYSemana` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-04-CA4 | Q2: detalle de orden propia cerrada → 404 «orden cerrada» (A) | clarify | spec (CA4, FR-006) | T019, T022 · `1d8533d` | BE `hu04_ca4_detalleDeOrdenCerradaDevuelve404` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-04-CA7 | Q3: correctiva sin checklist → mensaje + datos de la avería (B) | clarify | spec (CA7) | T019, T024, T025 · `1d8533d` | BE `hu04_ca7_detalleCorrectivaConAveria`; FE `MisOrdenDetalle.test.jsx` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| FR-008 | Q4: botón «Iniciar» navega a HU-05; 004 no modifica la orden (A) | clarify | spec (Escenario 2, FR-008) | T024, T025 · `1d8533d` | FE `MisOrdenDetalle.test.jsx` (T025) · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-04-CA4 | A1 (ALTA): faltaba prueba del 404 en el detalle de orden cerrada | analyze | tasks.md T019 | T019 · `1d8533d` | BE `hu04_ca4_detalleDeOrdenCerradaDevuelve404` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-04-CA3/CA5 | A2 (BAJA): cómo pintar «Retrasada» y etiquetas (Tag de AntD) | analyze | tasks.md T015 | T015 · `1d8533d` | — (nota sin cambio) | Francisco Torres | Izan Ruzafa | Aceptado |
| HU-04-CA1…CA10 | A3 (BAJA): mecanismo de sesión en pruebas de integración | analyze | tasks.md T007–T030 | — · `1d8533d` | — (patrón `AutenticacionTest`) | Francisco Torres | Izan Ruzafa | Aceptado |
| HU-04-CA6 | A4 (BAJA): `filtro` por defecto `TODAS` no escrito en contrato 03 | analyze | contracts/03, quickstart | — · `1d8533d` | — (solo documental) | Francisco Torres | Izan Ruzafa | Aceptado |
| HU-04-CA9 | F1 (ALTA, contradicts): alerta de error vacía (`error.mensaje` vs `message`) | converge | `MisOrdenDetalle.jsx`, `MisOrdenesPagina.jsx` | T037 · `6316059` | FE HU-04-CA9 y HU-04-CA10 · 46/46; V8 navegador OK | Francisco Torres | Izan Ruzafa | Cerrado |
| HU-04-CA7 | F2 (BAJA, unrequested): parche D4 y `@MockitoBean ActivosService` sobrantes | converge | `MisOrdenesService`, `MisOrdenesTest` | T036 · `6316059` | `MisOrdenesTest` 13/13 · backend 96/96 | Francisco Torres | Izan Ruzafa | Cerrado |
| HU-04-CA3 | F3 (ALTA, missing): falta `activoDeBaja` en `/api/mis-ordenes` (R6) | converge | `OrdenResumen`, `OrdenDetalle`, `mis-ordenes/*` | T038 · `614035f` | BE `hu04_ca3_activoDeBaja` (14/14); FE +2 HU-04-CA3 · 123/123 | Francisco Torres | Izan Ruzafa | Cerrado |
| — (calidad) | F4 (BAJA, partial): aviso `oxlint` set-state-in-effect | converge | `MisOrdenesPagina.jsx` | T039 · `614035f` | `oxlint` sin avisos en `mis-ordenes` | Francisco Torres | Izan Ruzafa | Cerrado |

#### spec-005 (HU-05, registro de la ejecución)

| Historia y criterio | Hallazgo o decisión | Comando | Documentos o código afectados | Tarea y commit | Prueba y resultado | Responsable | Revisor | Estado |
|---|---|---|---|---|---|---|---|---|
| HU-05-CA10 | Q1: `lecturaHoras` opcional; campo solo si plan HORAS (A) | clarify | spec (FR-006/FR-010, CA10) | T021 (+T036) · `4400986` | BE `hu05_ca10_*` (4); FE HU-05-CA10 · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-05-CA2 | Q2: cierre en un único `POST /cierre` atómico (A) | clarify | spec (FR-004, FR-005) | T014 · `4400986` | BE `hu05_ca2_cerrarOrdenCompleta` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-05-CA5 | Q3: > 3× duración → 400 `CONFIRMACION_REQUERIDA` + diálogo (A) | clarify | spec (CA5, FR-004) | T009, T014 · `4400986` | BE `hu05_ca5_*` (2); FE HU-05-CA5 (×2) · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-05-CA4 | Q4: desmarcar punto mientras EN_CURSO (`DELETE .../puntos`) (A) | clarify | spec (FR-002, CA14) | T008, T013 · `4400986` | BE `hu05_ca4_desmarcarPunto` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-05-CA12 | Q5: no se ejecutan órdenes de otro técnico (403) (A) | clarify | spec (CA12, FR-008) | T004, T011 · `4400986` | BE `hu05_ca12_ordenDeOtroTecnico`, `hu05_ca12_seguridadDeClase` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-05-CA5 | H1: caso límite «triple» fijado como 400 + `confirmarExceso` | analyze | plan, tasks T009 | T009 · `4400986` / `461c05b` | BE `hu05_ca5_tripleExactoSinConfirmacion` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-01-CA17 | H2: `UsoRepuestoVerificador` lo implementa `ejecucion` | analyze | tasks T028, Notas | T028 · `461c05b` | BE `verificadorDeConsumosDeRepuesto` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-05-CA10 | H3: `horasActivo` distinto con/sin lectura | analyze | tasks T021 | T021 · `461c05b` | BE `hu05_ca10_planPorHorasConLectura` / `SinLectura` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-05-CA13 | F1 (ALTA, missing): sin prueba de activo de baja; registro antes de la transición (B4) | converge | `EjecucionService.iniciar`, `EjecucionTest` | T033 · `b69c0d6` | BE `hu05_ca13_activoDeBajaNoSeInicia` · 27/27 | Francisco Torres | Izan Ruzafa | Cerrado |
| HU-05-CA1…CA14 | F2 (BAJA, unrequested): doble de `OrdenesService` innecesario | converge | `EjecucionTest` | T032 · `b69c0d6` | `EjecucionTest` 27/27 con servicio real | Francisco Torres | Izan Ruzafa | Cerrado |
| HU-05-CA1 | F3 (BAJA, partial): inicio/fin con nanosegundos en pantalla | converge | `EjecucionOrdenPagina.jsx` | T034 · `b69c0d6` | Recorrido V1 y V6 · OK | Francisco Torres | Izan Ruzafa | Cerrado |
| HU-05-CA11 | F4 (MEDIA, partial): cierre de correctivas depende de `resolverPorOrden` (006) | converge | quickstart V11 | T035 · `9ea85e4` | V12 de 006 (cierra V11 de 005) · OK | Francisco Torres | Izan Ruzafa | Cerrado |
| HU-05-CA10 | F5 (MEDIA, partial): «Lectura del contador» en todas las preventivas (D5, R4) | converge | `EjecucionDto`, contrato 05 (F11), pantalla | T036 · `436f1b3` | `EjecucionTest` + `EjecucionOrdenPagina.test.jsx` (plan por tiempo) · OK | Francisco Torres | Izan Ruzafa | Cerrado |

#### spec-006 (HU-06, reporte de averías)

| Historia y criterio | Hallazgo o decisión | Comando | Documentos o código afectados | Tarea y commit | Prueba y resultado | Responsable | Revisor | Estado |
|---|---|---|---|---|---|---|---|---|
| HU-06-CA6 | Q1: aviso solo in-app, sin email (A) | clarify | spec (`Clarifications`) | T026 · `01b4363` | BE `hu06_ca6_averiaCritica` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-06-CA11 | Q2: reportan TEC y PLAN; RF y ADMIN → 403 (A) | clarify | spec (FR-001, CA11) | T010, T018 · `01b4363` | BE `hu06_planificadorReporta`, `hu06_ca11_rolesSinPermisoParaReportar` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-06-CA2 | Q3: prioridad de la correctiva = gravedad (A) | clarify | spec (FR-004) | T005 · `01b4363` | BE `hu06_ca2_prioridadIgualAGravedad` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-06-CA8 (caso límite) | Q4: avería sobre activo EN_AVERIA se permite con `avisos` (A) | clarify | spec (CA8, FR-003) | T009 · `01b4363` | BE `casoLimite_segundaAveriaAbierta` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-06-CA8 | Q5: lectura idempotente, `leido` común (A) | clarify | spec (FR-008) | T013 · `01b4363` | BE `hu06_ca8_marcarLeido` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-06-CA4 | Q6: `fechaDeteccion` = ahora; futura → 400 (A) | clarify | spec (CA4) | T007 · `01b4363` | BE `hu06_ca4_fechaDeteccion` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-06-CA7 | Q (sesión 2026-11-19): nº de no leídos en la bandeja «Avisos», sin tocar `Layout.jsx` | clarify | spec (sesión 2026-11-19, CA7) | T031 · `436f1b3` | BE `hu06_ca7_bandejaYTotal`; FE `AvisosPagina` HU-06-CA7 · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| — | v1 H1: tolerancia a `crearCorrectiva` stub | analyze | plan, tasks (versión 1) | — · `01b4363` | — | Francisco Torres | Izan Ruzafa | Superado por O1 (v2) |
| HU-06-CA7 | v1 H2: polling 30 s solo en frontend | analyze | tasks (versión 1) | — · `01b4363` | — | Francisco Torres | Izan Ruzafa | Superado (U3 revisada; sin polling) |
| HU-06-CA2 | v2 C1 (CRÍTICA): correctiva para toda avería, no solo CRITICA | analyze | plan dec. 2, tasks | T005, T010 · `5d56ffc` | BE `hu06_ca2_ordenCorrectiva`, `…prioridadIgualAGravedad` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-06-CA2 | v2 C2 (CRÍTICA): firma común `crearCorrectiva(Averia)` | analyze | plan dec. 2 | T010 · `5d56ffc` | BE `hu06_ca2_*` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-06-CA5 | v2 C3 (CRÍTICA): activo de baja → 409 (no 400) | analyze | plan dec. 1, tasks | T008 · `5d56ffc` | BE `hu06_ca5_activoDeBaja` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-06-CA1…CA12 | v2 C4 (CRÍTICA): numeración de CA desplazada | analyze | plan, tasks, quickstart | todas · `5d56ffc` | — | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-06-CA8 (caso límite) | v2 I1 (ALTA): spec vs plan en avería sobre EN_AVERIA | analyze | plan dec. 1 | T009 · `5d56ffc` | BE `casoLimite_segundaAveriaAbierta` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-05-CA11 / 008 | v2 G1 (ALTA): servicios `resolverPorOrden` y consultas sin tarea | analyze | tasks Fase 6 | T020–T022 · `5d56ffc` / `9ea85e4` | BE `resolverPorOrden_*`, `consultasPorPeriodo` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-06-CA11 | v2 G2 (ALTA): sin prueba de 403 al reportar | analyze | tasks | T018 · `5d56ffc` | BE `hu06_ca11_rolesSinPermisoParaReportar` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-06-CA10 | v2 G3 (ALTA): sin pantalla «Mis averías»; páginas propias | analyze | plan dec. 7, tasks | T024, T025, T027 · `5d56ffc` | FE `MisAveriasPagina.test.jsx` HU-06-CA10 · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-06-CA7 | v2 U1 (MEDIA): rutas del contrato 06 (`no-leidos/total`, `{id}`), listas | analyze | plan dec. 3–4, tasks | T012, T017 · `5d56ffc` | BE `hu06_ca7_bandejaYTotal`, `hu06_ca10_misAverias` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-06-CA3 | v2 U2 (MEDIA): descripción sin longitud mínima (decisión FT) | analyze | plan dec. 1 | T006 · `5d56ffc` | BE `hu06_ca3_camposObligatorios` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-06-CA7 | v2 U3 (MEDIA): insignia en menú → revisada 2026-11-13: solo en `/avisos` | analyze | plan dec. 7, `Layout.jsx` no se toca | T026 · `5d56ffc` / `9ea85e4` | FE `AvisosPagina` HU-06-CA7 · OK | Francisco Torres | Izan Ruzafa | Resuelto (revisada) |
| HU-06-CA5 | v2 U4 (MEDIA): formulario sin activos de baja | analyze | tasks | T024 · `5d56ffc` | FE `ReportarAveriaPagina.test.jsx` HU-06-CA5 (×2) · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-01 (verificador) | v2 G4 (MEDIA): `VerificadorUsoActivoAverias` siempre `true` (F3) | analyze | tasks | T021, T022 · `5d56ffc` / `9ea85e4` | BE `verificadorDeUsoDelActivo` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| — | v2 O1 (MEDIA): simulacros de `ActivosService`/`OrdenesService` retirados | analyze | plan dec. 8, tasks | T022 · `5d56ffc` | `AveriasTest` 19/19, `EjecucionTest` 27/27 | Francisco Torres | Izan Ruzafa | Resuelto |
| — | v2 L1 (BAJA): analyze v1 cita FR-007/FR-008/CA13 inexistentes | analyze | `03-analyze-spec-006.md` | — · `5d56ffc` | — | Francisco Torres | Izan Ruzafa | Resuelto (sustituido por v2) |
| — | v2 L2 (BAJA): «se confirmará en clarify» en Supuestos | analyze | spec §Supuestos | — · `5d56ffc` | — | Francisco Torres | Izan Ruzafa | Resuelto |
| — | v2 L3 (BAJA): usuario `planificador1` → `planificador` | analyze | quickstart | — · `5d56ffc` | — | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-06-CA7 | F1 (ALTA, partial): nº de no leídos no visible al entrar | converge | spec CA7 (clarify 2026-11-19) | T031 · `436f1b3` | BE `hu06_ca7_bandejaYTotal`; FE `AvisosPagina` HU-06-CA7 · OK | Francisco Torres | Izan Ruzafa | Cerrado (por aclaración de spec) |
| — (plan dec. 7) | F2 (BAJA, partial): `List` obsoleto en AntD 6.6 | converge | `AvisosPagina.jsx` (Card) | T032 · `614035f` | Frontend 123/123, sin avisos de obsoleto | Francisco Torres | Izan Ruzafa | Cerrado |

#### spec-008 (HU-08, indicadores MTBF y MTTR)

| Historia y criterio | Hallazgo o decisión | Comando | Documentos o código afectados | Tarea y commit | Prueba y resultado | Responsable | Revisor | Estado |
|---|---|---|---|---|---|---|---|---|
| HU-08-CA1 | Q1: todas las gravedades cuentan como fallo (A) | clarify | spec (FR-001) | T004 · `76ddb3b` | BE `hu08_ca1_mtbf` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-08-CA1 (casos límite) | Q2: horas naturales 24 h limitadas por el alta (A) | clarify | spec (FR-002) | T008 · `76ddb3b` | BE `casosLimite_horasDeAlta` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-08-CA8/CA9 | Q3: últimos 12 meses; futura o desde>hasta → 400 (A) | clarify | spec (FR-004) | T003, T013, T014 · `76ddb3b` | BE `hu08_ca8_cambioDePeriodo`, `hu08_ca9_periodoNoValido` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-08-CA2/CA4 | Q4: MTTR solo con resueltas; abiertas cuentan como fallo (A) | clarify | spec (FR-003) | T005, T007 · `76ddb3b` | BE `hu08_ca2_mttr`, `hu08_ca4_abiertas` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-08-CA11/CA12 | Q5: «solo RESPONSABLE_FIABILIDAD» → corregida a RF + PLAN (C1) | clarify | spec (`Clarifications`) | T016, T017 · `76ddb3b` → `c858495` | BE `hu08_ca11_rolesConAcceso`, `hu08_ca12_rolesSinAcceso` · OK | Francisco Torres | Izan Ruzafa | Resuelto (corregida) |
| HU-08-CA5 | Q6: backend no ordena; frontend por nombre y reordenable (A) | clarify | spec (FR-005) | T020, T021 · `76ddb3b` | BE `hu08_ca5_valoresParaOrdenar`; FE HU-08-CA5 · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| Casos límite | Q (sesión 2026-11-13): activo sin horas de alta en el periodo se excluye | clarify | spec (sesión 2026-11-13, casos límite) | T008 · `c858495` | BE `casosLimite_horasDeAlta` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-08-CA7 | v1 H1: desglose puede reutilizar la lista calculada | analyze | tasks T014 (versión 1) | — · `76ddb3b` | — | Francisco Torres | Izan Ruzafa | Superado por I1 (v2) |
| HU-08-CA1 | v1 H2: MTBF entero con redondeo hacia abajo | analyze | tasks Notas (versión 1) | — · `76ddb3b` | — | Francisco Torres | Izan Ruzafa | Superado por C3 (v2) |
| HU-08-CA11/CA12 | v2 C1 (CRÍTICA): Q5 contradice CA11, FR-007, contrato y menú | analyze | spec Q5, plan dec. 7, tasks | T016, T017 · `c858495` | BE `hu08_ca11_rolesConAcceso` · OK | Francisco Torres | Izan Ruzafa | Resuelto (decisión FT: ambos roles) |
| HU-08-CA1…CA12 | v2 C2 (CRÍTICA): numeración de CA desplazada | analyze | plan, tasks, quickstart | todas · `c858495` | — | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-08-CA1 | v2 C3 (CRÍTICA): MTBF con un decimal (no entero) | analyze | tasks Notas, plan dec. 1 | T008 · `c858495` | BE `casosLimite_horasDeAlta` (redondeo) · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-08-CA6 | v2 C4 (CRÍTICA): MTTR de línea = media de reparaciones; línea vacía no aparece | analyze | plan dec. 4 | T010 · `c858495` | BE `hu08_ca6_porLinea` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-08-CA7 | v2 I1 (ALTA): desglose con `/indicadores/activos?lineaId=` | analyze | plan dec. 5, tasks | T011 · `c858495` | BE `hu08_ca7_desgloseDeLinea` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-08-CA1…CA4 | v2 I2 (ALTA): `activosConUbicacion` y `averiasEnPeriodo` reales | analyze | plan, tasks | T009, T012 · `c858495` | `IndicadoresTest` 15/15 | Francisco Torres | Izan Ruzafa | Resuelto |
| — | v2 I3 (ALTA): campos y paquete del contrato (`indicadores.fiabilidad`) | analyze | plan §DTOs | T002 · `c858495` | `IndicadoresTest` 15/15 | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-08-CA10 | v2 G1 (ALTA): filtros `plantaId`/`lineaId` sin tarea | analyze | tasks | T015 · `c858495` | BE `hu08_ca10_filtroPlanta` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-08-CA4 | v2 G2 (ALTA): `averiasAbiertas` sin tarea | analyze | tasks | T007 · `c858495` | BE `hu08_ca4_abiertas` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-08-CA12 | v2 G3 (MEDIA): sin prueba de 403 (TEC, ADMIN) ni acceso PLAN | analyze | tasks | T016, T017 · `c858495` | BE `hu08_ca11_*`, `hu08_ca12_*` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| SC-003 | v2 G4 (MEDIA): rendimiento sin medición | analyze | tasks Fase 7 | T018 · `c858495` | BE `sc003_rendimiento` · 74 ms / 24 ms | Francisco Torres | Izan Ruzafa | Resuelto |
| Casos límite | v2 U1 (MEDIA): activo sin horas de alta (decisión FT: se excluye) | analyze | spec casos límite | T008 · `c858495` | BE `casosLimite_horasDeAlta` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-08-CA1 | v2 U2 (MEDIA): fin de ventana = `fechaBaja ?? ahora` | analyze | plan dec. 2 | T003 · `c858495` | BE `casosLimite_horasDeAlta` · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| — | v2 O1 (MEDIA): ruta en `PaginaDeOpcion.jsx`, no en `App.jsx` | analyze | plan, tasks T020 (F9) | T020 · `c858495` / `a118456` | Recorrido V1 · OK | Francisco Torres | Izan Ruzafa | Resuelto |
| — | v2 L1–L3 (BAJA): Supuestos, `fiabilidad1`, clarify cita FR desplazados | analyze | spec, quickstart | — · `c858495` | — | Francisco Torres | Izan Ruzafa | Resuelto (ver incoherencia 2) |
| HU-08-CA1…CA12 | Sin brechas: «Converged» | converge | `04-converge-spec-008.md` (tasks.md sin cambios) | — · `614035f` | Backend 231/231, frontend 121/121 (3 pasadas) | Francisco Torres | Izan Ruzafa | Cerrado |

## 4. Matriz de trazabilidad de las ocho historias

Cada fila relaciona un criterio de aceptación con la decisión del plan que lo resuelve, las
tareas que lo cubren y la prueba automática que lo verifica.

- **Decisión del plan**: «Dn» o «dec. n» es la decisión técnica n de `specs/00N-*/plan.md`;
  «Trazab.» o «Trazabilidad» es la tabla de trazabilidad del mismo plan.
- **Tareas**: ids de `tasks.md` cuyo texto cita el criterio (casi siempre las tareas de prueba;
  las de implementación rara vez citan el id).
- **Prueba**: fichero de prueba que contiene el id (`HU-0N-CAm` o `hu0N_caM`). BE = backend
  (JUnit), FE = frontend (Vitest).

### 4.1 HU de Izan Ruzafa

#### spec-001 (HU-01) — 18 criterios

| Criterio | Decisión del plan | Tareas | Prueba |
|---|---|---|---|
| HU-01-CA1 | D2 Alta y edición de activo; D9 Árbol y búsqueda | T008 | BE: `JerarquiaTest` · FE: `ArbolActivosPagina` |
| HU-01-CA2 | D1 Normalización | T009 | BE: `JerarquiaTest` |
| HU-01-CA3 | D2 Alta y edición de activo | T010 | BE: `JerarquiaTest` · FE: `FormularioActivo` |
| HU-01-CA4 | D2 Alta y edición de activo | T011 | BE: `JerarquiaTest` · FE: `FormularioActivo` |
| HU-01-CA5 | D6 Plantas y líneas | T020 | BE: `JerarquiaTest` |
| HU-01-CA6 | D3 Retirada | T021 | BE: `AveriasTest`, `JerarquiaTest`, `ServiciosPublicosOrdenesTest`, `ServiciosPublicosPlanesTest` · FE: `ArbolActivosPagina` |
| HU-01-CA7 | D3 Retirada | T022 | BE: `AveriasTest`, `JerarquiaTest`, `ServiciosPublicosOrdenesTest` |
| HU-01-CA8 | D7 Tipos de activo | T032 | BE: `CatalogoTest` |
| HU-01-CA9 | D7 Tipos de activo | T033 | BE: `CatalogoTest` |
| HU-01-CA10 | D8 Repuestos | T036 | BE: `CatalogoTest` |
| HU-01-CA11 | D1 Normalización; D8 Repuestos | T037 | BE: `CatalogoTest` · FE: `RepuestosPagina` |
| HU-01-CA12 | D8 Repuestos | T038 | BE: `CatalogoTest` |
| HU-01-CA13 | D12 Seguridad | T029 | BE: `PermisosActivosTest` · FE: `ArbolActivosPagina` |
| HU-01-CA14 | D9 Árbol y búsqueda; D12 Seguridad | T030 | BE: `PermisosActivosTest` · FE: `ArbolActivosPagina` |
| HU-01-CA15 | D4 Activo de baja: solo lectura y reactivación | T023 | BE: `JerarquiaTest` · FE: `ArbolActivosPagina`, `FormularioActivo` |
| HU-01-CA16 | D4 Activo de baja: solo lectura y reactivación | T024 | BE: `JerarquiaTest` · FE: `ArbolActivosPagina` |
| HU-01-CA17 | D8 Repuestos | T039 | BE: `CatalogoTest`, `EjecucionTest` · FE: `RepuestosPagina` |
| HU-01-CA18 | D8 Repuestos | T040 | BE: `CatalogoTest` · FE: `RepuestosPagina` |

#### spec-002 (HU-02) — 22 criterios

| Criterio | Decisión del plan | Tareas | Prueba |
|---|---|---|---|
| HU-02-CA1 | D1 Alta de plan | T012 | BE: `PlanesTiempoHorasTest` · FE: `FormularioPlan` |
| HU-02-CA2 | D2 Validación y límites | T003, T013 | BE: `PlanesTiempoHorasTest` |
| HU-02-CA3 | D1 Alta de plan | T014 | BE: `ActivosServiceTest`, `PlanesTiempoHorasTest` |
| HU-02-CA4 | D1 Alta de plan | T024 | BE: `PlanesTiempoHorasTest` · FE: `FormularioPlan` |
| HU-02-CA5 | D4 Lecturas de contador | T025 | BE: `LecturasContadorTest` · FE: `LecturasActivo` |
| HU-02-CA6 | D4 Lecturas de contador | T026 | BE: `LecturasContadorTest` · FE: `LecturasActivo` |
| HU-02-CA7 | D8 Checklist | T050 | BE: `ChecklistTest` · FE: `ChecklistsPagina` |
| HU-02-CA8 | D8 Checklist | T051 | BE: `ChecklistTest` · FE: `ChecklistsPagina` |
| HU-02-CA9 | D5 Modificación de plan | T039 | BE: `PlanesTiempoHorasTest` |
| HU-02-CA10 | D6 Estados y suspensión | T042 | BE: `EstadoPlanesTest` · FE: `PlanesPagina` |
| HU-02-CA11 | D10 Consultas | T043 | BE: `PlanesTiempoHorasTest` · FE: `PlanesPagina` |
| HU-02-CA12 | D11 Seguridad | T035 | BE: `PermisosPlanesTest` |
| HU-02-CA13 | D5 Modificación de plan; D6 Estados y suspensión | T044 | BE: `EstadoPlanesTest` · FE: `PlanesPagina` |
| HU-02-CA14 | D6 Estados y suspensión | T007, T045 | BE: `EstadoPlanesTest`, `ServiciosPublicosPlanesTest` |
| HU-02-CA15 | D3 Próxima intervención | T027 | BE: `LecturasContadorTest` |
| HU-02-CA16 | D7 Ejecución | T007, T028 | BE: `LecturasContadorTest`, `ServiciosPublicosPlanesTest` |
| HU-02-CA17 | D2 Validación y límites | T003, T015 | BE: `PlanesTiempoHorasTest` · FE: `FormularioPlan` |
| HU-02-CA18 | D4 Lecturas de contador | T029 | BE: `LecturasContadorTest` |
| HU-02-CA19 | D5 Modificación de plan | T040, T061 | BE: `PlanesTiempoHorasTest` |
| HU-02-CA20 | D5 Modificación de plan | T041 | BE: `PlanesTiempoHorasTest` |
| HU-02-CA21 | D11 Seguridad | T036 | BE: `PermisosPlanesTest` |
| HU-02-CA22 | D11 Seguridad | T037 | BE: `PermisosPlanesTest` · FE: `LecturasActivo` |

#### spec-003 (HU-03) — 25 criterios

| Criterio | Decisión del plan | Tareas | Prueba |
|---|---|---|---|
| HU-03-CA1 | D1 Generación | T010, T013, T022, T053 | BE: `GeneracionOrdenesTest`, `GeneracionProgramadaTest` · FE: `DetalleOrden`, `OrdenesPagina` |
| HU-03-CA2 | D1 Generación | T010 | BE: `GeneracionOrdenesTest` |
| HU-03-CA3 | D1 Generación | T010, T012, T022 | BE: `ConcurrenciaGeneracionTest`, `GeneracionOrdenesTest` · FE: `OrdenesPagina` |
| HU-03-CA4 | D1 Generación | T010 | BE: `GeneracionOrdenesTest` |
| HU-03-CA5 | D3 Asignación por ocupación | T011 | BE: `AsignacionCargaTest` |
| HU-03-CA6 | D4 Carga semanal; D10 Consultas | T024, T025 | BE: `CargaReajusteTest`, `EstadoOrdenesTest` · FE: `CargaTecnicos`, `OrdenesPagina` |
| HU-03-CA7 | D4 Carga semanal; D5 Reajuste | T024, T026 | BE: `CargaReajusteTest` · FE: `ReajusteOrden` |
| HU-03-CA8 | D4 Carga semanal; D5 Reajuste | T024 | BE: `CargaReajusteTest` · FE: `OrdenesPagina` |
| HU-03-CA9 | D4 Carga semanal; D5 Reajuste | T024, T025, T026 | BE: `CargaReajusteTest` · FE: `CargaTecnicos`, `ReajusteOrden` |
| HU-03-CA10 | D5 Reajuste | T024, T026 | BE: `CargaReajusteTest` · FE: `ReajusteOrden` |
| HU-03-CA11 | D5 Reajuste | T037, T039 | BE: `EstadoOrdenesTest` · FE: `OrdenesPagina` |
| HU-03-CA12 | D6 Cancelación | T037, T039 | BE: `EstadoOrdenesTest` · FE: `CancelarOrden` |
| HU-03-CA13 | D12 Seguridad | T038 | BE: `PermisosOrdenesTest` |
| HU-03-CA14 | D1 Generación (copia de prioridad; Trazab. «HU-03-CA1, CA2, CA14») | T010 | BE: `GeneracionOrdenesTest` |
| HU-03-CA15 | D3 Asignación por ocupación | T011 | BE: `AsignacionCargaTest` |
| HU-03-CA16 | D3 Asignación por ocupación | T011, T022 | BE: `AsignacionCargaTest` · FE: `OrdenesPagina` |
| HU-03-CA17 | D3 Asignación por ocupación | T011 | BE: `AsignacionCargaTest` |
| HU-03-CA18 | D5 Reajuste | T024, T026 | BE: `CargaReajusteTest` · FE: `ReajusteOrden` |
| HU-03-CA19 | D1 Generación | T010 | BE: `GeneracionOrdenesTest` |
| HU-03-CA20 | D1 Generación | T010 | BE: `GeneracionOrdenesTest` |
| HU-03-CA21 | D1 Generación; D7 Activo de baja | T010 | BE: `GeneracionOrdenesTest` |
| HU-03-CA22 | D4 Carga semanal; D5 Reajuste; D6 Cancelación; D7 Activo de baja | T008, T037, T039 | BE: `EstadoOrdenesTest`, `ServiciosPublicosOrdenesTest` · FE: `DetalleOrden`, `OrdenesPagina` |
| HU-03-CA23 | D4 Carga semanal; D5 Reajuste; D7 Activo de baja | T024 | BE: `CargaReajusteTest` |
| HU-03-CA24 | D1 Generación | T010 | BE: `GeneracionOrdenesTest` |
| HU-03-CA25 | D1 Generación | T010 | BE: `GeneracionOrdenesTest` |

#### spec-007 (HU-07) — 21 criterios

| Criterio | Decisión del plan | Tareas | Prueba |
|---|---|---|---|
| HU-07-CA1 | D2 Selección y orden de las intervenciones; D4 Cada intervención | T010, T016 | BE: `HistoricoListaTest`, `ServiciosPublicosOrdenesTest` · FE: `ListaIntervenciones` |
| HU-07-CA2 | D2 Selección y orden de las intervenciones; D4 Cada intervención | T010, T016 | BE: `HistoricoListaTest` · FE: `ListaIntervenciones` |
| HU-07-CA3 | D2 Selección y orden de las intervenciones | T010 | BE: `HistoricoListaTest` |
| HU-07-CA4 | Trazab.: página vacía → `Empty` (D12) | T010, T016 | BE: `HistoricoListaTest` · FE: `ListaIntervenciones` |
| HU-07-CA5 | D9 DTO (`fechaBaja`, B5); Q3 | T010, T016 | BE: `HistoricoListaTest` · FE: `HistoricoPagina` |
| HU-07-CA6 | D3 Datos de la ejecución y averías; D8 Detalle | T017, T020 | BE: `DetalleIntervencionTest` · FE: `DetalleIntervencion` |
| HU-07-CA7 | D8 Detalle | T017, T020 | BE: `DetalleIntervencionTest` · FE: `DetalleIntervencion` |
| HU-07-CA8 | D2/D6 (`FiltroHistorico` + `cerradasDeActivo`, Trazab.) | T021, T025 | BE: `FiltrosHistoricoTest` · FE: `HistoricoPagina` |
| HU-07-CA9 | D2 Selección y orden de las intervenciones | T021 | BE: `FiltrosHistoricoTest`, `ServiciosPublicosOrdenesTest` |
| HU-07-CA10 | D6 Filtros y validación | T021, T025 | BE: `FiltrosHistoricoTest` · FE: `HistoricoPagina` |
| HU-07-CA11 | D3 Datos de la ejecución y averías; D7 Resumen | T022, T025 | BE: `ResumenHistoricoTest` · FE: `HistoricoPagina` |
| HU-07-CA12 | D10 Seguridad | T026 | BE: `PermisosHistoricoTest` |
| HU-07-CA13 | D10 Seguridad | T026 | BE: `PermisosHistoricoTest` |
| HU-07-CA14 | D7 Resumen | T022 | BE: `ResumenHistoricoTest` |
| HU-07-CA15 | D2 Selección y orden de las intervenciones; D6 Filtros y validación | T021 | BE: `FiltrosHistoricoTest` |
| HU-07-CA16 | D6 Filtros y validación | T021 | BE: `FiltrosHistoricoTest` |
| HU-07-CA17 | D12 Frontend (buscador `incluirBaja=true`); D9 DTO | T016 | FE: `HistoricoPagina` |
| HU-07-CA18 | Trazab.: 404 de `ActivosService`/`OrdenesService.obtener` | T010, T016, T017 | BE: `DetalleIntervencionTest`, `HistoricoListaTest` · FE: `HistoricoPagina` |
| HU-07-CA19 | D10 Seguridad / D12 (botón «Ver histórico» en ficha) | T028 | FE: `FichaActivoHistorico`, `HistoricoPagina` |
| HU-07-CA20 | D3 Datos de la ejecución y averías; D5 Averías abiertas | T010, T016 | BE: `HistoricoListaTest` · FE: `HistoricoPagina` |
| HU-07-CA21 | D8 Detalle | T017, T020 | BE: `DetalleIntervencionTest` · FE: `DetalleIntervencion` |

### 4.2 HU de Francisco Torres

#### spec-004

| Criterio | Decisión del plan | Tareas | Prueba |
|---|---|---|---|
| HU-04-CA1 | dec. 1 (consulta única paginada, orden por prioridad) | T007 | BE `MisOrdenesTest`; FE `MisOrdenesPagina.test.jsx` |
| HU-04-CA2 | dec. 1 (desempate por fecha programada) | T008 | BE `MisOrdenesTest` |
| HU-04-CA3 | dec. 2 (fetch joins de ubicación); `OrdenResumen.activo` (+ `activoDeBaja`, contrato 03) | T009 | BE `MisOrdenesTest`; FE `MisOrdenesPagina.test.jsx`, `MisOrdenDetalle.test.jsx` |
| HU-04-CA4 | dec. 1 (filtro de estados) y dec. 4 (404 en detalle) | T010, T019 | BE `MisOrdenesTest`; FE `MisOrdenDetalle.test.jsx` |
| HU-04-CA5 | dec. 1 (cálculo de `retrasada`) | T011 | BE `MisOrdenesTest`; FE `MisOrdenesPagina.test.jsx` |
| HU-04-CA6 | dec. 3 (semana lunes–domingo con `Clock`) | T018 | BE `MisOrdenesTest`; FE `MisOrdenesPagina.test.jsx` |
| HU-04-CA7 | dec. 4 (`OrdenDetalle` completo, checklist/avería) | T019 | BE `MisOrdenesTest`; FE `MisOrdenDetalle.test.jsx` |
| HU-04-CA8 | Trazabilidad: lista vacía → 200 `contenido: []` | T020 | BE `MisOrdenesTest`; FE `MisOrdenesPagina.test.jsx` |
| HU-04-CA9 | dec. 4 (403 en servicio); dec. 8 (errores de UI) | T029, T037 | BE `MisOrdenesTest`; FE `MisOrdenDetalle.test.jsx` |
| HU-04-CA10 | dec. 5 (`@PreAuthorize("hasRole('TECNICO')")`) | T030, T037 | BE `MisOrdenesTest`; FE `MisOrdenesPagina.test.jsx` |

#### spec-005

| Criterio | Decisión del plan | Tareas | Prueba |
|---|---|---|---|
| HU-05-CA1 | dec. 1 (registro 1:1, `marcarEnCurso`) | T005 | BE `EjecucionTest` (+ `ServiciosPublicosOrdenesTest`, spec-003); FE `EjecucionOrdenPagina.test.jsx` |
| HU-05-CA2 | dec. 2 y dec. 4 (cierre atómico) | T006, T014 | BE `EjecucionTest` (+ `ServiciosPublicosOrdenesTest`); FE `EjecucionOrdenPagina.test.jsx` |
| HU-05-CA3 | dec. 2 y dec. 4 (400 con críticos sin hacer) | T007, T014 | BE `EjecucionTest`; FE `EjecucionOrdenPagina.test.jsx` |
| HU-05-CA4 | dec. 2 (`NO_APLICA` con observación, desmarcar) | T008, T013 | BE `EjecucionTest`; FE `EjecucionOrdenPagina.test.jsx` |
| HU-05-CA5 | dec. 4 (tiempo ≤ 0; `CONFIRMACION_REQUERIDA`) | T009, T014 | BE `EjecucionTest`; FE `EjecucionOrdenPagina.test.jsx` |
| HU-05-CA6 | dec. 3 (consumos) | T016 | BE `EjecucionTest`; FE `EjecucionOrdenPagina.test.jsx` |
| HU-05-CA7 | dec. 3 (cantidad > 0) | T017 | BE `EjecucionTest`; FE `EjecucionOrdenPagina.test.jsx` |
| HU-05-CA8 | dec. 3 (`repuestoVinculado`) | T018 | BE `EjecucionTest` (+ `ActivosServiceTest`, spec-001); FE `EjecucionOrdenPagina.test.jsx` |
| HU-05-CA9 | dec. 3 (borrado de consumos) | T019 | BE `EjecucionTest`; FE `EjecucionOrdenPagina.test.jsx` |
| HU-05-CA10 | dec. 4 (`registrarEjecucion` + `LecturasContadorService`; `planPorHoras`, contrato 05) | T021 | BE `EjecucionTest`; FE `EjecucionOrdenPagina.test.jsx` |
| HU-05-CA11 | dec. 4 (`AveriasService.resolverPorOrden`) | T022, T035 | BE `EjecucionTest`, `AveriasTest` (sin FE) |
| HU-05-CA12 | dec. 6 (`@PreAuthorize` de clase + propiedad 403) | T004, T011, T028 | BE `EjecucionTest`; FE `EjecucionOrdenPagina.test.jsx` |
| HU-05-CA13 | dec. 6 (409 por estado; B4 activo de baja) | T004, T010, T028, T033 | BE `EjecucionTest`; FE `EjecucionOrdenPagina.test.jsx` |
| HU-05-CA14 | dec. 2 y dec. 4 (cerrar sin iniciar → 409) | T010, T014 | BE `EjecucionTest`; FE `EjecucionOrdenPagina.test.jsx` |

#### spec-006

| Criterio | Decisión del plan | Tareas | Prueba |
|---|---|---|---|
| HU-06-CA1 | dec. 1 y dec. 2 (avería ABIERTA, activo EN_AVERIA) | T004, T024 | BE `AveriasTest`; FE `ReportarAveriaPagina.test.jsx` |
| HU-06-CA2 | dec. 2 (`crearCorrectiva(Averia)` en todas las gravedades) | T005, T024 | BE `AveriasTest` (+ `ServiciosPublicosOrdenesTest`, spec-003); FE `ReportarAveriaPagina.test.jsx` |
| HU-06-CA3 | dec. 1 (400 con `campos`; sin mínimo, U2) | T006, T024 | BE `AveriasTest`; FE `ReportarAveriaPagina.test.jsx` |
| HU-06-CA4 | dec. 1 (fecha por defecto `Clock`, sin futuras) | T007, T024 | BE `AveriasTest`; FE `ReportarAveriaPagina.test.jsx` |
| HU-06-CA5 | dec. 1 (409 `exigirNoDeBaja`); dec. 7 (U4) | T008, T024 | BE `AveriasTest` (+ `ActivosServiceTest`, spec-001); FE `ReportarAveriaPagina.test.jsx` |
| HU-06-CA6 | dec. 2 (`Aviso` solo si CRITICA) | T011, T026 | BE `AveriasTest`; FE `ReportarAveriaPagina.test.jsx` |
| HU-06-CA7 | dec. 4 (`GET /api/avisos`, `no-leidos/total`); dec. 7 (nº en la bandeja) | T012, T026, T031 | BE `AveriasTest`; FE `AvisosPagina.test.jsx` |
| HU-06-CA8 | dec. 4 (`POST /api/avisos/{id}/lectura`) | T013, T026 | BE `AveriasTest`; FE `AvisosPagina.test.jsx` |
| HU-06-CA9 | dec. 2 (sin aviso si no es CRITICA) | T014 | BE `AveriasTest` (sin FE) |
| HU-06-CA10 | dec. 3 (`GET /api/averias/mias`) | T017, T025 | BE `AveriasTest`; FE `MisAveriasPagina.test.jsx` |
| HU-06-CA11 | Trazabilidad: `@PreAuthorize` (403) | T018 | BE `AveriasTest`; FE `MisAveriasPagina.test.jsx` |
| HU-06-CA12 | dec. 4; `@PreAuthorize` (403) | T015, T026 | BE `AveriasTest`; FE `AvisosPagina.test.jsx` |

#### spec-008

| Criterio | Decisión del plan | Tareas | Prueba |
|---|---|---|---|
| HU-08-CA1 | dec. 2 y dec. 3 (horas de alta, MTBF por activo) | T004 | BE `IndicadoresTest`; FE `IndicadoresPagina.test.jsx` |
| HU-08-CA2 | dec. 3 (MTTR solo resueltas) | T005 | BE `IndicadoresTest` (FE solo en título combinado CA1/CA3/CA4, sin «CA2») |
| HU-08-CA3 | dec. 3 (nulos y textos) | T006, T021 | BE `IndicadoresTest`; FE `IndicadoresPagina.test.jsx` |
| HU-08-CA4 | dec. 3 (`averiasAbiertas`) | T007 | BE `IndicadoresTest`; FE `IndicadoresPagina.test.jsx` |
| HU-08-CA5 | dec. 6 (orden estable en backend; usuario ordena en FE) | T021 | BE `IndicadoresTest`; FE `IndicadoresPagina.test.jsx` |
| HU-08-CA6 | dec. 4 (agregado por línea) | T010 | BE `IndicadoresTest`; FE `IndicadoresPagina.test.jsx` (+ regresión V4) |
| HU-08-CA7 | dec. 4 y dec. 5 (`/activos?lineaId=`) | T011, T021 | BE `IndicadoresTest`; FE `IndicadoresPagina.test.jsx` |
| HU-08-CA8 | dec. 1 (periodo, 12 meses por defecto) | T013, T021 | BE `IndicadoresTest`; FE `IndicadoresPagina.test.jsx` |
| HU-08-CA9 | dec. 1 (400 por fechas) | T014, T021 | BE `IndicadoresTest`; FE `IndicadoresPagina.test.jsx` |
| HU-08-CA10 | dec. 5 (filtro `plantaId`) | T015, T021 | BE `IndicadoresTest`; FE `IndicadoresPagina.test.jsx` |
| HU-08-CA11 | Trazabilidad: `@PreAuthorize` (RF y PLAN); menú común | T016 | BE `IndicadoresTest` (FE: menú común `Layout.test.jsx`, sin el id) |
| HU-08-CA12 | Trazabilidad: `@PreAuthorize` (403) | T017, T021 | BE `IndicadoresTest`; FE `IndicadoresPagina.test.jsx` |

## 5. Revisión cruzada entre integrantes

- **Izan revisó las HU de Francisco** al integrar spec-004, 005, 006 y 008 en `main`
  (`memoria/integracion-main.md` §5–§10, 2026-11-13), con el recorrido integrado. Comprobó, entre
  otros: HU-04-CA3 (faltaba `activoDeBaja`, de ahí F3/T038 de 004), HU-05-CA13 (409 con el activo
  de baja, B4, probado con el código real tras quitar los simulacros), HU-06-CA2 (orden correctiva
  para cualquier gravedad, R5) y HU-08-CA4 («avería abierta» = `estado = ABIERTA`, E3 de 007).
  El 2026-11-19 dejó además una revisión escrita en las PR #4 y #5.
- **Francisco revisó las HU de Izan**: aceptó por escrito los cambios de base común que cada una
  proponía (los de 001, U1 de 002, B1–B6 y BC1 de 003 y B1–B5 de 007;
  `memoria/cambios-base-comun-izan.md`), lo que supone comprobar los criterios afectados
  (HU-01-CA15/16, HU-02-CA13, HU-03-CA5 y CA22, HU-07-CA11), y revisó a posteriori las PR de Izan
  (principio VII de la constitución).
- Las revisiones no encontraron incidencias reales más allá de las que ya recoge el
  [§3](#3-registro-mínimo); no se añadieron errores artificiales.

## 6. Verificación integrada y regresión

- **Recorridos completos** (`memoria/integracion-main.md` §9, script
  `memoria/recorridos/recorrido_integracion.py`), con precondiciones, datos, pasos y resultado
  esperado y observado:
  - A, satisfactorio (11 pasos): 003 → 004 → 005 → 006 (avería crítica) → 003 → 005 (cierre de la
    correctiva) → 007 → 008. Cruza historias de los dos integrantes.
  - B, error, permiso y estado (8 pasos): 401, 403, 400, 409 y la cadena del activo dado de baja
    001 → 003/005/006/007.
  - Resultado: 19/19 en dos ejecuciones con datos limpios; se repitió sobre `main` tras las
    fusiones.
  - El vídeo `demo/video/09-flujo.mp4` muestra el mismo recorrido en el navegador.
- **Regresión**: tras cada corrección se ejecutó la batería completa en Docker. Estado final en
  `main`: backend 232/232 y frontend 125/125 (`docs/memoria.md` §7.2). Los recorridos por API de
  cada spec (`recorrido_spec002.py` 20/20, `recorrido_spec003.py` 19/19,
  `recorrido_spec007.py` 18/18) y los recorridos en el navegador de cada `quickstart.md`
  completan lo que las pruebas automáticas no cubren.

## 7. Notas posteriores a los informes

Los informes de `memoria/` se conservan tal como se escribieron. Al preparar la entrega se
detectaron estos desfases; el dato correcto es el que se indica aquí:

- `03-analyze-spec-002.md` marca U1 y E2 como pendientes: U1 se cerró el 2026-11-19 (`875fc01`,
  `ef0e456`, merge `369d782`) y E2 se avisó a Francisco (T058).
- `04-converge-spec-001.md` §6 dice 50/50 tareas: son 51/51 desde que se añadió T051 (PR #3).
- `04-converge-spec-003.md` §6 dice 44/53 tareas: se cerraron todas (53/53) el 2026-11-12.
- `04-converge-spec-007.md` §3.2 habla del recorrido V1–V20: el script cubre V1–V21 y la §4 del
  quickstart (18/18 comprobaciones). El recorrido en el navegador N1–N20 no se hizo (decisión de
  Izan): la parte visual se ve en el vídeo `demo/video/07-historico.mp4` y SC-001 (< 20 s) no se
  midió a mano.
- `integracion-main.md` §7 da T034 de 007 por abierta: la §12 recoge su cierre el 2026-11-19.
- Las métricas de tareas de los analyze (47, 59, 52 y 37 en 001, 002, 003 y 007) son anteriores
  a las tareas añadidas en el converge (51, 61, 53 y 38).
- El script del recorrido por API de 001 (V1–V17, 17/17) no se guardó en `memoria/recorridos/`;
  el resultado consta en `04-converge-spec-001.md`.
- `02-clarify-spec-006.md` no recoge la sesión de clarify del 2026-11-19 (HU-06-CA7, en `spec.md`
  desde `436f1b3`) y cita FR-007 y FR-008, que no existen en la spec; el diff añadido al final del
  informe incluye esa sesión.
- `02-clarify-spec-008.md` dice en Q5 «solo RESPONSABLE_FIABILIDAD»: se corrigió a responsable de
  fiabilidad y planificador en el segundo analyze (C1, `c858495`); el diff añadido muestra el
  cambio.
- `specs/005-*/tasks.md` T030 dice «V11 pasa a T037»: la tarea que cubre V11 es la T035.
- No consta la gravedad de los hallazgos del analyze de 005 ni de las primeras pasadas de 006 y
  008 (se describieron como «menores, no bloqueantes»).

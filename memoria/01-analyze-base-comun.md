# 1. Análisis de coherencia de la base común (`/speckit-analyze`)

**Fecha**: 2026-10-22 · **Ámbito**: `specs/000-base-comun/` (`plan.md`, `research.md`,
`data-model.md`, `contracts/`, `quickstart.md`, `tasks.md`) + constitución v1.2.0 ·
**Ejecutado por**: Izan Ruzafa (con Claude Code) · **Revisión pendiente**: Francisco Torres

## Comando utilizado

```text
/speckit-analyze de la base común
```

Análisis de solo lectura: no modificó ningún fichero. El script
`check-prerequisites.ps1 -RequireSpec` falla porque la base común no tiene `spec.md` (no tiene
historias propias, principio VIII). Por eso se tomaron como «requisitos» los compromisos ya
escritos: los 8 puntos de la Fase 0 de `plan.md` y las comprobaciones Q1–Q14 de
`quickstart.md`, cruzados con `tasks.md`, el resto de documentos y la constitución. Las
correcciones se aplicaron después, con la aprobación del usuario («Aplica todas con C2-A»).

## Informe original (conservado tal cual)

| ID | Categoría | Gravedad | Dónde | Problema | Recomendación |
|----|-----------|----------|-------|----------|---------------|
| C1 | Constitución | **CRÍTICA** | tasks.md:169 (T036); constitución:98 | `GET /api/auth/yo` y `POST /api/auth/logout` no declaran rol; solo dependen de `anyRequest().authenticated()`. El principio VI exige que **cada endpoint declare y compruebe** su rol | En T036, `@PreAuthorize("isAuthenticated()")` en `/yo` y `/logout`; documentar que `/login` es público por configuración |
| C2 | Constitución (interpretación) | ALTA | constitución:138; quickstart.md:19; research R15 | La constitución exige «un único comando», pero un clon limpio necesita antes `Copy-Item .env.example .env`; sin ese paso Compose se detiene a propósito | (a) valores de prueba por defecto en Compose y `.env` opcional; o (b) enmienda PATCH que aclare que copiar el `.env` es un paso previo |
| U1 | Subespecificación | ALTA | tasks.md:120 (T019) | `EsquemaBaseTest` provoca la violación del índice parcial y, en la misma transacción, inserta una orden `COMPLETADA`. En PostgreSQL la transacción queda abortada, así que la prueba fallaría siempre | Separarlo en dos métodos o usar un *savepoint* |
| I1 | Inconsistencia | MEDIA | plan.md:230 frente a tasks.md (Reparto) | El reparto de la Fase 0 del plan no coincide con el de las tareas | Actualizar `plan.md` |
| I2 | Inconsistencia | MEDIA | contracts/00:76; contracts/05:15 | `CONFIRMACION_REQUERIDA` no está en la lista cerrada de códigos de error | Añadirlo a `contracts/00` §4 |
| I3 | Inconsistencia | MEDIA | data-model.md:402, 405, 417–418 | OT-c (PL-2, faltan 800 h) y OT-b (PL-5, faltan 100 h) están abiertas aunque sus planes están fuera del umbral de 50 h; contradice la regla de HU-03 | PRN-01 a 1.960 h y CMP-02 a ~2.160 h |
| I4 | Inconsistencia | MEDIA | data-model.md:425 | AV-3 es crítica pero no tiene aviso (FR-003 de spec-006) | Aviso de AV-3 leído por `planificador` |
| U2 | Subespecificación | MEDIA | tasks.md:80 (T009) | `SPRING_DATASOURCE_USERNAME/PASSWORD` sin indicar de dónde salen; el `.env` no las define | Mapearlas desde `POSTGRES_USER`/`POSTGRES_PASSWORD` (también en T010) |
| U3 | Subespecificación | MEDIA | tasks.md:222 (T050) | ArchUnit analiza también las pruebas; fallará cuando una prueba use repositorios de otro módulo | `importOptions = ImportOption.DoNotIncludeTests.class` |
| G1 | Cobertura | MEDIA | constitución:162; tasks.md Fase 7 | Ninguna tarea guarda en `memoria/` las evidencias de analyze | Tarea nueva para guardar el informe |
| I5 | Inconsistencia | BAJA | tasks.md:201 (T044); data-model.md:375 | Lectura de contador > 0 en todos los activos, pero las cintas tienen 0 h | Solo activos con horas > 0 |
| I6 | Inconsistencia | BAJA | tasks.md:137 (T027); data-model.md:254 | T027 fija `observacion` String(500), que no está en el modelo | Añadirlo a `data-model.md` |
| U4 | Subespecificación | BAJA | tasks.md:93 (T016) | `passWithNoTests` solo aparece en el punto de control | Incluirlo en T016 |
| U5 | Subespecificación | BAJA | tasks.md:63 (T004) | `npm create vite` puede hacer preguntas y quedarse colgado sin `-it` | `docker run -it` |
| U6 | Subespecificación | BAJA | tasks.md T003 | No se pudo confirmar qué *starters* de prueba añade Initializr en Boot 4.0 | Comprobarlos en T003 |
| U7 | Subespecificación | BAJA | tasks.md T035 | `/error` protegido: un error no controlado se vería como 401 sin sesión | `permitAll` para `/error` |
| A1 | Ambigüedad | BAJA | research.md (título); plan.md; estado_proyecto | «Fase 0» significa investigación y preparación a la vez | Renombrar el título de `research.md` |
| A2 | Ambigüedad | BAJA | tasks.md (cabecera) | `[US1]`–`[US4]` pueden confundirse con historias | Mantener la nota y no llevarlas a la matriz de HU |

**Métricas del informe original:** 10 grupos de requisitos (8 puntos de la Fase 0, Q1–Q14 y lo
exigido por la constitución) · 61 tareas · cobertura 100 % · 2 ambigüedades · 0 duplicados ·
1 crítico, 2 altos, 7 medios, 8 bajos. Tareas sin requisito asociado: ninguna.

## Registro de hallazgos y correcciones

Historia/criterio: la base común no tiene criterios `HU-0N-CAm`. Se indica el compromiso
afectado y, entre paréntesis, la historia a la que repercute.

| ID | Compromiso afectado | Gravedad | Evidencia | Decisión | Responsable | Estado |
|----|---------------------|----------|-----------|----------|-------------|--------|
| C1 | F0-3 seguridad (principio VI) | CRÍTICA | T036 sin `@PreAuthorize` en `/yo` y `/logout` | T036 declara `@PreAuthorize("isAuthenticated()")` y comenta que `/login` es público; T030 añade una prueba por reflexión: todo método de controlador declara `@PreAuthorize` salvo `/login` | Francisco | Corregido en documentos |
| C2 | F0-1 Docker / restricciones técnicas | ALTA | Paso `Copy-Item .env.example .env` previo al único comando | **Opción A**: Compose con valores de prueba por defecto (`${VAR:-valor}`), `.env` opcional y en `.gitignore`. Cambiados T002, T009, T010, T057, T060, research R15, plan (contexto técnico) y quickstart (requisitos previos, §1, §5, lista final). La constitución no cambia | Izan | Corregido en documentos |
| U1 | F0-4 esquema (R11, afecta a HU-03-CA3) | ALTA | T019 con dos comprobaciones en una transacción abortada | T019 dividido en dos métodos de prueba | Izan | Corregido en documentos |
| I1 | Reparto de la Fase 0 | MEDIA | plan.md:230 ≠ tasks.md | `plan.md` describe el reparto real y remite a `tasks.md` | Izan | Corregido en documentos |
| I2 | Convenciones de la API (afecta a HU-05) | MEDIA | `CONFIRMACION_REQUERIDA` ausente de `contracts/00` | Añadido a la lista con su significado; T014 añade `ConfirmacionRequeridaException` | Izan | Corregido en documentos |
| I3 | F0-5 datos de ejemplo (afecta a HU-03, HU-04) | MEDIA | OT-b y OT-c abiertas fuera del umbral | PRN-01 = 1.960 h (PL-2: faltan 40 h); CMP-02 = 2.170 h (PL-5: faltan 30 h); textos de PL-2 y PL-5 y verificación T049 actualizados | Francisco | Corregido en documentos |
| I4 | F0-5 datos de ejemplo (afecta a HU-06-CA7/CA8) | MEDIA | AV-3 crítica sin aviso | `data-model.md` §4.4 y T046: aviso de AV-3 leído por `planificador` | Francisco | Corregido en documentos |
| U2 | F0-1 Docker | MEDIA | T009 y T010 sin mapeo de variables | Mapeo explícito desde `POSTGRES_USER`/`POSTGRES_PASSWORD`, con valores por defecto | Izan / Francisco | Corregido en documentos |
| U3 | F0-2 ArchUnit (principio II) | MEDIA | T050 incluiría las pruebas | `ImportOption.DoNotIncludeTests` en T050 | Izan | Corregido en documentos |
| G1 | Flujo, punto 4 (evidencias) | MEDIA | Sin tarea de evidencias | Nueva T059 (este fichero, ya hecha); validaciones renumeradas T060–T062 | Izan | Hecho |
| I5 | F0-5 datos de ejemplo | BAJA | T044 frente a §4.2 | Lecturas solo para activos con horas > 0 | Francisco | Corregido en documentos |
| I6 | F0-4 modelo de datos | BAJA | T027 frente a §2 | `observacion` String(500) añadido a `data-model.md` | Izan | Corregido en documentos |
| U4 | F0-7 frontend | BAJA | T016 | `passWithNoTests: true` dentro de T016 | Francisco | Corregido en documentos |
| U5 | F0-7 frontend | BAJA | T004 | `docker run -it` | Francisco | Corregido en documentos |
| U6 | F0-2 backend | BAJA | T003 | T003 comprueba los *starters* de prueba de Boot 4 | Izan | Corregido en documentos |
| U7 | F0-3 seguridad | BAJA | T035 | `/error` público en `SecurityConfig` | Francisco | Corregido en documentos |
| A1 | Terminología | BAJA | Título de `research.md` | Renombrado a «Investigación: base común spec-000» | Izan | Corregido en documentos |
| A2 | Trazabilidad | BAJA | Etiquetas `[USn]` | Sin cambio: la nota de `tasks.md` ya lo aclara; no se llevan a la matriz de HU | — | Aceptado sin cambios |

«Corregido en documentos» significa que la spec, el plan o las tareas ya lo recogen; su
verificación real llegará al ejecutar las tareas de la Fase 0 (T060–T061: validación Q1–Q14
en ambas máquinas).

## Hallazgo nuevo detectado al aplicar las correcciones

| ID | Compromiso afectado | Gravedad | Evidencia | Propuesta | Estado |
|----|---------------------|----------|-----------|-----------|--------|
| N1 | F0-5 datos de ejemplo (afecta a HU-03 y HU-04) | BAJA | `data-model.md` §4.3–4.4: OT-c tiene prioridad ALTA, pero su plan PL-2 es MEDIA. Las preventivas heredan la prioridad del plan (FR-003 de spec-003) | Poner PL-2 en ALTA (OT-c sigue siendo la de prioridad alta de `tecnico1` para HU-04-CA1), o bajar OT-c a MEDIA | **Decidido (2026-10-22): PL-2 sube a ALTA**. Corregido en `data-model.md` §4.3. Responsable: Francisco (T045) |

## Ficheros modificados por las correcciones

- `specs/000-base-comun/tasks.md`: T002, T003, T004, T009, T010, T014, T016, T019, T030, T035,
  T036, T044, T046, T049, T050 y T057; T059 nueva; T060–T062 renumeradas; tabla de reparto.
  Total: 62 tareas.
- `specs/000-base-comun/plan.md`: contexto técnico (variables) y reparto de la Fase 0.
- `specs/000-base-comun/research.md`: título y R15 (configuración).
- `specs/000-base-comun/quickstart.md`: requisitos previos, §1, consola SQL y lista final.
- `specs/000-base-comun/data-model.md`: horas de PRN-01 y CMP-02, textos de PL-2 y PL-5, aviso
  de AV-3, longitud de `observacion` y, por N1, prioridad ALTA de PL-2.
- `specs/000-base-comun/contracts/00-convenciones-api.md`: código `CONFIRMACION_REQUERIDA`.

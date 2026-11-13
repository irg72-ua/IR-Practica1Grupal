# Análisis de consistencia de spec-006, segunda pasada (`/speckit-analyze`)

**Fecha**: 2026-11-12 · **Ámbito**: `specs/006-reporte-averias/` (`spec.md`, `plan.md`,
`tasks.md`, `quickstart.md`) cruzado con `contracts/06-averias.md`, `data-model.md`,
`servicios-entre-modulos.md`, la constitución v1.2.0 y los avisos de Izan en
`memoria/cambios-base-comun-izan.md` (E1 y E4 de spec-003, E3 de spec-007) · **Responsable**:
Francisco Torres (con Claude Code, siguiendo `.claude/skills/speckit-analyze`).

## Comando utilizado

```text
/speckit-analyze spec-006 (reporte de averías), segunda pasada antes de implementar: tras
entrar spec-001, 002, 003, 004, 005 y 007 en main. Cruzar spec.md, plan.md y tasks.md con
contracts/06-averias.md, data-model.md, servicios-entre-modulos.md y los avisos de Izan.
```

## Motivo

El analyze del 2026-10-23 (`03-analyze-spec-006.md`) dio «sin hallazgos que bloqueen», pero
cita FR-007, FR-008 y HU-06-CA13, que no existen en la spec. Al preparar la implementación se
vieron contradicciones entre la spec, el plan, las tareas y la base común.

## Hallazgos

| ID | Categoría | Gravedad | Ubicación | Resumen | Resolución |
|----|-----------|----------|-----------|---------|------------|
| C1 | Constitución IV/VIII | CRÍTICA | spec CA2, FR-002, SC-003 · plan dec. 2 · tasks T011, T013, T015 | La spec exige orden correctiva para **toda** avería (prioridad = gravedad); plan y tareas, solo para CRITICA | Plan y tareas corregidos: correctiva siempre, aviso solo si CRITICA |
| C2 | Constitución VIII | CRÍTICA | plan dec. 2 | `crearCorrectiva(averiaId, prioridad)` frente a la firma común `crearCorrectiva(Averia)` | Firma común |
| C3 | Constitución VIII | CRÍTICA | plan dec. 1 · tasks T008 | Activo de baja → 400; el contrato 06 y `exigirNoDeBaja` dan 409 | 409 |
| C4 | Constitución IV/V | CRÍTICA | plan §Trazabilidad · tasks T003, T008, T011–T014, T016, T017 · quickstart §3 | Numeración de CA desplazada (p. ej. T008 «CA8 = activo de baja», que es CA5; T017 «CA13», que no existe) | Tareas y quickstart renumerados con CA1–CA12 de la spec |
| I1 | Inconsistencia | ALTA | spec clarify Q4 · plan dec. 1 | Avería sobre un activo EN_AVERIA: la spec dice «se registra igual con aviso» y el plan «no se crea duplicado» | Se registra y la respuesta trae `avisos` |
| G1 | Cobertura | ALTA | servicios-entre-modulos · tasks Notas | `resolverPorOrden` (+ activo a OPERATIVO), `abiertasDeActivo`, `deActivoEnPeriodo` y `averiasEnPeriodo` los implementa 006 y no tenían tarea; bloquean HU-05-CA11 y spec-008 | Tareas nuevas |
| G2 | Cobertura | ALTA | spec CA11 | Sin prueba de 403 al reportar con RESPONSABLE_FIABILIDAD o ADMIN_DATOS_MAESTROS | Tarea nueva |
| G3 | Cobertura | ALTA | spec CA10 · menú común | Sin pantalla «Mis averías»; el plan ponía el reporte como modal en `FichaActivo.jsx` (spec-001, de Izan), aunque el menú común ya reserva `/averias/nueva` y `/averias/mias` | Páginas propias en `modulos/averias` registradas en `PaginaDeOpcion.jsx` |
| U1 | Infraespecificación | MEDIA | contrato 06 · plan dec. 3 · tasks T005, T017 | Faltaban `GET /api/avisos/no-leidos/total` y `GET /api/averias/{id}`; el plan usaba `?leidos=&pagina=` y las tareas paginaban, mientras que el contrato devuelve listas y usa `soloNoLeidos` | Contrato tal cual: 6 rutas, listas |
| U2 | Ambigüedad | MEDIA | plan dec. 1 | «descripción ≥ 10» no está en la spec ni en `data-model` | **Decisión de Francisco: sin mínimo** (obligatoria, ≤ 1000) |
| U3 | Base común VIII | MEDIA | spec CA7 · plan dec. 5 | El contador «en cuanto entra» exige tocar `Layout.jsx` (común) | **Decisión de Francisco: insignia en el menú** (solo PLANIFICADOR, cada 30 s), registrada para la revisión de Izan |
| U4 | Cobertura | MEDIA | spec CA5 · contrato 06 | El formulario no debe ofrecer activos de baja (`GET /api/activos?incluirBaja=false`) | En la tarea del formulario |
| G4 | Cobertura | MEDIA | servicios-entre-modulos | `VerificadorUsoActivoAverias` devuelve siempre `true` | Tarea nueva: true si el activo tiene averías |
| O1 | Desactualizado | MEDIA | plan dec. 6 · tasks · T015 | Simulacros de `ActivosService`/`OrdenesService` y tolerancia a stubs: spec-001 y 003 ya están en `main` (E4) | Retirados |
| L1 | Desactualizado | BAJA | `03-analyze-spec-006.md` | Cita FR-007/FR-008/CA13 | Sustituido por este informe |
| L2 | Redacción | BAJA | spec §Supuestos | «Se confirmará en clarify» (ya clarificado) | Corregido |
| L3 | Redacción | BAJA | quickstart | Usuario `planificador1` (es `planificador`) | Corregido |

## Cobertura (antes de corregir)

20 requisitos (FR-001…FR-006, HU-06-CA1…CA12, SC-002, SC-003) · 26 tareas · 90 % con alguna
tarea (sin tarea: CA11 y SC-003) · 1 ambigüedad · 0 duplicados · **4 críticos**.

## Decisiones del responsable

- U2: sin longitud mínima de la descripción.
- U3: insignia de avisos no leídos en el menú (`Layout.jsx`). **Revisada el 2026-11-13**: el
  número de no leídos se muestra solo en la bandeja `/avisos`, sin tocar ficheros comunes.
- Aplicar todas las correcciones antes de `/speckit-implement`.

## Resultado

`plan.md` y `tasks.md` reescritos (las versiones anteriores quedan en el historial de git:
commit `01b4363`). Sin hallazgos críticos pendientes; siguiente fase: `/speckit-implement`.

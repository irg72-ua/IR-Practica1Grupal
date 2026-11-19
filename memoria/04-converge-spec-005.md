# Converge de spec-005 (`/speckit-converge`)

*Renombrado el 2026-11-19 de `05-converge-spec-005.md` a `04-converge-spec-005.md` para seguir la
convención de `memoria/` (petición 4 de `memoria/integracion-main.md`).*

**Fecha**: 2026-11-12 · **Ámbito**: `specs/005-registro-ejecucion-orden/` frente al código de
`main` tras las PR #2 (spec-003), #4 (spec-004), #5 (spec-005) y #6 (spec-007) ·
**Responsable**: Francisco Torres (con Claude Code, siguiendo `.claude/skills/speckit-converge`
y `.claude/skills/speckit-implement`) · **Revisor**: Izan Ruzafa.

## Petición

```text
Continúa con el plan.
```

Al traer `main`, `OrdenesService` ya está implementado (spec-003), así que la T030 (recorrido
del quickstart), bloqueada en `memoria/04-implement-spec-005.md`, se puede hacer. También había
avisos nuevos de Izan en `memoria/cambios-base-comun-izan.md`: E4 (quitar los `@MockitoBean` de
`OrdenesService`) y B4/E3 (`marcarEnCurso` da 409 si el activo está de baja).

## 1. Procedimiento

1. `git merge --ff-only origin/main` en `spec-005`.
2. Retirada del doble de `OrdenesService` en `EjecucionTest` y prueba nueva para B4.
3. Baterías completas en contenedores.
4. `docker compose down -v` + `up --build -d` y recorrido V1–V11 en navegador (V8 y V10 por
   API desde la sesión del navegador), con comprobaciones por SQL.
5. Hallazgos → Fase 8 de `tasks.md` (T032–T035), implementación de T032–T034 y nuevas
   baterías.

## 2. Pruebas: antes / después

| Comprobación | Antes (código de la PR #5) | Después (T032–T034) |
|---|---|---|
| `EjecucionTest` | 26 / 26 con `OrdenesService` simulado | **27 / 27** con `OrdenesService` real (+1: `hu05_ca13_activoDeBajaNoSeInicia`) |
| Backend completo | — | **197 / 197** (incluye spec-003 y spec-007) |
| Frontend completo | — | **98 / 98** |
| Prueba B4, con el registro creado antes de `marcarEnCurso` | Falla: el 409 llega cuando el `RegistroEjecucion` ya está guardado en la transacción | Pasa: primero la transición y después el registro |

## 3. Recorrido del quickstart (T030)

Detalle fila a fila en `specs/005-registro-ejecucion-orden/quickstart.md` §3, «Resultado del
recorrido (2026-11-12, tras entrar spec-003 en `main`)». **V1–V10 correctos.** V11 queda
pendiente de spec-006 (T035): el cierre de la correctiva #6 da 500 «Pendiente de spec-006» y la
transacción se deshace (la orden sigue EN_CURSO).

## 4. Hallazgos de convergencia

| ID | Tipo | Severidad | Origen | Evidencia | Tarea |
|---|---|---|---|---|---|
| F1 | missing | ALTA | base común B4 de spec-003, HU-05-CA13 | No había prueba de una orden de un activo de baja; el registro se creaba antes de la transición | T033 |
| F2 | unrequested | BAJA | plan, decisión 8 | Doble de `OrdenesService` en `EjecucionTest` innecesario desde la PR #2 | T032 |
| F3 | partial | BAJA | quickstart V1 y V6 | Inicio y fin con nanosegundos en la pantalla | T034 |
| F4 | partial | MEDIA | HU-05-CA11, quickstart V11 | Cierre de correctivas depende de `AveriasService.resolverPorOrden` (spec-006) | T035 (pendiente) |

## 5. Propuesta pendiente (no aplicada)

- **D5 de `tasks.md`**: propuesta de añadir `planPorHoras` a `OrdenDetalle` o a `EjecucionDto`.

---

## Segunda iteración (2026-11-19): acuerdo R4

| ID | Tipo | Gravedad | Origen | Evidencia | Tarea |
|---|---|---|---|---|---|
| F5 | partial | MEDIA | clarify Q1 («el campo se muestra solo cuando el plan de origen es HORAS»), desviación D5, acuerdo R4 de `memoria/integracion-main.md` §12 | «Lectura del contador» salía en todas las preventivas, porque la pantalla no conocía la periodicidad del plan | T036 |

**Implementación**: `planPorHoras` (calculado) en `EjecucionDto` y en el contrato 05; la pantalla
de ejecución muestra el campo solo cuando es `true`. Pruebas: `EjecucionTest` comprueba el valor
en preventivas por horas y por tiempo; `EjecucionOrdenPagina.test.jsx` añade el caso de un plan
por tiempo sin el campo. Registro del cambio de contrato en `memoria/cambios-base-comun-francisco.md`.

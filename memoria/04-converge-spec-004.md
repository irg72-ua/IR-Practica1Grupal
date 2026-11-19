# Converge de spec-004 (`/speckit-converge`)

**Fecha**: 2026-11-12 · **Ámbito**: `specs/004-consulta-ordenes-tecnico/` (`spec.md`, `plan.md`,
`tasks.md`, `quickstart.md`) frente al código de la rama `spec-004` con `main` fusionado
(spec-001 y spec-002 de Izan) · **Responsable**: Francisco Torres (con Claude Code, siguiendo el
flujo de `.claude/skills/speckit-converge` y `.claude/skills/speckit-implement`) ·
**Revisor**: Izan Ruzafa.

## Petición

```text
Continúa con el trabajo que falta de mi parte (spec-004, 005, 006 y 008) siguiendo el flujo de
Spec Kit, sin tocar nada de Izan.
```

## 1. Procedimiento

1. `git merge --no-ff --no-commit origin/main` en `spec-004`: fusión automática, **0
   conflictos** (el `App.jsx` conserva las rutas `/mis-ordenes` y `/mis-ordenes/:id` y usa
   `PaginaDeOpcion` para el resto, como preparó Izan en su T049).
2. Baterías completas en contenedores sobre el resultado de la fusión (T033 repetida).
3. Recorrido V1–V11 del quickstart **en navegador** con `tecnico1`, `tecnico2`, `tecnico3` y
   `planificador`, sobre la pila recién cargada (`docker compose down -v` +
   `docker compose up --build -d`). Consulta SQL (`docker compose exec db psql`) para localizar
   las órdenes de cada técnico en los datos de ejemplo.
4. Evaluación de convergencia (código frente a FR, CA, plan y tareas), tareas añadidas en la
   Fase 7 de `tasks.md` (T036, T037) e implementación de ambas.
5. Pruebas otra vez en verde y recorrido de V8 repetido tras la corrección.

## 2. Pruebas reproducibles: antes / después

| Comprobación | Cómo reproducirla | Antes de la convergencia (fusión hecha) | Después (T036 + T037) |
|---|---|---|---|
| Backend completo | `docker compose --profile test run --rm backend-test` | 97 / 97 | **96 / 96** (−1: la prueba provisional HU-04-D4), con `ArquitecturaModularTest` en verde |
| `MisOrdenesTest` | `… backend-test sh ./mvnw -B test -Dtest=MisOrdenesTest` | 14 / 14 (con `ActivosService` simulado) | **13 / 13** con el `ActivosService` real; se retira la prueba provisional HU-04-D4 |
| Frontend | `docker compose --profile test run --rm frontend-test` | 44 / 44 | **46 / 46** (+2: HU-04-CA9 y HU-04-CA10) |
| V6 repuestos del activo | Navegador, `tecnico1`, orden #3 | 4 repuestos (D4 ya resuelta por spec-001; el parche quedaba sin uso) | 4 repuestos, sin parche |
| V8 orden ajena | Navegador, `tecnico2`, `/mis-ordenes/3` | Backend 403 correcto, **alerta roja vacía** | «La orden no está asignada al técnico actual.» |

## 3. Recorrido del quickstart (T034)

El resultado detallado, fila a fila, está en
`specs/004-consulta-ordenes-tecnico/quickstart.md` §3 «Resultado del recorrido en navegador
(2026-11-12)». Resumen: **V1–V11 correctos**. V8 solo tras T037. V5 queda parcial por los
datos de ejemplo (no hay ninguna retrasada de la semana anterior; lo cubre `hu04_ca6`). En V6,
«Iniciar» navega a `/ejecucion/ordenes/{id}`, que da 404 hasta que se implemente spec-005: es lo
esperado (FR-008 solo exige la navegación).

## 4. Hallazgos de convergencia

| ID | Tipo | Severidad | Origen | Evidencia | Trabajo |
|---|---|---|---|---|---|
| F1 | contradicts | ALTA | HU-04-CA9, quickstart V8 | `MisOrdenDetalle.jsx` y `MisOrdenesPagina.jsx` leen `error.mensaje`; `ErrorApi` (cliente común) hereda de `Error` y guarda el texto en `message`. El resto del frontend ya usa `e.message`. No había prueba de componente del 403 | T037 |
| F2 | unrequested | BAJA | plan común D4, Notas de `tasks.md` | `try/catch` de `UnsupportedOperationException` en `MisOrdenesService` y `@MockitoBean ActivosService` en `MisOrdenesTest`, ya innecesarios con spec-001 en `main` | T036 |

**Comprobado**: FR-001…FR-008 y HU-04-CA1…CA10 (recorrido + pruebas), decisiones del plan
(consulta con centinelas, reloj fijo, D4) y principios III, V, VI, VII y VIII de la constitución.
Sin cambios en la base común ni en ficheros de Izan: solo `ordenes/servicio/MisOrdenesService`,
`ordenes/MisOrdenesTest` y `FE/modulos/mis-ordenes/*`.

## 5. Resultado final

Backend 96/96 y frontend 46/46 en contenedores; T036 y T037 hechas. Queda la T035: commit de la
rama y PR `spec-004` → `main` para la revisión de Izan (principio VII).

---

## Segunda iteración (2026-11-19, `/speckit-converge` sobre `main` tras las PR #4–#11)

| ID | Tipo | Gravedad | Origen | Evidencia | Tarea |
|---|---|---|---|---|---|
| F3 | missing | ALTA | `contracts/03-ordenes.md` (`OrdenResumen` con `activoDeBaja`, B3 de spec-003, aceptado el 2026-11-12); riesgo R6 de `memoria/integracion-main.md` | `OrdenResumen` y `OrdenDetalle` de `/api/mis-ordenes` no llevaban `activoDeBaja`: el técnico no veía la marca y «Iniciar» acababa en 409 | T038 |
| F4 | partial | BAJA | constitución (puertas de calidad) | `oxlint`: `react(set-state-in-effect)` en `MisOrdenesPagina.jsx` | T039 |

**Implementación** (rama `cierre-francisco`): `activoDeBaja` calculado en `OrdenResumen` (y en
`OrdenDetalle`, que lo reutiliza); etiqueta «Activo de baja» en la lista y en el detalle, con
«Iniciar» deshabilitado y su explicación; efecto de la lista sin `setState` síncrono.

| Comprobación | Resultado |
|---|---|
| `MisOrdenesTest` (+ `hu04_ca3_activoDeBaja`) | 14 / 14 |
| Backend completo | 232 / 232 |
| Frontend completo (+2 pruebas HU-04-CA3) | 123 / 123; `oxlint` sin avisos en `mis-ordenes` |
| Navegador (CNV-01 dado de baja en la BD local) | La orden de `tecnico1` sobre CNV-01 sale con «Activo de baja»; en el detalle, «Iniciar» deshabilitado con «El activo está dado de baja: la orden no se puede iniciar» |

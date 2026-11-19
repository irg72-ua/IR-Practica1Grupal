# Revisión de integración en `main` (2026-11-12)

**Responsable**: Izan Ruzafa (con Claude Code) · **Revisor**: Francisco Torres (a posteriori,
principio VII).

Integración en `main` de todas las ramas con código: el arreglo de las pruebas intermitentes
(spec-001), spec-004, spec-005 y spec-007. Antes se hizo una fusión de prueba de las cuatro en un
worktree temporal: sin conflictos, backend 196/196 y frontend 98/98.

Reglas seguidas:
- cada rama entra por PR con `gh pr merge --merge`, sin squash ni rebase, para poder deshacerla
  con `git revert -m 1 <merge>`;
- `git fetch` antes de cada paso;
- se conservan todas las ramas;
- pruebas solo en Docker.

## 1. PR y fusiones (en orden)

| PR | Rama (autor) | Último commit de la rama | Merge en `main` | Notas |
|---|---|---|---|---|
| [#3](https://github.com/irg72-ua/IR-Practica1Grupal/pull/3) | `spec-001-pruebas-intermitentes` (Izan) | `8fe16bf` | `842b42a` | T051 de spec-001. Comentario en la PR: revisión de Francisco pendiente a posteriori |
| [#4](https://github.com/irg72-ua/IR-Practica1Grupal/pull/4) | `spec-004` (Francisco) | `6316059` | `9dcc48c` | La fusiona Izan con el conocimiento de Francisco; revisión de Izan pendiente a posteriori |
| [#5](https://github.com/irg72-ua/IR-Practica1Grupal/pull/5) | `spec-005` (Francisco; incluye spec-004) | `461c05b` | `64170b4` | Igual que #4 |
| [#6](https://github.com/irg72-ua/IR-Practica1Grupal/pull/6) | `spec-007` (Izan) | `e0342a2` | `28e5f0c` | Tres commits: `5e1d2e2` (spec-007), `7d6dda8` (base común B1–B5, **aceptación de Francisco pendiente de confirmar**) y `e0342a2` (`merge main` con #3, #4 y #5, sin conflictos). Revisión de Francisco pendiente a posteriori |

Historial de primer padre de `main` tras la integración:
`28e5f0c` (#6) ← `64170b4` (#5) ← `9dcc48c` (#4) ← `842b42a` (#3) ← `3e6123c` (#2, spec-003) ←
`d292cbe` (#1, spec-002).

`spec-006` y `spec-008` (Francisco) no se integran: aún no tienen código (ramas del 2026-10-23).

## 2. Cifras (Docker)

| Momento | Backend | Frontend | Observaciones |
|---|---|---|---|
| `main` antes (`3e6123c`) | 131/131 | 53/53 (a veces exit 1 por `window is not defined`) | Lo corrige la PR #3 |
| Fusión de prueba de las 4 ramas (worktree temporal) | 196/196 | 98/98 (21 ficheros) | Sin conflictos |
| `spec-007` tras `merge main` (`e0342a2`) | 196/196 | 98/98 (21 ficheros) | Exit 0 |
| `main` final (`28e5f0c`), pasada 1 | **196/196** | **98/98** (21 ficheros) | Exit 0 en los dos; sin `window is not defined` |
| `main` final (`28e5f0c`), pasada 2 | **196/196** | **98/98** (21 ficheros) | Exit 0 en los dos; sin `window is not defined` |

Comandos: `docker compose --profile test run --rm backend-test` y
`docker compose --profile test run --rm frontend-test`. `ArquitecturaModularTest` (ArchUnit)
forma parte de los 196 y pasa. No ha fallado ninguna prueba, así que no hay fusión a la que
atribuir un fallo.

## 3. Riesgos abiertos (para Francisco)

| Id | Riesgo | Evidencia | Qué hay que decidir o hacer | Responsable |
|---|---|---|---|---|
| R1 | La integración real de spec-005 con spec-003 no está probada: `EjecucionTest` usa `@MockitoBean` de `OrdenesService` y `AveriasService`. El 409 de B4 de spec-003 (iniciar una orden de un activo `DE_BAJA`) solo está probado del lado de spec-003 (E3/E4 de spec-003) | `BT/ejecucion/EjecucionTest.java:98-101` | Quitar los mocks de `OrdenesService` (ya es real en `main`) y añadir una prueba de iniciar con el activo de baja → 409 | Francisco |
| R2 | **Nuevo (por lectura de código, no visto en ejecución)**: en `main`, cerrar una orden **correctiva** con avería llama a `AveriasService.resolverPorOrden`, que sigue lanzando `UnsupportedOperationException` («Pendiente de spec-006»). Las preventivas se cierran bien. Ninguna prueba lo detecta, porque `EjecucionTest` simula `AveriasService` (R1) | `EjecucionService.java:209-210` y `AveriasService.java:21-22` | Implementar `resolverPorOrden` en spec-006, o un adelanto mínimo en una PR pequeña revisada por Izan, como en D2. Hasta entonces, en la demo no se cierran correctivas | Francisco |
| R3 | B1 de spec-007 (consultas propias de solo lectura en `indicadores.historico`) duplica lógica que Francisco ya implementó en `EjecucionService.registroDeOrden` y `consumosDeActivo`. Las reglas pueden no coincidir del todo: `consumosDeActivo` cuenta las órdenes cerradas por fecha de fin, y el resumen del histórico además aplica el filtro de tipo y solo cuenta las COMPLETADAS (B2) | `EjecucionService.java:86-92`; `indicadores/historico/repositorio/HistoricoRepository.java` | Decidir si spec-007 pasa a usar los servicios de 005 (cambio de Izan, con pruebas de 007 como red) o si se mantiene B1 y se quitan los métodos que nadie usa. B1–B5 ya están aplicados en la base común con la aceptación pendiente | Francisco e Izan |
| R4 | Propuesta D5 de Francisco: añadir `planPorHoras` (o `tipoPeriodicidad`) a `OrdenDetalle` o `EjecucionDto` para mostrar la lectura de horas solo cuando toca. Es un cambio de base común que Izan no ha revisado | `memoria/04-implement-spec-005.md` §5; `specs/005-…/tasks.md:230` | Izan revisa y acepta o rechaza; si se acepta, se aplica en `contracts/` con commit de base común | Izan (revisión), Francisco |
| R5 | E1 de spec-003: el `plan.md` de spec-006 llama a `crearCorrectiva(averiaId, prioridad)`, pero la firma común es `crearCorrectiva(Averia)`; HU-06-CA2 pide correctiva también con gravedad media | `memoria/cambios-base-comun-izan.md` (spec-003) | Ajustarlo en spec-006 antes de implementarla | Francisco |
| R6 | E2 de spec-003: DTO duplicados de órdenes. En `main` conviven `ordenes/web/OrdenResumen.java` y `OrdenDetalle.java` (spec-004) con `OrdenesDtos.OrdenResumenDto` y `OrdenDetalleDto` (spec-003, que llevan `activoDeBaja`, B3 de spec-003) | `backend/src/main/java/.../ordenes/web/` | Unificarlos en un solo juego de DTO (afecta a las vistas de spec-004) | Francisco, revisa Izan |

Otros pendientes que no bloquean:
- Revisión cruzada a posteriori de las PR #3–#6 (principio VII): Francisco revisa #3 y #6, e Izan
  revisa #4 y #5. Cada uno deja su comentario en GitHub.
- T034 de spec-007: confirmación de Francisco sobre B1–B5.
- Recorrido N1–N20 de spec-007 en el navegador: no realizado, por decisión de Izan.
- La incoherencia 400/409 de `exigirNoDeBaja` en el `plan.md` de spec-006.

## 4. Estado final

`main` en `28e5f0c`, levantado con datos de ejemplo limpios (`docker compose down -v` y
`docker compose up --build -d`) en <http://localhost:8080>. Ramas conservadas en local y en
`origin`.

Comprobación sobre la app levantada: `memoria/recorridos/recorrido_spec007.py` contra `main`
da **18/18** pasos correctos (con `python -X utf8` en Windows).

Este fichero no está en ningún commit: se escribió en `main` después de la PR #6. Hay que
subirlo con una PR pequeña o en la próxima rama.

---

# Revisión de la integración de spec-005, spec-006 y spec-008 (2026-11-13)

**Responsable**: Izan Ruzafa (con Claude Code) · **Autor de las ramas**: Francisco Torres.
**Sin fusionar nada**: solo revisión, sin commit, push, PR ni merge.

## 5. Qué se ha revisado

Ramas de Francisco en `origin`, encadenadas:
`origin/spec-008` (`a118456`) ⊃ `origin/spec-006` (`9ea85e4`) ⊃ `origin/spec-005` (`b69c0d6`) ⊃
`main` (`28e5f0c`). Se comprobó con `git merge-base --is-ancestor` que las tres y `main` son
ancestros de `spec-008`, así que una sola PR de `spec-008` mete 005 (converge), 006 y 008.
`main` no ha cambiado.

Commits nuevos respecto a `main` (todos de Francisco): `5d56ffc` (segundo analyze de 006),
`b69c0d6` (converge de 005), `1134ac3` (merge 005 → 006), `9ea85e4` (código de 006), `e97c6cf`
(merge 006 → 008), `c858495` (segundo analyze de 008) y `a118456` (código de 008). 46 ficheros,
+3491/−576.

Método: worktree temporal *detached* de `origin/spec-008` (para no tocar el árbol de `main`, con
este fichero sin commit) y Docker con un proyecto aparte, `-p integracion`, con el frontend en
:8082. Al acabar se borraron el worktree, los contenedores, el volumen, la red y las imágenes
de `integracion`.

## 6. Pruebas en Docker (`origin/spec-008`, `a118456`)

| Pasada | Backend (`backend-test`) | Frontend (`frontend-test`) | Observaciones |
|---|---|---|---|
| 1 | **231/231**, exit 0 | **121/121** (25 ficheros), exit 0 | Sin `window is not defined` ni errores no controlados |
| 2 | **231/231**, exit 0 | **121/121** (25 ficheros), exit 0 | Igual |

Respecto a `main` (196/196 y 98/98): +35 pruebas de backend y +23 de frontend (4 ficheros
nuevos). `ArquitecturaModularTest` (ArchUnit) pasa. En stderr solo hay avisos que no fallan:
`List` de Ant Design obsoleto en `AvisosPagina.jsx` (10 avisos por pasada) y 4
`not wrapped in act(...)`.

## 7. Riesgos de la revisión anterior

| Id | Estado | Evidencia |
|---|---|---|
| **R2** `resolverPorOrden` | **Cerrado** | Implementado en `AveriasService.resolverPorOrden`: pasa la avería a RESUELTA con `fechaResolucion = fin`, es idempotente y devuelve el activo a OPERATIVO si no le quedan averías abiertas (`cambiarEstado` no toca uno DE_BAJA). Probado de principio a fin por API: paso A9, 2/2 ejecuciones (cierre 200, avería RESUELTA con `fechaResolucion` igual al `fin` guardado y activo EN_AVERIA → OPERATIVO). |
| **R1** / E3 / E4 mocks de `EjecucionTest` | **Cerrado** | `EjecucionTest` ya no tiene ningún `@MockitoBean`: usa `OrdenesService` y `AveriasService` reales. El único `@MockitoBean` del backend está en `activos/PruebaActivos.java` (spec-001 de Izan, a propósito). B4 se prueba con el código real en `hu05_ca13_activoDeBajaNoSeInicia` (activo DE_BAJA → 409 y sin registro). `EjecucionService.iniciar` llama ahora a `marcarEnCurso` **antes** de crear el registro. Por API: paso B8 (409 al iniciar). |
| **R5** / E1 `crearCorrectiva` | **Cerrado** | `AveriasService.reportar` llama a `ordenes.crearCorrectiva(averia)`, con la firma común, para **cualquier** gravedad (prioridad = gravedad). El aviso urgente solo se crea si es CRITICA. El `plan.md` y el `tasks.md` de 006 ya lo dicen así. |
| **R6** / E2 DTO duplicados | **Abierto (no bloquea)** | En `ordenes/web/` siguen `OrdenResumen.java` y `OrdenDetalle.java` (spec-004) junto con `OrdenesDtos` (spec-003). Efecto visible: `OrdenResumen` de `/api/mis-ordenes` **no** lleva `activoDeBaja` (B3 de spec-003), así que el técnico no ve la marca «activo de baja» en su lista. El servidor sí lo bloquea: 409 al iniciar (B8). |
| **R3** / B1–B5 de spec-007 | **Sin cambios: pendiente de decidir** | Francisco no ha tocado `indicadores/historico/`, `GestionOrdenesRepository`/`OrdenesService` (`cerradasDeActivo`) ni `contracts/07-historico.md`. En `EjecucionService` solo se ha movido `marcarEnCurso`; `registroDeOrden` y `consumosDeActivo` siguen igual y sin usarse en 007. No hay confirmación escrita de B1–B5 (T034 de spec-007 sigue abierta). |
| **R4** / D5 `planPorHoras` | **Abierto (propuesta)** | No se ha aplicado: no aparece `planPorHoras` en el código y `memoria/cambios-base-comun-francisco.md` lo registra como «P1, no aplicada». Sigue pendiente la revisión de Izan. |
| 400/409 de `exigirNoDeBaja` | **Cerrado** | El `plan.md` de 006 dice ahora «409 activo de baja (lo da `ActivosService.exigirNoDeBaja`)», igual que `contracts/06-averias.md`. Por API: B8, reportar en un activo de baja → 409. |
| E3 de spec-007: «avería abierta» | **Cerrado** | `IndicadoresService` cuenta como abiertas las de `estado == ABIERTA`, y `AveriasService` usa `existsByActivoIdAndEstado(…, ABIERTA)` y `abiertasDeActivo(ABIERTA)`. Es la misma definición que el histórico. Por API: A11 (abiertas 0 → 0 tras resolverla) y A10 (no sale en `averiasAbiertas`). |

## 8. Base común, seguridad y ficheros

- **Base común sin tocar**: sin cambios en `specs/000-base-comun/` (ni `contracts/`), `App.jsx`,
  `test/setup.js`, `vite.config.js`, `menu.js`, `Layout`, tema, `docker-compose.yml`,
  `.gitignore` ni las migraciones de `resources/`. Las rutas de 006/008 ya estaban en `menu.js`.
- Fichero común tocado: `componentes/PaginaDeOpcion.jsx` (+8 líneas: 4 `import` y 4 rutas), que es
  el mecanismo acordado. Está registrado en `memoria/cambios-base-comun-francisco.md` (F2, F9).
- Cambios en contratos entre módulos, registrados por Francisco:
  - F3: `VerificadorUsoActivoAverias` devuelve `true` solo si el activo tiene averías. Afecta a
    spec-001: un activo sin datos se borra en vez de darse de baja. Es lo previsto en
    `servicios-entre-modulos.md`.
  - F5: `abiertasDeActivo`, `deActivoEnPeriodo` y `averiasEnPeriodo` implementados.
- **`@PreAuthorize` en todos los endpoints nuevos**, a nivel de clase:
  - `AveriasController` (`/api/averias`): TECNICO y PLANIFICADOR;
  - `AvisosController` (`/api/avisos`): PLANIFICADOR;
  - `IndicadoresController` (`/api/indicadores`): RESPONSABLE_FIABILIDAD y PLANIFICADOR.
  Coinciden con los contratos 06 y 08 y se comprueban por API en B1–B3.
- **Ficheros indebidos**: ninguno en el diff ni en `git ls-files` (sin `.env`, `target/`,
  `node_modules/`, `dist/`, logs ni `feature.json`).
- Observación menor, no bloquea: `AveriasService` e `IndicadoresService` importan DTO de su
  paquete `web`, como ya hacían `EjecucionService` y `MisOrdenesService` en `main`. ArchUnit lo
  permite, pero invierte la dirección controlador → servicio del principio III.
- Tareas: 005 35/35; 006 29/30 y 008 23/24 (falta en ambas la última, «marcar estado y abrir
  la PR»). Hay memoria de implement (`04-implement-spec-006/008.md`) con recorridos V1–V12 y
  V1–V11, pero **no hay converge** de 006 ni de 008 (sí de 005: `05-converge-spec-005.md`, con un
  nombre que no sigue la convención `04-converge-…`).

## 9. Verificación integrada del enunciado (por API)

Script: `memoria/recorridos/recorrido_integracion.py` (solo biblioteca estándar;
`python -X utf8 recorrido_integracion.py http://localhost:8082`). Se ejecutó 2 veces, cada una con
los datos de ejemplo recién cargados (`down -v` y `up`). El mismo resultado las dos:
**19/19 pasos** (A 11/11 y B 8/8).

La primera ejecución, con una BD ya usada, dio 16/19 por tres fallos **del script**: dos nombres
de campo mal puestos (`abiertas` en lugar de `averiasAbiertas`) y una comparación de la hora en
nanosegundos de la respuesta del cierre con la guardada en PostgreSQL, que usa microsegundos. Se
corrigió el script, no el código.

**Recorrido A, correcto (11/11)**: 003 → 004 → 005 → 006 → 003 → 004 → 005 → 007 → 008.

| Paso | HU | Resultado |
|---|---|---|
| A1 | 003 | Generación: 2 OT creadas; se sigue la 17 (CMP-01) de `tecnico3` |
| A2 | 004 | El técnico la ve en «Mis órdenes» y el detalle trae la ubicación |
| A3 | 008 | Antes: fallos 0, abiertas 0, «Sin fallos en el periodo» / «Sin datos» |
| A4 | 005 | Inicio → 3 puntos HECHO → cierre: COMPLETADA (45 min) |
| A5 | 006 | Avería CRÍTICA del mismo activo: ABIERTA, correctiva 19 y activo EN_AVERIA |
| A6 | 006 | El planificador tiene el aviso urgente, enlazado a la correctiva, y lo marca leído |
| A7 | 003 | La correctiva sale como CORRECTIVA/CRITICA; `PATCH` asigna a `tecnico3` |
| A8 | 004 | La correctiva sale la primera de la lista del técnico |
| A9 | 005+006 | Cierre de la correctiva: avería RESUELTA (`fechaResolucion` = `fin`) y activo OPERATIVO (**R2**) |
| A10 | 007 | Histórico: 3 intervenciones (2 prev. y 1 corr.), CRITICA = 1, ya no está entre las abiertas; detalle 200 |
| A11 | 008 | Fallos 0 → 1, abiertas 0 → 0, MTBF → 8.774,3 h, MTTR → 0,0 h (detección y resolución en segundos); `/lineas` 200; el planificador también tiene acceso |

**Recorrido B, errores, permisos y estado (8/8)**:

| Paso | HU | Resultado |
|---|---|---|
| B1 | 006/007/008 | Sin sesión: 401 ×3 |
| B2 | 006/007/008 | El técnico en avisos, histórico e indicadores: 403 ×6 |
| B3 | 004/006/008 | Fiabilidad y admin al reportar avería, fiabilidad en «Mis órdenes» y admin en indicadores: 403 ×4 |
| B4 | 004/006 | Otro técnico en la OT y la avería ajenas: 403 ×2 (no había otra OT pendiente del mismo técnico para probar «iniciar ajena») |
| B5 | 006/007/008 | 400 ×5: avería sin descripción, detección futura, periodo invertido, fecha mal escrita y tipo de histórico desconocido |
| B6 | 005/003 | Orden ya cerrada: cerrar 409, iniciar 409, `PATCH` 409; la avería sigue RESUELTA |
| B7 | 007/003 | Detalle de histórico de una OT PENDIENTE: 409 |
| B8 | 001 → 003/005/006/007 | Admin da de baja CMP-02 con una OT pendiente: iniciar 409 (B4), `PATCH` 409, reportar avería 409 y cancelar 200; `activoDeBaja = true` en el detalle del planificador; la cancelada sale en el histórico |

**Balance**: 19/19 pasos × 2 ejecuciones = **38/38**. Regresión: 231/231 y 121/121 × 2 pasadas.
Historias cubiertas por los recorridos: 8/8 (HU-01 en B8; HU-02 a través de la checklist y del
plan de la OT generada).

## 10. Veredicto y qué pedir a Francisco

**Se puede fusionar `spec-008` en `main` con PR** (`gh pr merge --merge`, como las anteriores):
las pruebas pasan, R2 está cerrado y probado de principio a fin, no hay cambios de base común sin
acordar ni ficheros indebidos, y los recorridos que cruzan historias salen 38/38. Lo que queda
abierto (R3, R4, R6) no rompe nada en ejecución y se puede resolver después en PR pequeñas.

Antes o durante la PR, pedir a Francisco:
1. Abrir la PR de `spec-008` (que incluye 005 y 006) con Izan de revisor y cerrar T030 (006) y
   T024 (008) marcando el estado real de las tareas.
2. Confirmar por escrito B1–B5 de spec-007 (cierra T034) y decidir R3 con Izan: mantener las
   consultas propias del histórico y quitar `registroDeOrden`/`consumosDeActivo` si nadie los usa,
   o que 007 pase a usarlos.
3. R6: unificar `OrdenResumen`/`OrdenDetalle` con `OrdenesDtos`, o al menos añadir
   `activoDeBaja` al `OrdenResumen` de `/api/mis-ordenes`, en una PR aparte que revise Izan.
4. Converge de spec-006 y spec-008 (la guía pide el ciclo completo), o dejar escrito por qué el
   recorrido de la memoria de implement hace ese papel. Renombrar `05-converge-spec-005.md` a
   `04-converge-spec-005.md` para seguir la convención.
5. Menores: cambiar `List` por otro componente en `AvisosPagina.jsx` (aviso de obsoleto) y
   revisar las PR #3 y #6 de Izan a posteriori.

Y de Izan: revisar la propuesta D5 (R4) y las PR #4 y #5 a posteriori.

## 11. Fusión en `main` (2026-11-13)

Francisco aceptó la fusión. Antes de cada paso se hizo `git fetch` y se comprobó que las ramas
seguían en `b69c0d6`, `9ea85e4` y `a118456`. Las ramas se conservan.

| PR | Rama | Commits que trae | Merge en `main` |
|---|---|---|---|
| [#7](https://github.com/irg72-ua/IR-Practica1Grupal/pull/7) | `spec-005` | `b69c0d6` (8 ficheros) | `02d8723` |
| [#8](https://github.com/irg72-ua/IR-Practica1Grupal/pull/8) | `spec-006` | `5d56ffc`, `1134ac3`, `9ea85e4` (30 ficheros) | `7353fbe` |
| [#9](https://github.com/irg72-ua/IR-Practica1Grupal/pull/9) | `spec-008` | `e97c6cf`, `c858495`, `a118456` (15 ficheros) | `ab12630` |

- Detalles de las PR:
  - Revisor: Francisco (`fte4-ua`). Comentario en cada una: «revisado por Izan (integración en
    memoria/integracion-main.md); revisión de Francisco a posteriori».
  - Todas las marcó GitHub `MERGEABLE CLEAN` y se fusionaron con `gh pr merge --merge`.
- La #8 incluye cambios en ficheros de spec-005 (`EjecucionTest.java`, `tasks.md`, `spec.md`,
  `quickstart.md` y `05-converge-spec-005.md`). Son del propio commit de spec-006 `9ea85e4`
  («EjecucionTest sin simulacros; spec-005 T035 hecha con el V12 de 006»), no restos de la #7.
- Tras la #9, el árbol de `main` es idéntico al de `origin/spec-008`: `git diff` vacío.

**Pruebas sobre `main` (`ab12630`, Docker)**:

| Pasada | Backend | Frontend | Exit del frontend | Origen del error no controlado |
|---|---|---|---|---|
| 1 | 231/231 | 121/121 | 0 | — |
| 2 | 231/231 | 121/121 | **1** | 2 × `window is not defined` desde `averias/ReportarAveriaPagina.test.jsx` (spec-006) |
| 3 | — | 121/121 | **1** | 1 desde `planes/PlanesPagina.test.jsx` (spec-002) |
| 4 | — | 121/121 | 0 | — |
| 5 | — | 121/121 | **1** | 1 desde `planes/PlanesPagina.test.jsx` (spec-002) |

- Backend: 2/2 pasadas en verde.
- Frontend: las 121 pruebas pasan en 5/5, pero el comando sale con **exit 1 en 3 de 5**. Con
  las 2 pasadas sobre `spec-008`, el total es 3 de 7.
- Causa: la misma de la PR #3. Los avisos `message` de Ant Design siguen vivos con un temporizador
  después de que acabe el fichero de pruebas.
- Ninguna de las dos pruebas los cierra:
  - `ReportarAveriaPagina.jsx` usa `message.error`;
  - la PR #3 ya avisaba de que `planes` y `ordenes` podían necesitar el arreglo.
- Arreglo: el mismo que en `modulos/activos`, `afterEach(cerrarMensajes)` con esperas al estado
  final. Para spec-006 lo hace Francisco; para spec-002, Izan. Mejor en una rama corta con PR.
  También se podría mover `cerrarMensajes` a un sitio común, pero eso es un cambio de base común
  y hay que acordarlo.

- **Corregido después** en la rama `frontend-pruebas-mensajes`: `cerrarMensajes()` pasa a ser un
  `afterEach` global en `test/setup.js`, de acuerdo con Francisco. Antes, 1 de 9 pasadas con exit 1
  en esa rama; después, 0 de 10. Detalle en `memoria/cambios-base-comun-izan.md` (M1, M2).

**App en :8080** con `docker compose down -v` y `up --build`: `recorrido_integracion.py` da
**19/19** (A 11/11 y B 8/8). En total, 3 ejecuciones con datos limpios: 57/57.

Las 8 specs están en `main`.

## 12. Acuerdos del 2026-11-19

Francisco aceptó las recomendaciones que le pasó Izan sobre los riesgos que seguían abiertos
(§3, §7 y §10). Las secciones anteriores se dejan como estaban, con la situación de su fecha.

| Riesgo | Estado | Decisión | Quién y qué falta |
|---|---|---|---|
| **B1–B5** de spec-007 | **Aceptados** | Ya estaban aplicados en `main` (`7d6dda8`); T034 de spec-007 cerrada y registro actualizado en `memoria/cambios-base-comun-izan.md` | Nada |
| **R3** / B1 | **Cerrado** | El histórico (spec-007) mantiene sus **consultas propias** de solo lectura en `indicadores.historico`. Alternativa descartada: usar `EjecucionService.registroDeOrden`/`consumosDeActivo` de spec-005 (sus reglas no coinciden del todo con las del resumen: filtro de tipo y solo COMPLETADAS, B2). Francisco conserva esos métodos. Se explica en la memoria final como decisión | Nada |
| **R4** / D5 | **Aceptada, pendiente de aplicar** | Añadir `planPorHoras` (boolean) a `OrdenDetalle` o `EjecucionDto`, para que `EjecucionOrdenPagina.jsx` muestre «Lectura del contador» solo en preventivas de planes por horas. Cambio de base común (contratos 03/05) que hay que registrar | Francisco (spec-005) |
| **R6** / E2 | **Parcialmente acordado** | `activoDeBaja` en `OrdenResumen` (para que `/api/mis-ordenes` cumpla B3 de spec-003): en una PR pequeña de Francisco. La unificación de `OrdenResumen`/`OrdenDetalle` con `OrdenesDtos` queda como **deuda técnica**, explicada en la memoria final | Francisco (PR de `activoDeBaja`) |
| **U1** de spec-002 | **Aceptado, pendiente de aplicar** | Método de lectura de usuario por id en `UsuariosService` (base común), para devolver el nombre del usuario en `GET /api/activos/{id}/lecturas` | Izan (T060 de spec-002) |

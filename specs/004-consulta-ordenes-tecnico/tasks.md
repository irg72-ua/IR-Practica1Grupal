---
description: "Tareas de spec-004 — Consulta de órdenes asignadas al técnico (HU-04)"
---

# Tareas: spec-004 — Mis órdenes (HU-04)

**Entrada**: `specs/004-consulta-ordenes-tecnico/` (`spec.md` clarificado, `plan.md`,
`quickstart.md`) + base común (`contracts/03-ordenes.md`, `contracts/00-convenciones-api.md`,
`data-model.md`, `servicios-entre-modulos.md`).

**Requisitos previos**: `plan.md` y `spec.md`. No hay `data-model.md` ni `contracts/` propios:
esta spec no crea entidades ni cambia contratos (principio VIII); los DTO salen de
`contracts/03-ordenes.md` y el modelo de `data-model.md` §«OrdenTrabajo».

**Responsable**: Francisco Torres. **Revisión**: Izan Ruzafa (PR a `main`, principio VII).

**Pruebas**: sí, obligatorias (constitución, principio V): cada criterio `HU-04-CAm` tiene al
menos una prueba con su id en el nombre, ejecutadas en contenedores (R15). Las pruebas de
integración NO usan los datos de ejemplo (R6): cada una crea sus datos y se revierte.

**Organización**: una sola historia (HU-04) con 3 escenarios; cada escenario es una fase
entregable y verificable por sí sola. Las etiquetas `[US1]`, `[US2]`, `[US3]` corresponden a
los Escenarios 1, 2 y 3 de la spec (no confundir con HU):

| Etiqueta | Escenario | Prioridad |
|---|---|---|
| [US1] | Escenario 1 — Ver mis órdenes ordenadas por prioridad | P1 |
| [US2] | Escenario 2 — Filtrar y ver el detalle | P2 |
| [US3] | Escenario 3 — Privacidad y permisos | P1 |

## Formato: `[ID] [P?] [Escenario] Descripción`

- **[P]**: se puede hacer en paralelo (ficheros distintos, sin dependencias pendientes).
- Rutas: `backend/src/main/java/es/ua/si12/mantenimiento/` se abrevia **`BE/`**;
  `backend/src/test/java/es/ua/si12/mantenimiento/` se abrevia **`BT/`**; `frontend/src/` se
  abrevia **`FE/`**.

## Reglas para quien ejecute las tareas

- Todo comando de compilación o prueba en contenedores (constitución, R15), p. ej.
  `docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest=MisOrdenesTest`.
- Código, comentarios, mensajes y textos de interfaz en español (principio I).
- Campos y formatos de DTO de `contracts/03-ordenes.md`; errores de `contracts/00` §4; la
  marca `retrasada` se calcula, no se persiste (`data-model.md`).
- spec-004 es de solo lectura: no se escribe ninguna entidad ni se llama a endpoints de
  modificación (el botón «Iniciar» solo navega a HU-05).

---

## Fase 1: Preparación

**Propósito**: confirmar el punto de partida antes de tocar código.

- [X] T001 Verificar en la rama `spec-004` que la base común arranca y sus pruebas están en
  verde: `docker compose up --build` y `docker compose --profile test run --rm backend-test`
  (arreglar cualquier rotura previa antes de continuar, sin mezclar cambios ajenos)

---

## Fase 2: Fundamentos (bloqueantes de los 3 escenarios)

**Propósito**: DTOs, consulta del repositorio y esqueletos de servicio/controlador que usan
los tres escenarios.

**⚠️ CRÍTICO**: no empezar ningún escenario hasta completar esta fase.

- [X] T002 [P] Crear `BE/ordenes/web/OrdenResumen.java`: record con los campos exactos de
  `contracts/03-ordenes.md` (`id, tipo, descripcion, prioridad, estado, fechaProgramada,
  duracionEstimadaHoras, retrasada, tecnico{id,nombreCompleto}|null, activo{id, codigo, nombre,
  ubicacion, linea{id,nombre}, planta{id,nombre}}`)
- [X] T003 [P] Crear `BE/ordenes/web/OrdenDetalle.java`: record `OrdenResumen` +
  `{planId, motivoCancelacion, checklist:[{posicion, texto, critico}], repuestosActivo:[RepuestoDto],
  averia:{id, descripcion, gravedad, fechaDeteccion, estado}|null}` (el `RepuestoDto` es
  `{id, codigo, nombre, unidadMedida}` de `contracts/01-activos.md`)
- [X] T004 Ampliar `BE/ordenes/repositorio/OrdenTrabajoRepository.java` con la consulta de la
  lista: órdenes de un técnico en estados dados, con fetch joins a `activo`, `activo.linea`,
  `activo.linea.planta` (y `averia` para el detalle), y `Pageable` con el orden de
  FR-002 (prioridad descendente por `CASE`, `fechaProgramada` ascendente, `id` ascendente como
  desempate)
- [X] T005 Crear `BE/ordenes/servicio/MisOrdenesService.java` con las dependencias del plan
  (`OrdenTrabajoRepository`, `ActivosService`, `Clock`) y las firmas de los métodos de lista y
  detalle (cuerpos aún vacíos o con datos mínimos; la lógica llega en las fases siguientes)
- [X] T006 Crear `BE/ordenes/web/MisOrdenesController.java` con `@PreAuthorize("hasRole('TECNICO')")`
  en sus métodos y delegación en `MisOrdenesService` (endpoints a completar en US1/US2)

**Punto de control**: la compilación sigue en verde (`backend-test`) y `ArquitecturaModularTest`
no se rompe (clases nuevas dentro de `ordenes`).

---

## Fase 3: Escenario 1 — Ver mis órdenes ordenadas por prioridad (P1) 🎯 MVP

**Objetivo**: el técnico ve su lista de trabajo ordenada con la ubicación del activo y la marca
de retrasada.

**Prueba independiente**: con órdenes de prioridades y fechas distintas asignadas a un técnico,
comprobar el orden exacto, la ubicación completa y que las cerradas no aparecen (CA1–CA5);
abrir la página en navegador con `tecnico1`.

### Pruebas del Escenario 1 (escribir primero; deben FALLAR)

- [X] T007 [P] [US1] Crear `BT/ordenes/MisOrdenesTest.java` (extiende `PruebaIntegracion`) y
  prueba **HU-04-CA1**: técnico con órdenes BAJA, CRITICA y ALTA → `GET /api/mis-ordenes`
  devuelve CRITICA, ALTA, BAJA
- [X] T008 [P] [US1] Prueba **HU-04-CA2**: dos ALTA, fechas día 10 y día 5 → primero la del día 5
- [X] T009 [P] [US1] Prueba **HU-04-CA3**: cada fila incluye `activo` con planta, línea, código,
  nombre y `ubicacion`
- [X] T010 [P] [US1] Prueba **HU-04-CA4**: órdenes COMPLETADA y CANCELADA del técnico no
  aparecen en la lista
- [X] T011 [P] [US1] Prueba **HU-04-CA5**: orden con `fechaProgramada` anterior a hoy y abierta
  → `retrasada: true` (la fecha «hoy» sale del bean `Clock`, testeable)

### Implementación del Escenario 1

- [X] T012 [US1] Implementar en `BE/ordenes/servicio/MisOrdenesService.java` la consulta de la
  lista: solo órdenes del técnico autenticado en PENDIENTE/EN_CURSO, con el orden de FR-002 y
  el cálculo de `retrasada` (`fechaProgramada < hoy` con `Clock`), mapeando a `OrdenResumen`
- [X] T013 [US1] Completar en `BE/ordenes/web/MisOrdenesController.java` el endpoint
  `GET /api/mis-ordenes?filtro=TODAS&pagina=&tamano=` (por ahora solo `TODAS`; devuelve
  `PaginaDto<OrdenResumen>`; 400 si `filtro` no es de la lista cerrada)
- [X] T014 [P] [US1] Crear `FE/api/mis-ordenes.js` con `getMisOrdenes({ filtro, pagina, tamano })`
  sobre el cliente `FE/api/cliente.js`
- [X] T015 [US1] Crear `FE/modulos/mis-ordenes/MisOrdenesPagina.jsx`: tabla con las columnas de
  FR-003 (tipo, descripción, prioridad, estado, fecha, duración, ubicación completa), insignia
  «Retrasada» (FR-004), paginación de servidor (`?pagina=&tamano=`, `contracts/00` §3) y fila
  clicable hacia el detalle
- [X] T016 [P] [US1] Crear `FE/modulos/mis-ordenes/MisOrdenesPagina.test.jsx` (Vitest +
  Testing Library, mock del cliente): renderiza las filas con las columnas, muestra la insignia
  «Retrasada» y pide la página 1 al paginar
- [X] T017 [US1] En `FE/App.jsx`, sustituir la ruta `/mis-ordenes` de `PaginaPendiente` por
  `MisOrdenesPagina` (manteniendo `RutaProtegida` con `roles={['TECNICO']}`)

**Punto de control**: con `tecnico1`, la lista se ve ordenada en navegador; `MisOrdenesTest`
T007–T011 en verde; prueba de componente en verde.

---

## Fase 4: Escenario 2 — Filtrar y ver el detalle (P2)

**Objetivo**: filtros Hoy/Esta semana y vista de detalle con checklist, repuestos, avería y el
botón «Iniciar» que navega a HU-05.

**Prueba independiente**: aplicar el filtro «hoy», abrir el detalle de una preventiva y de una
correctiva.

### Pruebas del Escenario 2 (escribir primero; deben FALLAR)

- [X] T018 [P] [US2] Prueba **HU-04-CA6** en `BT/ordenes/MisOrdenesTest.java`: con `Clock`
  fijado, «Hoy» incluye las de hoy + retrasadas de cualquier semana; «Esta semana»
  (lunes–domingo) excluye una retrasada de la semana anterior
- [X] T019 [P] [US2] Prueba **HU-04-CA7**: detalle de una preventiva con checklist copiado,
  repuestos del activo y `averia: null`; detalle de una correctiva con `checklist: []` y los
  datos de la avería. Prueba **HU-04-CA4** (detalle): `GET /api/mis-ordenes/{id}` de una orden
  COMPLETADA o CANCELADA del propio técnico → 404
- [X] T020 [P] [US2] Prueba **HU-04-CA8**: técnico sin órdenes abiertas → lista con
  `contenido: []` y `totalElementos: 0` (el mensaje lo muestra el frontend)

### Implementación del Escenario 2

- [X] T021 [US2] Implementar en `MisOrdenesService` los filtros `HOY` (fecha de hoy +
  retrasadas) y `SEMANA` (lunes–domingo de la semana en curso con `Clock`; sin retrasadas
  anteriores) y el método de detalle: orden PENDIENTE/EN_CURSO del técnico → `OrdenDetalle`
  (checklist de la orden, repuestos vía `ActivosService.repuestosDe`, avería si CORRECTIVA);
  de otro técnico → `AccesoDenegadoException` (403); cerrada o inexistente →
  `NoEncontradoException` (404)
- [X] T022 [US2] Completar en `MisOrdenesController.java` `GET /api/mis-ordenes/{id}` con
  `@PreAuthorize("hasRole('TECNICO')")`
- [X] T023 [P] [US2] Crear `FE/api/mis-ordenes.js` → `getMisOrden(id)` (añadir al fichero de T014)
- [X] T024 [US2] Crear `FE/modulos/mis-ordenes/MisOrdenDetalle.jsx`: descripción de la orden,
  ubicación, checklist (si `checklist.length === 0` mostrar «Esta orden correctiva no tiene
  checklist» y debajo el bloque de la avería), repuestos vinculados y botón «Iniciar» (si
  PENDIENTE) que navega a `/ejecucion/ordenes/{id}` (HU-05; si esa ruta aún no existe, la
  muestra el 404 estándar de React Router); ante un 404 del backend, mostrar aviso «orden
  cerrada»
- [X] T025 [P] [US2] Crear `FE/modulos/mis-ordenes/MisOrdenDetalle.test.jsx`: detalle de
  preventiva con checklist, correctiva con mensaje + avería, botón «Iniciar» solo en PENDIENTE
- [X] T026 [US2] Completar `MisOrdenesPagina.jsx`: `Segmented` (o equivalente) con Todas / Hoy
  / Esta semana que recarga la lista con el `filtro`, y estado vacío con `Result` de Ant Design
  cuando `totalElementos === 0` («No tiene trabajo asignado»)
- [X] T027 [US2] Ampliar `MisOrdenesPagina.test.jsx`: cambiar de filtro y comprobar la llamada
  con `filtro=HOY`; estado vacío muestra el mensaje
- [X] T028 [US2] En `FE/App.jsx`, añadir la ruta `/mis-ordenes/:id` → `MisOrdenDetalle`
  (con `RutaProtegida` `roles={['TECNICO']}`)

**Punto de control**: filtros y detalle funcionando en navegador con `tecnico1` (usar órdenes
preventivas y correctivas de los datos de ejemplo); pruebas T018–T020, T025, T027 en verde.

---

## Fase 5: Escenario 3 — Privacidad y permisos (P1)

**Objetivo**: un técnico no ve órdenes de otro; los demás roles no entran en «mis órdenes».

### Pruebas del Escenario 3 (escribir primero; deben FALLAR)

- [X] T029 [P] [US3] Prueba **HU-04-CA9** en `BT/ordenes/MisOrdenesTest.java`: sesión de
  técnico A → lista no contiene órdenes de técnico B; `GET /api/mis-ordenes/{id}` de una orden
  de B → 403 con cuerpo `ApiError` (`ACCESO_DENEGADO`)
- [X] T030 [P] [US3] Prueba **HU-04-CA10** en `BT/ordenes/MisOrdenesTest.java` (o en la clase
  de seguridad existente): sin sesión → 401; con sesión `planificador` y `admin` → 403 en
  `GET /api/mis-ordenes` y `GET /api/mis-ordenes/{id}`

### Implementación del Escenario 3

- [X] T031 [US3] Revisar que ambos endpoints tienen `@PreAuthorize("hasRole('TECNICO')")` y
  que la propiedad se comprueba en el servicio (403) — si T006/T021 ya lo cubren, solo verificar
  con las pruebas T029/T030; corregir lo que falte en `MisOrdenesController.java` /
  `MisOrdenesService.java`
- [X] T032 [P] [US3] Comprobar en `FE/modulos/mis-ordenes/` que ninguna llamada expone datos
  de otro técnico y que el menú solo muestra «Mis órdenes» a TECNICO (ya en `menu.js`; prueba
  de componente existente en `Layout.test.jsx`, no duplicar)

**Punto de control**: T029 y T030 en verde; ninguna llamada del frontend sale de su técnico.

---

## Fase 6: Cierre y validación

- [X] T033 Ejecutar en contenedores el backend completo
  (`docker compose --profile test run --rm backend-test`) y el frontend
  (`… frontend-test`); todo en verde, incluidas las pruebas previas de la base común
- [X] T034 Recorrer `specs/004-consulta-ordenes-tecnico/quickstart.md` §3 (V1–V11) en el
  navegador con los usuarios de prueba y anotar cualquier desviación en la propia guía o en la
  spec (si cambia la spec, se refleja antes que en el código)
- [X] T035 (PR #4, fusionada el 2026-11-12) Marcar el estado real de todas las tareas de este fichero, actualizar el `Estado`
  de `spec.md` a «Implementado» y abrir PR de `spec-004` → `main` describiendo la trazabilidad
  criterio → tarea → prueba; espera la revisión de Izan (principio VII)

---

## Dependencias y orden de ejecución

### Dependencias de fase

- **Fase 1 (Preparación)**: sin dependencias.
- **Fase 2 (Fundamentos)**: depende de la 1; **bloquea las tres fases de escenario**.
- **Fase 3 (US1)**: depende de la 2.
- **Fase 4 (US2)**: depende de la 2; usa los DTOs y endpoint de lista de la 3 (misma página),
  pero su lógica de servicio es independiente: puede implementarse en paralelo con la 3 si hay
  dos personas; en solitario, secuencial US1 → US2.
- **Fase 5 (US3)**: depende de la 2 (endpoints); sus pruebas cubren código ya escrito en 3 y 4.
- **Fase 6 (Cierre)**: depende de las fases de escenario elegidas (mínimo US1 + US3 para el
  MVP de la historia; para cerrar la historia, las tres).

### Dentro de cada escenario

1. Pruebas del escenario (deben fallar).
2. Backend: servicio → controlador.
3. Frontend: api → página(s) → rutas → pruebas de componente.
4. Punto de control en verde antes de pasar al siguiente escenario.

### Oportunidades de paralelismo

- T002 y T003 (dos DTOs) en paralelo.
- T007–T011 (5 pruebas del Escenario 1) en paralelo.
- T018–T020 (3 pruebas del Escenario 2) y T023 en paralelo.
- T029 y T030 en paralelo.
- Backend (T012–T013, T021–T022) y frontend (T014–T017, T024–T027) de un escenario, en paralelo
  si trabajan dos personas en ficheros distintos.

## Estrategia de implementación

### MVP (Escenario 1 completo + permisos)

1. Fase 1 y 2.
2. Fase 3 (US1): lista ordenada, retrasada, ubicación.
3. Fase 5 (US3): pruebas de 401/403 (casi gratis: la seguridad ya está en el controlador).
4. **PARAR Y VALIDAR**: con `tecnico1` en navegador + `MisOrdenesTest` en verde.
5. Demo posible: el técnico ya sabe qué hacer primero y dónde.

### Entrega incremental

6. Fase 4 (US2): filtros + detalle + botón «Iniciar» → validar de nuevo.
7. Fase 6: batería completa, quickstart y PR.

## Notas

- Las transiciones de estado de las órdenes (iniciar, completar) son de HU-05: aquí no se
  implementan ni se prueban más allá de la navegación.
- Si `ActivosService.repuestosDe` aún no está implementado (spec-001 en paralelo), las pruebas
  del detalle usan Mockito para ese servicio (dependencia D4 del plan común) hasta que 001
  entre en `main`.
- Ninguna tarea toca ficheros de spec-003 (`OrdenesService` y su controlador) ni de otros
  módulos, salvo la ampliación del repositorio común `OrdenTrabajoRepository` (clase propia
  del módulo `ordenes`).

## Desviaciones y decisiones de implementación (2026-10-23)

- **Orden de pruebas/código**: al ejecutar en solitario se implementó el backend antes de
  escribir las pruebas, por lo que la regla «escribir primero, deben fallar» no se siguió al
  pie de la letra (T007–T011, T018–T020, T029–T030). Las 13 pruebas del backend y las 11 del
  frontend se ejecutaron en verde contra el código ya escrito, ajustando datos de prueba a los
  CHECK constraints de `V1__esquema_base.sql` (todo orden preventiva exige `plan_id` y `fecha_inicio`;
  las canceladas exigen `motivo_cancelacion` y `fecha_cancelacion`).
- **Consulta con fechas centinela**: `buscarAbiertasDeTecnico` acota siempre
  `fecha_programada BETWEEN :desde AND :hasta` con centinelas (1900-01-01 / 3000-01-01) en lugar
  de `(:desde IS NULL OR …)`: PostgreSQL no infiere el tipo de un parámetro nulo en `? IS NULL`
  y fallaba con «could not determine data type of parameter».
- **Reloj fijo en pruebas**: `MisOrdenesTest` define un `Clock` primario de prueba
  (martes 2026-03-10, semana lunes 2026-03-09–2026-03-15) para HU-04-CA6.
- **`ActivosService.repuestosDe` se mockea** con `@MockitoBean` en toda la clase de pruebas del
  detalle (sigue lanzando `UnsupportedOperationException` a la espera de spec-001). Además,
  `MisOrdenesService.detalle` tolera esa excepción y sirve `repuestosActivo: []` (prueba
  HU-04-D4): sin esto, el endpoint devolvía 500 en la pila real mientras 001 no esté en `main`;
  al entrar 001, los repuestos se rellenan sin tocar esta spec.
- **Base común (sin cambiar contratos)**: se añadió un stub de `ResizeObserver` en
  `FE/test/setup.js` (jsdom no lo implementa y AntD Table lo usa) — el mismo patrón que el stub
  de `matchMedia` ya existente.

---

## Fase 7: Convergencia

Añadida por `/speckit-converge` el 2026-11-12, tras fusionar `main` (spec-001 y spec-002) en la
rama y recorrer el quickstart V1–V11 en el navegador (registro en
`memoria/04-converge-spec-004.md`). Responsable: **Francisco Torres**. Revisión: **Izan Ruzafa**.

- [X] T036 Retirar el parche provisional de la dependencia D4: quitar el `try/catch` de
  `UnsupportedOperationException` en `MisOrdenesService.repuestosDelActivo`, el `@MockitoBean`
  de `ActivosService` y la prueba `hu04_d4_detalleResisteRepuestosDePendiente` de
  `MisOrdenesTest`; `hu04_ca7_detallePreventiva` vincula el repuesto al activo real. Origen:
  plan común D4 y Notas de este fichero (unrequested: ya no hace falta desde que spec-001 está
  en `main`)
- [X] T037 Mostrar el mensaje del servidor en los errores de `MisOrdenDetalle.jsx` y
  `MisOrdenesPagina.jsx` (leían `error.mensaje`, que `ErrorApi` no tiene; el texto está en
  `error.message`) y añadir las pruebas de componente `HU-04-CA9` (detalle de orden ajena) y
  `HU-04-CA10` (lista rechazada con 403). Origen: HU-04-CA9 y quickstart V8 (contradicts: la
  alerta salía vacía)

---

## Fase 8: Convergencia

Añadida por `/speckit-converge` el 2026-11-19 sobre `main` (registro en
`memoria/04-converge-spec-004.md`, segunda iteración). Responsable: **Francisco Torres**.
Revisión: **Izan Ruzafa**.

- [X] T038 Añadir `activoDeBaja` (calculado: `activo.estado == DE_BAJA`) a `OrdenResumen` y, por
  tanto, a `OrdenDetalle` de `/api/mis-ordenes`, y mostrar la marca «Activo de baja» en la lista y
  en el detalle, con pruebas. Origen: `contracts/03-ordenes.md` (`OrdenResumen` con
  `activoDeBaja`, B3 de spec-003 aceptado el 2026-11-12) y riesgo R6 de
  `memoria/integracion-main.md` (missing)
- [X] T039 Quitar el `setState` llamado desde un efecto en `FE/modulos/mis-ordenes/MisOrdenesPagina.jsx`
  (aviso `react(set-state-in-effect)` de `oxlint`) sin cambiar el comportamiento. Origen:
  constitución, puertas de calidad (partial)


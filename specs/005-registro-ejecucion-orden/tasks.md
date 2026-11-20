---
description: "Tareas de spec-005 — Registro de la ejecución de una orden de trabajo (HU-05)"
---

# Tareas: spec-005 — Ejecución de órdenes (HU-05)

**Entrada**: `specs/005-registro-ejecucion-orden/` (`spec.md` clarificado, `plan.md`,
`quickstart.md`) + base común (`contracts/05-ejecucion.md`, `contracts/00-convenciones-api.md`,
`data-model.md` §«ejecucion», `servicios-entre-modulos.md`).

**Requisitos previos**: `plan.md` y `spec.md`. No hay `data-model.md` ni `contracts/` propios:
esta spec no crea entidades (existen desde la Fase 0) ni cambia contratos (principio VIII).

**Responsable**: Francisco Torres. **Revisión**: Izan Ruzafa (PR a `main`, principio VII).

**Pruebas**: sí, obligatorias (constitución, principio V): cada criterio `HU-05-CAm` tiene al
menos una prueba con su id en el nombre, ejecutadas en contenedores (R15). Las pruebas de
integración NO usan los datos de ejemplo (R6): cada una crea sus datos y se revierte.

**Dependencias con otras specs** (vigiladas en el plan): `OrdenesService.marcarEnCurso` /
`marcarCompletada` (spec-003), `PlanesService.registrarEjecucion` y
`LecturasContadorService.registrar` (spec-002), `AveriasService.resolverPorOrden` (spec-006),
`ActivosService.repuestoVinculado` (spec-001). Mientras no estén en `main`, las pruebas las
sustituyen con `@MockitoBean` (mismo patrón que spec-004 con `repuestosDe`) y el servicio
tolera sus `UnsupportedOperationException` solo en los efectos secundarios (plan y lectura).

## Formato: `[ID] [P?] [Escenario] Descripción`

- **[P]**: se puede hacer en paralelo (ficheros distintos, sin dependencias pendientes).
- Rutas: `backend/src/main/java/es/ua/si12/mantenimiento/` se abrevia **`BE/`**;
  `backend/src/test/java/es/ua/si12/mantenimiento/` se abrevia **`BT/`**; `frontend/src/` se
  abrevia **`FE/`**.

## Reglas para quien ejecute las tareas

- Todo comando de compilación o prueba en contenedores (constitución, R15), p. ej.
  `docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest=EjecucionTest`.
- Orden: pruebas del escenario (deben fallar) → backend → frontend → punto de control.
- Id del criterio (`HU-05-CAm`) en el nombre de cada prueba (R6).

---

## Fase 1: Preparación

- [X] T001 Confirmar en `main` la existencia de `BE/ejecucion/` (módulo, `EjecucionService`
  con firmas de Fase 0 y entidades `RegistroEjecucion`/`ConsumoRepuesto` en V1) y de las
  rutas del menú; crear la rama `spec-005`

## Fase 2: Fundamentos del módulo `ejecucion`

**Prueba independiente**: la compilación y `ArquitecturaModularTest` siguen en verde tras
añadir repositorios y DTO del módulo.

- [X] T002 [P] Crear `BE/ejecucion/repositorio/RegistroEjecucionRepository.java` (1:1 por
  orden) y `BE/ejecucion/repositorio/ConsumoRepuestoRepository.java`
- [X] T003 [P] Crear `BE/ejecucion/web/EjecucionDto.java` y `BE/ejecucion/web/ConsumoDto.java`
  (records, formas exactas de `contracts/05`)
- [X] T004 [P] Pruebas de seguridad de la clase (patrón `HU-05-CA12`/`CA13` parciales):
  sin sesión → 401 y rol no TECNICO → 403 en `GET /api/ejecuciones/{ordenId}` (en
  `BT/ejecucion/EjecucionTest.java`)

## Fase 3: Escenario 1 — Iniciar, checklist y cierre (P1)

**Prueba independiente**: iniciar una orden con 3 puntos de checklist, marcarlos todos,
indicar 90 minutos y cerrarla.

### Pruebas del Escenario 1 (escribir primero; deben FALLAR)

- [X] T005 [P] Prueba **HU-05-CA1**: `POST .../inicio` → 201, orden EN_CURSO, `inicio` = ahora
  (Clock fijo)
- [X] T006 [P] Prueba **HU-05-CA2**: marcar todos los puntos y cerrar con 90 minutos →
  COMPLETADA con `fin`, `minutosEmpleados` y resultados por punto
- [X] T007 [P] Prueba **HU-05-CA3**: cierre con un punto crítico sin «hecho» → 400 con las
  posiciones en `campos`
- [X] T008 [P] Prueba **HU-05-CA4**: `NO_APLICA` sin observación y `NO_APLICA` en punto
  crítico → 400 en ambos casos
- [X] T009 [P] Prueba **HU-05-CA5**: cierre con minutos 0 y negativos → 400; más del triple
  del estimado sin `confirmarExceso` → 400 `CONFIRMACION_REQUERIDA`; con `confirmarExceso`
  → 200
- [X] T010 Prueba **HU-05-CA13/CA14**: iniciar una orden no PENDIENTE → 409; cerrar una
  PENDIENTE → 409 «iníciela antes»; operar sobre una COMPLETADA → 409
- [X] T011 [P] Prueba **HU-05-CA12**: sesión de otro técnico → 403 en inicio, puntos y cierre

### Implementación del Escenario 1

- [X] T012 Implementar en `BE/ejecucion/servicio/EjecucionService.java` `inicio`: crea
  `RegistroEjecucion` (inicio = `Clock`, `tecnicoNombre` copiado) y llama a
  `OrdenesService.marcarEnCurso`
- [X] T013 Implementar puntos de checklist (`PUT`/`DELETE .../puntos/{posicion}`) con las
  validaciones de `NO_APLICA` (HU-05-CA4) y estado EN_CURSO
- [X] T014 Implementar el cierre transaccional (validaciones CA2/CA3/CA5/CA14, exceso de
  tiempo, `marcarCompletada`) sin los efectos sobre plan/avería (siguiente punto de control)
- [X] T015 Crear `BE/ejecucion/web/EjecucionController.java` con las 7 rutas de
  `contracts/05`, `@PreAuthorize("hasRole('TECNICO')")` de clase y mapeo de errores
  (400/403/404/409)

**Punto de control**: con `tecnico1`, iniciar y cerrar una orden funciona en navegador;
`EjecucionTest` del Escenario 1 en verde.

---

## Fase 4: Escenario 1 (cont.) — Repuestos utilizados (P1)

- [X] T016 [P] Prueba **HU-05-CA6**: consumo registrado con repuesto, cantidad y unidad
- [X] T017 [P] Prueba **HU-05-CA7**: cantidad 0, negativa y no numérica → 400
- [X] T018 [P] Prueba **HU-05-CA8**: repuesto no vinculado al activo → 400
- [X] T019 [P] Prueba **HU-05-CA9**: `DELETE .../consumos/{id}` elimina el consumo (404 si no
  existe)
- [X] T020 Implementar consumos en `EjecucionService` (`POST`/`DELETE`) validando
  `ActivosService.repuestoVinculado` (mock en pruebas hasta spec-001)

**Punto de control**: consumos funcionales; pruebas CA6–CA9 en verde.

---

## Fase 5: Escenario 2 — Efectos del cierre (P2)

- [X] T021 [P] Prueba **HU-05-CA10**: al cerrar una preventiva, `PlanesService.
  registrarEjecucion` se llama con la fecha de fin y las horas del activo; con `lecturaHoras`,
  también `LecturasContadorService.registrar` (ambos mockeados hasta spec-002)
- [X] T022 [P] Prueba **HU-05-CA11**: al cerrar una correctiva, `AveriasService.
  resolverPorOrden(ordenId, fin)` recibe la hora de fin (mock hasta spec-006)
- [X] T023 Completar en `EjecucionService.cerrar` los efectos del cierre (preventiva → plan +
  lectura opcional; correctiva → avería) con tolerancia documentada a los stubs pendientes

## Fase 6: Frontend (Escenarios 1 y 2)

- [X] T024 [P] Crear `FE/api/ejecucion.js` (`getEjecucion`, `iniciarEjecucion`,
  `marcarPunto`, `desmarcarPunto`, `addConsumo`, `removeConsumo`, `cerrarEjecucion`) sobre
  `FE/api/cliente.js`
- [X] T025 Crear `FE/modulos/ejecucion/EjecucionOrdenPagina.jsx`: cabecera, checklist con
  HECHO / NO_APLICA (modal de observación), consumos (selector de repuestos del activo,
  quitar), y cierre (minutos, observaciones, lectura de horas si plan HORAS, confirmación si
  > 3× estimado)
- [X] T026 [P] Crear `FE/modulos/ejecucion/EjecucionOrdenPagina.test.jsx` (Vitest + Testing
  Library, mock del cliente): iniciar, marcar punto, añadir/quitar consumo y cerrar con
  errores 400/409 visibles
- [X] T027 En `FE/App.jsx`, añadir la ruta `/ejecucion/ordenes/:id` →
  `EjecucionOrdenPagina` (con `RutaProtegida` `roles={['TECNICO']}`)

**Punto de control**: recorrido V1–V6 del quickstart en verde; pruebas de componente en verde.

---

## Fase 7: Cierre y validación

- [X] T028 Comprobar que ninguna operación modifica órdenes cerradas ni permite ejecutar
  órdenes ajenas (CA12/CA13) y que `UsoRepuestoVerificador.tieneConsumos` sigue coherente
  (el módulo `ejecucion` implementa el verificador de la interfaz de `activos`)
- [X] T029 Ejecutar en contenedores el backend completo y el frontend; todo en verde
- [X] T030 (desbloqueada el 2026-11-12 al entrar spec-003; V1–V10 correctos, V11 pasa a T037) Recorrer `specs/005-registro-ejecucion-orden/quickstart.md` §3 (V1–V11) en el
  navegador y anotar desviaciones en la guía o la spec
- [X] T031 (PR #5, fusionada por Izan el 2026-11-12) Marcar el estado real de todas las tareas de este fichero, actualizar el `Estado`
  de `spec.md` a «Implementado» y abrir PR de `spec-005` → `main` describiendo la
  trazabilidad criterio → tarea → prueba; espera la revisión de Izan (principio VII)

---

## Dependencias y orden de ejecución

### Dependencias de fase

- **Fase 1**: sin dependencias.
- **Fase 2**: depende de la 1; bloquea las siguientes.
- **Fase 3**: depende de la 2.
- **Fase 4**: depende de la 3 (consumos requieren registro creado).
- **Fase 5**: depende de la 3 (efectos del cierre).
- **Fase 6**: depende de la 3 y 4 (consume los endpoints); en paralelo con la 5.
- **Fase 7**: depende de las fases 3–6.

### Dentro de cada fase

1. Pruebas del escenario (deben fallar).
2. Backend: servicio → controlador.
3. Frontend: api → página → rutas → pruebas de componente.
4. Punto de control en verde antes de pasar.

### Oportunidades de paralelismo

- T002–T004 en paralelo; T005–T009 y T011 en paralelo; T016–T019 en paralelo; T021–T022 en
  paralelo; T024 y T026 en paralelo.
- Backend (T012–T015) y frontend (T024–T027) en paralelo si trabajan dos personas.

## Estrategia de implementación

### MVP (Escenario 1 completo)

1. Fases 1–3: iniciar, checklist, cierre atómico + repuestos (fase 4).
2. **PARAR Y VALIDAR**: con `tecnico1` cerrando OT-a en navegador + `EjecucionTest` en verde.
3. Efectos del cierre (fase 5) y frontend completo (fase 6).
4. Fase 7: batería completa, quickstart y PR.

## Notas

- Las transiciones de orden se hacen **solo** vía `OrdenesService` (principio II); esta spec
  no pone el estado de la orden directamente.
- El aviso de averías crítica (HU-06) y los indicadores (HU-08) leen el resultado del cierre
  (avería RESUELTA, `RegistroEjecucion`) sin tocar esta spec.
- Si `UsoRepuestoVerificador` de `activos` aún devuelve `true` fijo (Fase 0), no hay nada que
  hacer aquí: la interfaz vive en `activos` y se implementa cuando 001 lo permita.

## Desviaciones y decisiones de implementación (2026-11-12)

Implementación con `/speckit-implement` (Francisco Torres, con Claude Code). Registro en
`memoria/04-implement-spec-005.md`.

- **D1 · Orden pruebas/código**: como en spec-004, el servicio se escribió antes que
  `EjecucionTest`; la regla «escribir primero, deben fallar» no se siguió al pie de la letra.
  Las 26 pruebas del backend y las 14 del frontend se ejecutaron en verde contra el código ya
  escrito.
- **D2 · Dependencias reales y simulacros** (plan, decisión 8): spec-001 y spec-002 ya están
  en `main`, así que `ActivosService`, `PlanesService` y `LecturasContadorService` son
  **reales** en las pruebas y el servicio **no tolera** ninguna `UnsupportedOperationException`.
  Solo se simulan con `@MockitoBean`: `OrdenesService` (spec-003, Izan), con un doble que
  cumple su contrato (409 si el estado no permite la transición), y `AveriasService` (spec-006).
- **D3 · BLOQUEO en la pila real**: `OrdenesService.obtener/marcarEnCurso/marcarCompletada`
  siguen siendo stubs de Fase 0, así que **todas** las rutas `/api/ejecuciones/**` dan 500
  («Pendiente de spec-003») en `docker compose up` (comprobado en navegador el 2026-11-12).
  T030 queda bloqueada hasta que spec-003 entre en `main`; entonces se retira el doble de
  `OrdenesService` de `EjecucionTest` y se recorre el quickstart. El cierre de correctivas
  necesita además `AveriasService.resolverPorOrden` (spec-006).
- **D4 · Repuesto vinculado**: se valida con `ActivosService.repuestosDe(activoId)` (equivale
  a `repuestoVinculado` y además devuelve la entidad `Repuesto` sin usar `RepuestoRepository`
  de otro módulo, principio II).
- **D5 · Lectura de horas en el formulario** (clarify Q1): el técnico no puede consultar
  `/api/planes` y ni `OrdenDetalle` (contrato 03) ni `EjecucionDto` (contrato 05) traen la
  periodicidad del plan. El campo se muestra en **todas las preventivas** con el aviso «solo
  para planes por horas», y el backend responde 400 (`campos.lecturaHoras`) si la orden no
  viene de un plan por horas. **Propuesta de base común para Izan**: añadir
  `planPorHoras: boolean` (o `tipoPeriodicidad`) a `OrdenDetalle` o a `EjecucionDto`.
- **D6 · Formato de `campos` en el cierre** (HU-05-CA3): una clave `puntos[N]` por punto
  pendiente, con «Punto crítico sin hacer: …» o «Punto sin marcar: …».
- **D7 · Exceso de tiempo** (clarify Q3): se pide confirmación solo si los minutos superan
  **estrictamente** 3 × la duración estimada (con 2 h, 360 min se aceptan y 361 no).
- **D8 · Servicios públicos del módulo**: además de las 7 rutas se implementan
  `EjecucionService.registroDeOrden` y `consumosDeActivo` (los usará spec-007) y el
  `UsoRepuestoVerificador` real (T028): un repuesto con consumos ya no se puede borrar y uno
  sin consumos sí (antes devolvía siempre `true`).
- **D9 · Rama apilada**: `spec-004` se fusionó en `spec-005` porque la página usa
  `GET /api/mis-ordenes/{id}` (plan, decisión 7). La PR de spec-005 solo mostrará sus cambios
  cuando la de spec-004 esté aprobada.

---

## Fase 8: Convergencia

Añadida por `/speckit-converge` el 2026-11-12, al entrar spec-003 en `main` (PR #2) y quedar
desbloqueada la T030 (registro en `memoria/04-converge-spec-005.md`). Responsable:
**Francisco Torres**. Revisión: **Izan Ruzafa**.

- [X] T032 Retirar de `BT/ejecucion/EjecucionTest.java` el doble de `OrdenesService` y su
  `@MockitoBean`: las transiciones se comprueban con el servicio real de spec-003 (aviso E4 de
  Izan). Origen: plan, decisión 8, y `tasks.md` D2 (unrequested: el simulacro ya sobra)
- [X] T033 En `EjecucionService.iniciar`, llamar a `OrdenesService.marcarEnCurso` **antes** de
  crear el `RegistroEjecucion` y probar que una orden de un activo `DE_BAJA` no se inicia
  (409, sin registro). Origen: base común B4 de spec-003 (`marcarEnCurso` da 409 si el activo
  está de baja) y HU-05-CA13 (missing)
- [X] T034 Mostrar `inicio` y `fin` con el formato `DD/MM/YYYY HH:mm` de la aplicación (en la
  pila real salían con nanosegundos: «2026-11-12T23:14:25.579026658»). Origen: quickstart V1 y
  V6 (partial)
- [X] T035 (hecha el 2026-11-12 con spec-006, ver su quickstart V12) Recorrer V11 (cierre de una correctiva → avería RESUELTA y activo OPERATIVO) cuando
  spec-006 implemente `AveriasService.resolverPorOrden`; entonces, retirar también su
  `@MockitoBean` de `EjecucionTest`. Origen: HU-05-CA11 y quickstart V11 (partial). Hoy da 500
  «Pendiente de spec-006» y la transacción se deshace

---

## Fase 9: Convergencia

Añadida por `/speckit-converge` el 2026-11-19 (segunda iteración, registro en
`memoria/04-converge-spec-005.md`). Responsable: **Francisco Torres**. Revisión: **Izan Ruzafa**.

- [X] T036 Añadir `planPorHoras` a `EjecucionDto` (contrato 05) y mostrar «Lectura del contador»
  solo cuando es `true`, con pruebas. Origen: clarify Q1 («el campo se muestra solo cuando el plan
  de origen es HORAS»), desviación D5 y acuerdo R4 del 2026-11-19 (partial)

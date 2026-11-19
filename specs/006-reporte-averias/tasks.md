---
description: "Tareas de spec-006 — Reporte de averías (HU-06)"
---

# Tareas: spec-006 — Reporte de averías (HU-06)

**Entrada**: `specs/006-reporte-averias/` (`spec.md` clarificado, `plan.md` revisado el
2026-11-12, `quickstart.md`) + base común (`contracts/06-averias.md`,
`contracts/00-convenciones-api.md`, `data-model.md` §«averias», `servicios-entre-modulos.md`).

**Regeneradas el 2026-11-12** a partir del segundo analyze
(`memoria/03-analyze-spec-006-v2.md`, hallazgos C1–C4, I1, G1–G4, U1–U4, O1). La versión
anterior (T001–T026, con la numeración de CA desplazada) queda en el historial de git
(`01b4363`).

**Responsable**: Francisco Torres. **Revisión**: Izan Ruzafa (PR a `main`).

**Pruebas**: obligatorias por criterio (`HU-06-CAm` en el nombre, numeración de `spec.md`), en
contenedores (R15), sin datos de ejemplo (R6).

**Dependencias con otras specs**: `ActivosService` (spec-001) y `OrdenesService.crearCorrectiva`
(spec-003) ya están en `main`: se usan reales, sin `@MockitoBean`.

## Formato: `[ID] [P?] Descripción`

- **[P]**: paralelizable. Rutas: `BE/` = backend main, `BT/` = backend test, `FE/` = frontend.

---

## Fase 1: Preparación

- [X] T001 Traer `main` a la rama `spec-006` y confirmar `BE/averias/` (entidades `Averia` y
  `Aviso` en V1, stubs de Fase 0 en `AveriasService`)

## Fase 2: Fundamentos

- [X] T002 [P] Consultas en `BE/averias/repositorio/AveriaRepository.java` y
  `AvisoRepository.java` (por usuario, por activo y estado, por periodo y planta, por orden
  correctiva, contador de no leídos)
- [X] T003 [P] DTO en `BE/averias/web/AveriasDtos.java`: `AveriaDto`, `AvisoDto`,
  `ActivoResumen` y la respuesta del reporte con `avisos` (contratos 01 y 06)

## Fase 3: Escenario 1 — Reportar una avería (P1)

- [X] T004 [P] Prueba **HU-06-CA1**: `POST /api/averias` (MEDIA) → 201; avería ABIERTA con
  quien reporta, fecha de detección y gravedad; activo EN_AVERIA
- [X] T005 [P] Prueba **HU-06-CA2**: la avería MEDIA crea una orden correctiva PENDIENTE, sin
  técnico, prioridad MEDIA y vinculada a la avería; y para cada gravedad, prioridad = gravedad
- [X] T006 [P] Prueba **HU-06-CA3**: sin activo, sin descripción (vacía o en blanco) o sin
  gravedad → 400 con el campo en `campos`; no se crea nada
- [X] T007 [P] Prueba **HU-06-CA4**: sin fecha → ahora (`Clock` fijo); fecha pasada → se guarda;
  futura → 400 `campos.fechaDeteccion`
- [X] T008 [P] Prueba **HU-06-CA5**: activo DE_BAJA → 409 y sin avería ni orden
- [X] T009 [P] Prueba de caso límite (clarify Q4): segunda avería sobre un activo EN_AVERIA →
  201, se registra y la respuesta trae `avisos`
- [X] T010 Implementar `reportar` en `BE/averias/servicio/AveriasService.java` (validaciones,
  `exigirNoDeBaja`, `cambiarEstado(EN_AVERIA)`, `crearCorrectiva(averia)` siempre, `Aviso` si
  CRITICA, `avisos`) y `POST /api/averias` en `BE/averias/web/AveriasController.java`
  (`hasAnyRole('TECNICO','PLANIFICADOR')`)

## Fase 4: Escenario 2 — Aviso urgente (P1)

- [X] T011 [P] Prueba **HU-06-CA6**: CRITICA → orden con prioridad CRITICA y un `Aviso` no
  leído (1:1); `GET /api/avisos` lo devuelve con activo, ubicación, descripción, hora y
  `ordenCorrectivaId`
- [X] T012 [P] Prueba **HU-06-CA7**: `GET /api/avisos/no-leidos/total` cuenta los no leídos;
  `GET /api/avisos` los ordena del más reciente al más antiguo y `soloNoLeidos=true` filtra
- [X] T013 [P] Prueba **HU-06-CA8**: `POST /api/avisos/{id}/lectura` marca `leido`, `leidoPor`
  y `fechaLectura`; el total baja; una segunda lectura (de otro planificador) no cambia nada;
  404 si no existe
- [X] T014 [P] Prueba **HU-06-CA9**: BAJA, MEDIA y ALTA no crean aviso (sí orden)
- [X] T015 [P] Prueba **HU-06-CA12**: `/api/avisos/**` sin sesión → 401; TECNICO,
  RESPONSABLE_FIABILIDAD y ADMIN_DATOS_MAESTROS → 403
- [X] T016 Implementar en `AveriasService` la bandeja, el total y la lectura idempotente, y
  `BE/averias/web/AvisosController.java` (`hasRole('PLANIFICADOR')`)

## Fase 5: Escenario 3 — Mis averías y permisos (P2)

- [X] T017 [P] Prueba **HU-06-CA10**: `GET /api/averias/mias` → solo las del usuario actual,
  la más reciente primero, con activo, gravedad, estado y orden correctiva;
  `GET /api/averias/{id}`: técnico ajeno → 403, planificador → 200, inexistente → 404
- [X] T018 [P] Prueba **HU-06-CA11**: RESPONSABLE_FIABILIDAD y ADMIN_DATOS_MAESTROS → 403 en
  `POST /api/averias`; sin sesión → 401
- [X] T019 Implementar `mias` y `obtener` en `AveriasService` y sus rutas en el controlador

## Fase 6: Servicios para otras specs

- [X] T020 [P] Prueba **HU-05-CA11** (servicio de spec-006): `resolverPorOrden` pone la avería
  RESUELTA con `fechaResolucion = fin`; el activo vuelve a OPERATIVO solo si no le quedan
  abiertas; una orden sin avería no cambia nada
- [X] T021 [P] Pruebas de `abiertasDeActivo`, `deActivoEnPeriodo`, `averiasEnPeriodo` (con y
  sin planta) y de `VerificadorUsoActivoAverias` (true con averías, false sin ellas)
- [X] T022 Implementar `resolverPorOrden`, las tres consultas y el verificador; retirar el
  `@MockitoBean` de `AveriasService` en `BT/ejecucion/EjecucionTest.java` (T035 de spec-005)

**Punto de control**: `AveriasTest` y `EjecucionTest` en verde; `ArquitecturaModularTest` en
verde.

## Fase 7: Frontend

- [X] T023 [P] `FE/api/averias.js` (`reportarAveria`, `misAverias`, `activosReportables`) y
  `FE/api/avisos.js` (`listarAvisos`, `totalNoLeidos`, `marcarLeido`) sobre `FE/api/cliente.js`
- [X] T024 `FE/modulos/averias/ReportarAveriaPagina.jsx` (`/averias/nueva`): activos sin los de
  baja (CA5), gravedad, descripción, fecha y hora opcional sin futuras (CA3, CA4); resultado con
  la orden correctiva y los `avisos` (CA1, CA2) + pruebas `HU-06-CA1…CA5`
- [X] T025 `FE/modulos/averias/MisAveriasPagina.jsx` (`/averias/mias`) + prueba `HU-06-CA10`
- [X] T026 `FE/modulos/avisos/AvisosPagina.jsx` (`/avisos`): bandeja, CRITICA en rojo, número de
  no leídos en la cabecera, «Marcar como leído» y enlace a la orden correctiva en «Órdenes y
  carga» (CA6–CA8) + pruebas, también con 403 visible (CA12)
- [X] T027 Registrar las 3 rutas de 006 en `FE/componentes/PaginaDeOpcion.jsx` (una línea por ruta,
  mecanismo común de registro de páginas)

## Fase 8: Cierre y validación

- [X] T028 Baterías completas en contenedores (backend, frontend, `vite build`, `oxlint`)
- [X] T029 Recorrer `quickstart.md` §3 en el navegador y, con spec-005, su V11 (T035 de
  spec-005)
- [X] T030 (PR #8, fusionada el 2026-11-13) Marcar el estado real de las tareas, actualizar `spec.md` y abrir la PR
  `spec-006` → `main` con la trazabilidad criterio → tarea → prueba (principio VII)

---

## Dependencias y orden

- Fase 1 → Fase 2 → Fases 3–6 (la 4 y la 5 reutilizan el reporte de la 3) → Fase 7 → Fase 8.
- Dentro de cada fase: pruebas → servicio → controlador.
- Paralelizable: T002–T003; las pruebas de cada fase; T023 con el backend.

## Notas

- Un aviso por avería crítica (1:1, `data-model.md` §«Aviso»); sin correos ni SMS.
- La avería solo se resuelve al cerrar su orden correctiva (spec-005); si la orden se cancela,
  sigue ABIERTA.
- spec-008 usará `averiasEnPeriodo`/`abiertasDeActivo` sin tocar esta spec.

## Desviaciones y decisiones de implementación (2026-11-12)

Implementación con `/speckit-implement` (Francisco Torres, con Claude Code). Registro en
`memoria/04-implement-spec-006.md`.

- **D1 · Orden pruebas/código**: como en 004 y 005, las pruebas se escribieron junto al código;
  no hay ejecución «en rojo» registrada.
- **D2 · Respuesta del reporte**: `ReporteDto` = campos de `AveriaDto` + `avisos` (lista de
  textos), tal como dice el contrato («+ `avisos`»). El resto de rutas devuelven `AveriaDto` sin
  `avisos`.
- **D3 · Orden correctiva en el DTO**: `Averia.ordenCorrectiva` es el lado inverso de la 1:1; para
  no depender de que esté cargado, la orden se busca con una consulta propia
  (`AveriaRepository.ordenesDe`) sobre la entidad común `OrdenTrabajo`, sin usar el repositorio
  de `ordenes` (principio II).
- **D4 · Verificador sin ciclo**: `VerificadorUsoActivoAverias` usa `AveriaRepository` (de su
  módulo) en lugar de `AveriasService`: `ActivosService` recibe todos los verificadores y
  `AveriasService` depende de `ActivosService`, lo que formaría un ciclo de beans. **Efecto en
  spec-001**: un activo con averías ya no se borra al retirarlo, sino que se da de baja
  (HU-01-CA6/CA7).
- **D5 · Bandeja de avisos sin componentes de otras specs**: el número de no leídos se muestra en
  la cabecera de la bandeja y cada aviso enlaza con «Órdenes y carga» (spec-003). Revisión de la
  decisión U3 del 2026-11-13: no se modifica `Layout.jsx` ni se reutilizan componentes de spec-003,
  para no tocar nada fuera de esta spec.
- **D6 · Fichero común**: solo las 3 líneas de registro de rutas en `PaginaDeOpcion.jsx`.
- **D7 · Rama apilada**: `spec-005` (converge, commit `b69c0d6`) se fusionó en `spec-006` para
  retirar el último simulacro de `EjecucionTest` (T022).

---

## Fase 9: Convergencia

Añadida por `/speckit-converge` el 2026-11-19 sobre `main` tras las PR #7–#11 (registro en
`memoria/04-converge-spec-006.md`). Responsable: **Francisco Torres**. Revisión: **Izan Ruzafa**.

- [X] T031 (cerrada el 2026-11-19 por aclaración de HU-06-CA7 en `spec.md`, sesión de clarify
  2026-11-19; lo implementado ya lo cumple) Hacer visible el número de avisos no leídos al entrar el planificador, no solo dentro
  de `/avisos`: requiere un fichero común (`Layout.jsx`), así que se propone a Izan o se aclara
  HU-06-CA7 en la spec; **bloqueada hasta esa decisión**. Origen: HU-06-CA7 (partial)
- [X] T032 Sustituir en `FE/modulos/avisos/AvisosPagina.jsx` el componente `List`, obsoleto en
  Ant Design 6.6, por componentes vigentes, sin cambiar lo que se muestra. Origen: plan, decisión 7
  (partial)


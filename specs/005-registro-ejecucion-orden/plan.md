# Plan técnico: Registro de la ejecución de una orden de trabajo

**Identificador**: spec-005 · **Rama**: `spec-005` · **Fecha**: 2026-10-23 ·
**Responsable**: Francisco Torres

**Entrada**: `specs/005-registro-ejecucion-orden/spec.md` (clarificado el 2026-10-23) ·
constitución v1.2.0 · base común `specs/000-base-comun/` (plan, `data-model.md` §«ejecucion»,
`contracts/00`, `contracts/05-ejecucion.md`, `servicios-entre-modulos.md`).

**Nota**: este plan solo concreta la base común y no la contradice (principio VIII). No hay
`research.md` propio: no queda ningún «NEEDS CLARIFICATION» ni decisión técnica nueva — todo
lo técnico ya está resuelto en `specs/000-base-comun/research.md` (R1–R15).

## Resumen

Pantalla de ejecución de una orden del técnico: iniciar (PENDIENTE→EN_CURSO con hora de
inicio), marcar cada punto del checklist (HECHO/NO_APLICA con observación), registrar y
quitar consumos de repuestos vinculados al activo, y cerrar (→COMPLETADA) con tiempo empleado
y observaciones, actualizando plan (preventiva), avería y activo (correctiva) en una sola
transacción.

Enfoque: módulo nuevo `ejecucion` con `EjecucionService` (implementa los métodos públicos ya
firmados en `servicios-entre-modulos.md`) + `EjecucionController` bajo `/api/ejecuciones`,
entidades `RegistroEjecucion` y `ConsumoRepuesto` **ya creadas en la Fase 0** de base común
(solo se añaden servicios, controlador y DTO), transiciones de orden vía
`OrdenesService.marcarEnCurso/marcarCompletada` (spec-003), y frontend en
`modulos/ejecucion/` con la página `/ejecucion/ordenes/{id}` a la que navega el botón
«Iniciar» de spec-004 (FR-008 de la HU-04).

## Contexto técnico

Heredado de la base común; nada nuevo:

- **Lenguaje/versión**: Java 21; JavaScript con JSX / Node 24.
- **Dependencias principales**: Spring Boot 4.0.x (Web, Data JPA, Security, Validation);
  React 19, Vite, Ant Design, React Router, dayjs.
- **Almacenamiento**: PostgreSQL 16; **sin migraciones nuevas**: `registro_ejecucion`,
  `ejecucion_resultado_punto` y `consumo_repuesto` ya existen en `V1__esquema_base.sql`
  (Fase 0).
- **Pruebas**: JUnit 5 + Spring Boot Test + MockMvc contra `db-test`; Vitest + React Testing
  Library. Id del criterio `HU-05-CAm` en el nombre (R6). Solo en contenedores (R15).
- **Plataforma objetivo**: `docker compose up --build`; navegador en `http://localhost:8080`.
- **Objetivos de rendimiento**: cierre de una orden con 5 puntos + 2 consumos en < 2 s
  (SC-001: registrar y cerrar en < 3 min de uso); se consigue con escrituras puntuales e
  índices ya existentes (FK y `UNIQUE(orden_id)` en `registro_ejecucion`).
- **Restricciones**: una sola zona horaria (`Europe/Madrid`, bean `Clock`); una orden la
  ejecuta un único técnico; sin inventario de stock.
- **Escala/alcance**: decenas de técnicos; 7 endpoints REST, 1 vista de ejecución, ~7 ficheros
  backend y ~4 frontend.

## Comprobación de la constitución

*Puerta obligatoria (flujo de trabajo, punto 3). Referencia: constitución v1.2.0.*

| Principio | Cómo lo cumple spec-005 | Antes | Después |
|---|---|---|---|
| I. Idioma español | DTOs, mensajes de error («iníciela antes», «puntos críticos sin hacer»), textos de UI y comentarios en español; rutas `/api/ejecuciones` | ✅ | ✅ |
| II. Pila obligatoria | Spring Boot dentro del módulo `ejecucion` existente; React + Ant Design; sin dependencias nuevas; sin acceder a repositorios de otros módulos (usa `OrdenesService`, `PlanesService`, `LecturasContadorService`, `AveriasService`, `ActivosService`, `UsuariosService`) | ✅ | ✅ |
| III. Capas | `EjecucionController` solo valida entrada, aplica `@PreAuthorize` y delega; todas las reglas (estados, checklist, consumos, cierre, exceso de tiempo) en `EjecucionService`; repositorios solo persisten | ✅ | ✅ |
| IV. SDD | Spec → plan → tareas → código; criterios `HU-05-CA1…CA14` trazados a endpoints y pruebas | ✅ | ✅ |
| V. Pruebas por criterio | Cada CA con al menos una prueba JUnit o Vitest con el id en el nombre; ejecutadas en contenedores | ✅ | ✅ |
| VI. Seguridad por roles | `@PreAuthorize("hasRole('TECNICO')")` en los 7 endpoints; propiedad de la orden comprobada en el servicio → 403; 401 sin sesión | ✅ | ✅ |
| VII. Trabajo trazable | Todo el trabajo en la rama `spec-005`; PR revisada por Izan antes de `main` | ✅ | ✅ |
| VIII. Base común | Sin entidades nuevas (las de `ejecucion` ya están en V1); sin cambios en contratos 00/05 ni en datos de ejemplo; clases propias del módulo `ejecucion` | ✅ | ✅ |

**Resultado**: puerta superada sin incumplimientos; no hay tabla de complejidad que justificar.

### Coherencia con la base común

| Punto | Base común | spec-005 |
|---|---|---|
| Endpoints y roles | `contracts/05-ejecucion.md` (7 rutas, todas TEC + orden propia) | Se implementan tal cual, con los errores 400/403/404/409 del contrato |
| DTOs | `EjecucionDto`, `ConsumoDto` (contrato 05) | Mapeo exacto; sin campos nuevos |
| Entidades | `RegistroEjecucion` + `ResultadoPunto` + `ConsumoRepuesto` (`data-model.md` §ejecucion, ya en V1) | Se usan tal cual; `tecnicoNombre` se copia al iniciar |
| Transiciones | PENDIENTE→EN_CURSO→COMPLETADA (data-model §Transiciones) | Vía `OrdenesService.marcarEnCurso/marcarCompletada` (409 si el estado no permite) |
| Cierre: plan | `PlanesService.registrarEjecucion(planId, fecha, horasActivo)` | Se llama solo si la orden es preventiva y el plan existe (HU-05-CA10) |
| Cierre: lectura | `LecturasContadorService.registrar(activoId, horas, usuario)` | Solo si llega `lecturaHoras` (clarify Q1) |
| Cierre: avería | `AveriasService.resolverPorOrden(ordenId, fin)` | Solo si la orden es correctiva; además devuelve el activo a OPERATIVO si no quedan averías abiertas (HU-05-CA11) |
| Repuestos | `ActivosService.repuestoVinculado` (HU-05-CA8), `repuestosDe` | Único modo de validar/leerlos (principio II) |
| Usuario actual | `UsuariosService.usuarioActual()` | Único modo de saber quién ejecuta |
| Exceso de tiempo | `CONFIRMACION_REQUERIDA` (clarify Q3, contrato 05) | 400 con `campos`; la UI pide confirmación |
| Frontend | Ruta `/ejecucion/ordenes/{id}` enlazada desde spec-004 (HU-04-CA7) | Sustituye el hueco de ruta; sin entrada de menú propia |

## Estructura del proyecto

### Documentación (esta spec)

```text
specs/005-registro-ejecucion-orden/
├── spec.md                       # ya existente (clarificado)
├── checklists/requirements.md    # ya existente
├── plan.md                       # ESTE fichero
├── quickstart.md                 # validación de la historia
└── tasks.md                      # /speckit-tasks (siguiente fase)
```

### Código fuente (a crear o modificar)

```text
backend/src/main/java/es/ua/si12/mantenimiento/ejecucion/
├── dominio/RegistroEjecucion.java      # ya existe (Fase 0); sin cambios
├── dominio/ConsumoRepuesto.java        # ya existe (Fase 0); sin cambios
├── repositorio/RegistroEjecucionRepository.java   # NUEVO (consultas de 1:1 por orden)
├── repositorio/ConsumoRepuestoRepository.java     # NUEVO
├── servicio/EjecucionService.java      # MODIFICA: implementa los métodos ya firmados (Fase 0)
└── web/EjecucionController.java        # NUEVO: 7 endpoints de contracts/05
    (web/EjecucionDto.java, web/ConsumoDto.java como records anidados)

backend/src/test/java/es/ua/si12/mantenimiento/ejecucion/
└── EjecucionTest.java                  # NUEVO: pruebas de integración HU-05-CA1…CA14

frontend/src/api/ejecucion.js           # NUEVO: iniciar, punto, consumo, cierre
frontend/src/modulos/ejecucion/
├── EjecucionOrdenPagina.jsx            # NUEVO: checklist + consumos + cierre
└── EjecucionOrdenPagina.test.jsx       # NUEVO: pruebas Vitest
frontend/src/App.jsx                    # MODIFICA: +1 ruta (/ejecucion/ordenes/:id)
```

**Decisión de estructura**: se respetan los paquetes fijados en el plan común
(`ejecucion.servicio`, `ejecucion.web`, `modulos/ejecucion`). El módulo `ejecucion` es de
Francisco (reparto) y no pisa ficheros de spec-003 (`OrdenesService` solo se **llama**).

## Decisiones técnicas

1. **Registro 1:1 con la orden** (HU-05-CA1): `POST .../inicio` llama primero a
   `OrdenesService.marcarEnCurso`, que pone la orden EN_CURSO o lanza 409 si no está PENDIENTE o
   si su activo está dado de baja (B4 de spec-003), y solo después crea `RegistroEjecucion` con
   `inicio = ahora` (bean `Clock`) y `tecnicoNombre` copiado del usuario, en la misma
   transacción (contrato 05). El orden se fijó en el primer converge (F1, T033): antes el
   registro se guardaba antes de la transición.
2. **Puntos de checklist** (HU-05-CA2, CA3, CA4, CA14): `PUT .../puntos/{posicion}` upserta
   `ResultadoPunto` en la colección incrustada (validando `NO_APLICA` con observación y no
   permitido en crítico → 400 con `campos`); `DELETE` elimina la fila. Solo con orden
   EN_CURSO (409 si no).
3. **Consumos** (HU-05-CA6–CA9): `POST .../consumos` valida cantidad > 0 y
   `ActivosService.repuestoVinculado(activoId, repuestoId)` (400 si no vinculado);
   `DELETE .../consumos/{id}` elimina. Solo EN_CURSO. No hay stock que descontar.
4. **Cierre atómico** (HU-05-CA2, CA3, CA5, CA10, CA11, CA14; clarify Q2): único método
   transaccional que valida: orden EN_CURSO (409 «iníciela antes» si PENDIENTE; 409 cerrada),
   todos los puntos marcados y los críticos en HECHO (400 `campos` con las posiciones que
   faltan), `minutosEmpleados > 0` (400), y `minutos > 3 × duracionEstimada` sin
   `confirmarExceso` → 400 `CONFIRMACION_REQUERIDA` (clarify Q3). Guarda `fin`, tiempo y
   observaciones; `OrdenesService.marcarCompletada`; después, en la misma transacción:
   preventiva → `PlanesService.registrarEjecucion` (+ `LecturasContadorService.registrar` si
   `lecturaHoras`, clarify Q1); correctiva → `AveriasService.resolverPorOrden(ordenId, fin)`.
5. **Orden sin checklist** (caso límite): la validación de cierre itera la lista de puntos de
   la orden; si está vacía, no hay puntos que exigir (solo tiempo).
6. **Seguridad** (HU-05-CA12, CA13): `@PreAuthorize("hasRole('TECNICO')")` a nivel de clase
   en `EjecucionController`; el servicio comprueba `orden.tecnico == usuarioActual` → 403
   (`AccesoDenegadoException`) y los estados → 409 (`ConflictoException` de la base común).
7. **Frontend**: una única página `/ejecucion/ordenes/{id}`: cabecera de la orden (desde
   `GET /api/ejecuciones/{ordenId}`), lista de puntos con toggle HECHO / NO_APLICA
   (observación obligatoria en un `Modal`), tabla de consumos con selector de repuestos
   (desde el detalle de la orden de spec-004: `GET /api/mis-ordenes/{id}` → `repuestosActivo`)
   y formulario de cierre (minutos, observaciones, lectura de horas si `EjecucionDto.planPorHoras`
   es cierto, campo calculado añadido por el acuerdo R4, contrato 05, T036;
   diálogo de confirmación si > 3× estimado). Los errores 409/400 se muestran con
   `message.error` y el `mensaje`/`campos` del backend.
8. **Dependencias entre specs** (histórico: se aplicó mientras 002, 003 y 006 no estaban en
   `main`; los simulacros y la tolerancia se retiraron en el primer converge, T032–T034, y con
   T022 de spec-006, y hoy las pruebas usan los servicios reales): las pruebas usaban
   `@MockitoBean` para `OrdenesService`, `PlanesService`, `LecturasContadorService` y
   `AveriasService` (mismo patrón que spec-004 con `ActivosService.repuestosDe`), y el
   servicio toleraba `UnsupportedOperationException` de esos stubs solo donde el efecto es
   secundario (lectura de horas y plan); las transiciones de orden son imprescindibles y se
   exigen. Al entrar las specs propietarias en `main`, se retiraron los mocks y la tolerancia.

## Trazabilidad (resumen; el detalle va en tasks.md)

| Criterio | Backend | Frontend |
|---|---|---|
| HU-05-CA1 | `POST .../inicio` + `marcarEnCurso` | botón «Iniciar» en la página |
| HU-05-CA2, CA14 | `POST .../cierre` con validaciones | formulario y errores |
| HU-05-CA3 | 400 con posiciones de críticos sin hacer | resaltado de puntos pendientes |
| HU-05-CA4 | 400 `NO_APLICA` sin observación o en crítico | modal de observación |
| HU-05-CA5 | 400 tiempo ≤ 0; `CONFIRMACION_REQUERIDA` | validación + diálogo |
| HU-05-CA6–CA9 | consumos CRUD + `repuestoVinculado` | tabla y selector de consumos |
| HU-05-CA10 | `registrarEjecucion` + `LecturasContadorService`; `planPorHoras` en `EjecucionDto` | campo de lectura si `planPorHoras` |
| HU-05-CA11 | `resolverPorOrden` | — |
| HU-05-CA12, CA13 | 403 propiedad, 409 estados, `@PreAuthorize` | `RutaProtegida` |

## Validación

`quickstart.md` recoge los escenarios ejecutables (arranque, pruebas en contenedores,
recorrido con `tecnico1` sobre OT-a y con `tecnico2` sobre OT-d, y comprobaciones API con
curl). Ningún «NEEDS CLARIFICATION» queda pendiente.

## Seguimiento de complejidad

No hay incumplimientos de la constitución que justificar.

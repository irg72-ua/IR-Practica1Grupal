# Plan técnico: Reporte de averías

**Identificador**: spec-006 · **Rama**: `spec-006` · **Fecha**: 2026-10-23 ·
**Responsable**: Francisco Torres

**Entrada**: `specs/006-reporte-averias/spec.md` (clarificado el 2026-10-23) · constitución
v1.2.0 · base común `specs/000-base-comun/` (`data-model.md` §«averia», `contracts/06-averias.md`,
`contracts/00-convenciones-api.md`, `servicios-entre-modulos.md`).

**Nota**: este plan solo concreta la base común y no la contradice (principio VIII). Sin
`research.md` propio: todo lo técnico ya está en `specs/000-base-comun/research.md` (R1–R15).

## Resumen

Pantallas de aviso de avería (menú «Avisos» con contador de no leídos), de reporte de avería
(modal desde el detalle del activo) y de bandeja de avisos para planificadores. Backend:
`POST /api/averias` valida y crea la avería, cambia el activo a EN_AVERIA (salvo que ya lo
esté: aviso en `avisos`), y si es CRITICA crea además `Aviso` + orden correctiva (prioridad =
gravedad) en la misma transacción; `GET /api/averias/mias` lista las del técnico;
`GET /api/avisos` (PLAN) lista los avisos con estado de lectura y contador.

Enfoque: módulo `averias` (de Francisco) con `AveriasService` (los métodos de Fase 0 se
sustituyen por la implementación real y se añaden los del contrato 06) +
`AveriasController`; entidades `Averia` y `Aviso` **ya existentes en V1**; transiciones del
activo vía `ActivosService.cambiarEstado` (spec-001) y creación de la orden correctiva vía
`OrdenesService.crearCorrectiva` (spec-003). En el frontend, `modulos/averias/` +
`modulos/avisos/`.

## Contexto técnico

Heredado de la base común; nada nuevo: Java 21 + Spring Boot 4 (Web, Data JPA, Security,
Validation); React 19 + Vite + Ant Design + dayjs; PostgreSQL 16 **sin migraciones** (las
tablas `averia` y `avisos` ya están en `V1__esquema_base.sql`); pruebas JUnit 5 + MockMvc
contra `db-test` y Vitest + Testing Library, siempre en contenedores (R15); una sola zona
horaria (`Europe/Madrid`); sin notificaciones externas ni stock.

## Comprobación de la constitución

| Principio | Cómo lo cumple spec-006 | Antes | Después |
|---|---|---|---|
| I. Idioma español | DTOs, mensajes («Aviso urgente», «no se puede reportar»), UI y comentarios en español; rutas `/api/averias`, `/api/avisos` | ✅ | ✅ |
| II. Pila obligatoria | Spring Boot dentro del módulo `averias`; React + Ant Design; sin dependencias nuevas; activo y ordenes solo vía `ActivosService`/`OrdenesService` | ✅ | ✅ |
| III. Capas | `AveriasController` valida entrada, `@PreAuthorize` y delega; reglas (gravedad, estado del activo, aviso crítico, orden correctiva) en `AveriasService`; repositorios solo persisten | ✅ | ✅ |
| IV. SDD | Spec → plan → tareas → código; CAs `HU-06-CA1…CA13` trazadas a endpoints y pruebas | ✅ | ✅ |
| V. Pruebas por criterio | Cada CA con prueba nombrada `HU-06-CAm`, en contenedores | ✅ | ✅ |
| VI. Seguridad por roles | `@PreAuthorize("hasAnyRole('TECNICO','PLANIFICADOR')")` en averías; avisos solo PLAN; 401/403 | ✅ | ✅ |
| VII. Trabajo trazable | Rama `spec-006`; PR revisada por Izan antes de `main` | ✅ | ✅ |
| VIII. Base común | Sin entidades nuevas; contratos 00/06 intactos; clases propias de `averias`, `avisos` y UI | ✅ | ✅ |

**Resultado**: puerta superada; sin complejidad que justificar.

### Coherencia con la base común

| Punto | Base común | spec-006 |
|---|---|---|
| Endpoints y roles | `contracts/06-averias.md` (POST /averias TEC+PLAN; GET /averias/mias TEC; GET /avisos PLAN; POST /avisos/{id}/lectura PLAN) | Tal cual, con los errores del contrato (400 `campos`, 404 activo) |
| DTOs | `AveriaDto`, `AvisoDto` (contrato 06) | Campos exactos; `avisos` del reporte es solo el aviso de «ya tiene avería abierta» (HU-06-CA8) |
| Entidades | `Averia`, `Aviso` (`data-model.md` §averia, ya en V1) | Se usan tal cual |
| Prioridad de la orden | data-model §«Reglas de prioridad»: gravedad→prioridad (clarify Q3) | Se pasa a `OrdenesService.crearCorrectiva` |
| Activo | `ActivosService.cambiarEstado`/`exigirNoDeBaja` (servicios-entre-modulos) | Cambios de estado SOLO por esa vía (principio II) |
| Cierre | `AveriasService.resolverPorOrden` (spec-005 lo llama) | Se mantiene como API de HU-05; no cambia aquí |
| Consultas | `abiertasDeActivo`, `deActivoEnPeriodo`, `averiasEnPeriodo` (para 008) | Firmas ya fijadas; 008 no las duplica |

## Estructura del proyecto

```text
specs/006-reporte-averias/
├── spec.md                       # ya existente (clarificado)
├── checklists/requirements.md    # ya existente
├── plan.md                       # ESTE fichero
├── quickstart.md                 # validación de la historia
└── tasks.md                      # /speckit-tasks (siguiente fase)

backend/src/main/java/es/ua/si12/mantenimiento/averias/
├── dominio/Averia.java, Aviso.java           # ya existen (Fase 0); sin cambios
├── repositorio/AveriaRepository.java         # ya existe; se añaden consultas si faltan
├── repositorio/AvisoRepository.java          # ya existe; contador de no leídos
├── servicio/AveriasService.java              # MODIFICA: implementa métodos Fase 0 + contrato 06
└── web/AveriasController.java                # NUEVO: 4 endpoints del contrato 06
    (web/AveriaDto.java, web/AvisoDto.java)

backend/src/test/java/es/ua/si12/mantenimiento/averias/
└── AveriasTest.java                          # NUEVO: HU-06-CA1…CA13

frontend/src/api/averias.js, frontend/src/api/avisos.js    # NUEVO
frontend/src/modulos/averias/ReportarAveriaModal.jsx       # NUEVO (desde detalle del activo)
frontend/src/modulos/avisos/AvisosPagina.jsx               # NUEVO (menú PLAN)
frontend/src/modulos/avisos/AvisosPagina.test.jsx          # NUEVO
frontend/src/App.jsx                                       # MODIFICA: +ruta /avisos
```

## Decisiones técnicas

1. **Reporte de avería** (HU-06-CA1–CA5): `POST /api/averias` con `@Valid` (activoId,
   descripcion ≥ 10, gravedad enum); `fechaDeteccion` = ahora si llega vacía (clarify Q6);
   valida `ActivosService.exigirNoDeBaja(activoId)` (activo dado de baja → 400 con `campos`);
   si el activo ya está EN_AVERIA, NO se crea fila duplicada (uniqueness de BD) y se
   responde con `avisos` (clarify Q4).
2. **Orden correctiva por gravedad** (HU-06-CA5–CA8, clarify Q3): si gravedad = CRITICA,
   además de `Averia`: `Aviso` (urgente, 1:1) y `OrdenesService.crearCorrectiva(averiaId,
   prioridad=gravedad)` en la **misma transacción**; si la orden no se puede crear (p. ej.
   stub de 003 aún sin implementar), la avería queda creada y se devuelve un aviso de error
   en `avisos` (tolerancia documentada); el activo pasa a EN_AVERIA.
3. **Bandeja de avisos** (HU-06-CA6, CA9–CA12): `GET /api/avisos?leidos=false&pagina=…` solo
   PLAN (contador de no leídos para el menú); `POST /api/avisos/{id}/lectura` idempotente
   marca `leido`/`leidoPor`/`leidoEn` (HU-06-CA12).
4. **Consultas propias** (HU-06-CA2): `GET /api/averias/mias` (TEC) con paginación por
   defecto de `contracts/00` (página 0, tamaño 20).
5. **Frontend**: modal «Reportar avería» desde el detalle del activo (spec-001), con
   contador de 10 caracteres en `descripcion`; menú «Avisos» (solo rol PLAN) con contador de
   no leídos (polling de 30 s con `setInterval` + limpieza en un `useEffect`); la página de
   avisos marca como leído al abrir; los mensajes de gravedad CRITICA destacan en rojo.
6. **Dependencias entre specs**: mientras 001/003 no estén en `main`, las pruebas usan
   `@MockitoBean` para `ActivosService` y `OrdenesService` (mismo patrón que 004/005) y el
   servicio tolera `UnsupportedOperationException` solo en `crearCorrectiva` y en los avisos
   de error; `exigirNoDeBaja`/`cambiarEstado` se exigen (marcador de stub si es necesario).

## Trazabilidad

| Criterio | Backend | Frontend |
|---|---|---|
| HU-06-CA1, CA2 | `POST /api/averias`, `GET /api/averias/mias` | modal + lista |
| HU-06-CA3, CA4 | validaciones 400 | validación en formulario |
| HU-06-CA5 | `crearCorrectiva` con prioridad | mensaje de éxito |
| HU-06-CA6–CA8 | `Aviso` + `avisos` en la respuesta | aviso urgente en bandeja |
| HU-06-CA9–CA13 | `GET /api/avisos`, lectura, 403/401 | `AvisosPagina` + `RutaProtegida` |

## Validación

`quickstart.md` con recorridos de `tecnico1` (reportar avería) y `planificador1` (bandeja,
lectura, contador) y comprobaciones API con curl. Sin «NEEDS CLARIFICATION» pendientes.

## Seguimiento de complejidad

No hay incumplimientos de la constitución que justificar.

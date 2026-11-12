# Plan técnico: Reporte de averías

**Identificador**: spec-006 · **Rama**: `spec-006` · **Fecha**: 2026-10-23 (revisado el
2026-11-12 tras el segundo analyze, `memoria/03-analyze-spec-006-v2.md`) ·
**Responsable**: Francisco Torres

**Entrada**: `specs/006-reporte-averias/spec.md` (clarificado el 2026-10-23) · constitución
v1.2.0 · base común `specs/000-base-comun/` (`data-model.md` §«averias», `contracts/06-averias.md`,
`contracts/00-convenciones-api.md`, `servicios-entre-modulos.md`).

**Nota**: este plan solo concreta la base común y no la contradice (principio VIII). Sin
`research.md` propio: todo lo técnico ya está en `specs/000-base-comun/research.md` (R1–R15).

## Resumen

Reporte de averías por técnicos y planificadores, bandeja de avisos urgentes para
planificadores y «Mis averías». Backend: `POST /api/averias` valida, crea la avería ABIERTA,
pasa el activo a EN_AVERIA (si estaba OPERATIVO), crea **siempre** la orden correctiva
(prioridad = gravedad, vía `OrdenesService.crearCorrectiva(Averia)`) y, **solo si es CRITICA**,
el `Aviso` urgente; todo en una transacción. Además, el módulo implementa los servicios públicos
que usan otras specs: `resolverPorOrden` (spec-005), consultas por activo y periodo (spec-008)
y `UsoActivoVerificador` (spec-001).

Enfoque: módulo `averias` (de Francisco) con `AveriasService` + `AveriasController` y
`AvisosController`; entidades `Averia` y `Aviso` **ya existentes en V1**; el estado del activo
solo vía `ActivosService` (spec-001) y la orden solo vía `OrdenesService` (spec-003), ambos ya en
`main`. Frontend en `modulos/averias/` y `modulos/avisos/`.

## Contexto técnico

Heredado de la base común; nada nuevo: Java 21 + Spring Boot 4 (Web, Data JPA, Security,
Validation); React 19 + Vite + Ant Design + dayjs; PostgreSQL 16 **sin migraciones** (las tablas
`averia` y `aviso` ya están en `V1__esquema_base.sql`); pruebas JUnit 5 + MockMvc contra
`db-test` y Vitest + Testing Library, siempre en contenedores (R15); una sola zona horaria
(`Europe/Madrid`, bean `Clock`); sin notificaciones externas.

## Comprobación de la constitución

| Principio | Cómo lo cumple spec-006 | Antes | Después |
|---|---|---|---|
| I. Idioma español | DTOs, mensajes, UI y comentarios en español; rutas `/api/averias`, `/api/avisos` | ✅ | ✅ |
| II. Pila obligatoria | Spring Boot en el módulo `averias`; React + Ant Design; sin dependencias nuevas; activo y órdenes solo vía `ActivosService`/`OrdenesService` | ✅ | ✅ |
| III. Capas | Controladores: entrada, `@PreAuthorize` y delegación; reglas en `AveriasService`; repositorios solo persisten | ✅ | ✅ |
| IV. SDD | Spec → plan → tareas → código; `HU-06-CA1…CA12` trazados a tareas y pruebas con la numeración de la spec | ✅ | ✅ |
| V. Pruebas por criterio | Cada CA con prueba nombrada `HU-06-CAm`, en contenedores | ✅ | ✅ |
| VI. Seguridad por roles | `POST /api/averias` y `GET /api/averias/**` TEC y PLAN; `/api/avisos/**` solo PLAN; 401/403 | ✅ | ✅ |
| VII. Trabajo trazable | Rama `spec-006`; PR revisada por Izan antes de `main` | ✅ | ✅ |
| VIII. Base común | Sin entidades nuevas; contratos 00/06 y firmas de `servicios-entre-modulos` tal cual. Ficheros comunes del frontend: +3 líneas en `PaginaDeOpcion.jsx` y la insignia de avisos en `Layout.jsx` (U3), registrados para la revisión de Izan | ✅ | ✅ |

**Resultado**: puerta superada; sin complejidad que justificar.

### Coherencia con la base común

| Punto | Base común | spec-006 |
|---|---|---|
| Endpoints y roles | `contracts/06-averias.md`: `POST /api/averias`, `GET /api/averias/mias`, `GET /api/averias/{id}` (TEC solo las suyas), `GET /api/avisos/no-leidos/total`, `GET /api/avisos?soloNoLeidos=`, `POST /api/avisos/{id}/lectura` | Las 6 rutas tal cual; listas sin paginar |
| Errores del reporte | 400 `campos` o fecha futura; **409 activo de baja** | Igual (409 lo da `ActivosService.exigirNoDeBaja`) |
| DTOs | `AveriaDto`, `AvisoDto`, `ActivoResumen` (contratos 01 y 06) | Campos exactos; la respuesta del `POST` añade `avisos: [String]` (contrato: «+ avisos») |
| Orden correctiva | `OrdenesService.crearCorrectiva(Averia)` para HU-06-CA2; prioridad = gravedad (data-model §«Reglas de prioridad») | Se llama para **toda** avería, en la misma transacción |
| Activo | `ActivosService.cambiarEstado` / `exigirNoDeBaja` | OPERATIVO → EN_AVERIA al reportar; EN_AVERIA → OPERATIVO al resolver la última abierta |
| Servicios que implementa 006 | `resolverPorOrden` (005), `abiertasDeActivo`, `deActivoEnPeriodo`, `averiasEnPeriodo` (008), `UsoActivoVerificador` (001) | Implementados con sus pruebas |
| Avería abierta | `estado = ABIERTA` (E3 de spec-007) | Igual |

## Estructura del proyecto

```text
specs/006-reporte-averias/
├── spec.md, checklists/requirements.md   # ya existentes
├── plan.md                               # ESTE fichero
├── quickstart.md                         # validación de la historia
└── tasks.md                              # tareas (regeneradas el 2026-11-12)

backend/src/main/java/es/ua/si12/mantenimiento/averias/
├── dominio/Averia.java, Aviso.java                # ya existen (Fase 0); sin cambios
├── repositorio/AveriaRepository.java              # MODIFICA: consultas
├── repositorio/AvisoRepository.java               # MODIFICA: consultas y contador
├── servicio/AveriasService.java                   # MODIFICA: implementa Fase 0 + contrato 06
├── servicio/VerificadorUsoActivoAverias.java      # MODIFICA: true si el activo tiene averías
└── web/AveriasController.java, AvisosController.java, AveriasDtos.java   # NUEVOS

backend/src/test/java/es/ua/si12/mantenimiento/averias/AveriasTest.java   # NUEVO

frontend/src/api/averias.js, frontend/src/api/avisos.js                   # NUEVOS
frontend/src/modulos/averias/ReportarAveriaPagina.jsx (+ .test.jsx)       # NUEVO: /averias/nueva
frontend/src/modulos/averias/MisAveriasPagina.jsx (+ .test.jsx)           # NUEVO: /averias/mias
frontend/src/modulos/avisos/AvisosPagina.jsx (+ .test.jsx)                # NUEVO: /avisos
frontend/src/componentes/PaginaDeOpcion.jsx    # COMÚN: +3 líneas (rutas del menú de 006)
frontend/src/componentes/Layout.jsx            # COMÚN: insignia de avisos no leídos (U3)
```

## Decisiones técnicas

1. **Reporte** (HU-06-CA1, CA3, CA4, CA5; clarify Q2, Q4, Q6): `POST /api/averias` con
   `activoId`, `descripcion` y `gravedad` obligatorios (400 `campos` si faltan; la descripción
   admite hasta 1000 caracteres y **no tiene mínimo**, decisión U2) y `fechaDeteccion`
   opcional (= ahora con `Clock`; futura → 400 `campos.fechaDeteccion`). El activo se valida con
   `ActivosService.exigirNoDeBaja` (409). Si el activo ya tiene otra avería ABIERTA, la nueva
   se registra igual y la respuesta incluye `avisos` («El activo ya tiene una avería abierta»);
   el activo sigue EN_AVERIA.
2. **Efectos del reporte** (HU-06-CA1, CA2, CA6, CA9): en una transacción, avería ABIERTA →
   `ActivosService.cambiarEstado(EN_AVERIA)` → `OrdenesService.crearCorrectiva(averia)`
   (PENDIENTE, sin técnico, prioridad = gravedad) **para cualquier gravedad** → si es CRITICA,
   `Aviso` no leído con `fechaHora` = ahora. BAJA, MEDIA y ALTA no generan aviso.
3. **Mis averías y detalle** (HU-06-CA10): `GET /api/averias/mias` devuelve las del usuario
   actual, la detección más reciente primero, con su orden correctiva (`{id, estado,
   prioridad}`); `GET /api/averias/{id}`: el técnico solo las suyas (403), el planificador
   cualquiera; 404 si no existe.
4. **Avisos** (HU-06-CA6–CA8, CA12; clarify Q5): `GET /api/avisos?soloNoLeidos=` (más
   recientes primero) con activo, ubicación (línea y planta), avería y `ordenCorrectivaId`;
   `GET /api/avisos/no-leidos/total` → `{total}`; `POST /api/avisos/{id}/lectura` idempotente
   (`leido`, `leidoPor`, `fechaLectura` solo la primera vez). Todo solo PLANIFICADOR.
5. **Resolución** (HU-05-CA11, para spec-005): `resolverPorOrden(ordenId, fin)` pone la avería
   de esa orden RESUELTA con `fechaResolucion = fin` y, si el activo ya no tiene averías
   abiertas, `cambiarEstado(OPERATIVO)` (un activo DE_BAJA no cambia: lo garantiza
   `cambiarEstado`). Si la orden no es de ninguna avería, no hace nada.
6. **Consultas para spec-008**: `abiertasDeActivo(activoId)`, `deActivoEnPeriodo(activoId,
   desde, hasta)` y `averiasEnPeriodo(desde, hasta, plantaId?)` por `fechaDeteccion` en
   `[desde 00:00, hasta + 1 día)`. `VerificadorUsoActivoAverias.tieneDatosAsociados` = el activo
   tiene alguna avería.
7. **Frontend** (U3, U4): menú común con las rutas ya reservadas. `/averias/nueva`: formulario
   con activos de `GET /api/activos?incluirBaja=false` (CA5), gravedad, descripción y fecha y
   hora de detección opcional (sin fechas futuras); al registrar, muestra la orden correctiva y
   los `avisos`. `/averias/mias`: tabla. `/avisos`: bandeja, CRITICA en rojo, «Marcar como
   leído» y «Ver orden correctiva» (abre el `DetalleOrden` de spec-003, sin modificarlo).
   Insignia de no leídos en «Avisos» del menú (`Layout.jsx`) solo para PLANIFICADOR, consultada
   al entrar, cada 30 s y al marcar un aviso (SC-002).
8. **Sin simulacros de otras specs** (O1): `ActivosService` y `OrdenesService` son los reales de
   `main`; no hay tolerancia a `UnsupportedOperationException`.

## Trazabilidad

| Criterio | Backend | Frontend |
|---|---|---|
| HU-06-CA1 | `POST /api/averias` (avería ABIERTA, activo EN_AVERIA) | `/averias/nueva` |
| HU-06-CA2 | `crearCorrectiva` en todas las gravedades | mensaje con la orden creada |
| HU-06-CA3, CA4 | 400 `campos` | validación del formulario, sin fechas futuras |
| HU-06-CA5 | 409 activo de baja | solo activos no dados de baja |
| HU-06-CA6, CA9 | `Aviso` solo si CRITICA | — |
| HU-06-CA7 | `GET /api/avisos`, `no-leidos/total` | insignia del menú y bandeja |
| HU-06-CA8 | `POST /api/avisos/{id}/lectura` | «Marcar como leído» y «Ver orden correctiva» |
| HU-06-CA10 | `GET /api/averias/mias` | `/averias/mias` |
| HU-06-CA11, CA12 | `@PreAuthorize` (403) | `RutaProtegida` por rol del menú |

## Validación

`quickstart.md` con recorridos de `tecnico1` (reportar, mis averías) y `planificador` (bandeja,
lectura, insignia) y comprobaciones por API.

## Seguimiento de complejidad

No hay incumplimientos de la constitución que justificar.

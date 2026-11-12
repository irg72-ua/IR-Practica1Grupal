# Plan técnico: Indicadores de fiabilidad MTBF y MTTR

**Identificador**: spec-008 · **Rama**: `spec-008` · **Fecha**: 2026-10-23 (revisado el
2026-11-13 tras el segundo analyze, `memoria/03-analyze-spec-008-v2.md`) ·
**Responsable**: Francisco Torres

**Entrada**: `specs/008-indicadores-fiabilidad/spec.md` (clarificado el 2026-10-23 y el
2026-11-13) · constitución v1.2.0 · base común `specs/000-base-comun/` (`data-model.md` §«Módulo
indicadores», `contracts/08-indicadores.md`, `contracts/00-convenciones-api.md`,
`servicios-entre-modulos.md`).

**Nota**: este plan solo concreta la base común y no la contradice (principio VIII).

## Resumen

Pantalla de indicadores de fiabilidad para el responsable de fiabilidad y el planificador: vista
por activo y vista por línea (con el desglose de los activos de cada línea), periodo (por
defecto los últimos 12 meses) y filtro por planta. Backend de solo lectura con dos rutas
(`GET /api/indicadores/activos` y `GET /api/indicadores/lineas`) en el paquete
`indicadores.fiabilidad`; el cálculo se hace al consultar con los servicios públicos
`ActivosService.activosConUbicacion` (spec-001) y `AveriasService.averiasEnPeriodo` (spec-006),
sin entidades, tablas ni repositorios nuevos.

## Contexto técnico

Heredado de la base común: Java 21 + Spring Boot 4; React 19 + Vite + Ant Design + dayjs;
PostgreSQL 16 sin migraciones; JUnit 5 + MockMvc y Vitest en contenedores (R15); zona horaria
`Europe/Madrid` (bean `Clock`); horas naturales (24 h/día).

## Comprobación de la constitución

| Principio | Cómo lo cumple spec-008 | Antes | Después |
|---|---|---|---|
| I. Idioma español | DTOs, textos («Sin fallos en el periodo», «Sin datos») y UI en español | ✅ | ✅ |
| II. Pila obligatoria | Solo servicios públicos de `activos` y `averias`; sin repositorios ajenos ni dependencias nuevas | ✅ | ✅ |
| III. Capas | El controlador lee y valida el formato de los parámetros y delega; el cálculo vive en `IndicadoresService` | ✅ | ✅ |
| IV. SDD | Spec → plan → tareas → código; `HU-08-CA1…CA12` con la numeración de la spec | ✅ | ✅ |
| V. Pruebas por criterio | Cada CA con prueba `HU-08-CAm`, en contenedores | ✅ | ✅ |
| VI. Seguridad por roles | `hasAnyRole('RESPONSABLE_FIABILIDAD','PLANIFICADOR')` (CA11, contrato 08); resto 403, sin sesión 401 | ✅ | ✅ |
| VII. Trabajo trazable | Rama `spec-008` (apilada sobre `spec-006`); PR revisada por Izan | ✅ | ✅ |
| VIII. Base común | Contrato 08 y definiciones de `data-model` tal cual; fichero común solo `PaginaDeOpcion.jsx` (+1 línea) | ✅ | ✅ |

### Coherencia con la base común

| Punto | Base común | spec-008 |
|---|---|---|
| Rutas y roles | `contracts/08`: 2 GET, RESPONSABLE_FIABILIDAD y PLANIFICADOR | Tal cual |
| Respuesta | `{periodo:{desde,hasta}, filas:[IndicadorActivo \| IndicadorLinea]}` | Campos exactos, incluidos `horasAlta`, `averiasAbiertas`, `mtbfHoras`, `mttrHoras`, `mtbfTexto`, `mttrTexto` |
| Fallo | Avería con `fechaDeteccion` en `[desde, hasta]`, de cualquier gravedad | `AveriasService.averiasEnPeriodo(desde, hasta, plantaId)` |
| Horas de alta | `[desde 00:00, hasta 24:00] ∩ [fechaAlta, fechaBaja ?? ahora]` | Igual (U2: no se cuentan horas futuras si `hasta` es hoy) |
| MTBF / MTTR | horas de alta ÷ fallos / media de `fechaResolucion − fechaDeteccion` de las resueltas; 1 decimal | Igual |
| Por línea | Σ horas ÷ Σ fallos; MTTR = media de todas sus reparaciones resueltas; sin líneas vacías | Igual |
| Activos | `ActivosService.activosConUbicacion(plantaId, lineaId)` (incluye los de baja) | Se excluyen los que no tienen ninguna hora de alta en el periodo (clarify 2026-11-13) |

## Estructura del proyecto

```text
backend/src/main/java/es/ua/si12/mantenimiento/indicadores/fiabilidad/
├── servicio/IndicadoresService.java     # NUEVO: periodo, cálculo por activo y por línea
└── web/IndicadoresController.java, IndicadoresDtos.java   # NUEVOS
backend/src/test/java/es/ua/si12/mantenimiento/indicadores/IndicadoresTest.java   # NUEVO

frontend/src/api/indicadores.js                                   # NUEVO
frontend/src/modulos/indicadores/IndicadoresPagina.jsx (+ .test.jsx)   # NUEVO: /indicadores
frontend/src/componentes/PaginaDeOpcion.jsx                       # COMÚN: +1 línea
```

## Decisiones técnicas

1. **Periodo** (CA8, CA9; clarify Q3): `desde` y `hasta` opcionales (ISO `AAAA-MM-DD`); por
   defecto `hasta` = hoy y `desde` = hoy − 12 meses. Fecha mal formada, `hasta` futura o
   `desde` > `hasta` → 400 «El periodo no es válido» con `campos`.
2. **Ventana y horas de alta** (CA1, casos límite; U2): ventana `[desde 00:00, min(hasta + 1 día
   00:00, ahora))`; horas de alta del activo = intersección con `[fechaAlta, fechaBaja ?? fin de
   ventana)`, en horas con decimales. Si son 0, el activo no aparece (clarify 2026-11-13).
3. **Indicadores por activo** (CA1–CA4; clarify Q1, Q4): `fallos` = averías del periodo;
   `averiasAbiertas` = las de esas que siguen ABIERTA; `mtbfHoras` = horas ÷ fallos (`null` sin
   fallos); `mttrHoras` = media de `fechaResolucion − fechaDeteccion` de las RESUELTA (`null` sin
   resueltas). Redondeo a 1 decimal (HALF_UP); textos «240,0 h», «Sin fallos en el periodo» y
   «Sin datos».
4. **Indicadores por línea** (CA6, CA7): se agrupan los activos incluidos; `numActivos`, Σ horas,
   Σ fallos, Σ abiertas, MTBF = Σ horas ÷ Σ fallos y MTTR = media de todas las reparaciones
   resueltas de la línea. El desglose es `GET /api/indicadores/activos?lineaId=` (contrato 08).
5. **Filtros** (CA10): `plantaId` en ambas rutas y `lineaId` en la de activos; se pasan a
   `activosConUbicacion` y a `averiasEnPeriodo`.
6. **Orden** (CA5; clarify Q6): el backend devuelve las filas en un orden estable (planta, línea,
   código) sin lógica de negocio; el frontend ordena por nombre por defecto y por fallos, MTBF y
   MTTR, con los nulos al final.
7. **Rendimiento** (SC-003): dos consultas por petición (activos con ubicación y averías del
   periodo con `join fetch`); el cálculo es en memoria. Se mide con 200 activos y 2.000 averías.
8. **Frontend**: `/indicadores` (ruta ya en el menú para ambos roles) con `RangePicker` (sin
   fechas futuras), selector de planta (`GET /api/plantas`), pestañas «Por activo» y «Por
   línea» (fila expandible con sus activos), errores 400/403 visibles.

## Trazabilidad

| Criterio | Backend | Frontend |
|---|---|---|
| HU-08-CA1, CA2, CA3 | MTBF, MTTR y nulos por activo | tabla por activo y textos |
| HU-08-CA4 | `averiasAbiertas` | columna «Abiertas» |
| HU-08-CA5 | orden estable | orden por MTBF ascendente con nulos al final |
| HU-08-CA6 | `/lineas` | pestaña «Por línea» |
| HU-08-CA7 | `/activos?lineaId=` | fila expandible |
| HU-08-CA8, CA9 | periodo y 400 | selector de periodo y error visible |
| HU-08-CA10 | `plantaId` | selector de planta |
| HU-08-CA11, CA12 | `@PreAuthorize` | menú y `RutaProtegida` comunes |

## Seguimiento de complejidad

No hay incumplimientos de la constitución que justificar.

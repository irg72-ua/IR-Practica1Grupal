# Plan técnico: Indicadores de fiabilidad MTBF y MTTR

**Identificador**: spec-008 · **Rama**: `spec-008` · **Fecha**: 2026-10-23 ·
**Responsable**: Francisco Torres

**Entrada**: `specs/008-indicadores-fiabilidad/spec.md` (clarificado el 2026-10-23) ·
constitución v1.2.0 · base común `specs/000-base-comun/` (`data-model.md`, `contracts/08-indicadores.md`,
`contracts/00-convenciones-api.md`, `servicios-entre-modulos.md`).

**Nota**: este plan solo concreta la base común y no la contradice (principio VIII). Sin
`research.md` propio: todo lo técnico está resuelto en `specs/000-base-comun/research.md`
(R1–R15) y en los contratos 05/06 que alimentan los datos.

## Resumen

Pantalla de indicadores de fiabilidad para el responsable de fiabilidad: dos vistas (por activo
y por línea) con un selector de periodo (por defecto últimos 12 meses), MTBF y MTTR
calculados con las averías del periodo y la actividad de los activos, tabla ordenable y
desglose de las averías que componen cada indicador. Backend de solo lectura:
`GET /api/indicadores/activos` y `GET /api/indicadores/lineas` (solo
RESPONSABLE_FIABILIDAD); sin entidades ni tablas nuevas.

Enfoque: módulo `indicadores` (de Francisco) con `IndicadoresService` (cálculo puro a partir
de `AveriasService.abiertasDeActivo`/`deActivoEnPeriodo`/`averiasEnPeriodo`,
`ActivosService.activosDe`/`activosConUbicacion` y `ActivosService.repuestosDe` como
referencia de actividad) + `IndicadoresController`; DTOs `IndicadorActivo`/`IndicadorLinea`
tal cual el contrato 08. Frontend en `modulos/indicadores/` con dos vistas y la desglose por
avería.

## Contexto técnico

Heredado de la base común; nada nuevo: Java 21 + Spring Boot 4 (Web, Data JPA, Security);
React 19 + Vite + Ant Design + dayjs; PostgreSQL 16 **sin migraciones** (todo se calcula sobre
`averia`, `orden_trabajo`, `registro_ejecucion` y `activo` ya existentes); pruebas JUnit 5 +
MockMvc y Vitest + Testing Library en contenedores (R15); una zona horaria (`Europe/Madrid`);
cálculos en horas naturales (clarify Q2); sin websockets ni exportación de informes.

## Comprobación de la constitución

| Principio | Cómo lo cumple spec-008 | Antes | Después |
|---|---|---|---|
| I. Idioma español | DTOs (`sinFallos`, `sinDatos`), mensajes y UI en español; rutas `/api/indicadores` | ✅ | ✅ |
| II. Pila obligatoria | Spring Boot en el módulo `indicadores`; React + Ant Design; sin dependencias nuevas; datos solo vía `AveriasService`/`ActivosService` (sin repositorios ajenos) | ✅ | ✅ |
| III. Capas | `IndicadoresController` solo parametriza periodo y delega; el cálculo de MTBF/MTTR vive en `IndicadoresService`; sin repositorios nuevos (consultas delegadas a los servicios de origen) | ✅ | ✅ |
| IV. SDD | Spec → plan → tareas → código; CAs `HU-08-CA1…CA12` trazados a endpoints y pruebas | ✅ | ✅ |
| V. Pruebas por criterio | Cada CA con prueba nombrada `HU-08-CAm`, en contenedores | ✅ | ✅ |
| VI. Seguridad por roles | `@PreAuthorize("hasRole('RESPONSABLE_FIABILIDAD')")` en los 2 endpoints; 401/403 | ✅ | ✅ |
| VII. Trabajo trazable | Rama `spec-008`; PR revisada por Izan antes de `main` | ✅ | ✅ |
| VIII. Base común | Sin entidades ni migraciones; contratos 05/06/08 intactos; clases propias de `indicadores` y UI | ✅ | ✅ |

**Resultado**: puerta superada; sin complejidad que justificar.

### Coherencia con la base común

| Punto | Base común | spec-008 |
|---|---|---|
| Endpoints y roles | `contracts/08-indicadores.md` (2 GET, solo RESPONSABLE_FIABILIDAD) | Tal cual, con errores 400 (fechas) y 403/401 |
| DTOs | `IndicadorActivo`, `IndicadorLinea` (contrato 08) | Campos exactos; `mtbf`/`mttr` pueden ser nulos («sin fallos», «sin datos») |
| Fallos y MTTR | Definiciones de la spec + `data-model.md` §averia | Averías del periodo por `deActivoEnPeriodo`/`averiasEnPeriodo`; MTTR solo resueltas (clarify Q4) |
| Activos y líneas | `ActivosService.activosDe`, `activosConUbicacion` (servicios-entre-modulos) | Listado de activos y asignación a línea; sin acceso directo a tablas |
| Actividad del activo | `activo.alta` / `baja` (`data-model.md`) | Limita el denominador del MTBF (clarify Q2, HU-08-CA8) |
| Dependencia de HU-05/06 | `RegistroEjecucion` y averías RESUELTA | Solo lectura; si 005/006 aún no están en `main`, las pruebas crean averías/registros de prueba directamente en BD de test (sin llamar a esas specs) |

## Estructura del proyecto

```text
specs/008-indicadores-fiabilidad/
├── spec.md                       # ya existente (clarificado)
├── checklists/requirements.md    # ya existente
├── plan.md                       # ESTE fichero
├── quickstart.md                 # validación de la historia
└── tasks.md                      # /speckit-tasks (siguiente fase)

backend/src/main/java/es/ua/si12/mantenimiento/indicadores/
├── servicio/IndicadoresService.java    # NUEVO: cálculo MTBF/MTTR por activo y línea
├── web/IndicadoresController.java      # NUEVO: 2 endpoints del contrato 08
├── web/IndicadorActivoDto.java         # NUEVO: record tal cual contrato 08
└── web/IndicadorLineaDto.java          # NUEVO: record tal cual contrato 08

backend/src/test/java/es/ua/si12/mantenimiento/indicadores/
└── IndicadoresTest.java                # NUEVO: HU-08-CA1…CA12

frontend/src/api/indicadores.js         # NUEVO: indicadoresActivos, indicadoresLineas
frontend/src/modulos/indicadores/
├── IndicadoresPagina.jsx               # NUEVO: selector de periodo + dos vistas
├── IndicadoresActivosVista.jsx         # NUEVO: tabla ordenable por activo
├── IndicadoresLineasVista.jsx          # NUEVO: tabla por línea + desglose
└── IndicadoresPagina.test.jsx          # NUEVO
frontend/src/App.jsx                    # MODIFICA: +ruta /indicadores (ROL RESPONSABLE_FIABILIDAD)
```

## Decisiones técnicas

1. **Cálculo de MTBF** (HU-08-CA1, CA3, CA7, CA8; clarify Q1/Q2): para cada activo con
   actividad en el periodo, `horasActivas = min(hasta, baja|ahora) − max(desde, alta)` en
   horas naturales (>= 0); `fallos = |averías del periodo|`; `mtbf = horasActivas / fallos`
   (entero, `null` si `fallos = 0` → «sin fallos en el periodo» en la UI). Sin alta previa
   al periodo, se cuenta desde `desde`.
2. **Cálculo de MTTR** (HU-08-CA2, CA3, CA10; clarify Q4): media de
   `fechaResolucion − fechaDeteccion` en horas, sobre las averías **resueltas** del periodo;
   `null` si no hay resueltas («sin datos» en la UI). Una avería abierta cuenta en `fallos`
   pero no en el MTTR.
3. **Periodo** (HU-08-CA5; clarify Q3): `desde`/`hasta` como `LocalDate` opcionales en la
   query; por defecto últimos 12 meses desde `Clock`; `hasta` > hoy → 400 con `campos`;
   `desde` > `hasta` → 400.
4. **Agregado por línea** (HU-08-CA6): por cada línea (ubicaciones de
   `ActivosService.activosConUbicacion`), suma de `fallos` de sus activos; MTBF de línea =
   suma de horas activas ÷ total de fallos; MTTR de línea = media ponderada de los MTTR de
   sus activos (o media global de averías resueltas de la línea); línea sin activos →
   indicadores `null`.
5. **Desglose** (HU-08-CA9): desde la vista, el usuario puede pedir el detalle por activo
   (`GET /api/averias/de-activo/{id}?desde=&hasta=` del contrato 06, rol
   RESPONSABLE_FIABILIDAD también permitido allí o reutilizando la lista ya calculada);
   cada fila muestra fallo, detección, resolución y horas.
6. **Ordenación** (HU-08-CA4; clarify Q6): sin orden en backend; la tabla ordena por
   `nombre` asc por defecto y permite ordenar por MTBF asc, MTTR desc y fallos desc (botones
   de cabecera de Ant Design `Table`).
7. **Roles** (HU-08-CA11; clarify Q5): `@PreAuthorize("hasRole('RESPONSABLE_FIABILIDAD')")`
   en la clase del controlador; el frontend protege la ruta con
   `RutaProtegida roles={['RESPONSABLE_FIABILIDAD']}` y el menú solo lo muestra a ese rol.
8. **Rendimiento** (HU-08-CA12): con decenas de activos y cientos de averías, la consulta es
   una única pasada por periodo (sin N+1 hacia otras specs); se acepta calcular en memoria
   (los volúmenes son pequeños); objetivo < 2 s.
9. **Dependencias entre specs**: el servicio solo llama a métodos ya firmados en
   `servicios-entre-modulos.md`; las pruebas usan `@MockitoBean` para `AveriasService` y
   `ActivosService` (patrón 004/005/006) y crean sus averías/activos de prueba en BD de test
   cuando hace falta el dato real.

## Trazabilidad

| Criterio | Backend | Frontend |
|---|---|---|
| HU-08-CA1, CA2, CA3 | `GET /api/indicadores/activos` (MTBF/MTTR, nulos) | `IndicadoresActivosVista` |
| HU-08-CA4 | sin orden | orden por defecto y reordenación |
| HU-08-CA5 | validación de fechas 400 | selector de periodo |
| HU-08-CA6, CA7 | `GET /api/indicadores/lineas` | `IndicadorLineasVista` |
| HU-08-CA8 | limitación por alta/baja | — |
| HU-08-CA9 | desglose por avería | modal/expandible |
| HU-08-CA10 | MTTR solo resueltas | — |
| HU-08-CA11, CA12 | `@PreAuthorize`, pruebas de tiempo | `RutaProtegida`, pruebas de render |

## Validación

`quickstart.md` con recorrido del responsable de fiabilidad (periodo por defecto, cambio de
periodo, ordenación, desglose) y comprobaciones API con curl (incluido 403 con otro rol).
Sin «NEEDS CLARIFICATION» pendientes.

## Seguimiento de complejidad

No hay incumplimientos de la constitución que justificar.

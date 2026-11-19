# Contrato: módulo `activos` (spec-001 y lecturas de spec-002)

Responsable: Izan Ruzafa. Convenciones en `00-convenciones-api.md`.
ADMIN = `ADMIN_DATOS_MAESTROS`; PLAN = `PLANIFICADOR`; TEC = `TECNICO`.

## Plantas y líneas (spec-001)

| Método y ruta | Roles | Entrada → Respuesta | Errores | Criterios |
|---|---|---|---|---|
| `GET /api/plantas` | autenticado | → `[{id, nombre}]` | | CA14 |
| `POST /api/plantas` | ADMIN | `{nombre}` → 201 planta | 400, 409 nombre repetido | CA1, CA13 |
| `PUT /api/plantas/{id}` | ADMIN | `{nombre}` → 200 | 400, 404, 409 | CA13 |
| `DELETE /api/plantas/{id}` | ADMIN | → 204 | 409 «tiene líneas» | CA5 |
| `GET /api/lineas?plantaId=` | autenticado | → `[{id, nombre, plantaId}]` | | CA14 |
| `POST /api/lineas` | ADMIN | `{plantaId, nombre}` → 201 | 400, 404 planta, 409 | CA1 |
| `PUT /api/lineas/{id}` | ADMIN | `{nombre}` → 200 | 400, 404, 409 | |
| `DELETE /api/lineas/{id}` | ADMIN | → 204 | 409 «tiene activos» | CA5 |

## Activos (spec-001)

| Método y ruta | Roles | Entrada → Respuesta | Errores | Criterios |
|---|---|---|---|---|
| `GET /api/activos/arbol` | autenticado | → árbol `[{planta, lineas:[{linea, activos:[ActivoResumen]}]}]` | | CA1, CA14 |
| `GET /api/activos?texto=&incluirBaja=false&lineaId=` | autenticado | → `[ActivoResumen]` (búsqueda por código o nombre; la usan 006 y 007) | | |
| `GET /api/activos/{id}` | autenticado | → `ActivoDetalle` | 404 | CA4, CA10, CA14 |
| `POST /api/activos` | ADMIN | `{codigo, nombre, tipoId, lineaId, ubicacion}` → 201 | 400 `campos`, 409 código existe | CA1–CA3 |
| `PUT /api/activos/{id}` | ADMIN | `{nombre, tipoId, lineaId, ubicacion}` → 200 `ActivoDetalle` (+ `avisos` si cambia el tipo y tiene planes activos) | 400, 404, 409 si de baja | CA4, CA15 |
| `DELETE /api/activos/{id}` | ADMIN | → 200 `{resultado: "BORRADO" \| "DADO_DE_BAJA", avisos}` (`avisos` con las órdenes abiertas que quedan) | 404, 409 si ya está de baja | CA6, CA7 |
| `POST /api/activos/{id}/reactivacion` | ADMIN | → 200 `ActivoDetalle` (estado OPERATIVO, `fechaBaja` nula) | 404, 409 si no está de baja | CA16 |

`ActivoResumen` = `{id, codigo, nombre, tipo:{id,nombre}, estado, ubicacion}`.
`ActivoDetalle` = resumen + `{planta:{id,nombre}, linea:{id,nombre}, horasUso, fechaAlta,
fechaBaja, repuestos:[RepuestoDto]}`.

## Tipos de activo (spec-001)

| Método y ruta | Roles | Entrada → Respuesta | Errores | Criterios |
|---|---|---|---|---|
| `GET /api/tipos-activo` | autenticado | → `[{id, nombre, numActivos}]` | | CA8 |
| `POST /api/tipos-activo` | ADMIN | `{nombre}` → 201 | 400, 409 repetido | CA8 |
| `PUT /api/tipos-activo/{id}` | ADMIN | `{nombre}` → 200 | 400, 404, 409 | |
| `DELETE /api/tipos-activo/{id}` | ADMIN | → 204 | 409 «lo usan N activos» | CA9 |

## Repuestos (spec-001)

| Método y ruta | Roles | Entrada → Respuesta | Errores | Criterios |
|---|---|---|---|---|
| `GET /api/repuestos` | autenticado | → `[RepuestoDto]` | | |
| `POST /api/repuestos` | ADMIN | `{codigo, nombre, unidadMedida}` → 201 | 400, 409 código existe | CA11 |
| `PUT /api/repuestos/{id}` | ADMIN | `{nombre, unidadMedida}` → 200 | 400, 404 | |
| `DELETE /api/repuestos/{id}` | ADMIN | → 200 `{activosAfectados, avisos}` (también borra sus vínculos con activos) | 404, 409 «tiene consumos» | CA17, CA18 |
| `PUT /api/activos/{id}/repuestos/{repuestoId}` | ADMIN | → 204 (idempotente: no duplica) | 404, 409 si el activo está de baja | CA10, CA15 |
| `DELETE /api/activos/{id}/repuestos/{repuestoId}` | ADMIN | → 204 (consumos se conservan) | 404, 409 si el activo está de baja | CA12, CA15 |
| `GET /api/activos/{id}/repuestos` | autenticado | → `[RepuestoDto]` (los que ofrece 005) | 404 | CA10 |

`RepuestoDto` = `{id, codigo, nombre, unidadMedida}`.

## Lecturas de contador (spec-002, dentro del módulo `activos`)

| Método y ruta | Roles | Entrada → Respuesta | Errores | Criterios |
|---|---|---|---|---|
| `GET /api/activos/{id}/lecturas` | PLAN, TEC | → `[{fechaHora, valorHoras, usuario: {id, nombre}}]` (más reciente primero; `nombre` = `nombreCompleto`, vía `UsuariosService.obtener`, U1) | 404 | |
| `POST /api/activos/{id}/lecturas` | PLAN, TEC | `{valorHoras}` → 201 `{horasUso}` | 400 «el contador no puede disminuir», 409 activo de baja | HU-02-CA5, CA6 |

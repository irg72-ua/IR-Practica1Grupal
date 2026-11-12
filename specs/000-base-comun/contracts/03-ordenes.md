# Contrato: módulo `ordenes` (spec-003 y spec-004)

Convenciones en `00-convenciones-api.md`. PLAN = `PLANIFICADOR`; TEC = `TECNICO`.

## Gestión de órdenes y carga (spec-003, Izan Ruzafa) — prefijo `/api/ordenes`

| Método y ruta | Roles | Entrada → Respuesta | Errores | Criterios |
|---|---|---|---|---|
| `POST /api/ordenes/generacion` | PLAN | → 200 `{ordenesCreadas:[OrdenResumen], planesRevisados, planesConOrdenAbierta, avisos:[String]}` (`avisos`: sobrecarga de un técnico o «sin técnico activo») | | HU-03-CA1–CA5, CA15–CA17 |
| `GET /api/ordenes?semana=2026-10-19&estado=&tecnicoId=&sinTecnico=` | PLAN | → página de `OrdenResumen` (por defecto no cerradas; `semana` = cualquier fecha de la semana) | 400 | CA6 |
| `GET /api/ordenes/{id}` | PLAN | → `OrdenDetalle` | 404 | |
| `GET /api/ordenes/carga?semana=2026-10-19` | PLAN | → `[{tecnico:{id,nombreCompleto}, horasProgramadas, capacidad, porcentaje, numOrdenes}]` | 400 | CA6 |
| `PATCH /api/ordenes/{id}` | PLAN | `{fechaProgramada?, tecnicoId?, duracionEstimadaHoras?}` → 200 `OrdenResumen` + `avisos` (sobrecarga) | 404 si no existe; 409 si no está PENDIENTE; 409 si el activo está de baja (solo se puede cancelar); 400: fecha fuera de [hoy, hoy + 365], técnico inexistente, inactivo o sin rol TECNICO, duración fuera de (0, 40] h o con más de 2 decimales, petición sin cambios | CA7–CA11, CA18, CA22 |
| `POST /api/ordenes/{id}/cancelacion` | PLAN | `{motivo}` → 200 (también si el activo está de baja) | 400 sin motivo, 409 no PENDIENTE | CA12, CA22 |

Todos devuelven 403 a TEC, RESPONSABLE_FIABILIDAD y ADMIN_DATOS_MAESTROS (HU-03-CA13).

## Mis órdenes (spec-004, Francisco Torres) — prefijo `/api/mis-ordenes`

| Método y ruta | Roles | Entrada → Respuesta | Errores | Criterios |
|---|---|---|---|---|
| `GET /api/mis-ordenes?filtro=TODAS\|HOY\|SEMANA&pagina=&tamano=` | TEC | → página de `OrdenResumen` del usuario actual, PENDIENTE/EN_CURSO, ordenada prioridad desc. y fecha asc. | 400 filtro | HU-04-CA1–CA6, CA8 |
| `GET /api/mis-ordenes/{id}` | TEC | → `OrdenDetalle` | 403 si es de otro técnico, 404 | CA7, CA9 |

Los demás roles reciben 403 (HU-04-CA10). `HOY` incluye las retrasadas.

## DTO compartidos (los usan también 005, 006 y 007)

`OrdenResumen` = `{id, tipo, descripcion, prioridad, estado, fechaProgramada,
duracionEstimadaHoras, retrasada, activoDeBaja, tecnico:{id,nombreCompleto}|null, activo:{id,
codigo, nombre, ubicacion, linea:{id,nombre}, planta:{id,nombre}}}`. `activoDeBaja` (boolean,
calculado: `activo.estado == DE_BAJA`) es un campo nuevo de spec-003 (HU-03-CA22) y compatible
hacia atrás.

`OrdenDetalle` = `OrdenResumen` + `{planId, motivoCancelacion, checklist:[{posicion, texto,
critico}], repuestosActivo:[RepuestoDto], averia: {id, descripcion, gravedad, fechaDeteccion,
estado}|null}`.

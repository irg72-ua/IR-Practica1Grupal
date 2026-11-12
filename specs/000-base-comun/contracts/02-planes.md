# Contrato: módulo `planes` (spec-002)

Responsable: Izan Ruzafa. Convenciones en `00-convenciones-api.md`. PLAN = `PLANIFICADOR`.

## Planes preventivos

| Método y ruta | Roles | Entrada → Respuesta | Errores | Criterios |
|---|---|---|---|---|
| `GET /api/planes?activoId=` | PLAN | → `[PlanDto]` | 404 activo | HU-02-CA11 |
| `GET /api/planes/{id}` | PLAN | → `PlanDto` + `checklist:[PuntoDto]` | 404 | CA7 |
| `POST /api/planes` | PLAN | `PlanEntrada` → 201 `PlanDto` (+ `avisos` si el tipo no tiene checklist) | 400 `campos`, 409 activo de baja | CA1–CA4, CA12 |
| `PUT /api/planes/{id}` | PLAN | `PlanEntrada` (sin `activoId`) → 200 | 400, 404, 409 activo de baja | CA9, CA13, CA19, CA20 |
| `POST /api/planes/{id}/desactivacion` | PLAN | → 200 `PlanDto` (estado INACTIVO) | 404 | CA10 |
| `POST /api/planes/{id}/activacion` | PLAN | → 200 | 404, 409 activo de baja | CA13 |

`PlanEntrada` = `{activoId, descripcion, tipoPeriodicidad: "TIEMPO"|"HORAS", intervalo,
fechaInicio (solo TIEMPO), duracionEstimadaHoras, prioridad: "ALTA"|"MEDIA"|"BAJA"}`.
Para HORAS, `horasReferencia` la toma el servicio de `activo.horasUso` (HU-02-CA4).

`PlanDto` = `{id, activo:ActivoResumen, descripcion, tipoPeriodicidad, intervalo,
fechaInicio, horasReferencia, duracionEstimadaHoras, prioridad, estado, fechaUltimaEjecucion,
proximaFecha (TIEMPO), proximasHoras y horasRestantes (HORAS), suspendido}`.
`suspendido` (calculado) es `true` si el plan está ACTIVO y su activo está de baja
(HU-02-CA13): no genera órdenes ni se puede modificar o activar (409), pero sí desactivar.

## Checklist por tipo de activo

| Método y ruta | Roles | Entrada → Respuesta | Errores | Criterios |
|---|---|---|---|---|
| `GET /api/checklists/{tipoActivoId}` | PLAN | → `[PuntoDto]` vigentes, por `posicion` | 404 | CA7 |
| `POST /api/checklists/{tipoActivoId}/puntos` | PLAN | `{texto, critico}` → 201 (se añade al final) | 400, 404 | CA7 |
| `PUT /api/checklists/{tipoActivoId}/puntos/{puntoId}` | PLAN | `{texto, critico}` → 200 | 400, 404 | CA8 |
| `DELETE /api/checklists/{tipoActivoId}/puntos/{puntoId}` | PLAN | → 204 (`vigente=false`) | 404 | CA8 |
| `PUT /api/checklists/{tipoActivoId}/orden` | PLAN | `[puntoId, …]` en el nuevo orden → 200 | 400 si faltan o sobran ids | CA7 |

`PuntoDto` = `{id, posicion, texto, critico}`.

Todos los endpoints de modificación devuelven 403 a TEC, RESPONSABLE_FIABILIDAD y
ADMIN_DATOS_MAESTROS (HU-02-CA12).

# Contrato: módulo `averias` (spec-006)

Responsable: Francisco Torres. Convenciones en `00-convenciones-api.md`.
PLAN = `PLANIFICADOR`; TEC = `TECNICO`.

## Averías

| Método y ruta | Roles | Entrada → Respuesta | Errores | Criterios |
|---|---|---|---|---|
| `POST /api/averias` | TEC, PLAN | `{activoId, descripcion, gravedad, fechaDeteccion?}` → 201 `AveriaDto` (+ `avisos` si el activo ya tenía otra abierta) | 400 `campos` o fecha futura, 409 activo de baja | HU-06-CA1–CA6, CA9 |
| `GET /api/averias/mias` | TEC, PLAN | → `[AveriaDto]` del usuario actual, más recientes primero | | CA10 |
| `GET /api/averias/{id}` | TEC (solo las suyas), PLAN | → `AveriaDto` | 403, 404 | |

Los activos ofrecidos en el formulario se piden a `GET /api/activos?incluirBaja=false`
(contrato 01); RESPONSABLE_FIABILIDAD y ADMIN_DATOS_MAESTROS reciben 403 al reportar (CA11).

`AveriaDto` = `{id, activo:ActivoResumen, descripcion, gravedad, fechaDeteccion, estado,
fechaResolucion, reportadaPor:{id,nombreCompleto}, ordenCorrectiva:{id, estado,
prioridad}}`.

## Avisos urgentes

| Método y ruta | Roles | Entrada → Respuesta | Errores | Criterios |
|---|---|---|---|---|
| `GET /api/avisos/no-leidos/total` | PLAN | → `{total}` (el frontend lo consulta al entrar y cada 30 s) | | CA7 |
| `GET /api/avisos?soloNoLeidos=false` | PLAN | → `[AvisoDto]`, más recientes primero | | CA7 |
| `POST /api/avisos/{id}/lectura` | PLAN | → 200 `AvisoDto` (idempotente) | 404 | CA8 |

Los demás roles reciben 403 (CA12).

`AvisoDto` = `{id, fechaHora, leido, leidoPor, averia:{id, descripcion, gravedad,
fechaDeteccion}, activo:{id, codigo, nombre, ubicacion, linea, planta}, ordenCorrectivaId}`.

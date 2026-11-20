# Contrato: módulo `ejecucion` (spec-005)

Responsable: Francisco Torres. Convenciones en `00-convenciones-api.md`.
Todas las rutas: rol `TECNICO` y, además, la orden debe estar asignada al usuario actual
(si no, 403, HU-05-CA12). `{ordenId}` identifica la orden y su registro (1:1).

| Método y ruta | Entrada → Respuesta | Errores | Criterios |
|---|---|---|---|
| `GET /api/ejecuciones/{ordenId}` | → `EjecucionDto` (404 si no se ha iniciado) | 403, 404 | |
| `POST /api/ejecuciones/{ordenId}/inicio` | → 201 `EjecucionDto` (orden EN_CURSO, `inicio` = ahora) | 409 no PENDIENTE o cerrada | HU-05-CA1, CA13 |
| `PUT /api/ejecuciones/{ordenId}/puntos/{posicion}` | `{resultado: "HECHO"\|"NO_APLICA", observacion?}` → 200 | 400 NO_APLICA sin observación o en crítico, 409 no EN_CURSO | CA4, CA13 |
| `DELETE /api/ejecuciones/{ordenId}/puntos/{posicion}` | → 204 (desmarcar) | 409 | |
| `POST /api/ejecuciones/{ordenId}/consumos` | `{repuestoId, cantidad}` → 201 `ConsumoDto` | 400 cantidad ≤ 0 o repuesto no vinculado al activo, 409 | CA6–CA8 |
| `DELETE /api/ejecuciones/{ordenId}/consumos/{consumoId}` | → 204 | 404, 409 | CA9 |
| `POST /api/ejecuciones/{ordenId}/cierre` | `{minutosEmpleados, observaciones?, lecturaHoras?, confirmarExceso?}` → 200 `EjecucionDto` | 400 tiempo ≤ 0 o puntos sin marcar/críticos sin hacer (`campos` lista los puntos), 409 PENDIENTE («iníciela antes») o cerrada; 400 con código `CONFIRMACION_REQUERIDA` si minutos > 3 × estimado y `confirmarExceso` no es true | CA2, CA3, CA5, CA10, CA11, CA14 |

`EjecucionDto` = `{ordenId, estadoOrden, inicio, fin, minutosEmpleados, observaciones,
tecnicoNombre, planPorHoras, puntos:[{posicion, texto, critico, resultado|null, observacion}],
consumos:[ConsumoDto]}`. `planPorHoras` (boolean, calculado: orden preventiva cuyo plan es por
horas) indica si el cierre admite `lecturaHoras`; añadido el 2026-11-19 (acuerdo R4 de
`memoria/integracion-main.md` §12), compatible hacia atrás.
`ConsumoDto` = `{id, repuesto:RepuestoDto, cantidad}`.

Efectos del cierre (en una transacción, a través de servicios de otros módulos, ver
`servicios-entre-modulos.md`): orden → COMPLETADA; si es preventiva, el plan actualiza su
última ejecución (y se registra `lecturaHoras` si llega); si es correctiva, la avería pasa a
RESUELTA con `fechaResolucion = fin` y el activo vuelve a OPERATIVO si no le quedan averías
abiertas.

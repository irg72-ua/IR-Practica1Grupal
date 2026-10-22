# Contrato: histórico de intervenciones (spec-007, módulo `indicadores.historico`)

Responsable: Izan Ruzafa. Convenciones en `00-convenciones-api.md`.
Roles de todos los endpoints: `PLANIFICADOR` y `RESPONSABLE_FIABILIDAD`; los demás, 403
(HU-07-CA12, CA13). La búsqueda del activo usa `GET /api/activos?texto=&incluirBaja=true`
(contrato 01).

| Método y ruta | Entrada → Respuesta | Errores | Criterios |
|---|---|---|---|
| `GET /api/historico/activos/{activoId}?tipo=PREVENTIVA\|CORRECTIVA&desde=&hasta=&pagina=&tamano=` | → `{activo:ActivoResumen, averiasAbiertas:[AveriaDto], intervenciones: página de IntervencionResumen}` | 400 rango inválido (`desde > hasta`), 404 | HU-07-CA1–CA5, CA8–CA10 |
| `GET /api/historico/activos/{activoId}/resumen?tipo=&desde=&hasta=` | → `{numPreventivas, numCorrectivas, averiasPorGravedad:{BAJA,MEDIA,ALTA,CRITICA}, repuestosMasConsumidos:[{repuesto:RepuestoDto, cantidadTotal}] (máx. 3)}` | 400, 404 | CA11 |
| `GET /api/historico/intervenciones/{ordenId}` | → `IntervencionDetalle` | 404, 409 si la orden no está cerrada | CA6, CA7 |

- Solo órdenes COMPLETADAS y CANCELADAS; orden descendente por `fechaIntervencion` =
  `fin` del registro (completadas) o `fechaCancelacion` (canceladas). El filtro de fechas
  incluye ambos días.

`IntervencionResumen` = `{ordenId, tipo, estado, fechaIntervencion, tecnicoNombre,
minutosEmpleados, origen:{planId, descripcionPlan}|{averiaId, gravedad}, motivoCancelacion}`.

`IntervencionDetalle` = `IntervencionResumen` + `{inicio, fin, observaciones,
puntos:[{posicion, texto, critico, resultado, observacion}], consumos:[ConsumoDto],
averia:{descripcion, gravedad, fechaDeteccion, fechaResolucion}|null}`.

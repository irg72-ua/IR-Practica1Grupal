# Contrato: histórico de intervenciones (spec-007, módulo `indicadores.historico`)

Responsable: Izan Ruzafa. Convenciones en `00-convenciones-api.md`.
Roles de todos los endpoints: `PLANIFICADOR` y `RESPONSABLE_FIABILIDAD`; los demás, 403
(HU-07-CA12, CA13). La búsqueda del activo usa `GET /api/activos?texto=&incluirBaja=true`
(contrato 01).

| Método y ruta | Entrada → Respuesta | Errores | Criterios |
|---|---|---|---|
| `GET /api/historico/activos/{activoId}?tipo=PREVENTIVA\|CORRECTIVA&desde=&hasta=&pagina=&tamano=` | → `{activo:ActivoHistorico, averiasAbiertas:[AveriaDto], intervenciones: página de IntervencionResumen}` | 400 (ver «Filtros»), 404 | HU-07-CA1–CA5, CA8–CA10, CA14–CA17 |
| `GET /api/historico/activos/{activoId}/resumen?tipo=&desde=&hasta=` | → `{numPreventivas, numCorrectivas, averiasPorGravedad:{BAJA,MEDIA,ALTA,CRITICA}, repuestosMasConsumidos:[{repuesto:RepuestoDto, cantidadTotal}] (máx. 3)}` (ver «Resumen») | 400, 404 | CA11, CA14 |
| `GET /api/historico/intervenciones/{ordenId}` | → `IntervencionDetalle` | 404, 409 si la orden no está cerrada | CA6, CA7, CA21 |

- Solo órdenes COMPLETADAS y CANCELADAS; orden descendente por `fechaIntervencion` =
  `fin` del registro (completadas) o `fechaCancelacion` (canceladas). El filtro de fechas
  incluye ambos días.
- **Filtros** (B3 de spec-007): `tipo`, `desde` y `hasta` son opcionales e independientes (rango
  abierto por un lado; `desde = hasta` vale; se admiten fechas futuras) y se comparan con
  `fechaIntervencion`. `tamano` por defecto 20. **400** `VALIDACION`, con `campos` indicando el
  parámetro, si `desde > hasta`, `tipo` desconocido, fecha mal formada (`yyyy-MM-dd`), `pagina`
  negativa o `tamano` fuera de 1–100.
- **Resumen** (B2 de spec-007): se calcula sobre las intervenciones **COMPLETADAS** que cumplen
  el filtro (las canceladas no cuentan). `averiasPorGravedad` = averías de origen de esas
  correctivas (las 4 claves siempre presentes). `repuestosMasConsumidos` = los 3 de mayor
  `cantidadTotal` en esas intervenciones, desempatados por `codigo`.
- **Activos de baja** (B5 de spec-007): su histórico es igual que el de uno operativo. Las
  órdenes no cerradas nunca son intervenciones; las averías abiertas (`estado = ABIERTA`) van
  aparte en `averiasAbiertas`.

`ActivoHistorico` = `ActivoResumen` + `{fechaBaja|null, linea:{id, nombre}, planta:{id,
nombre}}` (cabecera con la marca «De baja» y su fecha; B5 de spec-007).

`IntervencionResumen` = `{ordenId, tipo, estado, fechaIntervencion, tecnicoNombre,
minutosEmpleados, origen:{planId, descripcionPlan}|{averiaId, gravedad}, motivoCancelacion}`.

`IntervencionDetalle` = `IntervencionResumen` + `{inicio, fin, observaciones,
puntos:[{posicion, texto, critico, resultado, observacion}], consumos:[ConsumoDto],
averia:{descripcion, gravedad, fechaDeteccion, fechaResolucion}|null}`.

**Canceladas** (B4 de spec-007): `fechaIntervencion = fechaCancelacion`; `tecnicoNombre` = nombre
actual del técnico asignado o `null` (en pantalla, «Sin técnico»); `minutosEmpleados = null`. En
su `IntervencionDetalle`, `inicio`, `fin` y `observaciones` son `null` y `puntos` y `consumos`
van vacíos (con `averia` si es correctiva, que sigue ABIERTA).

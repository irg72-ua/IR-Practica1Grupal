# Contrato: indicadores de fiabilidad (spec-008, módulo `indicadores.fiabilidad`)

Responsable: Francisco Torres. Convenciones en `00-convenciones-api.md`.
Roles: `RESPONSABLE_FIABILIDAD` y `PLANIFICADOR`; los demás, 403 (HU-08-CA11, CA12).
Definiciones de fallo, horas de alta, MTBF y MTTR en `data-model.md` §2 (módulo
`indicadores`).

Parámetros comunes: `desde`, `hasta` (fechas; por defecto los últimos 12 meses hasta hoy),
`plantaId` opcional. 400 si `desde > hasta` o `hasta` es futura (HU-08-CA9).

| Método y ruta | Respuesta | Criterios |
|---|---|---|
| `GET /api/indicadores/activos?desde=&hasta=&plantaId=&lineaId=` | `{periodo:{desde,hasta}, filas:[IndicadorActivo]}` | HU-08-CA1–CA5, CA8, CA10 |
| `GET /api/indicadores/lineas?desde=&hasta=&plantaId=` | `{periodo, filas:[IndicadorLinea]}` (sin líneas vacías) | CA6, CA8, CA10 |

El desglose de una línea (CA7) es `GET /api/indicadores/activos?lineaId=…`. La ordenación de
la tabla (CA5) se hace en el frontend con los valores ya calculados por el backend (no es
lógica de negocio); los nulos se ordenan al final.

`IndicadorActivo` = `{activo:{id, codigo, nombre, estado}, linea:{id,nombre},
planta:{id,nombre}, horasAlta, fallos, averiasAbiertas, mtbfHoras|null, mttrHoras|null,
mtbfTexto, mttrTexto}`. `mtbfTexto`/`mttrTexto` llevan el número formateado con un decimal o
«Sin fallos en el periodo» / «Sin datos» (HU-08-CA3).

`IndicadorLinea` = `{linea:{id,nombre}, planta:{id,nombre}, numActivos, horasAlta, fallos,
averiasAbiertas, mtbfHoras|null, mttrHoras|null, mtbfTexto, mttrTexto}`.

# Quickstart de validación: spec-005 (Ejecución de órdenes)

Guía de validación de la historia HU-05. El arranque general y los usuarios de prueba están en
[`specs/000-base-comun/quickstart.md`](../000-base-comun/quickstart.md) y en el `README.md`;
aquí solo lo que toca a esta spec.

## 1. Arranque

```powershell
docker compose up --build
```

Backend listo cuando el log muestra `Started MantenimientoApplication`; la aplicación está en
<http://localhost:8080>. Los datos de ejemplo incluyen **OT-a** (preventiva PENDIENTE de
`tecnico1`) y **OT-d** (preventiva EN_CURSO de `tecnico2` con 1 punto hecho y 1 consumo), que
son las que usa esta validación.

## 2. Pruebas automatizadas (en contenedores)

```powershell
# Pruebas de EjecucionTest (HU-05-CA1…CA14)
docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest=EjecucionTest

# Backend completo
docker compose --profile test run --rm backend-test

# Frontend
docker compose --profile test run --rm frontend-test

# Al terminar
docker compose --profile test down
```

## 3. Recorrido manual de los criterios

Con sesión de `tecnico1` / `demo1234`:

| # | Acción | Esperado | CA |
|---|---|---|---|
| V1 | Desde «Mis órdenes», abrir OT-a y pulsar «Iniciar» | Navega a `/ejecucion/ordenes/{id}`; la orden pasa a EN_CURSO con hora de inicio | CA1 |
| V2 | Marcar los 3 puntos como «hecho» | Cada punto queda marcado; los críticos no admiten «no aplica» | CA2, CA3 |
| V3 | Marcar un punto no crítico como «no aplica» sin observación | El sistema pide la observación antes de aceptar | CA4 |
| V4 | Añadir 2 ud. de un repuesto vinculado al activo; intentar añadir uno no vinculado o cantidad 0 | El consumo queda registrado; los inválidos se rechazan | CA6, CA7, CA8 |
| V5 | Quitar un consumo | Deja de figurar | CA9 |
| V6 | Cerrar con 90 minutos y observaciones | Orden COMPLETADA con fin, tiempo y resultado de cada punto | CA2 |
| V7 | Con OT de otro técnico (URL directa) | 403 «acceso denegado» | CA12 |
| V8 | Intentar iniciar una orden ya completada o cerrar una PENDIENTE | 409 con el mensaje correspondiente («iníciela antes») | CA13, CA14 |
| V9 | Cerrar con tiempo ≤ 0 o dejando puntos críticos sin marcar | 400 con el detalle de los puntos que faltan | CA3, CA5 |
| V10 | Cerrar una preventiva cuyo plan es por horas | Pregunta por la lectura de contador; el plan actualiza su próxima intervención | CA10 |
| V11 | Cerrar una correctiva (p. ej. OT-e tras asignarla) | La avería pasa a RESUELTA con la hora de fin y el activo vuelve a OPERATIVO | CA11 |

### Resultado del recorrido (2026-11-12): bloqueado por spec-003

Pila recién cargada con `main` (spec-001 y spec-002) y spec-004 fusionadas en la rama. Con
`tecnico1`, «Iniciar» en el detalle de la orden #3 lleva a `/ejecucion/ordenes/3` (la ruta
existe), pero `GET /api/ejecuciones/3` devuelve **500**: `OrdenesService.obtener` sigue siendo
el stub de Fase 0 («Pendiente de spec-003», log del backend). V1–V11 se recorrerán cuando
spec-003 esté en `main`. Hasta entonces, los criterios se verifican con `EjecucionTest` (26
pruebas) y `EjecucionOrdenPagina.test.jsx` (14 pruebas).

### Resultado del recorrido (2026-11-12, tras entrar spec-003 en `main`)

Pila recién cargada (`down -v` + `up --build -d`). En los datos de ejemplo, OT-a es la orden #1
(CNV-01, plan por tiempo, 3 puntos, 2 de ellos críticos) y la orden #2 es de un plan por horas
(CMP-02).

| # | Resultado | Estado |
|---|---|---|
| V1 | `tecnico1`: «Iniciar» en el detalle abre `/ejecucion/ordenes/1`; «Iniciar ejecución» → EN CURSO con hora de inicio | OK (el formato de la hora se corrigió en T034) |
| V2 | Los 3 puntos marcados como «Hecho»; en los críticos, «No aplica» está deshabilitado | OK |
| V3 | «No aplica» en el punto 2 abre el diálogo y «Guardar» sigue deshabilitado sin observación | OK |
| V4 | Solo se ofrecen los 3 repuestos de CNV-01; cantidad 0 → «La cantidad debe ser mayor que 0»; 2 kg de GRS-EP2 registrados. Por API, FLT-ACE (no vinculado) → 400 `campos.repuestoId` | OK |
| V5 | Quitar el consumo de RD-6204 → desaparece. Al recargar la página se conservan las marcas y los consumos (caso límite) | OK |
| V6 | Cierre con 90 min y observaciones → «Orden #1 completada»; en la base de datos: COMPLETADA, `tecnico_nombre`, 90 min, observaciones, 3 × HECHO, 2,00 de GRS-EP2 y plan con `fecha_ultima_ejecucion` = hoy | OK |
| V7 | `tecnico1` en `/ejecucion/ordenes/4` (de `tecnico2`): «La orden no está asignada al técnico actual.»; por API, 403 en `GET` e `inicio` | OK |
| V8 | Por API: iniciar o cerrar la #1 (completada) → 409 «La orden está cerrada…»; cerrar la #3 (pendiente) → 409 «…iníciela antes de cerrarla.» | OK |
| V9 | Cerrar sin tiempo → el formulario lo pide; con 30 min y puntos sin marcar → lista de los 3 puntos pendientes (2 críticos) | OK |
| V10 | Orden #2 (plan por horas), por API: cierre con `lecturaHoras` 2185,5 → `horas_uso` de CMP-02 = 2185,50 y plan con `horas_ultima_ejecucion` = 2185,50 y fecha de hoy | OK |
| V11 | `tecnico2`, orden #6 (correctiva): el cierre da 500 «Pendiente de spec-006» (`AveriasService.resolverPorOrden`); la transacción se deshace y la orden sigue EN_CURSO | Pendiente de spec-006 (T035). **Hecho el 2026-11-12** en la rama `spec-006` (su quickstart V12): avería RESUELTA con `fechaResolucion` = fin y activo OPERATIVO |

## 4. Comprobaciones API directas (opcional)

```powershell
# Login (guarda la cookie JSESSIONID)
curl.exe -c cookies.txt -X POST http://localhost:8080/api/auth/login `
  -H "Content-Type: application/json" -d '{"usuario":"tecnico1","contrasena":"demo1234"}'

# Estado actual de la ejecución de OT-a (404 si no existe aún)
curl.exe -b cookies.txt http://localhost:8080/api/ejecuciones/{ordenId}

# Iniciar, marcar un punto, añadir consumo y cerrar
curl.exe -b cookies.txt -X POST http://localhost:8080/api/ejecuciones/{ordenId}/inicio
curl.exe -b cookies.txt -X PUT http://localhost:8080/api/ejecuciones/{ordenId}/puntos/1 `
  -H "Content-Type: application/json" -d '{"resultado":"HECHO"}'
curl.exe -b cookies.txt -X POST http://localhost:8080/api/ejecuciones/{ordenId}/consumos `
  -H "Content-Type: application/json" -d '{"repuestoId":1,"cantidad":2}'
curl.exe -b cookies.txt -X POST http://localhost:8080/api/ejecuciones/{ordenId}/cierre `
  -H "Content-Type: application/json" -d '{"minutosEmpleados":90}'

# 403 con la orden de otro técnico; 409 al iniciar dos veces
curl.exe -b cookies.txt -X POST http://localhost:8080/api/ejecuciones/{otraOrdenId}/inicio
```

## 5. Criterios de terminación

- Todas las pruebas de `EjecucionTest` y de `modulos/ejecucion/*.test.jsx` en verde en
  contenedores.
- Recorrido V1–V11 sin errores en consola del navegador.
- `tasks.md` con todas las tareas en estado real.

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

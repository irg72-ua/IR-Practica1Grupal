# Quickstart de validación: spec-006 (Reporte de averías)

Guía de validación de la historia HU-06. Arranque general y usuarios:
[`specs/000-base-comun/quickstart.md`](../000-base-comun/quickstart.md).

## 1. Arranque

```powershell
docker compose up --build
```

Datos útiles: activo `activo1` (OPERATIVO) para reportar; `tecnico1/demo1234` y
`planificador/demo1234`.

## 2. Pruebas automatizadas (en contenedores)

```powershell
docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest=AveriasTest
docker compose --profile test run --rm backend-test
docker compose --profile test run --rm frontend-test
docker compose --profile test down
```

## 3. Recorrido manual (HU-06-CA1…CA12)

Con sesión de `tecnico1` (contraseña de prueba `demo1234`):

| # | Acción | Esperado | CA |
|---|---|---|---|
| V1 | «Reportar avería»: activo OPERATIVO, gravedad MEDIA y descripción | Avería registrada; el activo pasa a EN_AVERIA; se muestra la orden correctiva creada (PENDIENTE, prioridad MEDIA, sin técnico) | CA1, CA2 |
| V2 | Enviar sin activo, sin descripción o sin gravedad | El formulario indica qué falta; por API, 400 con `campos` | CA3 |
| V3 | Detección hace 2 días / intentar una fecha futura | Se guarda esa fecha / no se puede elegir (por API, 400) | CA4 |
| V4 | Buscar un activo dado de baja en el selector | No aparece; por API, 409 | CA5 |
| V5 | Reportar otra avería sobre el mismo activo EN_AVERIA | Se registra y avisa de que ya tenía una avería abierta | caso límite |
| V6 | Reportar una CRITICA | Orden correctiva con prioridad CRITICA | CA6 |
| V7 | «Mis averías» | Sus averías con activo, gravedad, estado y orden correctiva | CA10 |

Con sesión de `planificador`:

| # | Acción | Esperado | CA |
|---|---|---|---|
| V8 | Entrar | La insignia de «Avisos» del menú muestra los no leídos; la bandeja, la CRITICA en rojo, la más reciente primero | CA7 |
| V9 | Marcar el aviso como leído y «Ver orden correctiva» | La insignia baja; se abre el detalle de la orden | CA8 |
| V10 | Una avería BAJA/MEDIA/ALTA | No aparece en la bandeja | CA9 |
| V11 | `GET /api/avisos` sin sesión, con `tecnico1` y `fiabilidad`; `POST /api/averias` con `fiabilidad` y `admin` | 401 / 403 | CA11, CA12 |
| V12 | (spec-005, T035) Cerrar la orden correctiva con el técnico asignado | La avería pasa a RESUELTA y el activo a OPERATIVO si no le quedan abiertas | HU-05-CA11 |

## 4. Comprobaciones API directas (opcional)

```powershell
curl.exe -c cookies.txt -X POST http://localhost:8080/api/auth/login `
  -H "Content-Type: application/json" -d '{"usuario":"tecnico1","contrasena":"demo1234"}'

curl.exe -b cookies.txt -X POST http://localhost:8080/api/averias `
  -H "Content-Type: application/json" `
  -d "{\"activoId\":1,\"descripcion\":\"Ruido en el eje principal del tornamesa\",\"gravedad\":\"CRITICA\"}"

curl.exe -b cookies.txt http://localhost:8080/api/averias/mias
# Con planificador: bandeja y lectura
curl.exe -b cookiesPlan.txt "http://localhost:8080/api/avisos?leidos=false"
curl.exe -b cookiesPlan.txt -X POST http://localhost:8080/api/avisos/{id}/lectura
```

## 5. Criterios de terminación

- `AveriasTest` y `AvisosPagina.test.jsx` en verde en contenedores.
- Recorrido V1–V9 sin errores en consola.
- `tasks.md` con estado real y `spec.md` en «Implementado».

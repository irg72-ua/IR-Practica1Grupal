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
| V8 | Menú «Avisos» | La bandeja muestra cuántos hay sin leer, la CRITICA en rojo, la más reciente primero | CA7 |
| V9 | Marcar el aviso como leído y seguir el enlace de su orden correctiva | El número sin leer baja; se abre «Órdenes y carga» | CA8 |
| V10 | Una avería BAJA/MEDIA/ALTA | No aparece en la bandeja | CA9 |
| V11 | `GET /api/avisos` sin sesión, con `tecnico1` y `fiabilidad`; `POST /api/averias` con `fiabilidad` y `admin` | 401 / 403 | CA11, CA12 |
| V12 | (spec-005, T035) Cerrar la orden correctiva con el técnico asignado | La avería pasa a RESUELTA y el activo a OPERATIVO si no le quedan abiertas | HU-05-CA11 |

### Resultado del recorrido (2026-11-12)

Pila recién cargada (`down -v` + `up --build -d`). En los datos: PRN-03 DE_BAJA, CNV-03 con una
avería abierta y 1 aviso sin leer.

| # | Resultado | Estado |
|---|---|---|
| V1 | `tecnico1`, CNV-02, MEDIA: «CNV-02 Cinta de secado queda en avería. Se ha creado la orden correctiva #17 (prioridad media, pendiente de asignar)»; en BD: activo EN_AVERIA, orden PENDIENTE, MEDIA, sin técnico | OK |
| V2 | Enviar vacío: «Elija el activo averiado» y «Describa la avería» (la gravedad viene marcada por defecto) | OK |
| V3 | Por API: hace 2 días → se guarda esa fecha; mañana → 400 `campos.fechaDeteccion` | OK |
| V4 | El selector ofrece 7 activos, sin PRN-03; por API, PRN-03 → 409 «El activo PRN-03 está dado de baja.» | OK |
| V5 | Por API, ALTA sobre CNV-03 (ya en avería) → 201 con `avisos` «El activo ya tenía otra avería abierta…» | OK |
| V6 | Por API, CRITICA sobre PRN-01 → correctiva #20 CRITICA y un aviso | OK |
| V7 | «Mis averías»: las 7 de `tecnico1`, la más reciente primero, con gravedad, estado y orden | OK |
| V8 | (repetido el 2026-11-13 con la versión final) ver la fila al final de la tabla | — |
| V9 | (repetido el 2026-11-13 con la versión final) ver la fila al final de la tabla | — |
| V10 | Las averías BAJA, MEDIA y ALTA del recorrido no generan aviso (BD: solo la #11 CRITICA tiene aviso) | OK |
| V11 | curl: sin sesión → 401 en `/api/avisos`; `tecnico1` → 403 en avisos (y 201 al reportar, crea una avería de prueba en CNV-02); `fiabilidad` y `admin` → 403 en ambos | OK |
| V12 | `tecnico1` inicia y cierra la correctiva #20 con 75 min: «Orden #20 completada · Fin: 12/11/2026 23:55»; en BD la avería #11 queda RESUELTA con `fecha_resolucion` = `fin` y PRN-01 vuelve a OPERATIVO (V11 de spec-005) | OK |
| V8 (versión final, 2026-11-13) | `planificador` en «Avisos»: «1 sin leer», CMP-02 en rojo y un aviso leído, el más reciente primero; el menú común no cambia | OK |
| V9 (versión final, 2026-11-13) | «Marcar como leído» → «Leído por Pablo Ortega» y «0 sin leer»; el enlace «Orden correctiva #5 en «Órdenes y carga»» abre `/ordenes` | OK |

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

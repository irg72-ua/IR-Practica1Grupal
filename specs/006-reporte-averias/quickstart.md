# Quickstart de validación: spec-006 (Reporte de averías)

Guía de validación de la historia HU-06. Arranque general y usuarios:
[`specs/000-base-comun/quickstart.md`](../000-base-comun/quickstart.md).

## 1. Arranque

```powershell
docker compose up --build
```

Datos útiles: activo `activo1` (OPERATIVO) para reportar; `tecnico1/demo1234` y
`planificador1/demo1234`.

## 2. Pruebas automatizadas (en contenedores)

```powershell
docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest=AveriasTest
docker compose --profile test run --rm backend-test
docker compose --profile test run --rm frontend-test
docker compose --profile test down
```

## 3. Recorrido manual (HU-06-CA1…CA13)

Con sesión de `tecnico1`:

| # | Acción | Esperado | CA |
|---|---|---|---|
| V1 | Desde el detalle del activo, «Reportar avería» con MEDIA y descripción válida | Avería registrada; activo pasa a EN_AVERIA; aparece en «Mis averías» | CA1, CA2 |
| V2 | Descripción con < 10 caracteres o sin activo | 400 con `campos` | CA3 |
| V3 | Detección en el pasado (hace 2 días) | Se guarda esa fecha | CA4 |
| V4 | Reportar CRITICA sobre activo OPERATIVO | Avería + aviso urgente + orden correctiva con prioridad CRITICA (CREADA) | CA5–CA8 |
| V5 | Reportar otra avería sobre el mismo activo EN_AVERIA | Se registra con aviso de «ya tiene avería abierta» | CA8 |

Con sesión de `planificador1`:

| # | Acción | Esperado | CA |
|---|---|---|---|
| V6 | Menú «Avisos» | Contador de no leídos; bandeja con la CRITICA en rojo | CA6, CA9 |
| V7 | Abrir el aviso | Marca como leído (uno solo, común a todos los planificadores); contador baja | CA12 |
| V8 | `GET /api/avisos` sin sesión o con rol TECNICO | 401 / 403 | CA10, CA11 |
| V9 | Rol ADMIN_DATOS_MAESTROS intenta reportar | 403 | CA11 |

## 4. Comprobaciones API directas (opcional)

```powershell
curl.exe -c cookies.txt -X POST http://localhost:8080/api/auth/login `
  -H "Content-Type: application/json" -d '{"usuario":"tecnico1","contrasena":"demo1234"}'

curl.exe -b cookies.txt -X POST http://localhost:8080/api/averias `
  -H "Content-Type: application/json" `
  -d "{\"activoId\":1,\"descripcion\":\"Ruido en el eje principal del tornamesa\",\"gravedad\":\"CRITICA\"}"

curl.exe -b cookies.txt http://localhost:8080/api/averias/mias
# Con planificador1: bandeja y lectura
curl.exe -b cookiesPlan.txt "http://localhost:8080/api/avisos?leidos=false"
curl.exe -b cookiesPlan.txt -X POST http://localhost:8080/api/avisos/{id}/lectura
```

## 5. Criterios de terminación

- `AveriasTest` y `AvisosPagina.test.jsx` en verde en contenedores.
- Recorrido V1–V9 sin errores en consola.
- `tasks.md` con estado real y `spec.md` en «Implementado».

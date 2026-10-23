# Quickstart de validación: spec-008 (Indicadores de fiabilidad)

Guía de validación de la historia HU-08. Arranque general:
[`specs/000-base-comun/quickstart.md`](../000-base-comun/quickstart.md).

## 1. Arranque

```powershell
docker compose up --build
```

Usuario de prueba: `fiabilidad1/demo1234` (RESPONSABLE_FIABILIDAD). Datos útiles: el activo
de ejemplo con averías de HU-06/HU-05 ya cerradas; si aún no hay averías resueltas en los
datos de ejemplo, el recorrido manual usa el periodo que contenga las que se hayan creado en
otras validaciones.

## 2. Pruebas automatizadas (en contenedores)

```powershell
docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest=IndicadoresTest
docker compose --profile test run --rm backend-test
docker compose --profile test run --rm frontend-test
docker compose --profile test down
```

## 3. Recorrido manual (HU-08-CA1…CA12)

Con sesión de `fiabilidad1`:

| # | Acción | Esperado | CA |
|---|---|---|---|
| V1 | Menú «Indicadores» | Abre con periodo = últimos 12 meses; tabla por activo con fallos, MTBF y MTTR | CA1, CA5 |
| V2 | Activos sin averías en el periodo | 0 fallos, «sin fallos en el periodo», «sin datos» | CA3 |
| V3 | Activos con averías | MTBF y MTTR coherentes con la prueba de ejemplo (3 averías / 30 días → 240 h y 4 h) | CA1, CA2, CA10 |
| V4 | Cambiar el periodo a un mes concreto | Los indicadores se recalculan solo con ese periodo | CA5 |
| V5 | Ordenar por MTBF y por MTTR | Cambia el orden de la tabla (por defecto: nombre) | CA4 |
| V6 | Pestaña «Por línea» | Agregados por línea; expandir desglose de averías del activo | CA6, CA9 |
| V7 | Activos dados de alta a mitad del periodo | El MTBF usa solo las horas desde el alta | CA8 |
| V8 | Sesión de `tecnico1` en `/indicadores` | 403 / redirección | CA11 |
| V9 | Verificar tiempo de respuesta | < 2 s con los datos de ejemplo | CA12 |

## 4. Comprobaciones API directas (opcional)

```powershell
curl.exe -c cookies.txt -X POST http://localhost:8080/api/auth/login `
  -H "Content-Type: application/json" -d '{"usuario":"fiabilidad1","contrasena":"demo1234"}'

curl.exe -b cookies.txt "http://localhost:8080/api/indicadores/activos"
curl.exe -b cookies.txt "http://localhost:8080/api/indicadores/activos?desde=2026-01-01&hasta=2026-10-01"
curl.exe -b cookies.txt "http://localhost:8080/api/indicadores/lineas"

# Periodo inválido (hasta futura) y rol incorrecto
curl.exe -b cookies.txt "http://localhost:8080/api/indicadores/activos?hasta=2030-01-01"
curl.exe -b cookiesTecnico.txt "http://localhost:8080/api/indicadores/activos"
```

## 5. Criterios de terminación

- `IndicadoresTest` y `IndicadoresPagina.test.jsx` en verde en contenedores.
- Recorrido V1–V9 sin errores en consola.
- `tasks.md` con estado real y `spec.md` en «Implementado».

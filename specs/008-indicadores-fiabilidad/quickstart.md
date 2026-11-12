# Quickstart de validación: spec-008 (Indicadores de fiabilidad)

Guía de validación de la historia HU-08. Arranque general:
[`specs/000-base-comun/quickstart.md`](../000-base-comun/quickstart.md).

## 1. Arranque

```powershell
docker compose up --build
```

Usuario de prueba: `fiabilidad/demo1234` (RESPONSABLE_FIABILIDAD). Datos útiles: el activo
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

Con sesión de `fiabilidad` (contraseña de prueba `demo1234`):

| # | Acción | Esperado | CA |
|---|---|---|---|
| V1 | Menú «Indicadores» | Periodo = últimos 12 meses; tabla por activo con fallos, abiertas, MTBF y MTTR (un decimal), ordenada por nombre | CA1, CA2, CA4 |
| V2 | Activos sin averías en el periodo | 0 fallos, «Sin fallos en el periodo», «Sin datos» | CA3 |
| V3 | Ordenar por MTBF ascendente | El activo que más falla, primero; los «sin fallos», al final | CA5 |
| V4 | Pestaña «Por línea» | Agregado por línea (horas de alta, fallos, MTBF, MTTR); sin líneas vacías | CA6 |
| V5 | Abrir una línea | Indicadores de cada uno de sus activos | CA7 |
| V6 | Cambiar el periodo (p. ej. un mes) | Todo se recalcula con las averías de ese periodo | CA8 |
| V7 | Periodo con inicio posterior al fin / fin futuro (por API) | 400 «periodo no válido» con `campos` | CA9 |
| V8 | Filtrar por una planta | Solo líneas y activos de esa planta | CA10 |
| V9 | Con `planificador` | Ve los indicadores | CA11 |
| V10 | Con `tecnico1` y `admin` (y por API) | 403 | CA12 |
| V11 | Comprobar con SQL un activo con averías | Fallos, abiertas, MTBF y MTTR coinciden con el cálculo manual | SC-001 |

### Resultado del recorrido (2026-11-13)

Pila recién cargada (`down -v` + `up --build -d`); ahora = 13/11/2026 00:28.

| # | Resultado | Estado |
|---|---|---|
| V1 | `fiabilidad`: periodo 13/11/2025–13/11/2026, 8 activos ordenados por nombre con horas de alta, fallos, abiertas, MTBF y MTTR | OK |
| V2 | CMP-01, PRN-02 y CNV-02: 0 fallos, «Sin fallos en el periodo», «Sin datos». CNV-02 (alta reciente) 2.952,5 h y PRN-03 (de baja) 6.600 h | OK |
| V3 | Ordenar por MTBF: PRN-01 (2.920,2 h) primero y los tres «sin fallos» al final | OK |
| V4 | «Por línea»: **salían 7 filas mezcladas con las de activos** (fallo del frontend, `tasks.md` D2). Tras la corrección: Estampación 3 activos, 26.281,5 h, 3 fallos, 8.760,5 h, 4,0 h; Pintura 10.236,7 h; Montaje 7.680,2 h y 5,0 h | OK tras corregir |
| V5 | Abrir Estampación: CMP-01, PRN-02 y PRN-01 con sus indicadores | OK |
| V6 | «Últimos 30 días» (14/10–13/11): Estampación 1 fallo y MTTR 6,0 h; Montaje 1 activo (PRN-03, de baja antes del periodo, ya no aparece) | OK |
| V7 | curl: `desde` > `hasta` → 400 `campos.desde`; `hasta` futura → 400 `campos.hasta` | OK |
| V8 | Planta Elche: solo Montaje y CNV-03 | OK |
| V9 | `planificador` → 200 en las dos rutas | OK |
| V10 | `tecnico1` y `admin` → 403; sin sesión → 401 | OK |
| V11 | SQL de PRN-01: 3 averías resueltas en 2, 4 y 6 h → MTTR 4,0; 8.760,47 h ÷ 3 = 2.920,2 h, igual que la pantalla | OK |

## 4. Comprobaciones API directas (opcional)

```powershell
curl.exe -c cookies.txt -X POST http://localhost:8080/api/auth/login `
  -H "Content-Type: application/json" -d '{"usuario":"fiabilidad","contrasena":"demo1234"}'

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

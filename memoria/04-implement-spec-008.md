# Implementación de spec-008 (`/speckit-implement`)

**Fecha**: 2026-11-13 · **Ámbito**: `specs/008-indicadores-fiabilidad/` (spec, plan y tareas
corregidos el mismo día, `memoria/03-analyze-spec-008-v2.md`) en la rama `spec-008`, con
`spec-006` (y por tanto `main` y `spec-005`) fusionada · **Responsable**: Francisco Torres (con
Claude Code, siguiendo `.claude/skills/speckit-implement`) · **Revisor**: Izan Ruzafa.

## Petición

```text
Sí, sigue con 008.
```

Decisiones del responsable en el segundo analyze: los indicadores los ven el responsable de
fiabilidad y el planificador (C1), y un activo sin horas de alta en el periodo no aparece (U1).

## 1. Procedimiento

1. `git merge spec-006` en `spec-008` y segundo `/speckit-analyze`; corrección de spec, plan,
   tareas y quickstart en un commit propio antes del código (principio IV).
2. Backend (T002–T018) en `indicadores.fiabilidad`: `IndicadoresDtos`, `IndicadoresService` y
   `IndicadoresController`; `IndicadoresTest` (15 pruebas, incluida la de volumen SC-003).
3. Frontend (T019–T021): `api/indicadores.js`, `IndicadoresPagina` (+ prueba) y una línea en
   `PaginaDeOpcion.jsx`.
4. Baterías completas, build y lint (T022); recorrido V1–V11 en navegador, por API y con SQL
   (T023), con una corrección del frontend a partir del recorrido (`tasks.md` D2).

## 2. Pruebas

| Comprobación | Cómo reproducirla | Resultado |
|---|---|---|
| `IndicadoresTest` (HU-08-CA1…CA12, casos límite, SC-003) | `docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest=IndicadoresTest` | **15 / 15** |
| SC-003 (200 activos, 2.000 averías) | la misma prueba imprime los tiempos | `/activos` **74 ms**, `/lineas` **24 ms** (límite 3 s) |
| Backend completo | `docker compose --profile test run --rm backend-test` | **231 / 231**; `ArquitecturaModularTest` en verde |
| Frontend completo | `docker compose --profile test run --rm frontend-test` | **121 / 121** (+8, incluida la regresión de V4) |
| Build y lint | `npm run build`, `npx oxlint` | correcto; 0 avisos (se corrigió un `setState` síncrono en un efecto) |

## 3. Recorrido (T023)

Detalle en `specs/008-indicadores-fiabilidad/quickstart.md` §3: **V1–V11 correctos**. En V4 se
encontró un fallo del frontend (filas por activo pintadas en la tabla por línea al cambiar de
pestaña), que se corrigió con su prueba de regresión antes de repetir el paso.

## 4. Trazabilidad criterio → prueba

| Criterio | Backend (`IndicadoresTest`) | Frontend (`IndicadoresPagina.test.jsx`) |
|---|---|---|
| HU-08-CA1 | `hu08_ca1_mtbf` | HU-08-CA1/CA3/CA4 |
| HU-08-CA2 | `hu08_ca2_mttr` | HU-08-CA1/CA3/CA4 |
| HU-08-CA3 | `hu08_ca3_sinAverias` | HU-08-CA1/CA3/CA4 |
| HU-08-CA4 | `hu08_ca4_abiertas` | HU-08-CA1/CA3/CA4 |
| HU-08-CA5 | `hu08_ca5_valoresParaOrdenar` | HU-08-CA5 |
| HU-08-CA6 | `hu08_ca6_porLinea` | HU-08-CA6/CA7, HU-08-CA6 (regresión V4) |
| HU-08-CA7 | `hu08_ca7_desgloseDeLinea` | HU-08-CA6/CA7 |
| HU-08-CA8 | `hu08_ca8_cambioDePeriodo` | HU-08-CA8 |
| HU-08-CA9 | `hu08_ca9_periodoNoValido` | HU-08-CA9 |
| HU-08-CA10 | `hu08_ca10_filtroPlanta` | HU-08-CA10 |
| HU-08-CA11 | `hu08_ca11_rolesConAcceso` | (menú común, `Layout.test.jsx`) |
| HU-08-CA12 | `hu08_ca12_rolesSinAcceso` | HU-08-CA12 |
| Casos límite | `casosLimite_horasDeAlta`, `casoLimite_resueltaTrasElPeriodo` | — |
| SC-003 | `sc003_rendimiento` | — |

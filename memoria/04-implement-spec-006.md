# Implementación de spec-006 (`/speckit-implement`)

**Fecha**: 2026-11-12 · **Ámbito**: `specs/006-reporte-averias/` (plan y tareas corregidos el mismo
día, `memoria/03-analyze-spec-006-v2.md`) en la rama `spec-006`, con `main` y `spec-005`
fusionadas · **Responsable**: Francisco Torres (con Claude Code, siguiendo
`.claude/skills/speckit-implement`) · **Revisor**: Izan Ruzafa.

## Petición

```text
Continúa con el plan.
```

Decisiones del responsable en el segundo analyze: descripción sin longitud mínima (U2) e
insignia de avisos en el menú (U3, revisada el 2026-11-13: contador solo en la bandeja); aplicar
las correcciones y seguir.

## 1. Procedimiento

1. Segundo `/speckit-analyze`, corrección de `plan.md` y `tasks.md` y commit propio **antes** del
   código (principio IV).
2. `git merge spec-005` (rama apilada, `tasks.md` D7).
3. Backend (T002–T022): repositorios, DTO, `AveriasService`, `AveriasController`,
   `AvisosController` y `VerificadorUsoActivoAverias`; `AveriasTest` (19 pruebas) y
   `EjecucionTest` sin simulacros.
4. Frontend (T023–T027): `api/averias.js`, `api/avisos.js`, `ReportarAveriaPagina`,
   `MisAveriasPagina`, `AvisosPagina` y el registro de sus 3 rutas en `PaginaDeOpcion.jsx`.
5. Baterías completas, build y lint (T028); recorrido V1–V12 en navegador, por API y SQL (T029).

## 2. Pruebas

| Comprobación | Cómo reproducirla | Resultado |
|---|---|---|
| `AveriasTest` (HU-06-CA1…CA12, caso límite, servicios para 005/008/001) | `docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest=AveriasTest` | **19 / 19** |
| `EjecucionTest` ya sin `@MockitoBean` | `… -Dtest=EjecucionTest` | **27 / 27** (HU-05-CA11 comprueba la avería RESUELTA y el activo OPERATIVO reales) |
| Backend completo | `docker compose --profile test run --rm backend-test` | **216 / 216**; `ArquitecturaModularTest` en verde |
| Frontend completo | `docker compose --profile test run --rm frontend-test` | **115 / 115** (+17) |
| Build y lint | `npm run build`, `npx oxlint` | correcto; 0 avisos y 0 errores |

## 3. Recorrido (T029)

Detalle en `specs/006-reporte-averias/quickstart.md` §3, «Resultado del recorrido
(2026-11-12)»: **V1–V12 correctos**. V12 cierra además el V11 de spec-005 (T035).

## 4. Trazabilidad criterio → prueba

| Criterio | Backend (`AveriasTest`) | Frontend |
|---|---|---|
| HU-06-CA1 | `hu06_ca1_reportarAveriaMedia` | `ReportarAveriaPagina` HU-06-CA1/CA2 |
| HU-06-CA2 | `hu06_ca2_ordenCorrectiva`, `hu06_ca2_prioridadIgualAGravedad`, `hu06_planificadorReporta` | HU-06-CA1/CA2 |
| HU-06-CA3 | `hu06_ca3_camposObligatorios` | HU-06-CA3 |
| HU-06-CA4 | `hu06_ca4_fechaDeteccion` | HU-06-CA4 |
| HU-06-CA5 | `hu06_ca5_activoDeBaja` | HU-06-CA5 (×2) |
| HU-06-CA6 | `hu06_ca6_averiaCritica` | HU-06-CA6 |
| HU-06-CA7 | `hu06_ca7_bandejaYTotal` | `AvisosPagina` HU-06-CA7 (×2) |
| HU-06-CA8 | `hu06_ca8_marcarLeido` | `AvisosPagina` HU-06-CA8 (×2) |
| HU-06-CA9 | `hu06_ca9_sinAvisoSiNoEsCritica` | — |
| HU-06-CA10 | `hu06_ca10_misAverias` | `MisAveriasPagina` HU-06-CA10 (×2) |
| HU-06-CA11 | `hu06_ca11_rolesSinPermisoParaReportar` | `MisAveriasPagina` (error visible) |
| HU-06-CA12 | `hu06_ca12_avisosSoloPlanificador` | `AvisosPagina` HU-06-CA12 |
| Caso límite Q4 | `casoLimite_segundaAveriaAbierta` | caso límite |
| HU-05-CA11 (servicio) | `resolverPorOrden_ultimaAbierta`, `resolverPorOrden_ordenSinAveria` + `EjecucionTest` | — |
| Servicios para 008 / verificador de 001 | `consultasPorPeriodo`, `verificadorDeUsoDelActivo` | — |

## 5. Para Izan

Ver `memoria/cambios-base-comun-francisco.md`.

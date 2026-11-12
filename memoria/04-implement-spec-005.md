# Implementación de spec-005 (`/speckit-implement`)

**Fecha**: 2026-11-12 · **Ámbito**: `specs/005-registro-ejecucion-orden/` (`spec.md`, `plan.md`,
`tasks.md`, `quickstart.md`) en la rama `spec-005`, con `main` (spec-001 y spec-002) y `spec-004`
fusionadas · **Responsable**: Francisco Torres (con Claude Code, siguiendo el flujo de
`.claude/skills/speckit-implement`) · **Revisor**: Izan Ruzafa.

## Petición

```text
Sigue con spec-005.
```

Decisión previa del responsable: `OrdenesService` (spec-003, de Izan) aún no está implementado.
Entre (a) implementar spec-005 con ese servicio simulado en las pruebas, como ya preveía el plan
(decisión 8), (b) hacer antes spec-008 o (c) implementar esos métodos de spec-003 con el acuerdo
de Izan, se eligió **(a)**.

## 1. Procedimiento

1. Preparación de la rama: `git merge origin/main` (spec-001 y spec-002) y `git merge spec-004`
   en `spec-005`, ambas sin conflictos (rama apilada, `tasks.md` D9).
2. Lectura de spec, plan, tareas, contrato 05, `servicios-entre-modulos.md`, analyze de spec-005 y
   restricciones de `V1__esquema_base.sql` (una orden abierta por plan, `NO_APLICA` con
   observación, `cantidad > 0`).
3. Backend (T002–T023, T028): repositorios, DTO y entradas, `EjecucionService`,
   `EjecucionController` y `VerificadorUsoRepuestoEjecucion`; `EjecucionTest` con 26 pruebas.
4. Frontend (T024–T027): `api/ejecucion.js`, `modulos/ejecucion/EjecucionOrdenPagina.jsx`, la
   ruta `/ejecucion/ordenes/:id` en `App.jsx` y 14 pruebas de componente.
5. Baterías completas en contenedores, `vite build` y `oxlint` (T029).
6. Intento de recorrido del quickstart en navegador (T030): bloqueado (§3).

## 2. Pruebas

| Comprobación | Cómo reproducirla | Resultado |
|---|---|---|
| `EjecucionTest` (HU-05-CA1…CA14, casos límite, servicios públicos) | `docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest=EjecucionTest` | **26 / 26** |
| Backend completo | `docker compose --profile test run --rm backend-test` | **122 / 122** (96 + 26); `ArquitecturaModularTest` en verde |
| Frontend completo | `docker compose --profile test run --rm frontend-test` | **60 / 60** (46 + 14) |
| Build y lint | `npm run build` y `npx oxlint` en el contenedor `frontend-test` | build correcto; oxlint: 0 avisos y 0 errores en los ficheros nuevos |

Simulacros (`tasks.md` D2): `OrdenesService` (spec-003) con un doble que cumple su contrato y
`AveriasService` (spec-006). `ActivosService`, `PlanesService` y `LecturasContadorService` son
los reales de Izan; por ejemplo, HU-05-CA10 comprueba en la base de datos la última ejecución
del plan y la lectura registrada.

Desviación de método (D1): las pruebas se escribieron junto al código y no antes, así que no
hay ejecución «en rojo» registrada.

## 3. Recorrido en navegador (T030): bloqueado

`docker compose down -v` + `up --build -d`; con `tecnico1`, «Iniciar» en la orden #3 abre
`/ejecucion/ordenes/3`. `GET /api/ejecuciones/3` devuelve **500**; el log del backend muestra
`UnsupportedOperationException: Pendiente de spec-003` (`OrdenesService.obtener`). Ninguna
ruta de ejecución funciona en la pila real hasta que spec-003 esté en `main`.

## 4. Trazabilidad criterio → prueba

| Criterio | Backend (`EjecucionTest`) | Frontend (`EjecucionOrdenPagina.test.jsx`) |
|---|---|---|
| HU-05-CA1 | `hu05_ca1_iniciarOrden` | HU-05-CA1 |
| HU-05-CA2 | `hu05_ca2_cerrarOrdenCompleta` | HU-05-CA2 (marcar, cerrar) |
| HU-05-CA3 | `hu05_ca3_puntoCriticoSinHacer`, `hu05_ca3_puntoSinMarcar` | HU-05-CA3 |
| HU-05-CA4 | `hu05_ca4_noAplica`, `hu05_ca4_desmarcarPunto` | HU-05-CA4 |
| HU-05-CA5 | `hu05_ca5_tiempoEmpleado`, `hu05_ca5_tripleExactoSinConfirmacion` | HU-05-CA5 (×2) |
| HU-05-CA6 | `hu05_ca6_registrarConsumo` | HU-05-CA6/CA8 |
| HU-05-CA7 | `hu05_ca7_cantidadInvalida` | HU-05-CA7 |
| HU-05-CA8 | `hu05_ca8_repuestoNoVinculado` | HU-05-CA6/CA8 |
| HU-05-CA9 | `hu05_ca9_eliminarConsumo` | HU-05-CA9 |
| HU-05-CA10 | `hu05_ca10_planPorTiempo`, `…PorHorasConLectura`, `…PorHorasSinLectura`, `…lecturaNoAdmitida` | HU-05-CA10 (×2) |
| HU-05-CA11 | `hu05_ca11_correctivaResuelveAveria`, `hu05_ca11_efectosSegunTipo` | — |
| HU-05-CA12 | `hu05_ca12_seguridadDeClase`, `hu05_ca12_ordenDeOtroTecnico` | HU-05-CA12 |
| HU-05-CA13 | `hu05_ca13_ordenCerrada`, `hu05_ca13_iniciarFueraDePendiente` | HU-05-CA13/CA14 |
| HU-05-CA14 | `hu05_ca14_cerrarSinIniciar` | HU-05-CA13/CA14 |
| Caso límite sin checklist | `casoLimite_ordenSinChecklist` | HU-05-CA10 (correctiva sin checklist) |
| T028 / HU-01-CA17 | `verificadorDeConsumosDeRepuesto` | — |
| Servicios para spec-007 | `serviciosParaHistorico` | — |

## 5. Pendientes y avisos para Izan

- **spec-003**: `OrdenesService.obtener`, `marcarEnCurso` y `marcarCompletada` desbloquean
  spec-005 en la pila real; `crearCorrectiva` desbloquea spec-006.
- **Propuesta de base común (D5)**: añadir `planPorHoras` (o `tipoPeriodicidad`) a
  `OrdenDetalle` o `EjecucionDto` para mostrar la lectura de horas solo cuando corresponde
  (clarify Q1).
- **`UsoRepuestoVerificador`** ya es real: los repuestos con consumos no se pueden borrar
  (HU-01-CA17) y los que no tienen consumos sí.
- **`EjecucionService.registroDeOrden` y `consumosDeActivo`** ya están implementados para
  spec-007 (`consumosDeActivo` solo cuenta órdenes cerradas, por la fecha de fin).

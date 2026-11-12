---
description: "Tareas de spec-008 — Indicadores de fiabilidad MTBF y MTTR (HU-08)"
---

# Tareas: spec-008 — Indicadores de fiabilidad MTBF y MTTR (HU-08)

**Entrada**: `specs/008-indicadores-fiabilidad/` (`spec.md`, `plan.md` revisado el 2026-11-13,
`quickstart.md`) + base común (`contracts/08-indicadores.md`, `data-model.md` §«Módulo
indicadores», `servicios-entre-modulos.md`).

**Regeneradas el 2026-11-13** a partir del segundo analyze
(`memoria/03-analyze-spec-008-v2.md`, hallazgos C1–C4, I1–I3, G1–G4, U1, U2, O1). La versión
anterior queda en git (`76ddb3b`).

**Responsable**: Francisco Torres. **Revisión**: Izan Ruzafa (PR a `main`).

**Pruebas**: obligatorias por criterio (`HU-08-CAm` en el nombre, numeración de `spec.md`), en
contenedores (R15), sin datos de ejemplo (R6). Servicios de otras specs reales (spec-001 y
spec-006 en la rama).

## Fase 1: Preparación

- [ ] T001 Rama `spec-008` con `main` y `spec-006` fusionadas (necesita `averiasEnPeriodo`)

## Fase 2: Fundamentos

- [ ] T002 [P] `BE/indicadores/fiabilidad/web/IndicadoresDtos.java`: `Periodo`, `IndicadorActivo`,
  `IndicadorLinea` y la respuesta `{periodo, filas}` (contrato 08)
- [ ] T003 Periodo en `BE/indicadores/fiabilidad/servicio/IndicadoresService.java`: por defecto
  12 meses, validación y ventana de horas (plan dec. 1 y 2)

## Fase 3: Escenario 1 — Por activo (P1)

- [ ] T004 [P] Prueba **HU-08-CA1**: 3 averías en 30 días (720 h) → 3 fallos y MTBF 240,0 h
- [ ] T005 [P] Prueba **HU-08-CA2**: resueltas en 2, 4 y 6 h → MTTR 4,0 h
- [ ] T006 [P] Prueba **HU-08-CA3**: sin averías → 0 fallos, `null` y textos «Sin fallos en el
  periodo» / «Sin datos»
- [ ] T007 [P] Prueba **HU-08-CA4**: averías abiertas cuentan como fallo, no en el MTTR, y
  `averiasAbiertas` las cuenta
- [ ] T008 [P] Pruebas de casos límite: alta a mitad del periodo y baja durante él (solo horas
  de alta); activo sin ninguna hora de alta → no aparece; avería resuelta después del fin del
  periodo → entra en el MTTR; redondeo a 1 decimal
- [ ] T009 Cálculo por activo en `IndicadoresService` y `GET /api/indicadores/activos` en
  `BE/indicadores/fiabilidad/web/IndicadoresController.java`

## Fase 4: Escenario 2 — Por línea (P1)

- [ ] T010 [P] Prueba **HU-08-CA6**: línea con 2 activos de 720 h y 2 + 4 fallos → 6 fallos y
  MTBF 240,0 h; MTTR = media de todas las reparaciones; sin líneas vacías
- [ ] T011 [P] Prueba **HU-08-CA7**: `GET /api/indicadores/activos?lineaId=` devuelve solo los
  activos de la línea
- [ ] T012 Agregado por línea y `GET /api/indicadores/lineas`

## Fase 5: Escenario 3 — Periodo y filtros (P2)

- [ ] T013 [P] Prueba **HU-08-CA8**: cambiar el periodo recalcula con las averías de ese periodo;
  sin fechas → últimos 12 meses
- [ ] T014 [P] Prueba **HU-08-CA9**: `desde` > `hasta`, `hasta` futura o fecha mal formada → 400
  con `campos`
- [ ] T015 [P] Prueba **HU-08-CA10**: `plantaId` deja solo líneas y activos de esa planta

## Fase 6: Escenario 4 — Permisos (P1)

- [ ] T016 [P] Prueba **HU-08-CA11**: RESPONSABLE_FIABILIDAD y PLANIFICADOR → 200
- [ ] T017 [P] Prueba **HU-08-CA12**: TECNICO y ADMIN_DATOS_MAESTROS → 403; sin sesión → 401

## Fase 7: Rendimiento

- [ ] T018 Prueba **SC-003**: 200 activos y 2.000 averías → `/activos` y `/lineas` en < 3 s cada
  una (medido en la prueba)

**Punto de control**: `IndicadoresTest` y `ArquitecturaModularTest` en verde.

## Fase 8: Frontend

- [ ] T019 [P] `FE/api/indicadores.js` (`indicadoresActivos`, `indicadoresLineas`)
- [ ] T020 `FE/modulos/indicadores/IndicadoresPagina.jsx`: periodo (12 meses por defecto, sin
  futuras), planta, pestañas «Por activo» (orden por nombre; fallos, MTBF y MTTR ordenables con
  nulos al final) y «Por línea» (expandible con sus activos); +1 línea en
  `FE/componentes/PaginaDeOpcion.jsx`
- [ ] T021 [P] `FE/modulos/indicadores/IndicadoresPagina.test.jsx`: textos de CA3, orden de CA5,
  desglose de CA7, recarga de CA8, error de CA9, planta de CA10 y error 403 de CA12

## Fase 9: Cierre y validación

- [ ] T022 Baterías completas en contenedores, build y lint
- [ ] T023 Recorrer `quickstart.md` §3 (V1–V11) en el navegador
- [ ] T024 Marcar el estado real de las tareas, actualizar `spec.md` y abrir la PR `spec-008` →
  `main` (apilada sobre la de `spec-006`) con la trazabilidad

## Dependencias y orden

Fase 1 → 2 → 3 → 4 → (5, 6, 7) → 8 → 9. Dentro de cada fase: pruebas → servicio → controlador.

## Notas

- Solo lectura: no cambia averías, órdenes ni activos.
- Valores con 1 decimal; textos fijos del contrato para los nulos.

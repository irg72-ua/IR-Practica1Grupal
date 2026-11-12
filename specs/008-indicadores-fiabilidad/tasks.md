---
description: "Tareas de spec-008 — Indicadores de fiabilidad MTBF y MTTR (HU-08)"
---

# Tareas: spec-008 — Indicadores de fiabilidad MTBF y MTTR (HU-08)

**Entrada**: `specs/008-indicadores-fiabilidad/` (`spec.md` clarificado, `plan.md`,
`quickstart.md`) + base común (`contracts/08-indicadores.md`,
`contracts/00-convenciones-api.md`, `data-model.md`, `servicios-entre-modulos.md`).

**Requisitos previos**: `plan.md` y `spec.md`. Sin contratos propios (principio VIII): los
endpoints y DTOs están fijados en el contrato 08.

**Responsable**: Francisco Torres. **Revisión**: Izan Ruzafa (PR a `main`).

**Pruebas**: obligatorias por criterio (`HU-08-CAm` en el nombre), en contenedores (R15),
sin datos de ejemplo (R6).

**Dependencias con otras specs**: `AveriasService.abiertasDeActivo`/`deActivoEnPeriodo`/
`averiasEnPeriodo` (spec-006) y `ActivosService.activosDe`/`activosConUbicacion` (spec-001).
Mientras no estén en `main`, las pruebas las mockean con `@MockitoBean` (mismo patrón que
004/005/006) y, cuando el cálculo necesita el dato real de alta/baja del activo, se crean
activos y averías de prueba directamente en la BD de test (sin llamar a las APIs de 001/006).

## Formato: `[ID] [P?] [Escenario] Descripción`

- **[P]**: paralelizable. Rutas: `BE/` = backend main, `BT/` = backend test, `FE/` = frontend.

## Reglas para quien ejecute las tareas

- Todo en contenedores (`docker compose --profile test run …`).
- Orden: pruebas del escenario (fallo) → backend → frontend → punto de control.
- Id del criterio en el nombre de cada prueba (R6).

---

## Fase 1: Preparación

- [ ] T001 Confirmar en `main` el estado de `BE/indicadores/` (módulo creado en Fase 0 sin
  contenido funcional) y crear la rama `spec-008`

## Fase 2: Fundamentos del módulo `indicadores`

**Prueba independiente**: compilación y `ArquitecturaModularTest` en verde tras los DTO.

- [ ] T002 [P] Crear `BE/indicadores/web/IndicadorActivoDto.java` y
  `BE/indicadores/web/IndicadorLineaDto.java` (records con los campos exactos de
  `contracts/08`)
- [ ] T003 [P] Pruebas de seguridad de clase (patrón HU-08-CA11 parciales): sin sesión →
  401 y rol TECNICO → 403 en `GET /api/indicadores/activos` (en
  `BT/indicadores/IndicadoresTest.java`)

## Fase 3: Escenario 1 — Indicadores por activo (P1)

**Prueba independiente**: con un activo con 3 averías en 30 días (720 h) resueltas en 2, 4 y 6
horas, la consulta devuelve 3 fallos, MTBF 240 h y MTTR 4 h.

### Pruebas (escribir primero; deben FALLAR)

- [ ] T004 [P] Prueba **HU-08-CA1**: periodo de 30 días con 3 averías → `fallos = 3` y
  `mtbf = 240` (Clock fijo)
- [ ] T005 [P] Prueba **HU-08-CA2**: mismas averías resueltas en 2, 4 y 6 h → `mttr = 4`
- [ ] T006 [P] Prueba **HU-08-CA3**: activo sin averías → `fallos = 0`, `mtbf` y `mttr` a
  `null` («sin fallos», «sin datos» en UI), sin errores
- [ ] T007 [P] Prueba **HU-08-CA5**: sin fechas → últimos 12 meses; `hasta` futura → 400 con
  `campos`; `desde` > `hasta` → 400
- [ ] T008 [P] Prueba **HU-08-CA8**: activo con alta a mitad del periodo → el MTBF solo usa
  las horas desde el alta
- [ ] T009 [P] Prueba **HU-08-CA10**: una avería sin resolver cuenta como fallo pero no
  modifica el MTTR

### Implementación

- [ ] T010 Crear `BE/indicadores/servicio/IndicadoresService.java` con el cálculo de MTBF y
  MTTR por activo (horas naturales, limitado por alta/baja, MTTR solo resueltas)
- [ ] T011 Crear `BE/indicadores/web/IndicadoresController.java` con
  `GET /api/indicadores/activos` y `@PreAuthorize("hasRole('RESPONSABLE_FIABILIDAD')")`

**Punto de control**: con `fiabilidad1`, la tabla por activo muestra fallos y medias
coherentes; `IndicadoresTest` del Escenario 1 en verde.

---

## Fase 4: Escenario 2 — Indicadores por línea (P2)

**Prueba independiente**: con averías repartidas en dos líneas, cada línea muestra su
agregado.

- [ ] T012 [P] Prueba **HU-08-CA6**: `GET /api/indicadores/lineas` agrupa los fallos y
  calcula MTBF/MTTR de línea; una línea sin activos → indicadores `null`
- [ ] T013 Implementar en `IndicadoresService` el agregado por línea (usando
  `ActivosService.activosConUbicacion`)
- [ ] T014 [P] Prueba **HU-08-CA9**: el desglose de un activo lista sus averías del periodo
  con detección, resolución y horas (reutilizando `AveriasService.deActivoEnPeriodo` o la
  lista ya calculada)

---

## Fase 5: Frontend (Escenarios 1 y 2)

- [ ] T015 [P] Crear `FE/api/indicadores.js` (`indicadoresActivos`, `indicadoresLineas`)
  sobre `FE/api/cliente.js`
- [ ] T016 Crear `FE/modulos/indicadores/IndicadoresPagina.jsx` (selector de periodo con
  día/mes/año, dos vistas, mensajes «sin fallos en el periodo» y «sin datos»)
- [ ] T017 [P] Crear `FE/modulos/indicadores/IndicadoresActivosVista.jsx` (tabla Ant Design
  ordenable por defecto por `nombre` y por MTBF/MTTR/fallos; expandible con el desglose de
  averías)
- [ ] T018 Crear `FE/modulos/indicadores/IndicadoresLineasVista.jsx` y añadir la ruta
  `/indicadores` en `FE/App.jsx` con `RutaProtegida`
  `roles={['RESPONSABLE_FIABILIDAD']}` (el menú solo lo muestra a ese rol)
- [ ] T019 [P] Crear `FE/modulos/indicadores/IndicadoresPagina.test.jsx` (Vitest + Testing
  Library, mock del cliente): periodo por defecto, cambio de periodo, ordenación y desglose;
  errores 401/403 visibles

**Punto de control**: recorrido V1–V9 del quickstart en verde.

---

## Fase 6: Cierre y validación

- [ ] T020 Revisar el rendimiento: una sola llamada por periodo, sin N+1 hacia otras specs
  (HU-08-CA12); si aparece N+1, corregir en `IndicadoresService` antes de continuar
- [ ] T021 Ejecutar en contenedores el backend completo y el frontend; todo en verde
- [ ] T022 Recorrer `specs/008-indicadores-fiabilidad/quickstart.md` §3 (V1–V9) en el
  navegador y anotar desviaciones
- [ ] T023 Marcar el estado real de todas las tareas, actualizar `spec.md` a «Implementado» y
  abrir PR de `spec-008` → `main` con la trazabilidad criterio → tarea → prueba; espera
  revisión de Izan (principio VII)

---

## Dependencias y orden de ejecución

### Dependencias de fase

- **Fase 1**: sin dependencias; bloquea las demás.
- **Fase 2**: depende de la 1.
- **Fase 3**: depende de la 2.
- **Fase 4**: depende de la 3 (reutiliza el cálculo por activo).
- **Fase 5**: depende de la 3 y 4 (consume los dos endpoints); en paralelo con la 4.
- **Fase 6**: depende de las fases 3–5.

### Dentro de cada fase

1. Pruebas (fallo) → 2. servicio/cálculo → 3. controlador → 4. frontend → 5. punto de
   control.

### Oportunidades de paralelismo

- T002–T003; T004–T009; T012 y T014; T015 y T019; backend (T010–T011, T013) y frontend
  (T015–T019) en paralelo si hay dos personas.

## Estrategia de implementación

### MVP (Escenario 1 completo)

1. Fases 1–3: indicadores por activo con periodo y nulos.
2. **PARAR Y VALIDAR**: con `fiabilidad1` viendo la tabla por activo; `IndicadoresTest` en
   verde con el caso numérico 240 h / 4 h.
3. Escenario 2 y frontend (fases 4–5).
4. Fase 6: batería completa, quickstart y PR.

## Notas

- Esta spec es de solo lectura: no cambia averías, órdenes ni activos.
- Si 005/006 no están en `main`, el MTTR «resuelto» se prueba con averías de BD de test con
  `fecha_resolucion` directa; no se invocan APIs de esas specs.
- El número de horas del MTBF se devuelve entero (redondeo hacia abajo) para la tabla; la UI
  muestra «sin fallos en el periodo» y «sin datos» cuando corresponde.

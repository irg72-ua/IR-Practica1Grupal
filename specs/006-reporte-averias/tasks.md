---
description: "Tareas de spec-006 — Reporte de averías (HU-06)"
---

# Tareas: spec-006 — Reporte de averías (HU-06)

**Entrada**: `specs/006-reporte-averias/` (`spec.md` clarificado, `plan.md`, `quickstart.md`)
+ base común (`contracts/06-averias.md`, `contracts/00-convenciones-api.md`, `data-model.md`
§«averia», `servicios-entre-modulos.md`).

**Requisitos previos**: `plan.md` y `spec.md`. Sin contratos propios (principio VIII): los
endpoints y DTOs ya están fijados en el contrato 06.

**Responsable**: Francisco Torres. **Revisión**: Izan Ruzafa (PR a `main`).

**Pruebas**: obligatorias por criterio (`HU-06-CAm` en el nombre), en contenedores (R15),
sin datos de ejemplo (R6).

**Dependencias con otras specs**: `ActivosService.cambiarEstado`/`exigirNoDeBaja` (spec-001) y
`OrdenesService.crearCorrectiva` (spec-003). Hasta que entren en `main`, se mockean con
`@MockitoBean` y el servicio tolera `UnsupportedOperationException` solo al crear la orden
correctiva (la avería no se pierde; se avisa en `avisos`).

## Formato: `[ID] [P?] [Escenario] Descripción`

- **[P]**: paralelizable. Rutas: `BE/` = backend main, `BT/` = backend test, `FE/` = frontend.

## Reglas para quien ejecute las tareas

- Todo en contenedores (`docker compose --profile test run …`).
- Orden: pruebas del escenario (fallo) → backend → frontend → punto de control.
- Id del criterio en el nombre de cada prueba (R6).

---

## Fase 1: Preparación

- [ ] T001 Confirmar en `main` el estado de `BE/averias/` (módulo, `AveriasService` de Fase 0,
  entidades `Averia`/`Aviso` en V1, `AveriaRepository`/`AvisoRepository`) y crear la rama
  `spec-006`

## Fase 2: Fundamentos del módulo `averias`

**Prueba independiente**: compilación y `ArquitecturaModularTest` en verde tras los DTO.

- [ ] T002 [P] Crear `BE/averias/web/AveriaDto.java` y `BE/averias/web/AvisoDto.java`
  (records con los campos exactos de `contracts/06`)
- [ ] T003 [P] Pruebas de seguridad de clase (patrón HU-06-CA10/CA11 parciales): sin sesión →
  401 y rol TECNICO en `GET /api/avisos` → 403 (en `BT/averias/AveriasTest.java`)

## Fase 3: Escenario 1 — Reportar avería (P1)

**Prueba independiente**: un técnico reporta una MEDIA sobre un activo OPERATIVO y la ve en
«Mis averías».

### Pruebas (escribir primero; deben FALLAR)

- [ ] T004 [P] Prueba **HU-06-CA1**: `POST /api/averias` → 201 con los datos; el activo queda
  EN_AVERIA (Clock fijo para fechas)
- [ ] T005 [P] Prueba **HU-06-CA2**: `GET /api/averias/mias` → lista paginada (0/20 por
  defecto) solo del técnico actual
- [ ] T006 [P] Prueba **HU-06-CA3**: descripción corta o vacía → 400 con `campos`
- [ ] T007 [P] Prueba **HU-06-CA4**: `fechaDeteccion` vacía → ahora; futura → 400
- [ ] T008 [P] Prueba **HU-06-CA8**: activo dado de baja → 400; activo ya EN_AVERIA →
  respuesta con `avisos` y sin duplicado

### Implementación

- [ ] T009 Implementar en `BE/averias/servicio/AveriasService.java` el reporte (validaciones,
  `fechaDeteccion`, `exigirNoDeBaja`, cambio a EN_AVERIA vía `cambiarEstado`, aviso de
  «ya tiene avería abierta»)
- [ ] T010 Implementar el listado «mis averías» con paginación de `contracts/00`

**Punto de control**: `tecnico1` puede reportar y listar en navegador; Escenario 1 en verde.

---

## Fase 4: Escenario 2 — Avería crítica (P1/P2)

**Prueba independiente**: reportar una CRITICA crea aviso + orden correctiva con prioridad
CRITICA y el activo queda EN_AVERIA.

- [ ] T011 [P] Prueba **HU-06-CA5**: CRITICA → `OrdenesService.crearCorrectiva` llamado con
  la avería y prioridad CRITICA (mock hasta spec-003)
- [ ] T012 [P] Prueba **HU-06-CA6/CA9**: CRITICA → existe `Aviso` 1:1 urgente; `GET /api/avisos`
  (PLAN) lo lista con `leido=false`
- [ ] T013 [P] Prueba **HU-06-CA7/CA8**: MEDIA/BAJA/ALTA no crean orden ni aviso; solo
  CRITICA
- [ ] T014 [P] Prueba **HU-06-CA10/CA11**: `GET /api/avisos` sin sesión → 401; rol TECNICO →
  403; rol PLAN ok
- [ ] T015 Completar en `AveriasService` la rama CRITICA (aviso + orden correctiva,
  transaccional, tolerancia documentada si `crearCorrectiva` aún es stub)

## Fase 5: Escenario 3 — Bandeja de avisos (P2)

**Prueba independiente**: el planificador ve el aviso, lo marca como leído y el contador
baja.

- [ ] T016 [P] Prueba **HU-06-CA12**: `POST /api/avisos/{id}/lectura` idempotente marca
  `leido`, `leidoPor` y `leidoEn`; segunda llamada no cambia nada
- [ ] T017 [P] Prueba **HU-06-CA13**: paginación por defecto en `GET /api/avisos`
- [ ] T018 Implementar el marcado de lectura y el contador de no leídos en
  `AveriasService`/repositorio

---

## Fase 6: Frontend

- [ ] T019 [P] Crear `FE/api/averias.js` (`reportarAveria`, `misAverias`) y
  `FE/api/avisos.js` (`avisos`, `noLeidos`, `marcarLeido`) sobre `FE/api/cliente.js`
- [ ] T020 Crear `FE/modulos/averias/ReportarAveriaModal.jsx` (gravedad, descripción con
  contador, fechas) invocado desde el detalle del activo
- [ ] T021 Crear `FE/modulos/avisos/AvisosPagina.jsx` (bandeja, contador no leídos con
  polling de 30 s, lectura al abrir, CRITICA en rojo) y añadir la ruta `/avisos` en
  `FE/App.jsx` con `RutaProtegida` `roles={['PLANIFICADOR']}`
- [ ] T022 [P] Crear `FE/modulos/avisos/AvisosPagina.test.jsx` (Vitest + Testing Library,
  mock del cliente): lista, lectura y contador; errores 401/403 visibles

**Punto de control**: recorrido V1–V9 del quickstart en verde.

---

## Fase 7: Cierre y validación

- [ ] T023 Comprobar que el aviso y la orden correctiva se crean de forma atómica y que un
  fallo de la orden no deja la avería huérfana sin aviso (nota en el código o en el aviso de
  error)
- [ ] T024 Ejecutar en contenedores el backend completo y el frontend; todo en verde
- [ ] T025 Recorrer `specs/006-reporte-averias/quickstart.md` §3 (V1–V9) en el navegador y
  anotar desviaciones
- [ ] T026 Marcar el estado real de todas las tareas, actualizar `spec.md` a «Implementado» y
  abrir PR de `spec-006` → `main` con la trazabilidad criterio → tarea → prueba; espera
  revisión de Izan (principio VII)

---

## Dependencias y orden de ejecución

### Dependencias de fase

- **Fase 1**: sin dependencias; bloquea las demás.
- **Fase 2**: depende de la 1.
- **Fase 3**: depende de la 2.
- **Fase 4**: depende de la 3 (la crítica reutiliza el reporte).
- **Fase 5**: depende de la 4 (los avisos nacen en la 4).
- **Fase 6**: depende de la 4 (menos el polling, en paralelo con la 5).
- **Fase 7**: depende de las fases 3–6.

### Dentro de cada fase

1. Pruebas (fallo) → 2. servicio → 3. controlador → 4. frontend → 5. punto de control.

### Oportunidades de paralelismo

- T002–T003; T004–T008; T011–T014; T016–T017; T019 y T022; backend (T009, T015, T018) y
  frontend (T019–T022) en paralelo si hay dos personas.

## Estrategia de implementación

### MVP (Escenarios 1 y 2)

1. Fases 1–4: reporte + crítica + orden correctiva + consultas.
2. **PARAR Y VALIDAR**: con `tecnico1` reportando una CRITICA sobre `activo1` y viendo el
   aviso con `planificador1`; `AveriasTest` en verde.
3. Escenario 3 y frontend (fases 5–6).
4. Fase 7: batería completa, quickstart y PR.

## Notas

- Un aviso por avería crítica (1:1, `data-model.md` §«Aviso»); no se crean avisos por email.
- HU-05 es la que cierra la avería (`resolverPorOrden`); esta spec no cambia ese flujo.
- 008 (indicadores) consultará `averiasEnPeriodo`/`abiertasDeActivo` sin tocar esta spec.

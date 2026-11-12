# Análisis de consistencia de spec-008 (`/speckit-analyze`)

**Fecha**: 2026-10-23 · **Ámbito**: `specs/008-indicadores-fiabilidad/` (`spec.md`, `plan.md`,
`tasks.md`) cruzado con la base común (`contracts/08-indicadores.md`, `data-model.md`,
`servicios-entre-modulos.md`) y la constitución v1.2.0.

## Resultado

Sin ambigüedades, contradicciones ni vacíos de trazabilidad que bloqueen la implementación.
Todos los criterios `HU-08-CA1…CA12` tienen al menos una tarea de prueba (T003–T009, T012,
T014, T019, T020) y los 2 endpoints del contrato 08 tienen tarea de implementación (T010,
T011, T013).

## Comprobaciones

| # | Comprobación | Resultado |
|---|---|---|
| A1 | CAs ↔ endpoints del contrato 08 | OK: 2 GET con tareas; 400 (fechas) y 401/403 cubiertos |
| A2 | Sin entidades ni migraciones nuevas | OK: todo se calcula sobre `averia`, `orden_trabajo`, `registro_ejecucion` y `activo` existentes |
| A3 | Datos solo vía servicios de origen | OK: `AveriasService.*EnPeriodo` y `ActivosService.activosDe`/`activosConUbicacion`; sin repositorios ajenos (principio II) |
| A4 | Definiciones MTBF/MTTR ↔ clarify | OK: Q1 (todas las gravedades), Q2 (horas naturales limitadas por alta), Q4 (MTTR solo resueltas) → plan y T004–T010 |
| A5 | Nulos y mensajes de la UI | OK: `fallos = 0` → `mtbf`/`mttr` a `null` (HU-08-CA3); la UI muestra «sin fallos en el periodo» y «sin datos» |
| A6 | Dependencias con specs de 001/006 | OK: mocks `@MockitoBean` + datos de prueba en BD de test; documentado en plan y tasks |
| A7 | Principio V (id de criterio en pruebas) | OK: todas las tareas de prueba nombran su `HU-08-CAm` |
| A8 | Sin cambios de base común | OK: contratos 00/05/06/08, data-model y datos de ejemplo intactos |

## Hallazgos menores (no bloqueantes)

- **H1**: el desglose por avería (HU-08-CA9) puede reutilizar la lista ya calculada en vez
  de una llamada extra a `AveriasService.deActivoEnPeriodo` (T014 lo permite); se decide en
  implementación según el coste de la consulta.
- **H2**: el MTBF se devuelve entero (redondeo hacia abajo); la spec no fija decimales. Se
  documenta en las Notas de tasks.md; si en revisión se piden decimales, cambiaría el DTO
  (contrato 08), lo que obligaría a actualizar el contrato en una sesión de clarify posterior.

## Siguiente fase

`/speckit-implement` sobre spec-008 respetando el orden de `tasks.md` y ejecutando siempre en
contenedores.

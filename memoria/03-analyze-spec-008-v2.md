# Análisis de consistencia de spec-008, segunda pasada (`/speckit-analyze`)

**Fecha**: 2026-11-13 · **Ámbito**: `specs/008-indicadores-fiabilidad/` (`spec.md`, `plan.md`,
`tasks.md`, `quickstart.md`) cruzado con `contracts/08-indicadores.md`, `data-model.md` §«Módulo
indicadores», `servicios-entre-modulos.md`, el menú común y la constitución v1.2.0 ·
**Responsable**: Francisco Torres (con Claude Code, siguiendo `.claude/skills/speckit-analyze`).

## Comando utilizado

```text
/speckit-analyze spec-008 (indicadores MTBF/MTTR), segunda pasada antes de implementar, con
spec-001 a spec-007 ya disponibles en la rama. Cruzar spec.md, plan.md y tasks.md con
contracts/08-indicadores.md, data-model.md (módulo indicadores), servicios-entre-modulos.md y
el menú común.
```

## Hallazgos

| ID | Categoría | Gravedad | Ubicación | Resumen | Resolución |
|----|-----------|----------|-----------|---------|------------|
| C1 | Constitución VI/VIII | CRÍTICA | spec clarify Q5 frente a CA11, FR-007 · contrato 08 · menú común · plan dec. 7 · tasks T011, T018 | Q5 dice «solo RESPONSABLE_FIABILIDAD»; CA11, FR-007, el contrato y el menú, también PLANIFICADOR | **Decisión de Francisco: ambos roles**; se corrige el texto de Q5 |
| C2 | Constitución IV/V | CRÍTICA | plan §Trazabilidad · tasks T007–T009, T014, T020 · quickstart | Numeración de CA desplazada (p. ej. T007 «CA5 = fechas», que es CA9; «CA12 = rendimiento», que son permisos) | Renumerado con CA1–CA12 de la spec |
| C3 | Constitución VIII | CRÍTICA | tasks Notas · plan dec. 1 | MTBF «entero, redondeo hacia abajo»; spec, data-model y contrato: un decimal | Un decimal |
| C4 | Constitución VIII | CRÍTICA | plan dec. 4 | MTTR de línea como media ponderada; spec y data-model: media de todas sus reparaciones. Línea sin activos con `null`; spec y contrato: no aparece | Corregido |
| I1 | Inconsistencia | ALTA | plan dec. 5 · tasks T014, T017 | Desglose con `GET /api/averias/de-activo/{id}` (no existe); CA7 y contrato: activos de la línea con `GET /api/indicadores/activos?lineaId=` | Contrato 08 |
| I2 | Inconsistencia | ALTA | plan · tasks | `ActivosService.activosDe` no existe; `repuestosDe` «como actividad»; simulacros innecesarios | `activosConUbicacion` y `averiasEnPeriodo` reales |
| I3 | Inconsistencia | ALTA | plan §DTOs/estructura | Nombres de campos y paquete distintos del contrato (`indicadores.fiabilidad`) | Contrato y paquete |
| G1 | Cobertura | ALTA | CA10, FR-003 | Filtros `plantaId`/`lineaId` sin tarea | Tarea nueva |
| G2 | Cobertura | ALTA | CA4, FR-006 | `averiasAbiertas` sin tarea | Tarea nueva |
| G3 | Cobertura | MEDIA | CA12 | Sin prueba de 403 para TECNICO y ADMIN, ni de acceso del PLANIFICADOR | Tarea nueva |
| G4 | Cobertura | MEDIA | SC-003 | 200 activos / 2.000 averías < 3 s sin medición | Prueba de volumen |
| U1 | Infraespecificación | MEDIA | spec casos límite | Activo sin ninguna hora de alta en el periodo | **Decisión de Francisco: se excluye**; añadido a la spec |
| U2 | Infraespecificación | MEDIA | data-model «Horas de alta» | Fin de la ventana = `fechaBaja ?? ahora` | Documentado en el plan |
| O1 | Desactualizado | MEDIA | plan · tasks T018 | Ruta en `App.jsx`; el patrón común es `PaginaDeOpcion.jsx` | `PaginaDeOpcion` (+1 línea) |
| L1–L3 | Redacción | BAJA | spec §Supuestos · `fiabilidad1` · clarify cita FR desplazados | | Corregido |

## Cobertura (antes de corregir)

20 requisitos (FR-001…FR-007, HU-08-CA1…CA12, SC-003) · 23 tareas · 80 % con alguna tarea ·
2 ambigüedades · 0 duplicados · **4 críticos**.

## Resultado

`spec.md` (Q5, caso límite U1 y supuestos), `plan.md`, `tasks.md` y `quickstart.md` corregidos;
las versiones anteriores quedan en git (`76ddb3b`). Siguiente fase: `/speckit-implement`.

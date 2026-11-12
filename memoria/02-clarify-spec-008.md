# Clarify de spec-008 (`/speckit-clarify`)

**Fecha**: 2026-10-23 · **Ámbito**: `specs/008-indicadores-fiabilidad/spec.md` ·
**Responsable**: Francisco Torres (con opencode, siguiendo el flujo de `.claude/skills/speckit-clarify`)

## Comando utilizado

```text
/speckit-clarify
```

## Procedimiento

Escaneo de ambigüedad de la spec contra la taxonomía del skill, cruzado con la constitución
v1.2.0 y la base común (`contracts/08-indicadores.md`,
`contracts/servicios-entre-modulos.md`, `data-model.md` §«averia» y §«alta»). Se formularon 6
preguntas; las respuestas quedan en la sección `Clarifications` del propio spec.

## Preguntas y decisiones

| # | Pregunta | Opciones | Decisión | Integrada en |
|---|----------|----------|----------|--------------|
| Q1 | ¿La gravedad BAJA cuenta como fallo? | A) todas · B) solo MEDIA+ | **A**: todas las averías del periodo (HU-08-CA1 no filtra) | `Clarifications`, FR-001 |
| Q2 | ¿Qué horas usa el MTBF si el activo se dio de alta en el periodo? | A) hasta 24 h/día desde el alta · B) periodo completo | **A**: horas naturales 24 h, limitadas por el alta del activo (HU-08-CA8) | `Clarifications`, FR-002 |
| Q3 | Periodo por defecto y fechas inválidas | A) últimos 12 meses; futura o desde>hasta → 400 · B) mes natural | **A**: últimos 12 meses (`Clock`); 400 si `hasta` es futura o `desde` > `hasta` (HU-08-CA5) | `Clarifications`, FR-004 |
| Q4 | ¿Averías sin resolver entran al MTTR? | A) solo resueltas · B) todas estimadas | **A**: solo las resueltas (con `fechaResolucion`); las abiertas cuentan como fallo (HU-08-CA2) | `Clarifications`, FR-003 |
| Q5 | ¿Qué rol accede? | A) solo RESPONSABLE_FIABILIDAD · B) también PLAN | **A**: solo RESPONSABLE_FIABILIDAD; resto → 403 (HU-08-CA11) | `Clarifications`, FR-006 |
| Q6 | Ordenación por defecto de la tabla | A) `nombre` asc; usuario reordena · B) MTBF asc | **A**: el backend no ordena (contrato 08); el frontend ordena por defecto por nombre y permite reordenar (HU-08-CA4) | `Clarifications`, FR-005 |

## Hallazgos sin pregunta (ya resueltos por la base común)

- Definiciones de MTBF/MTTR fijadas en la propia spec (Escenario 1) y en el contrato 08.
- `IndicadorActivo`/`IndicadorLinea` y campos exactos (`fallos`, `mtbf`, `mttr` con nulos)
  según `contracts/08-indicadores.md`.
- Datos de `Averia` (detección, resolución, orden correctiva) según `data-model.md`; el
  cálculo usa `AveriasService.deActivoEnPeriodo`/`averiasEnPeriodo` (firmas ya fijadas).
- `Europe/Madrid` única zona horaria (R11); el cálculo en horas se hace con la diferencia
  entre instantes, no con calendario.

## Revalidación de la checklist de requisitos

`checklists/requirements.md`: ítems en verde; los CAs siguen siendo comprobables.

## Siguiente paso

`/speckit-plan` sobre spec-008.

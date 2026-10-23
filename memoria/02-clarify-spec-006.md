# Clarify de spec-006 (`/speckit-clarify`)

**Fecha**: 2026-10-23 · **Ámbito**: `specs/006-reporte-averias/spec.md` ·
**Responsable**: Francisco Torres (con opencode, siguiendo el flujo de `.claude/skills/speckit-clarify`)

## Comando utilizado

```text
/speckit-clarify
```

## Procedimiento

Escaneo de ambigüedad de la spec contra la taxonomía del skill, cruzado con la constitución
v1.2.0 y la base común (`contracts/06-averias.md`, `contracts/servicios-entre-modulos.md`,
`data-model.md` §«averia» y §«Reglas de prioridad»). Se formularon 6 preguntas (una a la vez,
con recomendación justificada); las respuestas quedan en la sección `Clarifications` del
propio spec.

## Preguntas y decisiones

| # | Pregunta | Opciones | Decisión | Integrada en |
|---|----------|----------|----------|--------------|
| Q1 | ¿Cómo se entrega el aviso urgente? (HU-06-CA6) | A) solo in-app · B) email · C) in-app + email | **A**: solo in-app (bandeja + polling); sin notificaciones externas | `Clarifications`, FR-007 |
| Q2 | ¿Quién puede reportar averías? (HU-06-CA11) | A) TEC y PLAN · B) solo TEC | **A**: TEC y PLAN (contrato 06); el menú ya reserva el enlace a esos roles | `Clarifications`, FR-001, HU-06-CA11 |
| Q3 | Prioridad de la orden correctiva creada | A) = gravedad · B) siempre ALTA | **A**: igual a la gravedad (data-model §«Reglas de prioridad») | `Clarifications`, FR-004 |
| Q4 | Avería sobre activo ya EN_AVERIA (caso límite) | A) permitir con aviso · B) bloquear | **A**: permitir; la respuesta incluye `avisos` y el activo solo vuelve a OPERATIVO sin averías abiertas | `Clarifications`, HU-06-CA8, FR-003 |
| Q5 | Lectura de avisos (autor y alcance) | A) cualquier planificador, `leido` común · B) leído individual | **A**: `POST /api/avisos/{id}/lectura` idempotente; `leido`/`leidoPor` único por avería (data-model §«Aviso») | `Clarifications`, FR-008 |
| Q6 | Fecha por defecto de `fechaDeteccion` | A) ahora, futura → 400 · B) siempre manual | **A**: ahora (`Clock`); fecha futura → 400 (HU-06-CA4); `fechaRegistro` la pone el backend | `Clarifications`, HU-06-CA4 |

## Hallazgos sin pregunta (ya resueltos por la base común)

- Transiciones del activo (OPERATIVO↔EN_AVERIA) y `exigirNoDeBaja`/`cambiarEstado`
  (`servicios-entre-modulos.md`).
- Cierre de la avería por HU-05 (`AveriasService.resolverPorOrden`); el aviso se lee en la
  bandeja, no se cierra.
- `AveriaDto`/`AvisoDto` y errores exactos (400 con `campos`, 404 activo) según el contrato
  06.
- `ux_averia_abierta_por_activo`: solo una avería abierta por activo en la BD (data-model);
  el caso «ya tiene avería abierta» se detecta comprobando el activo EN_AVERIA y se devuelve
  en `avisos` (no se crean duplicados en BD).

## Revalidación de la checklist de requisitos

`checklists/requirements.md`: ítems en verde; los CAs siguen siendo comprobables.

## Siguiente paso

`/speckit-plan` sobre spec-006.

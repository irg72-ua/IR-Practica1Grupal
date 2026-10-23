# Clarify de spec-005 (`/speckit-clarify`)

**Fecha**: 2026-10-23 · **Ámbito**: `specs/005-registro-ejecucion-orden/spec.md` ·
**Responsable**: Francisco Torres (con opencode, siguiendo el flujo de `.claude/skills/speckit-clarify`)

## Comando utilizado

```text
/speckit-clarify
```

## Procedimiento

Escaneo de ambigüedad y cobertura de la spec contra la taxonomía del skill, cruzado con la
constitución v1.2.0 y la base común (`contracts/05-ejecucion.md`,
`contracts/servicios-entre-modulos.md`, `data-model.md` §«ejecucion» y §«Transiciones de
estado de la orden»). Se formularon 5 preguntas (una a la vez, con recomendación justificada);
las respuestas quedan en la sección `Clarifications` del propio spec y se integraron en los FR
y CAs afectados.

## Preguntas y decisiones

| # | Pregunta | Opciones | Decisión | Integrada en |
|---|----------|----------|----------|--------------|
| Q1 | ¿Es obligatoria la lectura de contador al cerrar una preventiva por horas? (HU-05-CA10) | A) opcional, si llega se registra · B) obligatoria para planes HORAS · C) nunca se registra aquí | **A**: `lecturaHoras` opcional; si llega, se registra la lectura (actualiza `horasUso`) y el plan usa ese valor; si no, el `horasUso` actual | `Clarifications`, FR-006/FR-010, HU-05-CA10 |
| Q2 | ¿El cierre es un solo paso o varios? | A) un `POST /cierre` atómico · B) guardar borrador y cerrar después | **A**: un único cierre transaccional (`contracts/05`): checklist + consumos + tiempo + efectos | `Clarifications`, FR-004, FR-005 |
| Q3 | Tiempo > 3 × duración estimada (caso límite) | A) 400 `CONFIRMACION_REQUERIDA` + confirmación en UI · B) bloquear · C) permitir sin más | **A**: el backend exige `confirmarExceso: true` y la UI pide confirmación | `Clarifications`, HU-05-CA5, FR-004 |
| Q4 | ¿Se puede desmarcar un punto ya marcado? | A) sí, mientras EN_CURSO · B) no | **A**: `DELETE .../puntos/{posicion}` mientras EN_CURSO; al cerrar todo debe estar marcado | `Clarifications`, FR-002, HU-05-CA14 |
| Q5 | ¿Un técnico puede ejecutar órdenes de otro? | A) no (403) · B) sí con permiso especial | **A**: no; rol TECNICO + orden asignada al usuario actual (contrato 05) | `Clarifications`, HU-05-CA12, FR-008 |

## Hallazgos sin pregunta (ya resueltos por la base común)

- Transiciones de estado (PENDIENTE→EN_CURSO→COMPLETADA) y errores 409/403 según
  `data-model.md` §«Transiciones de estado de la orden» y `contracts/05`.
- `NO_APLICA` prohibido en puntos críticos y observación obligatoria: `data-model.md`
  §«ResultadoPunto», FR-002.
- Repuestos solo los vinculados al activo (`ActivosService.repuestoVinculado`, HU-05-CA8).
- Efectos del cierre (plan, avería, activo): `contracts/05` y
  `servicios-entre-modulos.md` (`PlanesService.registrarEjecucion`,
  `AveriasService.resolverPorOrden`).
- Orden sin checklist (caso límite): se puede cerrar con solo tiempo y observaciones (la
  lista de puntos vacía no bloquea el cierre).

## Revalidación de la checklist de requisitos

`checklists/requirements.md`: ítems en verde tras las clarificaciones; los CAs siguen en
formato Dado/Cuando/Entonces y comprobables.

## Siguiente paso

`/speckit-plan` sobre spec-005 (plan técnico de la historia, coherente con
`specs/000-base-comun/`).

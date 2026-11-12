# Clarify de spec-004 (`/speckit-clarify`)

**Fecha**: 2026-10-23 · **Ámbito**: `specs/004-consulta-ordenes-tecnico/spec.md` ·
**Responsable**: Francisco Torres (con opencode, siguiendo el flujo de `.claude/skills/speckit-clarify`)

## Comando utilizado

```text
/speckit-clarify
```

## Procedimiento

Escaneo de ambigüedad y cobertura de la spec contra la taxonomía del skill (alcance funcional,
modelo de datos, interacción/UX, calidad no funcional, integración, casos límite, terminología),
cruzado con la constitución v1.2.0 y la base común (`contracts/03-ordenes.md`,
`contracts/00-convenciones-api.md`, `data-model.md`). El script `check-prerequisites.ps1` no
funciona fuera de Claude Code porque resuelve el directorio de feature desde
`.specify/feature.json`; se trabajó directamente sobre la ruta de la spec.

Se formularon 4 preguntas (una a la vez, con recomendación justificada); las respuestas quedan
en la sección `Clarifications` del propio spec y se integraron en los FR y CAs afectados.

## Preguntas y decisiones

| # | Pregunta | Opciones | Decisión | Integrada en |
|---|----------|----------|----------|--------------|
| Q1 | ¿Qué incluye el filtro «esta semana»? (HU-04-CA6) | A) lunes–domingo, sin retrasadas previas · B) semana + retrasadas previas · C) ventana móvil 7 días | **A**: semana natural lunes–domingo; retrasadas de semanas anteriores solo en «Todas» y «Hoy» | `Clarifications`, FR-005, HU-04-CA6 |
| Q2 | Detalle de una orden propia ya COMPLETADA/CANCELADA por URL directa | A) 404 · B) 200 solo lectura | **A**: 404 «No encontrada»; la UI muestra «orden cerrada» | `Clarifications`, HU-04-CA4, FR-006 |
| Q3 | Cómo se muestra el detalle de una orden correctiva (sin checklist) | A) ocultar sección · B) mensaje + avería | **B**: «Esta orden correctiva no tiene checklist» y, debajo, los datos de la avería | `Clarifications`, HU-04-CA7 |
| Q4 | Dónde vive la acción «Iniciar» (004 es solo lectura, 005 modifica) | A) botón que navega a HU-05 · B) botón en 004 que llama a la API de 005 · C) página aparte de HU-005 | **A**: botón «Iniciar» en el detalle de una orden PENDIENTE que navega al módulo `ejecucion` (HU-05); spec-004 no modifica la orden | `Clarifications`, Escenario 2, FR-008 |

## Hallazgos sin pregunta (ya resueltos por la base común)

- Retrasada: `estado ∈ {PENDIENTE, EN_CURSO} ∧ fechaProgramada < hoy` (`data-model.md`).
- Paginación por defecto `?pagina=0&tamano=20`, máximo 100 (`contracts/00` §3).
- 403 vs 404 en detalle: 403 para orden de otro técnico, 404 para inexistente/cerrada
  (`contracts/03-ordenes.md`).
- Desempate de igual prioridad y fecha: por fecha programada ascendente (FR-002); con datos
  reales no hay dos órdenes idénticas en la misma fecha en los datos de ejemplo.

## Revalidación de la checklist de requisitos

`checklists/requirements.md`: **16/16 → 16/16** ítems en verde. Sin regresiones: las
clarificaciones no introdujeron detalles de implementación prohibidos ni ambigüedades nuevas;
los CAs siguen en formato Dado/Cuando/Entonces y comprobables.

## Siguiente paso

`/speckit-plan` sobre spec-004 (plan técnico de la historia, coherente con
`specs/000-base-comun/`).

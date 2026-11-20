# Converge de spec-006 (`/speckit-converge`)

**Fecha**: 2026-11-19 · **Ámbito**: `specs/006-reporte-averias/` frente al código de `main` tras
las PR #7–#11 · **Responsable**: Francisco Torres (con Claude Code, siguiendo
`.claude/skills/speckit-converge`) · **Revisor**: Izan Ruzafa.

## Comando utilizado

```text
/speckit-converge spec-006 (reporte de averías) sobre main tras las PR #7–#11: evaluar el código
frente a spec, plan y tareas; memoria en memoria/04-converge-spec-006.md. Sin tocar ficheros de
otras specs.
```

## Comprobado

FR-001…FR-006, HU-06-CA1…CA12 (todos con prueba), SC-002 y SC-003, las decisiones 1–8 del plan
revisado el 2026-11-12/13 y los principios I–VIII. Pruebas sobre `main` (`00737ca`): backend
231/231 y frontend 121/121 en 3 pasadas sin errores no controlados.

## Hallazgos

| ID | Tipo | Gravedad | Origen | Evidencia | Tarea |
|---|---|---|---|---|---|
| F1 | partial | ALTA | HU-06-CA7 | Desde la revisión U3 (2026-11-13) el número de no leídos solo se ve dentro de `/avisos`; el planificador entra por `/planes`. Mostrarlo al entrar exige un fichero común (`Layout.jsx`) | T031 (bloqueada: decisión de Francisco / propuesta a Izan) |
| F2 | partial | BAJA | plan, decisión 7 | `AvisosPagina.jsx` usa `List`, obsoleto en Ant Design 6.6 (10 avisos en el log de pruebas) | T032 |

Resultado: `tasks_appended` (Fase 9, T031–T032). La T030 (PR) ya está cumplida con la PR #8.

## Implementación de la Fase 9 (2026-11-19)

Ver la sección «Implementación» al final de `tasks.md` y la memoria de este cierre en
`memoria/cierre-francisco-2026-11-19.md`.

## Cierre de T031 (2026-11-19)

T031 se cierra por aclaración de la spec (clarify, sesión 2026-11-19): HU-06-CA7 pasa a decir
que el planificador ve el número de avisos no leídos al abrir «Avisos», que es lo implementado y
probado (`hu06_ca7_bandejaYTotal`, `AvisosPagina` HU-06-CA7). Así no se modifica el menú común
(`Layout.jsx`) desde esta spec. Resultado: spec-006 sin tareas abiertas.

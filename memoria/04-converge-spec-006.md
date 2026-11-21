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

## 2.ª iteración de converge (2026-11-21)

**Responsable**: Francisco Torres (con Claude Code, `.claude/skills/speckit-converge`, Spec Kit
1.0.7) · **Revisor**: Izan Ruzafa · **Código**: `main` (`e06e058`).

### Comando utilizado

```text
/speckit-converge spec-006 (reporte de averías), segunda iteración tras implementar la Fase 9
(T031 por aclaración de HU-06-CA7 y T032): contrastar de nuevo el código con spec.md, plan.md y
tasks.md, incluidas las tareas ya marcadas como hechas, y conservar una prueba reproducible del
antes y el después de cada corrección.
```

### Pruebas reproducibles: antes / después

| Corrección | Cómo reproducirla | Antes | Después |
|---|---|---|---|
| T032: `List` de Ant Design, obsoleto en 6.6 (F2) | `npx vitest run src/modulos/avisos` en `node:24-alpine`, contando las líneas `Warning: [antd: List] … deprecated` | Con `AvisosPagina.jsx` de `614035f^`: **10 avisos** de componente obsoleto; 5/5 pruebas OK | Con el de `main`: **0 avisos**; 5/5 pruebas OK |
| T031: número de avisos no leídos (F1, cerrada por clarify) | `AveriasTest.hu06_ca7_bandejaYTotal` y `AvisosPagina.test.jsx` («HU-06-CA7: … el número sin leer») | HU-06-CA7 pedía verlo «al entrar»; el número solo estaba en `/avisos` (hallazgo F1, *partial*) | La spec aclarada (clarify del 2026-11-19) pide verlo al abrir «Avisos», que es lo implementado; las dos pruebas pasan |

### Evaluación

- **Comprobado**: FR-001…FR-006, HU-06-CA1…CA12 (las 12 con prueba de backend, 10 también en el
  frontend), SC-001…SC-003, las decisiones 1–8 del plan y los principios I–VIII.
  `AveriasTest` 19/19 y la batería completa (backend 232/232, frontend 125/125) en verde sobre
  el código final (desde `7cc92b1` solo cambian documentos, un comentario y la etiqueta «referencia»
  de los planes por horas).
- **Tareas ya marcadas**: T031 y T032 cumplen lo que piden: la sustitución de `List` no cambia lo
  que se muestra (mismas 5 pruebas) y quita los avisos.
- **Código sin justificación en los documentos**: ninguno.

**Resultado**: `converged`, sin hallazgos. `tasks.md` queda sin cambios, como pide la skill.

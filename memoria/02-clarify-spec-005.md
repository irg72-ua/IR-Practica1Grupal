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

## Tres situaciones de la historia

Añadido el 2026-11-21 al preparar la entrega: las tres situaciones que se tuvieron en cuenta al
aclarar la historia (recorrido habitual, entrada inválida y permisos o estado), con las
decisiones de clarify que las fijan, los criterios que las recogen, las pruebas automáticas que
las comprueban y el vídeo de la demo donde se ven. No cambia ninguna decisión: solo las agrupa.

| Situación | Qué debe pasar | Decisión de clarify | Criterios | Pruebas (backend) | Demo |
|---|---|---|---|---|---|
| Recorrido habitual | El técnico inicia la orden, marca la checklist, registra repuestos y la cierra en un solo paso; el plan se reprograma y, si es correctiva, la avería se resuelve | Q1 (lectura de horas opcional, solo en planes por horas), Q2 (cierre atómico), Q4 (desmarcar mientras está en curso) | HU-05-CA1, CA2, CA4, CA6, CA10, CA11 | `hu05_ca1_iniciarOrden`, `hu05_ca2_cerrarOrdenCompleta`, `hu05_ca4_desmarcarPunto`, `hu05_ca10_*`, `hu05_ca11_*` | `05-ejecucion.mp4` |
| Entrada inválida | Tiempo vacío, 0 o negativo, cantidad de repuesto no válida, puntos críticos sin hacer o un tiempo superior al triple del estimado sin confirmar: no se cierra y se indica el error | Q3 (> 3× estimado → `CONFIRMACION_REQUERIDA`) | HU-05-CA3, CA5, CA7, CA8 | `hu05_ca3_puntoCriticoSinHacer`, `hu05_ca5_tiempoEmpleado`, `hu05_ca5_tripleExactoSinConfirmacion`, `hu05_ca7_cantidadInvalida` | `05-ejecucion.mp4` |
| Permisos o estado | No se ejecutan órdenes de otro técnico; una orden cerrada, no iniciada o de un activo de baja no admite registros ni cierre | Q5 (órdenes ajenas → 403) | HU-05-CA12, CA13, CA14 | `hu05_ca12_ordenDeOtroTecnico`, `hu05_ca13_ordenCerrada`, `hu05_ca13_activoDeBajaNoSeInicia`, `hu05_ca14_cerrarSinIniciar` | `05-ejecucion.mp4` |

## Diff de `spec.md` (antes → después)

Generado con `git diff 73c8314 4400986 -- specs/005-registro-ejecucion-orden/spec.md` (añadido el 2026-11-21 al preparar la entrega).

`73c8314` es el borrador de la spec creado en el esqueleto inicial; `4400986` es el commit que integra el clarify (sección `Clarifications`).

```diff
diff --git a/specs/005-registro-ejecucion-orden/spec.md b/specs/005-registro-ejecucion-orden/spec.md
index 62a267e..c21ac8a 100644
--- a/specs/005-registro-ejecucion-orden/spec.md
+++ b/specs/005-registro-ejecucion-orden/spec.md
@@ -2,11 +2,11 @@
 
 **Identificador**: spec-005 · **Historia**: HU-05 · **Responsable**: Francisco Torres
 
-**Rama prevista**: `spec-005` (no creada todavía)
+**Rama**: `spec-005` (creada el 2026-10-23 desde `main`)
 
 **Creada**: 2026-10-22
 
-**Estado**: Borrador
+**Estado**: Planificado (clarify 2026-10-23; plan y tareas 2026-10-23; pendiente de implementar)
 
 **Entrada**: narrativa SI-12 (segundo párrafo, «Al ejecutar cada orden, el técnico tiene que
 documentar lo que ha hecho…») e historia HU-05 de `docs/historias.md`.
@@ -17,6 +17,29 @@ Como técnico de mantenimiento, quiero registrar la ejecución de una orden de t
 tareas hechas según el checklist, el tiempo empleado y los repuestos usados, para dejar
 constancia del trabajo y cerrar la orden.
 
+## Clarifications
+
+### Session 2026-10-23
+
+- Q: Al cerrar una preventiva cuyo plan es por horas (HU-05-CA10), ¿es obligatorio registrar
+  la lectura del contador? → A: No. `lecturaHoras` es opcional en el cierre; si el técnico la
+  introduce, se registra como lectura del contador del activo (se actualiza su `horasUso`) y
+  el plan recalcula su próxima intervención con ese valor; si no, el plan usa el `horasUso`
+  actual del activo. En el formulario se muestra el campo solo cuando el plan de origen es
+  `HORAS`.
+- Q: ¿El cierre se confirma en un solo paso o en varios? → A: Un solo paso y atómico:
+  `POST /api/ejecuciones/{ordenId}/cierre` guarda checklist, consumos, tiempo, observaciones
+  y los efectos sobre plan/avería/activo en una única transacción (`contracts/05-ejecucion.md`).
+- Q: Si el tiempo empleado supera el triple de la duración estimada (caso límite), ¿qué
+  ocurre? → A: El backend responde 400 con código `CONFIRMACION_REQUERIDA` y la UI muestra un
+  diálogo de confirmación; al aceptar, se repite la llamada con `confirmarExceso: true`.
+- Q: ¿Se puede desmarcar un punto del checklist ya marcado? → A: Sí, mientras la orden esté
+  EN_CURSO, vía `DELETE .../puntos/{posicion}` (también los críticos); al cerrar deben quedar
+  todos marcados (los críticos, como «hecho»).
+- Q: ¿Puede un técnico ejecutar una orden de otro técnico? → A: No: todos los endpoints de
+  `/api/ejecuciones/**` exigen rol TECNICO y que la orden esté asignada al usuario actual
+  (403 si no, HU-05-CA12); los estados se validan con 409 según `data-model.md` §«Transiciones».
+
 ## Escenarios de usuario y pruebas *(obligatorio)*
 
 ### Escenario 1 - Iniciar y completar una orden siguiendo el checklist (Prioridad: P1)
```

## Siguiente paso

`/speckit-plan` sobre spec-005 (plan técnico de la historia, coherente con
`specs/000-base-comun/`).

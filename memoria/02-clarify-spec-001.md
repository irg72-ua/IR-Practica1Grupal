# Clarify de spec-001 (`/speckit-clarify`)

**Fecha**: 2026-10-29 · **Ámbito**: `specs/001-jerarquia-activos-repuestos/spec.md` ·
**Responsable**: Izan Ruzafa (con Claude Code, siguiendo el flujo de `.claude/skills/speckit-clarify`)

## Comando utilizado

```text
/speckit-clarify Aclara specs/001-jerarquia-activos-repuestos/spec.md respetando la constitución
v1.2.0 y la base común (specs/000-base-comun: data-model.md, contracts/ y
servicios-entre-modulos.md), sin contradecirlas. Cubre al menos 3 situaciones: un caso
habitual, una entrada inválida o límite y una de permisos o estado. Ten en cuenta que
spec-005 y spec-006 de Francisco ya dependen de esta spec. [...]
```

Lanzado en la rama `spec-001`, fijando antes la variable en `cmd` con
`set SPECIFY_FEATURE_DIRECTORY=specs/001-jerarquia-activos-repuestos`.

## Procedimiento

Escaneo de ambigüedad y cobertura de la spec contra la taxonomía del skill, cruzado con la
constitución v1.2.0 (principios VI y VIII), `data-model.md` §«Módulo activos» y §4.2,
`contracts/01-activos.md`, `contracts/00-convenciones-api.md` (errores 409 y `avisos`) y
`contracts/servicios-entre-modulos.md` (métodos de `ActivosService` que usan spec-004, 005, 006
y 008, y los verificadores `UsoActivoVerificador` / `UsoRepuestoVerificador`). También se
revisó cómo consumen esta spec `specs/005-*/plan.md` y `specs/006-*/plan.md`.
Se formularon 5 preguntas (una a la vez, con recomendación justificada); las respuestas
quedan en la sección `Clarifications` del propio spec y se integraron en los FR, CAs, casos
límite, entidades y supuestos afectados.

Situaciones cubiertas (enunciado §5.1): **habitual** → Q3 (editar el tipo de un activo);
**entrada inválida o límite** → Q1 (retirar un activo con OT abiertas), Q4 (eliminar un
repuesto con consumos o vínculos) y Q5 (nombres duplicados con mayúsculas/espacios);
**permisos o estado** → Q2 (activo dado de baja: solo lectura y reactivación).

## Preguntas y decisiones

| # | Pregunta | Opciones | Decisión | Integrada en |
|---|----------|----------|----------|--------------|
| Q1 | ¿Qué pasa si se retira un activo con órdenes pendientes o en curso? (HU-01-CA6) | A) se permite, órdenes siguen y `avisos` con cuántas quedan · B) 409 hasta cerrarlas · C) se permite y se cancelan las pendientes | **A** (recomendada): coherente con `data-model.md` («un activo DE_BAJA se sigue mostrando en órdenes abiertas») y sin 409 en `DELETE /api/activos/{id}`; spec-005 puede cerrar esas órdenes | `Clarifications`, HU-01-CA6, FR-005 |
| Q2 | ¿Se puede modificar o reactivar un activo dado de baja? | A) baja definitiva y solo lectura · B) el administrador puede reactivarlo · C) definitiva, pero editable nombre/ubicación | **B** (se recomendaba A): reactivación DE_BAJA → OPERATIVO; mientras está de baja, solo lectura (409, ya en el contrato) | `Clarifications`, HU-01-CA15 y CA16 (nuevos), FR-005, entidad Activo, Supuestos |
| Q3 | ¿Qué hace el sistema si se cambia el tipo de un activo con planes activos? (HU-01-CA4) | A) se permite con aviso; órdenes ya generadas conservan su checklist · B) 409 · C) se permite sin aviso | **A** (recomendada): usa `avisos` de las convenciones de la API | `Clarifications`, HU-01-CA4, Casos límite |
| Q4 | ¿Se puede eliminar un repuesto del catálogo? | A) sí si no tiene consumos (409 si los tiene); sus vínculos se quitan con aviso · B) solo sin consumos ni vínculos · C) nunca | **A** (recomendada): usa `UsoRepuestoVerificador.tieneConsumos` (spec-005) de la base común | `Clarifications`, HU-01-CA17 y CA18 (nuevos), FR-007, Supuestos |
| Q5 | ¿Los nombres de planta, línea y tipo se comparan ignorando mayúsculas y espacios? | A) sí, guardando lo escrito · B) comparación exacta · C) sí, y se guardan normalizados en mayúsculas | **A** (recomendada; al principio se eligió C y después se cambió a A para no tocar la base común): se comparan sin distinguir mayúsculas y sin espacios al inicio o final, pero se guardan tal como se escriben (solo `trim`) | `Clarifications`, Casos límite, entidades Planta/Linea/TipoActivo, Supuestos |

## Cambios de base común que generan las decisiones (aceptados por Francisco)

Por decisión de Izan, se aplicaron en `specs/000-base-comun/` el 2026-10-29, antes del plan
(`data-model.md` y `contracts/01-activos.md`), junto con dos interfaces de conteo que salieron
al planificar (`servicios-entre-modulos.md`). Francisco los aceptó el 2026-10-29, incluida la
regla de `cambiarEstado` (principio VIII); el hallazgo C1 de `memoria/03-analyze-spec-001.md`
queda resuelto por acuerdo.

| Origen | Cambio necesario | Afecta a Francisco |
|---|---|---|
| Q2 | `data-model.md`: transición DE_BAJA → OPERATIVO (reactivación, 001), `fechaBaja` vuelve a nulo. `contracts/01-activos.md`: acción de reactivación (p. ej. `POST /api/activos/{id}/reactivacion`, ADMIN, 409 si no está de baja) | spec-006: `exigirNoDeBaja` deja de rechazar el activo una vez reactivado (sin cambio de firma) |
| Q4 | `contracts/01-activos.md`: fila `DELETE /api/repuestos/{id}` (ADMIN; 204 o 200 con `avisos`; 409 «tiene consumos»; 404) | spec-005 debe implementar `UsoRepuestoVerificador` (ya previsto en la base común) |
| Plan (Q1+Q2) | `servicios-entre-modulos.md`: `OrdenesAbiertasDeActivo` y `PlanesActivosDeActivo` (ya aplicadas; las implementan 003 y 002, de Izan) | No |
| Analyze I1 | Regla de `ActivosService.cambiarEstado`: no modifica un activo DE_BAJA (solo sale de la baja con la reactivación). Aceptada y anotada en la fila de `cambiarEstado` de `servicios-entre-modulos.md` (y en `plan.md` §5) | spec-005/006: cerrar una correctiva de un activo de baja no lo devuelve a OPERATIVO |

## Hallazgos sin pregunta (ya resueltos por la base común o la spec)

- **Stock negativo**: no aplica; «No se gestiona stock ni compras» (Supuestos) y `data-model.md`
  §Repuesto («No hay stock ni compras»). La cantidad consumida (> 0) es de spec-005.
- **Códigos duplicados** de activo y repuesto: HU-01-CA2/CA11 + normalización `trim` +
  mayúsculas (Casos límite y `data-model.md`), 409 en el contrato.
- **Borrar un activo con OT, planes o averías**: HU-01-CA6/CA7 + `UsoActivoVerificador` (lo
  implementan 002, 003 y 006); hasta entonces el verificador devuelve `true` (siempre baja).
- **Permisos**: HU-01-CA13/CA14 ya fijan ADMIN_DATOS_MAESTROS para modificar y cualquier rol
  autenticado para consultar; coherente con el principio VI y `contracts/00` §6 (403/401).
- **Vínculo duplicado** de repuesto: idempotente (`PUT` 204, PK compuesta).
- **Inconsistencia detectada fuera de esta spec** (para el analyze): `specs/006-*/plan.md`
  dice que `exigirNoDeBaja` produce 400 con `campos`, mientras que
  `servicios-entre-modulos.md` y `contracts/00` §4 lo definen como 409. Se comunica a Francisco.
- **Pendiente para spec-002/003 (Izan)**: qué ocurre con los planes activos de un activo dado
  de baja (¿dejan de generar órdenes?). Se tratará en el clarify de spec-002.

## Revalidación de la checklist de requisitos

`checklists/requirements.md`: 16/16 → 16/16 ítems en verde; ningún cambio de estado. Los CAs
nuevos (CA15–CA18) siguen el formato Dado/Cuando/Entonces y son comprobables. Se ha
actualizado a mano el texto del ítem de criterios de aceptación: «14 criterios» → «18 criterios».

Q5 no genera cambios de base común: comparar sin distinguir mayúsculas solo concreta la regla
«único» de `data-model.md` y no afecta a los datos de ejemplo del §4.2.

## Diff de `spec.md` (antes → después)

Obtenido con `git diff -U1 specs/001-jerarquia-activos-repuestos/spec.md` respecto a `HEAD`
(`b749dea`); 81 líneas añadidas y 9 eliminadas. Incluye los retoques posteriores al clarify (línea «Rama», supuestos de base común y casos límite del analyze U1–U3).

```diff
@@ -4,3 +4,3 @@
 
-**Rama prevista**: `spec-001` (no creada todavía)
+**Rama**: `spec-001`
 
@@ -19,2 +19,26 @@ base de activos fiable sobre la que planificar el mantenimiento.
 
+## Clarifications
+
+### Session 2026-10-29
+
+- Q: ¿Qué debe pasar si el administrador retira un activo que todavía tiene órdenes de trabajo
+  pendientes o en curso? → A: Se permite: el activo pasa a «de baja», sus órdenes abiertas
+  siguen su curso hasta cerrarse y la respuesta incluye un aviso no bloqueante (`avisos`) con
+  cuántas órdenes abiertas quedan.
+- Q: ¿Se puede modificar o volver a poner en servicio un activo que ya está dado de baja? →
+  A: El administrador puede reactivarlo (DE_BAJA → OPERATIVO). Mientras está de baja no se
+  puede modificar ni cambiar su vínculo con repuestos. Requiere añadir una transición y un
+  endpoint a la base común (principio VIII).
+- Q: Si el administrador cambia el tipo de un activo que ya tiene planes preventivos activos,
+  ¿qué debe hacer el sistema? → A: Se permite; las órdenes ya generadas conservan su
+  checklist, las futuras usan el del tipo nuevo y la respuesta avisa, sin bloquear, de cuántos
+  planes activos tiene el activo.
+- Q: ¿Se puede eliminar un repuesto del catálogo y, si se puede, en qué condiciones? → A: Se
+  puede eliminar si no tiene consumos registrados (si los tiene, se rechaza indicándolo); si
+  solo tiene vínculos con activos, se eliminan con él y se avisa de a cuántos activos afectaba.
+- Q: Al comprobar si un nombre de planta, línea o tipo de activo está repetido, ¿hay que
+  ignorar mayúsculas y espacios al principio y al final, igual que con los códigos? → A: Sí, se
+  comparan sin distinguir mayúsculas y sin espacios al inicio o final, pero se guardan tal como
+  se escriben (solo se quitan los espacios del principio y del final).
+
 ## Escenarios de usuario y pruebas *(obligatorio)*
@@ -46,3 +70,5 @@ correctamente anidados en el árbol con su tipo y ubicación.
   tipo o ubicación, **entonces** los cambios se guardan y se muestran en el árbol y en la
-  ficha del activo.
+  ficha del activo. Si cambia el tipo de un activo con planes preventivos activos, el cambio
+  se guarda igualmente y el sistema avisa, sin bloquear, de cuántos planes activos tiene: las
+  órdenes ya generadas conservan su checklist y las futuras usarán el del tipo nuevo.
 
@@ -69,5 +95,13 @@ la información que necesita.
   **cuando** el administrador lo retira, **entonces** el activo queda en estado «de baja»,
-  conserva todo su historial y deja de estar disponible para nuevos planes y averías.
+  conserva todo su historial y deja de estar disponible para nuevos planes y averías. Si tiene
+  órdenes pendientes o en curso, la baja se permite igualmente: esas órdenes siguen su curso
+  hasta cerrarse y el sistema avisa, sin bloquear, de cuántas órdenes abiertas quedan.
 - **HU-01-CA7**: **Dado** un activo sin ningún dato asociado, **cuando** el administrador lo
   elimina, **entonces** desaparece del árbol.
+- **HU-01-CA15**: **Dado** un activo dado de baja, **cuando** el administrador intenta
+  modificar sus datos o vincularle o desvincularle repuestos, **entonces** el sistema lo
+  impide e indica que el activo está de baja.
+- **HU-01-CA16**: **Dado** un activo dado de baja, **cuando** el administrador lo reactiva,
+  **entonces** el activo vuelve a estado operativo, conserva todo su historial y vuelve a estar
+  disponible para nuevos planes y averías.
 
@@ -117,2 +151,8 @@ del activo.
   con él se conservan.
+- **HU-01-CA17**: **Dado** un repuesto con consumos registrados en alguna orden, **cuando** el
+  administrador intenta eliminarlo del catálogo, **entonces** el sistema lo impide e indica que
+  el repuesto tiene consumos.
+- **HU-01-CA18**: **Dado** un repuesto sin consumos vinculado a uno o más activos, **cuando**
+  el administrador lo elimina, **entonces** el repuesto y sus vínculos desaparecen y el sistema
+  avisa de a cuántos activos afectaba.
 
@@ -142,3 +182,15 @@ resto de roles solo puede consultarlos.
   distinguir mayúsculas y sin espacios al inicio o final («prn-01 » equivale a «PRN-01»).
+- Nombre de planta, línea o tipo de activo con espacios o mayúsculas/minúsculas distintas: se
+  compara sin distinguir mayúsculas y sin espacios al inicio o final, así que «compresor »
+  choca con un tipo «Compresor» ya existente; el nombre se guarda tal como se escribe, solo
+  sin los espacios del principio y del final.
 - Mover un activo a otra línea: está permitido y conserva su historial.
+- Cambiar el tipo de un activo con planes activos: está permitido con aviso no bloqueante; no
+  modifica el checklist de las órdenes ya generadas.
+- Reactivar un activo que se dio de baja estando en avería: queda operativo aunque su avería
+  siga abierta; esa avería se resuelve cuando se cierra su orden correctiva.
+- Eliminar un tipo de activo sin activos pero con checklist definido (HU-02): el sistema lo
+  impide e indica que el tipo tiene un checklist asociado.
+- Retirar un activo sin planes, órdenes ni averías pero con lecturas de contador: las lecturas
+  cuentan como historial, así que el activo se da de baja en lugar de borrarse.
 - Árbol con muchas líneas y activos: debe poder plegarse y desplegarse por planta y línea.
@@ -157,3 +209,7 @@ resto de roles solo puede consultarlos.
 - **FR-005**: El sistema DEBE dar de baja (no borrar) los activos con datos asociados,
-  conservando su historial, y excluirlos de nuevas planificaciones y reportes de avería.
+  conservando su historial, y excluirlos de nuevas planificaciones y reportes de avería. La
+  baja no bloquea ni cancela las órdenes abiertas del activo, que pueden ejecutarse y cerrarse
+  con normalidad; el sistema informa de cuántas quedan abiertas. Un activo de baja es de solo
+  lectura (no se modifica ni cambia su vínculo con repuestos) hasta que el administrador lo
+  reactiva, momento en que vuelve a estado operativo conservando su historial.
 - **FR-006**: El sistema DEBE permitir mantener un catálogo de tipos de activo con nombre único
@@ -161,3 +217,4 @@ resto de roles solo puede consultarlos.
 - **FR-007**: El sistema DEBE permitir mantener un catálogo de repuestos con código único,
-  nombre y unidad de medida.
+  nombre y unidad de medida, y eliminar los repuestos sin consumos registrados (sus vínculos
+  con activos se eliminan con ellos, con aviso); un repuesto con consumos no se puede eliminar.
 - **FR-008**: El sistema DEBE permitir vincular y desvincular repuestos a cada activo.
@@ -170,8 +227,13 @@ resto de roles solo puede consultarlos.
 
-- **Planta**: instalación industrial; nombre único.
-- **Linea**: línea de producción de una planta; nombre único dentro de su planta.
+- **Planta**: instalación industrial; nombre único (comparado sin distinguir mayúsculas y sin
+  espacios al inicio o final; se guarda tal como se escribe, sin esos espacios).
+- **Linea**: línea de producción de una planta; nombre único dentro de su planta, comparado y
+  guardado como el de la planta.
 - **Activo**: equipo físico; código único, nombre, tipo, ubicación (descripción de la posición
   exacta dentro de la línea), estado (operativo, en avería, de baja) y horas de uso acumuladas
-  (las actualiza HU-02).
-- **TipoActivo**: clasificación de activos; nombre único. Agrupa el checklist definido en HU-02.
+  (las actualiza HU-02). Transiciones propias de HU-01: alta → operativo; retirada con datos
+  asociados → de baja; reactivación de baja → operativo.
+- **TipoActivo**: clasificación de activos; nombre único, comparado y guardado como el de la
+  planta.
+  Agrupa el checklist definido en HU-02.
 - **Repuesto**: pieza del catálogo; código único, nombre, unidad de medida. Relación muchos a
@@ -199,2 +261,12 @@ resto de roles solo puede consultarlos.
   HU-02.
+- La reactivación de activos de baja (HU-01-CA16) y la eliminación de repuestos
+  (HU-01-CA17/CA18) se añadieron a la base común el 2026-10-29: transición DE_BAJA → OPERATIVO
+  en `data-model.md` y `POST /api/activos/{id}/reactivacion` y `DELETE /api/repuestos/{id}` en
+  `contracts/01-activos.md`. La eliminación usa `UsoRepuestoVerificador.tieneConsumos`, que
+  implementa spec-005. Francisco aceptó estos cambios el 2026-10-29 (principio VIII), junto con
+  la regla de que `ActivosService.cambiarEstado` no modifica un activo dado de baja (solo sale
+  de la baja con la reactivación), que afecta a spec-005 y spec-006.
+- Comparar los nombres de planta, línea y tipo de activo sin distinguir mayúsculas solo
+  concreta la regla «único» de `data-model.md`, sin cambiarla: no altera la base común ni los
+  datos de ejemplo del §4.2.
 - Habrá datos de ejemplo cargados (al menos 1 planta, 2 líneas, 6 activos, 3 tipos y 8
```

## Siguiente paso

1. Acordar con Francisco los dos cambios de base común de la tabla anterior y aplicarlos en
   `specs/000-base-comun/` (commit propio).
2. `/speckit-plan` sobre spec-001 (plan técnico de la historia, coherente con
   `specs/000-base-comun/`).

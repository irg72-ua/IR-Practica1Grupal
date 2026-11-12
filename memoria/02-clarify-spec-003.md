# Clarify de spec-003 (`/speckit-clarify`)

**Fecha**: 2026-11-12 · **Ámbito**: `specs/003-generacion-ordenes-trabajo/spec.md` ·
**Responsable**: Izan Ruzafa (con Claude Code, siguiendo el flujo de `.claude/skills/speckit-clarify`)

## Comando utilizado

```text
/speckit-clarify Spec-003 (HU-03, generación automática de OT y reajuste de fecha/técnico
según carga). Haz 5 preguntas, cada una con tu opción recomendada. Cubre las 3 situaciones
del enunciado: caso habitual, entrada inválida o límite, y permisos o estado. Incluye
obligatoriamente: (1) cómo se calcula la prioridad de una OT y (2) qué significa "carga
equilibrada" al asignar técnico. Ten en cuenta también qué pasa con los planes en suspenso
(activo de baja) y con los planes por horas al registrar una lectura. Los servicios reales de
spec-002 ya están en main: planesActivos(), proximaIntervencion() y checklistVigente().
Integra las respuestas en spec.md y deja el registro con las preguntas, las respuestas y el
diff de la spec antes y después en memoria/02-clarify-spec-003.md, como en spec-002. Si algo
afecta a la base común, solo apúntalo, no lo cambies. Sin commits.
```

Lanzado en la rama `spec-003` (al día con `main` = `d292cbe`, que ya incluye spec-001 y
spec-002), con `SPECIFY_FEATURE_DIRECTORY=specs/003-generacion-ordenes-trabajo`.

## Procedimiento

Se escaneó la spec en busca de ambigüedades y huecos de cobertura con la taxonomía del skill,
y se cruzó con la constitución v1.2.0 (principios II, VI y VIII), `data-model.md`
(§PlanPreventivo y sus valores calculados, `suspendido`; §OrdenTrabajo: reglas de prioridad,
carga y transiciones; `Usuario.capacidadSemanalHoras`), `contracts/03-ordenes.md`,
`servicios-entre-modulos.md` (`planesActivos()`, `proximaIntervencion()`, `checklistVigente()`,
`tecnicosActivos()`, `OrdenesAbiertasDeActivo`), el código real de `PlanesService` en `main`
(`ProximaIntervencion(fecha, horas, horasRestantes)`), los clarify de spec-001 (activo de baja
en solo lectura, reactivación, baja con OT abiertas) y spec-002 (planes en suspenso, lecturas
que recalculan los planes por horas, la orden generada no cambia al modificar el plan) y la
narrativa SI-12 («reparto de carga equilibrado entre todo el equipo»).

Se hicieron 5 preguntas, una a una y cada una con su recomendación razonada. El usuario
aceptó la recomendada (A) en las cinco; en Q4 pidió además apuntar cuatro cambios de base
común para acordarlos con Francisco. Las respuestas están en la sección `Clarifications` de la
spec y se integraron en los CA, FR, casos límite, entidades, criterios de éxito y supuestos.

Situaciones cubiertas (enunciado §5.1):
- **Habitual**: Q1 (prioridad, **obligatoria**), Q2 (carga equilibrada, **obligatoria**) y Q5
  (planes por horas al registrar una lectura).
- **Entrada inválida o límite**: Q3 (valores del reajuste y fronteras del horizonte).
- **Permisos o estado**: Q4 (planes en suspenso y órdenes de un activo dado de baja). Los
  permisos por rol ya estaban cerrados (HU-03-CA13 y los 403 del contrato).

## Preguntas y decisiones

| # | Pregunta | Opciones | Decisión | Integrada en |
|---|----------|----------|----------|--------------|
| Q1 | ¿Cómo se calcula la prioridad de una orden preventiva generada, y se puede cambiar después? (**obligatoria**) | A) se copia del plan (ALTA/MEDIA/BAJA) y queda fija; nunca CRÍTICA; cambiar el plan solo afecta a órdenes futuras · B) como A, pero sube un nivel si nace vencida · C) como A, pero editable en la orden | **A** (recomendada). Coincide con las reglas de prioridad de `data-model.md` y con el `PATCH` del contrato (sin `prioridad`); coherente con Q4 de spec-002; CRÍTICA queda para averías críticas (HU-06) | `Clarifications`, HU-03-CA14 (nuevo), FR-003, entidad OrdenTrabajo |
| Q2 | ¿Qué significa «carga equilibrada» al asignar automáticamente el técnico de una orden nueva? (**obligatoria**) | A) técnico activo con menor % de ocupación (carga ÷ capacidad) en la semana; desempate por nº de órdenes y alfabético; si todos > 100 %, al menos ocupado con aviso; asignación una a una dentro de la ejecución · B) menos horas absolutas · C) como A, pero sin técnico si todos > 100 % · D) rotatorio | **A** (recomendada). Usa la ocupación y la `capacidadSemanalHoras` por técnico que ya define la base común; no deja órdenes sin generar | `Clarifications`, Escenario 1 y 2, HU-03-CA5, CA6, CA15–CA17 (nuevos), Casos límite, FR-004, SC-002, entidad Usuario, Supuestos |
| Q3 | ¿Qué valores se aceptan al reajustar una orden y qué pasa justo en los límites del horizonte de generación? | A) fecha en [hoy, hoy + 365]; técnico existente, TÉCNICO y activo; duración (0, 40] h con 2 decimales; petición sin cambios → 400; fronteras incluidas (7 días, 50 h); vencido → hoy · B) sin tope de fecha · C) fronteras excluidas | **A** (recomendada). Mismos límites de duración que spec-002 (HU-02-CA17); «7 días o menos» y «50 h o menos» incluyen la frontera; el tope de fecha evita errores de tecleo | `Clarifications`, HU-03-CA10, CA18–CA20 (nuevos), Casos límite, FR-002, FR-006, Supuestos |
| Q4 | Cuando un activo está dado de baja (sus planes quedan en suspenso), ¿qué pasa con la generación y con sus órdenes ya creadas pendientes o en curso? | A) la generación omite los planes en suspenso; las pendientes se marcan «activo de baja», no cuentan en la carga y solo se cancelan (reajuste → 409); las en curso las termina el técnico; al reactivar vuelven a lo normal · B) cancelación automática al dar de baja · C) como A, pero siguen contando y son reajustables | **A** (recomendada). Respeta el grafo de dependencias (principio II: `activos` no llama a `ordenes`); `planesActivos()` ya excluye los planes en suspenso; el índice `ux_orden_plan_abierta` evita duplicados al reactivar | `Clarifications`, HU-03-CA21–CA23 (nuevos), Casos límite, FR-010 (nuevo), entidad OrdenTrabajo |
| Q5 | Cuando se registra una lectura de horas y un plan por horas entra en el umbral de 50 h, ¿cuándo se crea su orden y qué pasa si ya tenía una orden abierta? | A) la lectura no genera en el momento: entra en la siguiente ejecución diaria o manual, con fecha el día de la generación; con orden abierta no se crea otra y la existente no cambia; activo de baja → nada · B) generación inmediata mediante un evento `activos` → `ordenes` · C) como A, más aviso en la ficha del activo | **A** (recomendada). Sin cambios de base común; el margen de 50 h supera de sobra el intervalo diario (más de 2 días a 24 h/día) y el planificador puede lanzarla a mano | `Clarifications`, HU-03-CA24 y CA25 (nuevos), FR-001 |

## Cambios de base común (ACEPTADOS por Francisco el 2026-11-12 y APLICADOS)

**Estado**: Francisco aceptó B1–B6 (y BC1 del analyze) tal como estaban propuestos el
2026-11-12. Se aplicaron en `specs/000-base-comun/` en la Fase 7 de `tasks.md` (T050), en un
commit de base común posterior al de spec-003 (`98b359c`); registro en
`memoria/cambios-base-comun-izan.md`.

El principio VIII exige acordar con la pareja cualquier cambio en `specs/000-base-comun/`.
Hasta el acuerdo no se tocó ningún fichero de la base común. B1–B4 los pidió el usuario expresamente al
responder Q4; B5 y B6 los detectó Claude al integrar Q2 y Q3.

| # | Origen | Cambio necesario | Afecta a Francisco | Estado |
|---|---|---|---|---|
| B1 | Q2 y Q4 | `data-model.md` §OrdenTrabajo, «Carga»: excluir de la carga las órdenes PENDIENTE de activos `DE_BAJA` (las EN_CURSO siguen contando); indicar que la asignación automática elige al técnico activo de menor ocupación (carga ÷ `capacidadSemanalHoras`) con los desempates de HU-03 | Indirecto: la carga solo la muestra 003 | Aceptado y aplicado (`data-model.md`) |
| B2 | Q4 | `contracts/03-ordenes.md`: añadir 409 «activo de baja» a `PATCH /api/ordenes/{id}` (la cancelación sigue permitida) | No | Aceptado y aplicado (`contracts/03-ordenes.md`) |
| B3 | Q4 | DTO compartido `OrdenResumen`: campo calculado `activoDeBaja: boolean` (o `activo.estado`) para mostrar la marca | **Sí**: el DTO lo usan 004, 005, 006 y 007 (campo nuevo, compatible hacia atrás) | Aceptado y aplicado (`contracts/03-ordenes.md`) |
| B4 | Q4 | spec-005: decidir si el técnico puede **iniciar** (`OrdenesService.marcarEnCurso`) una orden pendiente de un activo dado de baja. Propuesta de Claude: no (409 «activo de baja»), coherente con que un activo de baja es solo lectura; las ya en curso sí se pueden cerrar | **Sí**: lo decide spec-005 (Francisco); si se adopta, anotar la regla en `servicios-entre-modulos.md` | Aceptado (409) y aplicado (`servicios-entre-modulos.md` y tabla de transiciones de `data-model.md`) |
| B5 | Q2 | `contracts/03-ordenes.md`: añadir `avisos` (sobrecarga por orden y «sin técnico») y `planesConOrdenAbierta` (concretado en el plan y el analyze de spec-003) a la respuesta de `POST /api/ordenes/generacion` | No | Aceptado y aplicado (`contracts/03-ordenes.md`) |
| B6 | Q3 | `data-model.md` §OrdenTrabajo: `duracionEstimadaHoras` > 0 y ≤ 40 con 2 decimales; `contracts/03-ordenes.md`: los 400 del `PATCH` incluyen fecha > hoy + 365, técnico inexistente/inactivo/sin rol TÉCNICO y petición sin cambios | Indirecto: la duración por defecto de las correctivas (2 h, HU-06) queda dentro del rango | Aceptado y aplicado (`data-model.md` y `contracts/03-ordenes.md`) |

Q1 y Q5 no generan cambios de base común.

Además, **BC1** (del analyze): la regla «el técnico tiene rol TECNICO y está activo» se aplica
**al asignarlo**. Aceptado por Francisco el 2026-11-12 y aplicado en `data-model.md`.

## Hallazgos sin pregunta (ya resueltos por la base común o la spec)

- **Permisos**: HU-03-CA13 y los 403 de `contracts/03-ordenes.md` para TEC,
  RESPONSABLE_FIABILIDAD y ADMIN_DATOS_MAESTROS.
- **Varias órdenes abiertas del mismo plan**: índice único parcial `ux_orden_plan_abierta`
  (HU-03-CA3), que también evita duplicados si coinciden la ejecución diaria y la manual.
- **Orden en curso**: no se reasigna (caso límite existente; el `PATCH` da 409 si no está
  PENDIENTE).
- **Correctivas en la carga**: ya cuentan (caso límite y definición de carga de `data-model.md`).
- **Planes inactivos**: no generan (HU-03-CA4; `planesActivos()` solo devuelve ACTIVO).

## Revalidación de la checklist de requisitos

`checklists/requirements.md`: 16/16 → 16/16 ítems en verde; ningún ítem cambia de estado. Los CA
nuevos (CA14–CA25) siguen el formato Dado/Cuando/Entonces y se pueden comprobar. Se actualizó a
mano el texto del ítem de criterios de aceptación: «13 criterios» → «25 criterios».

## Diff de `spec.md` (antes → después)

Obtenido con `git diff -U1 specs/003-generacion-ordenes-trabajo/spec.md` respecto a `HEAD`
(`d292cbe`): 146 líneas añadidas y 37 eliminadas. Incluye el cambio de la línea «Rama» y las
correcciones posteriores del analyze (I1, U1, U2 y U3 de `memoria/03-analyze-spec-003.md`).

```diff
diff --git a/specs/003-generacion-ordenes-trabajo/spec.md b/specs/003-generacion-ordenes-trabajo/spec.md
index 20930b5..c48d189 100644
--- a/specs/003-generacion-ordenes-trabajo/spec.md
+++ b/specs/003-generacion-ordenes-trabajo/spec.md
@@ -4,3 +4,3 @@
 
-**Rama prevista**: `spec-003` (no creada todavía)
+**Rama**: `spec-003`
 
@@ -19,2 +19,37 @@ olvidar ninguna intervención y repartir el trabajo de forma equilibrada.
 
+## Clarifications
+
+### Session 2026-11-12
+
+- Q: ¿Cómo se calcula la prioridad de una orden preventiva generada, y se puede cambiar
+  después? → A: se copia del plan (ALTA, MEDIA o BAJA) al generar la orden y queda fija; una
+  preventiva nunca es CRÍTICA (reservada a las correctivas de avería crítica, HU-06); el
+  planificador no la edita en la orden y cambiar la prioridad del plan solo afecta a las
+  órdenes futuras.
+- Q: ¿Qué significa «carga equilibrada» al asignar automáticamente el técnico de una orden
+  nueva? → A: se elige al técnico activo con menor porcentaje de ocupación (horas de sus
+  órdenes pendientes y en curso, preventivas y correctivas, ÷ su capacidad semanal) en la
+  semana de la fecha programada; empate → menos órdenes esa semana → orden alfabético; si
+  todos superarían el 100 % se asigna igualmente al menos ocupado con aviso de sobrecarga; las
+  órdenes se asignan una a una contando las ya asignadas en la misma ejecución.
+- Q: ¿Qué valores se aceptan al reajustar una orden y qué pasa justo en los límites del
+  horizonte de generación? → A: fecha programada entre hoy y hoy + 365 días (incluidos);
+  técnico existente, con rol TÉCNICO y activo; duración > 0 y ≤ 40 h con 2 decimales como
+  máximo; si no, o si la petición no cambia nada, 400 con el motivo. En el horizonte los
+  valores frontera entran (próxima fecha = hoy + 7 días; horas restantes = 50); fecha prevista
+  pasada u horas restantes ≤ 0 → la orden se programa para hoy.
+- Q: Cuando un activo está dado de baja (sus planes quedan en suspenso), ¿qué pasa con la
+  generación y con sus órdenes ya creadas pendientes o en curso? → A: la generación omite los
+  planes en suspenso (`planesActivos()` ya los excluye); las órdenes pendientes del activo se
+  conservan marcadas «activo de baja», no cuentan en la carga y solo se pueden cancelar
+  (cambiar fecha o técnico → 409); las en curso las termina el técnico (spec-005); al
+  reactivar el activo las pendientes vuelven a ser reajustables y a contar, y el plan reanuda
+  la generación si no tiene orden abierta.
+- Q: Cuando se registra una lectura de horas y un plan por horas entra en el umbral de 50 h,
+  ¿cuándo se crea su orden y qué pasa si ya tenía una orden abierta? → A: la lectura no genera
+  la orden en el momento; el plan entra en la siguiente ejecución diaria o manual y la orden se
+  programa para el día de la generación; si el plan ya tiene una orden pendiente o en curso no
+  se crea otra y la existente no cambia de fecha ni de prioridad; las lecturas de un activo de
+  baja no generan nada (plan en suspenso).
+
 ## Escenarios de usuario y pruebas *(obligatorio)*
@@ -27,4 +62,4 @@ o cuyas horas restantes son 50 o menos (planes por horas). El planificador tambi
 la generación a mano. Cada orden hereda el activo, la descripción, la prioridad, la duración
-estimada y el checklist del plan, y se asigna automáticamente al técnico con menos carga en esa
-semana.
+estimada y el checklist del plan, y se asigna automáticamente al técnico activo con menor
+porcentaje de ocupación en esa semana.
 
@@ -42,2 +77,5 @@ lanzar la generación y comprobar que solo se crea la orden del primero.
   checklist del plan.
+- **HU-03-CA14**: **Dado** un plan de prioridad MEDIA con una orden pendiente ya generada,
+  **cuando** el planificador cambia la prioridad del plan a ALTA, **entonces** la orden
+  pendiente conserva la prioridad MEDIA y la siguiente orden de ese plan se genera con ALTA.
 - **HU-03-CA2**: **Dado** un plan activo por horas al que le faltan 40 horas de uso, **cuando**
@@ -45,2 +83,9 @@ lanzar la generación y comprobar que solo se crea la orden del primero.
   día de la generación.
+- **HU-03-CA24**: **Dado** un plan por horas al que le faltan 80 h, **cuando** se registra una
+  lectura que deja las horas restantes en 30, **entonces** no se crea ninguna orden en ese
+  momento y la orden se crea, con fecha programada ese día, en la siguiente ejecución de la
+  generación (diaria o lanzada por el planificador).
+- **HU-03-CA25**: **Dado** un plan por horas con una orden pendiente, **cuando** se registra una
+  lectura que deja sus horas restantes en 0 o menos y se ejecuta la generación, **entonces** no
+  se crea una segunda orden y la orden existente conserva su fecha programada y su prioridad.
 - **HU-03-CA3**: **Dado** un plan que ya tiene una orden sin cerrar (pendiente o en curso),
@@ -51,3 +96,15 @@ lanzar la generación y comprobar que solo se crea la orden del primero.
 - **HU-03-CA5**: **Dado** dos técnicos con 10 h y 4 h de trabajo programado en la semana de la
-  orden, **cuando** se genera una orden nueva, **entonces** se asigna al técnico de 4 h.
+  orden (ambos con capacidad de 40 h), **cuando** se genera una orden nueva, **entonces** se
+  asigna al técnico de 4 h.
+- **HU-03-CA15**: **Dado** un técnico A con 10 h de 40 h de capacidad (25 %) y un técnico B
+  con 6 h de 20 h (30 %) en la semana de la orden, **cuando** se genera una orden nueva,
+  **entonces** se asigna a A, el de menor porcentaje de ocupación.
+- **HU-03-CA16**: **Dado** que todos los técnicos activos superarían el 100 % de su capacidad
+  con la orden nueva, **cuando** se ejecuta la generación, **entonces** la orden se asigna al
+  técnico de menor ocupación y el resultado de la generación incluye un aviso de sobrecarga
+  para esa orden.
+- **HU-03-CA17**: **Dado** dos técnicos sin carga y tres planes que entran en el horizonte en
+  la misma semana, **cuando** se ejecuta la generación, **entonces** las órdenes se reparten
+  entre ambos teniendo en cuenta las asignadas en esa misma ejecución (no van todas al mismo
+  técnico).
 
@@ -58,5 +115,6 @@ lanzar la generación y comprobar que solo se crea la orden del primero.
 El planificador ve las órdenes no cerradas en un calendario o lista por semana y, junto a ellas,
-la carga de cada técnico (suma de horas estimadas de sus órdenes de esa semana frente a una
-capacidad de 40 h semanales). Puede cambiar la fecha programada o el técnico de una orden; el
-sistema recalcula la carga al instante y avisa si algún técnico supera su capacidad.
+la carga de cada técnico (suma de horas estimadas de sus órdenes de esa semana frente a su
+capacidad semanal, 40 h por defecto). Puede cambiar la fecha programada, el técnico o la
+duración estimada de una orden pendiente; el sistema recalcula la carga al instante y avisa si
+algún técnico supera su capacidad.
 
@@ -71,4 +129,4 @@ cargas de ambos cambian en 8 h.
 - **HU-03-CA6**: **Dado** una semana con órdenes asignadas, **cuando** el planificador consulta
-  la carga, **entonces** ve para cada técnico las horas programadas, su capacidad de 40 h y el
-  porcentaje de ocupación.
+  la carga, **entonces** ve para cada técnico las horas programadas, su capacidad (40 h por
+  defecto) y el porcentaje de ocupación.
 - **HU-03-CA7**: **Dado** una orden pendiente de 8 h asignada a un técnico A, **cuando** el
@@ -83,4 +141,14 @@ cargas de ambos cambian en 8 h.
 - **HU-03-CA10**: **Dado** una orden pendiente, **cuando** el planificador intenta moverla a
-  una fecha anterior a hoy, **entonces** el sistema lo impide e indica que la fecha no es
-  válida.
+  una fecha anterior a hoy o posterior a hoy + 365 días, **entonces** el sistema lo impide e
+  indica que la fecha no es válida.
+- **HU-03-CA18**: **Dado** una orden pendiente, **cuando** el planificador intenta asignarla a
+  un usuario inexistente, inactivo o sin rol técnico, o poner una duración de 0 h, de más de
+  40 h o con más de 2 decimales, o envía el reajuste sin ningún cambio, **entonces** el
+  sistema lo rechaza indicando el motivo y la orden no cambia.
+- **HU-03-CA19**: **Dado** un plan por tiempo cuya próxima intervención es exactamente hoy + 7
+  días y un plan por horas al que le faltan exactamente 50 h, **cuando** se ejecuta la
+  generación, **entonces** se crea una orden para cada uno.
+- **HU-03-CA20**: **Dado** un plan por tiempo con la próxima intervención ya pasada o un plan
+  por horas con horas restantes ≤ 0, **cuando** se ejecuta la generación, **entonces** su
+  orden se crea con fecha programada hoy.
 
@@ -98,5 +166,16 @@ cargas de ambos cambian en 8 h.
   podrá generar la siguiente.
+- **HU-03-CA21**: **Dado** un plan activo de un activo dado de baja (plan en suspenso) cuya
+  próxima intervención cae dentro del horizonte, **cuando** se ejecuta la generación,
+  **entonces** no se crea ninguna orden para él.
+- **HU-03-CA22**: **Dado** una orden pendiente de un activo dado de baja, **cuando** el
+  planificador intenta cambiar su fecha o su técnico, **entonces** el sistema lo impide
+  indicando que el activo está de baja; la orden aparece marcada «activo de baja», no cuenta en
+  la carga del técnico y el planificador sí puede cancelarla con motivo.
+- **HU-03-CA23**: **Dado** un activo reactivado que tiene una orden pendiente de cuando estaba
+  de baja, **cuando** el planificador consulta la carga y reajusta esa orden, **entonces** la
+  orden vuelve a contar en la carga y admite cambios de fecha y técnico; su plan no genera una
+  segunda orden mientras esa siga abierta.
 - **HU-03-CA13**: **Dado** un usuario con rol técnico, responsable de fiabilidad o
-  administrador de datos maestros, **cuando** intenta reajustar, cancelar u ordenar generar
-  órdenes, **entonces** el sistema deniega la operación.
+  administrador de datos maestros, **cuando** intenta consultar las órdenes o la carga, reajustar,
+  cancelar u ordenar generar órdenes, **entonces** el sistema deniega la operación.
 
@@ -106,10 +185,20 @@ cargas de ambos cambian en 8 h.
 
-- No hay ningún técnico dado de alta: la orden se crea sin técnico asignado y se marca para
-  que el planificador la asigne.
-- Empate de carga entre técnicos: se asigna al de menor número de órdenes en la semana y, si
-  persiste, por orden alfabético.
-- Plan por tiempo con fecha prevista ya vencida (en el pasado): la orden se genera con fecha
-  programada hoy.
-- Una orden que pasa a «en curso» ya no puede reasignarse a otro técnico.
+- No hay ningún técnico activo: la orden se crea sin técnico asignado y se marca para
+  que el planificador la asigne. Los técnicos inactivos nunca reciben órdenes automáticas.
+- Empate de ocupación entre técnicos: se asigna al de menor número de órdenes en la semana y,
+  si persiste, por orden alfabético del nombre completo.
+- Plan por tiempo con fecha prevista ya vencida (en el pasado) o plan por horas con las horas
+  restantes ≤ 0 (contador ya pasado): la orden se genera con fecha programada hoy (HU-03-CA20).
+- Valores frontera del horizonte (hoy + 7 días exactos, 50 h restantes exactas): sí generan
+  orden (HU-03-CA19).
+- Una orden que pasa a «en curso» ya no puede reasignarse a otro técnico ni cambiar de fecha o
+  duración.
+- Si un técnico se desactiva con órdenes pendientes, estas conservan su técnico y siguen en la
+  lista, pero no aparecen en la carga (que solo muestra técnicos activos) y la generación no le
+  asigna más; el planificador debe reasignarlas.
 - Las órdenes correctivas (HU-06) cuentan también en la carga de cada técnico.
+- Las órdenes pendientes de un activo dado de baja no cuentan en la carga (HU-03-CA22). Las
+  que ya estaban en curso al darlo de baja siguen contando hasta que el técnico las cierre
+  (spec-005). Si el técnico puede iniciar una pendiente de un activo de baja lo decide spec-005
+  (pendiente de acordar con Francisco).
 
@@ -120,15 +209,23 @@ cargas de ambos cambian en 8 h.
 - **FR-001**: El sistema DEBE ejecutar la generación de órdenes preventivas automáticamente una
-  vez al día y permitir al planificador lanzarla manualmente.
+  vez al día y permitir al planificador lanzarla manualmente. Registrar una lectura de horas
+  no lanza la generación: los planes por horas que entren en el umbral se recogen en la
+  siguiente ejecución, y las órdenes ya abiertas no se modifican.
 - **FR-002**: El sistema DEBE crear una orden preventiva por cada plan activo que esté dentro
-  del horizonte (7 días para planes por tiempo; 50 horas restantes o menos para planes por
-  horas) y que no tenga otra orden sin cerrar.
+  del horizonte (próxima fecha ≤ hoy + 7 días para planes por tiempo; 50 horas restantes o
+  menos para planes por horas, ambos límites incluidos) y que no tenga otra orden sin cerrar.
 - **FR-003**: Cada orden generada DEBE heredar del plan el activo, la descripción, la
-  prioridad, la duración estimada y una copia del checklist vigente.
-- **FR-004**: El sistema DEBE asignar cada orden generada al técnico con menos horas
-  programadas en la semana de su fecha programada.
+  prioridad, la duración estimada y una copia del checklist vigente. La prioridad de una
+  preventiva es la del plan en el momento de generarla (ALTA, MEDIA o BAJA, nunca CRÍTICA) y no
+  se modifica después; la de una correctiva es la gravedad de su avería (HU-06).
+- **FR-004**: El sistema DEBE asignar cada orden generada al técnico activo con menor
+  porcentaje de ocupación (carga ÷ capacidad semanal) en la semana de su fecha programada,
+  con los desempates de «Casos límite», contando las órdenes asignadas en la misma ejecución
+  y avisando (sin bloquear) si la asignación supera el 100 % de la capacidad.
 - **FR-005**: El sistema DEBE mostrar, por semana, la carga de cada técnico (horas programadas,
   capacidad y porcentaje).
-- **FR-006**: El sistema DEBE permitir al planificador cambiar fecha programada y técnico de
-  órdenes pendientes, recalculando la carga, y avisar (sin bloquear) cuando un técnico supere
-  el 100 % de su capacidad.
+- **FR-006**: El sistema DEBE permitir al planificador cambiar fecha programada, técnico y
+  duración estimada de órdenes pendientes, recalculando la carga, y avisar (sin bloquear)
+  cuando un técnico supere el 100 % de su capacidad. Debe rechazar con el motivo: fechas fuera
+  de [hoy, hoy + 365 días], técnicos inexistentes, inactivos o sin rol técnico, duraciones que
+  no estén en (0, 40] h con 2 decimales como máximo y reajustes sin ningún cambio.
 - **FR-007**: El sistema DEBE permitir cancelar órdenes pendientes con un motivo obligatorio.
@@ -136,2 +233,6 @@ cargas de ambos cambian en 8 h.
 - **FR-009**: El sistema DEBE restringir estas operaciones al rol planificador.
+- **FR-010**: La generación DEBE omitir los planes en suspenso (activo dado de baja). Las
+  órdenes pendientes de un activo dado de baja DEBEN mostrarse marcadas «activo de baja», no
+  contar en la carga y admitir solo la cancelación; al reactivarse el activo vuelven a su
+  tratamiento normal.
 
@@ -141,5 +242,8 @@ cargas de ambos cambian en 8 h.
   avería de origen (si es correctiva, HU-06), descripción, prioridad (crítica, alta, media,
-  baja), fecha programada, duración estimada, técnico asignado, estado (pendiente, en curso,
-  completada, cancelada), motivo de cancelación, checklist copiado.
-- **Usuario** (técnico): capacidad semanal de 40 h por defecto.
+  baja; copiada del plan o de la gravedad de la avería y fija desde la creación), fecha
+  programada, duración estimada, técnico asignado, estado (pendiente, en curso, completada,
+  cancelada), motivo de cancelación, checklist copiado. La marca «activo de baja» se calcula
+  (no se guarda) a partir del estado del activo.
+- **Usuario** (técnico): capacidad semanal de 40 h por defecto; la ocupación de una semana es
+  su carga ÷ su capacidad. Solo los técnicos activos reciben órdenes.
 
@@ -151,4 +255,5 @@ cargas de ambos cambian en 8 h.
   en la siguiente ejecución, sin duplicados.
-- **SC-002**: Tras la asignación automática, la diferencia de carga semanal entre el técnico
-  más cargado y el menos cargado no supera la duración de una orden.
+- **SC-002**: Tras la asignación automática, en técnicos de igual capacidad la diferencia de
+  carga semanal entre el más cargado y el menos cargado no supera la duración de la orden más
+  larga asignada esa semana.
 - **SC-003**: El planificador reasigna una orden y ve la carga actualizada en menos de 30
@@ -158,5 +263,9 @@ cargas de ambos cambian en 8 h.
 
-- Horizonte de 7 días y umbral de 50 horas son valores por defecto que se confirmarán en
-  clarify.
-- Capacidad semanal igual para todos los técnicos (40 h); no se gestionan vacaciones ni turnos.
+- Horizonte de 7 días y umbral de 50 horas, confirmados en clarify (límites incluidos,
+  HU-03-CA19); no son configurables en esta spec.
+- La generación usa los servicios reales de spec-002: `planesActivos()` (ya excluye los planes
+  en suspenso), `proximaIntervencion(plan)` (fecha prevista u horas restantes) y
+  `checklistVigente(tipoActivoId)` (copia del checklist en la orden).
+- Cada técnico tiene su capacidad semanal (`capacidadSemanalHoras` de la base común, 40 h por
+  defecto); esta spec no la edita y no se gestionan vacaciones ni turnos.
 - La semana va de lunes a domingo.
```

## Siguiente paso

1. Hecho el 2026-11-12: `/speckit-plan`, `/speckit-tasks` y `/speckit-analyze`
   (`memoria/03-analyze-spec-003.md`). El usuario decidió dar B1–B6 por aceptados de forma
   **provisional**: el plan los asume, pero se aplican en la base común al final (Fase 7 de
   `tasks.md`), tras el acuerdo con Francisco y en un commit aparte posterior al de spec-003.
2. Hecho el 2026-11-12: Francisco aceptó B1–B6 y BC1 y se aplicaron en la base común (Fase 7).
   El diff de `spec.md` de arriba no cambia: la Fase 7 no toca `spec.md`.

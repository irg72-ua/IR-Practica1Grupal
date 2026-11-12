# Clarify de spec-002 (`/speckit-clarify`)

**Fecha**: 2026-11-05 · **Ámbito**: `specs/002-planes-preventivos/spec.md` ·
**Responsable**: Izan Ruzafa (con Claude Code, siguiendo el flujo de `.claude/skills/speckit-clarify`)

## Comando utilizado

```text
/speckit-clarify Vamos a refinar spec-002 (HU-02 Planes preventivos), en
specs/002-planes-preventivos. Lee antes estado_proyecto.md de la carpeta raíz, la
constitución, specs/000-base-comun (data-model.md, contracts/ y servicios-entre-modulos.md) y
memoria/02-clarify-spec-001.md, para seguir el mismo formato. [...] Tiene que salir
obligatoriamente esta pregunta: qué pasa con los planes activos de un activo que se da de baja
(y si se reactiva). Otro hueco de la narrativa que conviene preguntar: quién registra las
horas de uso de un activo y cómo se usan en los planes por horas. [...] Si alguna respuesta
obliga a cambiar la base común, NO la apliques: apúntala como pendiente de acordar con
Francisco. No hagas commits.
```

Lanzado en la rama `spec-002` (que ya incluye `main` con spec-001), con
`SPECIFY_FEATURE_DIRECTORY=specs/002-planes-preventivos`.

## Procedimiento

Se escaneó la spec en busca de ambigüedades y huecos de cobertura con la taxonomía del skill,
y se cruzó con la constitución v1.2.0 (principios II, VI y VIII), `data-model.md` (§«Módulo
activos»: transiciones y lecturas de contador; §«Módulo planes»: `PlanPreventivo`,
`ChecklistItem` y valores calculados), `contracts/01-activos.md` (lecturas de contador y
reactivación), `contracts/02-planes.md`, `contracts/05-ejecucion.md` (efectos del cierre) y
`servicios-entre-modulos.md` (`PlanesService.planesActivos`, `registrarEjecucion`,
`LecturasContadorService.registrar`, `PlanesActivosDeActivo`). También se revisaron el clarify
de spec-005 de Francisco (lectura opcional al cerrar una preventiva por horas) y el
horizonte de generación de spec-003.

Se hicieron 5 preguntas, una a una y cada una con su recomendación razonada. El usuario
aceptó la recomendada (A) en las cinco. Las respuestas están en la sección `Clarifications`
de la spec y se integraron en los CA, FR, casos límite, entidades y supuestos afectados.

Situaciones cubiertas (enunciado §5.1):
- **Habitual**: Q2 (quién registra las horas y cómo se usan) y Q4 (modificar un plan).
- **Entrada inválida o límite**: Q3 (límites del intervalo, la duración y las lecturas).
- **Permisos o estado**: Q1 (planes de un activo dado de baja y reactivado) y Q5 (quién puede
  consultar planes y checklists).

## Preguntas y decisiones

| # | Pregunta | Opciones | Decisión | Integrada en |
|---|----------|----------|----------|--------------|
| Q1 | Cuando se da de baja un activo con planes activos, ¿qué pasa con esos planes y qué pasa con ellos si se reactiva? (**obligatoria**) | A) siguen ACTIVO pero en suspenso (no generan órdenes; no se modifican ni activan, sí se desactivan) y se reanudan solos al reactivar · B) pasan a INACTIVO automáticamente y no se reactivan solos · C) pasan a INACTIVO y se reactivan solos | **A** (recomendada). No cambia firmas: `activos` no puede llamar a `planes` (grafo del principio II), y el filtro lo aplica `PlanesService.planesActivos()`, que implementa 002 y consume 003 (las dos de Izan). Al reactivar no se pierde la configuración | `Clarifications`, HU-02-CA13 y CA14 (nuevos), Casos límite, FR-009 (nuevo), entidad PlanPreventivo, Supuestos |
| Q2 | ¿Quién registra las horas de uso de un activo, cuándo, y cómo se usan en los planes por horas? (**hueco de la narrativa**) | A) planificador y técnico, a mano y en cualquier momento, y el técnico también al cerrar una preventiva; cada lectura recalcula todos los planes por horas; la referencia tras ejecutar es la lectura del cierre o las horas actuales · B) solo el técnico al cerrar órdenes · C) solo el planificador | **A** (recomendada). Ya coincide con la base común (`POST /api/activos/{id}/lecturas` para PLAN y TEC, `LecturasContadorService.registrar`, `horasUltimaEjecucion`) y con el clarify de spec-005 | `Clarifications`, Escenario 2, HU-02-CA15 y CA16 (nuevos), FR-003, FR-004 |
| Q3 | ¿Qué valores numéricos se aceptan en un plan y en una lectura? | A) intervalo entero de 1 a 3.650 días o de 1 a 100.000 h; duración > 0 y ≤ 40 h con 2 decimales; lectura con 2 decimales, ≤ 9.999.999 h, igual a la última aceptada · B) como A, pero la lectura igual se rechaza · C) sin máximos | **A** (recomendada). Encaja con `intervalo: int`, `numeric(10,2)` y la regla «≥ última lectura»; 40 h es la capacidad semanal de un técnico (HU-03) | `Clarifications`, HU-02-CA2, HU-02-CA17 y CA18 (nuevos), FR-001, FR-004 |
| Q4 | Al modificar un plan, ¿qué se puede cambiar y qué pasa con su orden aún sin cerrar? | A) todo salvo el activo; al pasar a «horas», la referencia son las horas actuales; al pasar a «tiempo», se pide fecha de inicio; la orden abierta no cambia · B) el tipo de periodicidad no se puede cambiar · C) la orden abierta se actualiza | **A** (recomendada). Respeta el `PUT` del contrato tal como está, y C iría contra el grafo de dependencias (`planes` → `ordenes`) | `Clarifications`, HU-02-CA19 y CA20 (nuevos), FR-007 |
| Q5 | Además del planificador, ¿qué roles pueden consultar planes y checklists? | A) solo el planificador; el técnico ve el checklist dentro de sus órdenes · B) cualquier usuario autenticado, en solo lectura · C) planificador y responsable de fiabilidad | **A** (recomendada). Mínimo privilegio (principio VI) y coincide con los `GET` de `contracts/02-planes.md` | `Clarifications`, HU-02-CA21 y CA22 (nuevos), FR-008 |

## Cambios de base común que generan las decisiones (aceptados por Francisco y aplicados)

Al terminar el clarify quedaron pendientes, porque el principio VIII exige acordarlos con la
pareja. Francisco los aceptó el 2026-11-05 (los tres, incluido el opcional de Q3) y se
aplicaron ese mismo día en `specs/000-base-comun/` (`data-model.md`, `contracts/02-planes.md` y
`contracts/servicios-entre-modulos.md`), todavía sin commit.

| Origen | Cambio necesario | Afecta a Francisco |
|---|---|---|
| Q1 | `contracts/02-planes.md`: añadir 409 «activo de baja» a `PUT /api/planes/{id}` (la activación ya lo tiene) y un campo calculado `suspendido: boolean` en `PlanDto` | No: solo lo usan la pantalla de planes (002) y 003 |
| Q1 | `servicios-entre-modulos.md` (fila `planesActivos()`) y `data-model.md` (párrafo de `DE_BAJA` y §PlanPreventivo): `planesActivos()` excluye los planes de activos `DE_BAJA`; los planes de un activo de baja quedan en suspenso y se reanudan al reactivarlo | Indirecto: spec-005 puede cerrar una preventiva abierta de un activo de baja y `registrarEjecucion` sigue funcionando (no se bloquea) |
| Q3 (opcional) | `data-model.md` §PlanPreventivo y `LecturaContador`: escribir los máximos (intervalo ≤ 3.650 días o ≤ 100.000 h; duración ≤ 40 h; lectura ≤ 9.999.999 h, con 2 decimales). Solo concreta las reglas «> 0» y «≥ última», no las contradice (igual que Q5 de spec-001) | spec-005: una `lecturaHoras` del cierre fuera de rango se rechazaría con el mismo 400 de las lecturas |

Q2, Q4 y Q5 no generan cambios de base común.

## Hallazgos sin pregunta (ya resueltos por la base común o la spec)

- **Lectura sobre un activo de baja**: ya cubierta por el 409 de `POST /api/activos/{id}/lecturas`.
- **Varias órdenes abiertas del mismo plan**: lo impide el índice único parcial
  `ux_orden_plan_abierta` de `data-model.md` (es cosa de spec-003).
- **Retirar un punto de checklist**: `vigente=false`, sin borrar (`data-model.md`), y las
  órdenes conservan su copia (HU-02-CA8, FR-006).
- **Eliminar un tipo con checklist**: ya lo impide spec-001 (caso límite añadido en su analyze).
- **Planes de un activo al retirarlo**: `UsoActivoVerificador` de 002 dirá `true` si el activo
  tiene planes o lecturas, así que el activo se da de baja en lugar de borrarse (HU-01-CA6/CA7).

## Revalidación de la checklist de requisitos

`checklists/requirements.md`: 16/16 → 16/16 ítems en verde; ningún ítem cambia de estado. Los CA
nuevos (CA13–CA22) siguen el formato Dado/Cuando/Entonces y se pueden comprobar. Se actualizó a
mano el texto del ítem de criterios de aceptación: «12 criterios» → «22 criterios».

## Diff de `spec.md` (antes → después)

Obtenido con `git diff -U1 specs/002-planes-preventivos/spec.md` respecto a `HEAD` (`3b85658`):
117 líneas añadidas y 13 eliminadas. Incluye el cambio de la línea «Rama» y las correcciones posteriores del analyze (I1 y U2 de `memoria/03-analyze-spec-002.md`).

```diff
@@ -4,3 +4,3 @@
 
-**Rama prevista**: `spec-002` (no creada todavía)
+**Rama**: `spec-002`
 
@@ -19,2 +19,36 @@ con intervenciones regulares.
 
+## Clarifications
+
+### Session 2026-11-05
+
+- Q: Cuando el administrador da de baja un activo que tiene planes preventivos activos, ¿qué
+  pasa con esos planes y qué pasa con ellos si después se reactiva el activo? → A: Los planes
+  conservan su estado (activo), pero quedan en suspenso mientras el activo está de baja: no
+  generan órdenes, se muestran como «suspendido: activo de baja» y no se pueden modificar ni
+  activar (sí desactivar). Al reactivar el activo vuelven a generar órdenes por sí solos; si su
+  próxima intervención quedó en el pasado, HU-03 la trata como vencida.
+- Q: ¿Quién registra las horas de uso de un activo, en qué momento, y cómo se usan esas horas
+  para calcular cuándo toca la intervención en los planes por horas? → A: Planificador y
+  técnico registran lecturas a mano en cualquier momento desde la ficha del activo, y el
+  técnico también puede hacerlo al cerrar una preventiva (HU-05). Cada lectura actualiza las
+  horas del activo y todos sus planes por horas recalculan al momento las horas restantes. Al
+  ejecutarse un plan, su nueva referencia es la lectura del cierre o, si no la hay, las horas
+  actuales del activo.
+- Q: ¿Qué valores numéricos se aceptan en un plan y en una lectura de contador: intervalo con o
+  sin decimales y con qué máximo, duración estimada máxima, y si una lectura igual a la última
+  es válida? → A: Intervalo entero de 1 a 3.650 días o de 1 a 100.000 horas; duración estimada
+  mayor que 0 y como máximo 40 h, con hasta 2 decimales; lectura con hasta 2 decimales y como
+  máximo 9.999.999 h, aceptándose una lectura igual a la última. Fuera de esos rangos se
+  rechaza indicando el límite.
+- Q: Al modificar un plan existente, ¿qué campos se pueden cambiar (en particular el tipo de
+  periodicidad y la fecha de inicio) y qué pasa con la orden ya generada y todavía sin cerrar
+  de ese plan? → A: Se puede cambiar todo salvo el activo. Si pasa a «horas», la referencia
+  son las horas actuales del activo; si pasa a «tiempo», se pide fecha de inicio, que solo
+  influye mientras no haya ninguna ejecución. La orden ya generada y sin cerrar no cambia: los
+  nuevos datos se aplican a las órdenes siguientes.
+- Q: Además del planificador, ¿qué roles pueden consultar (no modificar) los planes
+  preventivos y el checklist de cada tipo de activo? → A: Ninguno: solo el planificador
+  consulta y gestiona planes y checklists; el técnico ve el checklist dentro de sus órdenes y
+  el resto de roles recibe un acceso denegado incluso al consultar.
+
 ## Escenarios de usuario y pruebas *(obligatorio)*
@@ -23,3 +57,3 @@ con intervenciones regulares.
 
-El planificador elige un activo operativo y crea un plan con una descripción, una periodicidad
+El planificador elige un activo que no esté dado de baja (operativo o en avería) y crea un plan con una descripción, una periodicidad
 en días (por ejemplo cada 30 días), una fecha de inicio, una duración estimada de la
@@ -41,6 +75,11 @@ días.
 - **HU-02-CA2**: **Dado** el formulario de plan, **cuando** el planificador indica un intervalo
-  igual a 0, negativo o no numérico, o deja vacío un campo obligatorio, **entonces** el
-  sistema no guarda el plan e indica el error.
+  igual a 0, negativo, no numérico o con decimales, o deja vacío un campo obligatorio,
+  **entonces** el sistema no guarda el plan e indica el error.
+- **HU-02-CA17**: **Dado** el formulario de plan, **cuando** el planificador indica un
+  intervalo de más de 3.650 días (plan por tiempo) o de más de 100.000 horas (plan por horas),
+  o una duración estimada de 0, negativa, de más de 40 h o con más de 2 decimales, **entonces**
+  el sistema no guarda el plan e indica el límite permitido.
 - **HU-02-CA3**: **Dado** un activo en estado «de baja», **cuando** el planificador intenta
-  crearle un plan, **entonces** el sistema lo impide e indica que el activo no está operativo.
+  crearle un plan, **entonces** el sistema lo impide e indica que el activo está dado de baja.
+  Un activo en avería sí admite planes nuevos.
 
@@ -52,3 +91,5 @@ El planificador crea un plan cuya periodicidad se expresa en horas de uso del ac
 ejemplo cada 500 horas). Para ello el sistema lleva las horas de uso acumuladas del activo, que
-se actualizan registrando lecturas del contador.
+se actualizan registrando lecturas del contador. Las lecturas las registran a mano el
+planificador o un técnico en cualquier momento desde la ficha del activo; el técnico también
+puede registrarla al cerrar una orden preventiva (HU-05).
 
@@ -70,2 +111,13 @@ lectura de 1.450 h, comprobando las horas restantes.
   no puede disminuir.
+- **HU-02-CA18**: **Dado** un activo con 1.450 horas de uso, **cuando** se registra una lectura
+  igual (1.450 h), **entonces** se acepta y queda registrada sin cambiar las horas restantes;
+  **y cuando** se registra una lectura con más de 2 decimales o de más de 9.999.999 h,
+  **entonces** el sistema la rechaza e indica el límite.
+- **HU-02-CA15**: **Dado** un activo con 1.200 horas y dos planes activos por horas (cada 500 h
+  y cada 2.000 h, ambos con referencia 1.200 h), **cuando** se registra una lectura de 1.450 h,
+  **entonces** los dos planes muestran al momento sus horas restantes (250 h y 1.750 h).
+- **HU-02-CA16**: **Dado** un plan por horas con referencia 1.200 h cada 500 h, **cuando** se
+  cierra una orden preventiva suya (HU-05) con una lectura de 1.680 h, **entonces** la nueva
+  referencia del plan es 1.680 h y la próxima intervención pasa a las 2.180 h; si el cierre no
+  trae lectura, la referencia son las horas actuales del activo.
 
@@ -108,2 +160,10 @@ aplican, sin perder la información de lo ya ejecutado.
   **entonces** la próxima intervención prevista se recalcula con el nuevo intervalo.
+- **HU-02-CA19**: **Dado** un plan activo por tiempo de un activo con 1.200 horas, **cuando**
+  el planificador lo cambia a periodicidad por horas cada 500 h, **entonces** el plan toma
+  1.200 h como referencia y muestra la próxima intervención a las 1.700 h; **y cuando** un plan
+  por horas se cambia a periodicidad por tiempo, **entonces** el sistema exige una fecha de
+  inicio.
+- **HU-02-CA20**: **Dado** un plan con una orden generada que aún no se ha cerrado, **cuando**
+  el planificador cambia su intervalo, duración, prioridad o descripción, **entonces** esa
+  orden conserva sus datos y los cambios se aplican solo a las órdenes que se generen después.
 - **HU-02-CA10**: **Dado** un plan activo, **cuando** el planificador lo desactiva,
@@ -113,2 +173,10 @@ aplican, sin perder la información de lo ya ejecutado.
   intervención prevista.
+- **HU-02-CA13**: **Dado** un activo con planes activos, **cuando** el administrador lo da de
+  baja (HU-01), **entonces** sus planes siguen en estado activo pero se muestran como
+  «suspendido: activo de baja», no generan órdenes nuevas y el sistema impide modificarlos o
+  activarlos indicando que el activo está de baja; sí se pueden desactivar.
+- **HU-02-CA14**: **Dado** un activo de baja con planes activos en suspenso, **cuando** el
+  administrador lo reactiva (HU-01-CA16), **entonces** esos planes vuelven a generar órdenes
+  sin intervención del planificador y, si su próxima intervención prevista ya ha pasado, HU-03
+  la trata como vencida.
 
@@ -123,2 +191,9 @@ aplican, sin perder la información de lo ya ejecutado.
   un checklist, **entonces** el sistema deniega la operación y no se produce ningún cambio.
+- **HU-02-CA21**: **Dado** un usuario con rol técnico, responsable de fiabilidad o
+  administrador de datos maestros, **cuando** intenta consultar los planes de un activo o el
+  checklist de un tipo de activo, **entonces** el sistema deniega el acceso; el técnico ve el
+  checklist únicamente dentro de las órdenes que tiene asignadas (HU-04/HU-05).
+- **HU-02-CA22**: **Dado** un usuario con rol responsable de fiabilidad o administrador de
+  datos maestros, **cuando** intenta registrar una lectura de contador, **entonces** el sistema
+  deniega la operación y las horas del activo no cambian.
 
@@ -135,2 +210,6 @@ aplican, sin perder la información de lo ya ejecutado.
   nuevo tipo para las órdenes futuras.
+- Dar de baja un activo con planes activos: los planes no cambian de estado, quedan en
+  suspenso (no generan órdenes) y se reanudan solos si el activo se reactiva. Las órdenes ya
+  generadas siguen su curso (HU-01-CA6). Un plan inactivo de un activo de baja no se puede
+  activar hasta que el activo se reactive.
 
@@ -141,4 +220,6 @@ aplican, sin perder la información de lo ya ejecutado.
 - **FR-001**: El sistema DEBE permitir crear planes preventivos asociados a un único activo
-  operativo, con descripción, tipo de periodicidad (tiempo o horas de uso), intervalo positivo,
-  duración estimada en horas, prioridad (alta, media o baja) y estado (activo o inactivo).
+  que no esté dado de baja (operativo o en avería), con descripción, tipo de periodicidad (tiempo o horas de uso), intervalo entero
+  positivo (de 1 a 3.650 días o de 1 a 100.000 horas), duración estimada en horas (mayor que 0
+  y como máximo 40 h, con hasta 2 decimales), prioridad (alta, media o baja) y estado (activo
+  o inactivo).
 - **FR-002**: Para planes por tiempo, el sistema DEBE pedir una fecha de inicio y calcular la
@@ -148,5 +229,11 @@ aplican, sin perder la información de lo ya ejecutado.
   como las horas de referencia (horas al crear el plan o en la última ejecución) más el
-  intervalo, y mostrar las horas restantes.
+  intervalo, y mostrar las horas restantes frente a las horas actuales del activo, de modo que
+  cualquier lectura nueva se refleje al momento en todos los planes por horas del activo.
+  Al registrarse una ejecución, la nueva referencia es la lectura del cierre o, si no la hay,
+  las horas actuales del activo.
 - **FR-004**: El sistema DEBE permitir registrar lecturas del contador de horas de un activo,
-  con fecha y valor, y rechazar lecturas inferiores a la última.
+  con fecha (la del momento del registro, que pone el sistema) y valor (hasta 2 decimales y como máximo 9.999.999 h), rechazar lecturas
+  inferiores a la última y aceptar una igual a la última. Las registran a mano el
+  planificador o un técnico, en cualquier momento desde la ficha del activo o, el técnico, al
+  cerrar una preventiva (HU-05); cada lectura guarda quién la registró.
 - **FR-005**: El sistema DEBE permitir definir, por tipo de activo, un checklist ordenado de
@@ -156,4 +243,13 @@ aplican, sin perder la información de lo ya ejecutado.
 - **FR-007**: El sistema DEBE permitir modificar y desactivar planes sin borrar su historial.
-- **FR-008**: El sistema DEBE restringir la gestión de planes y checklists al rol planificador;
-  el registro de lecturas de contador lo pueden hacer planificador y técnico.
+  Se puede modificar cualquier dato del plan salvo su activo; al pasar a periodicidad por
+  horas, la referencia son las horas actuales del activo, y al pasar a periodicidad por tiempo
+  se exige fecha de inicio (que solo cuenta mientras el plan no tenga ejecuciones). Modificar
+  un plan no altera las órdenes ya generadas a partir de él.
+- **FR-008**: El sistema DEBE restringir la consulta y la gestión de planes y checklists al rol
+  planificador (el técnico ve el checklist solo como copia dentro de sus órdenes); la consulta y
+  el registro de lecturas de contador los pueden hacer planificador y técnico.
+- **FR-009**: El sistema DEBE dejar en suspenso los planes activos de un activo dado de baja:
+  no se tienen en cuenta para generar órdenes (HU-03), se muestran como suspendidos y no se
+  pueden modificar ni activar, aunque sí desactivar. Al reactivarse el activo, los planes que
+  siguen activos vuelven a tenerse en cuenta sin ninguna acción del planificador.
 
@@ -163,3 +259,4 @@ aplican, sin perder la información de lo ya ejecutado.
   fecha de inicio o horas de referencia, duración estimada, prioridad, estado, fecha/horas de la
-  última ejecución.
+  última ejecución. Estados guardados: activo e inactivo. «Suspendido» no es un estado
+  guardado: se calcula para los planes activos cuyo activo está de baja (HU-02-CA13).
 - **ChecklistItem**: punto de comprobación de un tipo de activo; texto, orden, crítico sí/no,
@@ -186 +283,8 @@ aplican, sin perder la información de lo ya ejecutado.
 - Depende de HU-01 (activos y tipos de activo).
+- Cambios de base común que generan las decisiones del clarify del 2026-11-05, **aceptados
+  por Francisco y aplicados el 2026-11-05** (principio VIII): en `contracts/02-planes.md`,
+  error 409 «activo de baja» en `PUT /api/planes/{id}` y un campo calculado `suspendido` en
+  `PlanDto` (HU-02-CA13); en `servicios-entre-modulos.md` y `data-model.md`, que
+  `PlanesService.planesActivos()` excluye los planes de activos de baja (HU-02-CA13/CA14); y en
+  `data-model.md`, los límites numéricos del intervalo, la duración y las lecturas
+  (HU-02-CA17/CA18), que solo concretan las reglas «> 0» y «≥ última lectura».
```

## Siguiente paso

1. Hacer commit propio de los cambios de base común (ya aceptados y aplicados).
2. `/speckit-plan` sobre spec-002.

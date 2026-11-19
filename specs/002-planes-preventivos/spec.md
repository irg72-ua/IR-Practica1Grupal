# Especificación: Planes de mantenimiento preventivo

**Identificador**: spec-002 · **Historia**: HU-02 · **Responsable**: Izan Ruzafa

**Rama**: `spec-002`

**Creada**: 2026-10-22

**Estado**: Implementado

**Entrada**: narrativa SI-12 (párrafos del planificador y de la lista de comprobación por tipo
de activo) e historia HU-02 de `docs/historias.md`.

## Historia de usuario

Como planificador, quiero definir un plan de mantenimiento preventivo por activo con periodicidad
por tiempo o por horas de uso y un checklist por tipo de activo, para anticiparme a los fallos
con intervenciones regulares.

## Clarifications

### Session 2026-11-05

- Q: Cuando el administrador da de baja un activo que tiene planes preventivos activos, ¿qué
  pasa con esos planes y qué pasa con ellos si después se reactiva el activo? → A: Los planes
  conservan su estado (activo), pero quedan en suspenso mientras el activo está de baja: no
  generan órdenes, se muestran como «suspendido: activo de baja» y no se pueden modificar ni
  activar (sí desactivar). Al reactivar el activo vuelven a generar órdenes por sí solos; si su
  próxima intervención quedó en el pasado, HU-03 la trata como vencida.
- Q: ¿Quién registra las horas de uso de un activo, en qué momento, y cómo se usan esas horas
  para calcular cuándo toca la intervención en los planes por horas? → A: Planificador y
  técnico registran lecturas a mano en cualquier momento desde la ficha del activo, y el
  técnico también puede hacerlo al cerrar una preventiva (HU-05). Cada lectura actualiza las
  horas del activo y todos sus planes por horas recalculan al momento las horas restantes. Al
  ejecutarse un plan, su nueva referencia es la lectura del cierre o, si no la hay, las horas
  actuales del activo.
- Q: ¿Qué valores numéricos se aceptan en un plan y en una lectura de contador: intervalo con o
  sin decimales y con qué máximo, duración estimada máxima, y si una lectura igual a la última
  es válida? → A: Intervalo entero de 1 a 3.650 días o de 1 a 100.000 horas; duración estimada
  mayor que 0 y como máximo 40 h, con hasta 2 decimales; lectura con hasta 2 decimales y como
  máximo 9.999.999 h, aceptándose una lectura igual a la última. Fuera de esos rangos se
  rechaza indicando el límite.
- Q: Al modificar un plan existente, ¿qué campos se pueden cambiar (en particular el tipo de
  periodicidad y la fecha de inicio) y qué pasa con la orden ya generada y todavía sin cerrar
  de ese plan? → A: Se puede cambiar todo salvo el activo. Si pasa a «horas», la referencia
  son las horas actuales del activo; si pasa a «tiempo», se pide fecha de inicio, que solo
  influye mientras no haya ninguna ejecución. La orden ya generada y sin cerrar no cambia: los
  nuevos datos se aplican a las órdenes siguientes.
- Q: Además del planificador, ¿qué roles pueden consultar (no modificar) los planes
  preventivos y el checklist de cada tipo de activo? → A: Ninguno: solo el planificador
  consulta y gestiona planes y checklists; el técnico ve el checklist dentro de sus órdenes y
  el resto de roles recibe un acceso denegado incluso al consultar.

## Escenarios de usuario y pruebas *(obligatorio)*

### Escenario 1 - Definir un plan por tiempo (Prioridad: P1)

El planificador elige un activo que no esté dado de baja (operativo o en avería) y crea un plan con una descripción, una periodicidad
en días (por ejemplo cada 30 días), una fecha de inicio, una duración estimada de la
intervención y una prioridad. El sistema muestra la fecha de la próxima intervención prevista.

**Por qué esta prioridad**: es la forma más común de preventivo y la base de la generación de
órdenes (HU-03).

**Prueba independiente**: crear un plan cada 30 días con inicio mañana y comprobar que la
próxima intervención prevista es mañana; tras registrar una ejecución, pasa a ser esa fecha + 30
días.

**Criterios de aceptación**:

- **HU-02-CA1**: **Dado** un activo operativo, **cuando** el planificador crea un plan por
  tiempo con descripción, intervalo de 30 días, fecha de inicio, duración estimada y
  prioridad, **entonces** el plan queda activo y muestra como próxima intervención prevista la
  fecha de inicio.
- **HU-02-CA2**: **Dado** el formulario de plan, **cuando** el planificador indica un intervalo
  igual a 0, negativo, no numérico o con decimales, o deja vacío un campo obligatorio,
  **entonces** el sistema no guarda el plan e indica el error.
- **HU-02-CA17**: **Dado** el formulario de plan, **cuando** el planificador indica un
  intervalo de más de 3.650 días (plan por tiempo) o de más de 100.000 horas (plan por horas),
  o una duración estimada de 0, negativa, de más de 40 h o con más de 2 decimales, **entonces**
  el sistema no guarda el plan e indica el límite permitido.
- **HU-02-CA3**: **Dado** un activo en estado «de baja», **cuando** el planificador intenta
  crearle un plan, **entonces** el sistema lo impide e indica que el activo está dado de baja.
  Un activo en avería sí admite planes nuevos.

---

### Escenario 2 - Definir un plan por horas de uso (Prioridad: P1)

El planificador crea un plan cuya periodicidad se expresa en horas de uso del activo (por
ejemplo cada 500 horas). Para ello el sistema lleva las horas de uso acumuladas del activo, que
se actualizan registrando lecturas del contador. Las lecturas las registran a mano el
planificador o un técnico en cualquier momento desde la ficha del activo; el técnico también
puede registrarla al cerrar una orden preventiva (HU-05).

**Por qué esta prioridad**: la narrativa pide expresamente las dos modalidades.

**Prueba independiente**: crear un plan cada 500 h sobre un activo con 1.200 h y registrar una
lectura de 1.450 h, comprobando las horas restantes.

**Criterios de aceptación**:

- **HU-02-CA4**: **Dado** un activo con 1.200 horas de uso, **cuando** el planificador crea un
  plan cada 500 horas, **entonces** el plan toma 1.200 h como referencia y muestra la próxima
  intervención prevista a las 1.700 h.
- **HU-02-CA5**: **Dado** un activo con 1.200 horas de uso, **cuando** el planificador o un
  técnico registra una lectura de contador de 1.450 h, **entonces** las horas acumuladas del
  activo pasan a 1.450 h y el plan muestra que faltan 250 h para la próxima intervención.
- **HU-02-CA6**: **Dado** un activo con 1.450 horas de uso, **cuando** se registra una lectura
  inferior (por ejemplo 1.300 h), **entonces** el sistema la rechaza e indica que el contador
  no puede disminuir.
- **HU-02-CA18**: **Dado** un activo con 1.450 horas de uso, **cuando** se registra una lectura
  igual (1.450 h), **entonces** se acepta y queda registrada sin cambiar las horas restantes;
  **y cuando** se registra una lectura con más de 2 decimales o de más de 9.999.999 h,
  **entonces** el sistema la rechaza e indica el límite.
- **HU-02-CA15**: **Dado** un activo con 1.200 horas y dos planes activos por horas (cada 500 h
  y cada 2.000 h, ambos con referencia 1.200 h), **cuando** se registra una lectura de 1.450 h,
  **entonces** los dos planes muestran al momento sus horas restantes (250 h y 1.750 h).
- **HU-02-CA16**: **Dado** un plan por horas con referencia 1.200 h cada 500 h, **cuando** se
  cierra una orden preventiva suya (HU-05) con una lectura de 1.680 h, **entonces** la nueva
  referencia del plan es 1.680 h y la próxima intervención pasa a las 2.180 h; si el cierre no
  trae lectura, la referencia son las horas actuales del activo.

---

### Escenario 3 - Checklist por tipo de activo (Prioridad: P2)

El planificador define, para cada tipo de activo, la lista ordenada de comprobaciones que hay
que hacer en un preventivo (por ejemplo «Revisar nivel de aceite»), marcando cuáles son
críticas. Todos los planes de activos de ese tipo usan ese checklist y el técnico lo seguirá al
ejecutar la orden (HU-05).

**Por qué esta prioridad**: garantiza que ningún paso crítico quede sin hacer, pero un plan
puede existir antes de tener checklist.

**Prueba independiente**: añadir tres puntos al checklist de un tipo, reordenarlos y ver el
checklist desde el plan de un activo de ese tipo.

**Criterios de aceptación**:

- **HU-02-CA7**: **Dado** un tipo de activo, **cuando** el planificador añade puntos de
  checklist con su texto, su orden y la marca de crítico, **entonces** el checklist se muestra
  en ese orden en cualquier plan de un activo de ese tipo.
- **HU-02-CA8**: **Dado** un punto de checklist, **cuando** el planificador lo modifica o lo
  retira, **entonces** el cambio afecta solo a las órdenes que se generen a partir de ese
  momento; las órdenes ya generadas o ejecutadas conservan el checklist que tenían.

---

### Escenario 4 - Mantener los planes (Prioridad: P2)

El planificador consulta los planes por activo, los modifica y los desactiva cuando ya no
aplican, sin perder la información de lo ya ejecutado.

**Prueba independiente**: modificar el intervalo de un plan y desactivar otro.

**Criterios de aceptación**:

- **HU-02-CA9**: **Dado** un plan activo, **cuando** el planificador cambia su intervalo,
  **entonces** la próxima intervención prevista se recalcula con el nuevo intervalo.
- **HU-02-CA19**: **Dado** un plan activo por tiempo de un activo con 1.200 horas, **cuando**
  el planificador lo cambia a periodicidad por horas cada 500 h, **entonces** el plan toma
  1.200 h como referencia y muestra la próxima intervención a las 1.700 h; **y cuando** un plan
  por horas se cambia a periodicidad por tiempo, **entonces** el sistema exige una fecha de
  inicio.
- **HU-02-CA20**: **Dado** un plan con una orden generada que aún no se ha cerrado, **cuando**
  el planificador cambia su intervalo, duración, prioridad o descripción, **entonces** esa
  orden conserva sus datos y los cambios se aplican solo a las órdenes que se generen después.
- **HU-02-CA10**: **Dado** un plan activo, **cuando** el planificador lo desactiva,
  **entonces** el plan deja de generar órdenes nuevas y las órdenes ya generadas se mantienen.
- **HU-02-CA11**: **Dado** un activo, **cuando** el planificador consulta sus planes,
  **entonces** ve cada plan con su tipo de periodicidad, intervalo, estado y próxima
  intervención prevista.
- **HU-02-CA13**: **Dado** un activo con planes activos, **cuando** el administrador lo da de
  baja (HU-01), **entonces** sus planes siguen en estado activo pero se muestran como
  «suspendido: activo de baja», no generan órdenes nuevas y el sistema impide modificarlos o
  activarlos indicando que el activo está de baja; sí se pueden desactivar.
- **HU-02-CA14**: **Dado** un activo de baja con planes activos en suspenso, **cuando** el
  administrador lo reactiva (HU-01-CA16), **entonces** esos planes vuelven a generar órdenes
  sin intervención del planificador y, si su próxima intervención prevista ya ha pasado, HU-03
  la trata como vencida.

---

### Escenario 5 - Control de acceso (Prioridad: P1)

**Criterios de aceptación**:

- **HU-02-CA12**: **Dado** un usuario con rol técnico, responsable de fiabilidad o
  administrador de datos maestros, **cuando** intenta crear, modificar o desactivar un plan o
  un checklist, **entonces** el sistema deniega la operación y no se produce ningún cambio.
- **HU-02-CA21**: **Dado** un usuario con rol técnico, responsable de fiabilidad o
  administrador de datos maestros, **cuando** intenta consultar los planes de un activo o el
  checklist de un tipo de activo, **entonces** el sistema deniega el acceso; el técnico ve el
  checklist únicamente dentro de las órdenes que tiene asignadas (HU-04/HU-05).
- **HU-02-CA22**: **Dado** un usuario con rol responsable de fiabilidad o administrador de
  datos maestros, **cuando** intenta registrar una lectura de contador, **entonces** el sistema
  deniega la operación y las horas del activo no cambian.

---

### Casos límite

- Un activo puede tener varios planes a la vez (por ejemplo uno mensual y otro cada 2.000 h).
- Fecha de inicio en el pasado: se permite; la próxima intervención prevista es la fecha de
  inicio y HU-03 la tratará como vencida.
- Tipo de activo sin checklist: el plan se guarda y se avisa de que las órdenes no tendrán
  comprobaciones.
- Cambiar el tipo de activo de un activo (HU-01): los planes pasan a usar el checklist del
  nuevo tipo para las órdenes futuras.
- Dar de baja un activo con planes activos: los planes no cambian de estado, quedan en
  suspenso (no generan órdenes) y se reanudan solos si el activo se reactiva. Las órdenes ya
  generadas siguen su curso (HU-01-CA6). Un plan inactivo de un activo de baja no se puede
  activar hasta que el activo se reactive.

## Requisitos *(obligatorio)*

### Requisitos funcionales

- **FR-001**: El sistema DEBE permitir crear planes preventivos asociados a un único activo
  que no esté dado de baja (operativo o en avería), con descripción, tipo de periodicidad (tiempo o horas de uso), intervalo entero
  positivo (de 1 a 3.650 días o de 1 a 100.000 horas), duración estimada en horas (mayor que 0
  y como máximo 40 h, con hasta 2 decimales), prioridad (alta, media o baja) y estado (activo
  o inactivo).
- **FR-002**: Para planes por tiempo, el sistema DEBE pedir una fecha de inicio y calcular la
  próxima intervención prevista como la fecha de inicio (si no se ha ejecutado ninguna) o la
  fecha de la última ejecución más el intervalo.
- **FR-003**: Para planes por horas, el sistema DEBE calcular la próxima intervención prevista
  como las horas de referencia (horas al crear el plan o en la última ejecución) más el
  intervalo, y mostrar las horas restantes frente a las horas actuales del activo, de modo que
  cualquier lectura nueva se refleje al momento en todos los planes por horas del activo.
  Al registrarse una ejecución, la nueva referencia es la lectura del cierre o, si no la hay,
  las horas actuales del activo.
- **FR-004**: El sistema DEBE permitir registrar lecturas del contador de horas de un activo,
  con fecha (la del momento del registro, que pone el sistema) y valor (hasta 2 decimales y como máximo 9.999.999 h), rechazar lecturas
  inferiores a la última y aceptar una igual a la última. Las registran a mano el
  planificador o un técnico, en cualquier momento desde la ficha del activo o, el técnico, al
  cerrar una preventiva (HU-05); cada lectura guarda quién la registró.
- **FR-005**: El sistema DEBE permitir definir, por tipo de activo, un checklist ordenado de
  puntos con texto y marca de crítico.
- **FR-006**: El sistema DEBE conservar en cada orden generada una copia del checklist vigente
  en el momento de generarla.
- **FR-007**: El sistema DEBE permitir modificar y desactivar planes sin borrar su historial.
  Se puede modificar cualquier dato del plan salvo su activo; al pasar a periodicidad por
  horas, la referencia son las horas actuales del activo, y al pasar a periodicidad por tiempo
  se exige fecha de inicio (que solo cuenta mientras el plan no tenga ejecuciones). Modificar
  un plan no altera las órdenes ya generadas a partir de él.
- **FR-008**: El sistema DEBE restringir la consulta y la gestión de planes y checklists al rol
  planificador (el técnico ve el checklist solo como copia dentro de sus órdenes); la consulta y
  el registro de lecturas de contador los pueden hacer planificador y técnico.
- **FR-009**: El sistema DEBE dejar en suspenso los planes activos de un activo dado de baja:
  no se tienen en cuenta para generar órdenes (HU-03), se muestran como suspendidos y no se
  pueden modificar ni activar, aunque sí desactivar. Al reactivarse el activo, los planes que
  siguen activos vuelven a tenerse en cuenta sin ninguna acción del planificador.

### Entidades clave

- **PlanPreventivo**: activo, descripción, tipo de periodicidad, intervalo (días u horas),
  fecha de inicio o horas de referencia, duración estimada, prioridad, estado, fecha/horas de la
  última ejecución. Estados guardados: activo e inactivo. «Suspendido» no es un estado
  guardado: se calcula para los planes activos cuyo activo está de baja (HU-02-CA13).
- **ChecklistItem**: punto de comprobación de un tipo de activo; texto, orden, crítico sí/no,
  vigente sí/no.
- **Lectura de contador** (dato del Activo): fecha, valor en horas, usuario que la registra.
  Se modela dentro del modelo común acordado (ver `specs/000-base-comun/`).

## Criterios de éxito *(obligatorio)*

### Resultados medibles

- **SC-001**: Un planificador crea un plan completo en menos de 2 minutos.
- **SC-002**: El 100 % de los planes activos muestra una próxima intervención prevista
  correcta según su periodicidad.
- **SC-003**: Ninguna orden ya ejecutada cambia su checklist al modificarse el checklist del
  tipo de activo.

## Supuestos

- Las horas de uso se introducen a mano (lecturas de contador); no hay conexión con sensores.
- La periodicidad por tiempo se mide en días naturales.
- La prioridad del plan se hereda en las órdenes que genera (HU-03) y se usa para ordenarlas
  (HU-04).
- Depende de HU-01 (activos y tipos de activo).
- Cambios de base común que generan las decisiones del clarify del 2026-11-05, **aceptados
  por Francisco y aplicados el 2026-11-05** (principio VIII): en `contracts/02-planes.md`,
  error 409 «activo de baja» en `PUT /api/planes/{id}` y un campo calculado `suspendido` en
  `PlanDto` (HU-02-CA13); en `servicios-entre-modulos.md` y `data-model.md`, que
  `PlanesService.planesActivos()` excluye los planes de activos de baja (HU-02-CA13/CA14); y en
  `data-model.md`, los límites numéricos del intervalo, la duración y las lecturas
  (HU-02-CA17/CA18), que solo concretan las reglas «> 0» y «≥ última lectura».

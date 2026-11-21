# Especificación: Generación automática y reajuste de órdenes de trabajo

**Identificador**: spec-003 · **Historia**: HU-03 · **Responsable**: Izan Ruzafa

**Rama**: `spec-003`

**Creada**: 2026-10-22

**Estado**: Implementado

**Entrada**: narrativa SI-12 (párrafo «A partir de esos planes, el sistema genera
automáticamente órdenes de trabajo…») e historia HU-03 de `docs/historias.md`.

## Historia de usuario

Como planificador, quiero que el sistema genere automáticamente las órdenes de trabajo a partir
de los planes y poder reajustar su fecha o técnico viendo la carga de cada técnico, para no
olvidar ninguna intervención y repartir el trabajo de forma equilibrada.

## Clarifications

### Session 2026-11-12

- Q: ¿Cómo se calcula la prioridad de una orden preventiva generada, y se puede cambiar
  después? → A: se copia del plan (ALTA, MEDIA o BAJA) al generar la orden y queda fija; una
  preventiva nunca es CRÍTICA (reservada a las correctivas de avería crítica, HU-06); el
  planificador no la edita en la orden y cambiar la prioridad del plan solo afecta a las
  órdenes futuras.
- Q: ¿Qué significa «carga equilibrada» al asignar automáticamente el técnico de una orden
  nueva? → A: se elige al técnico activo con menor porcentaje de ocupación (horas de sus
  órdenes pendientes y en curso, preventivas y correctivas, ÷ su capacidad semanal) en la
  semana de la fecha programada; empate → menos órdenes esa semana → orden alfabético; si
  todos superarían el 100 % se asigna igualmente al menos ocupado con aviso de sobrecarga; las
  órdenes se asignan una a una contando las ya asignadas en la misma ejecución.
- Q: ¿Qué valores se aceptan al reajustar una orden y qué pasa justo en los límites del
  horizonte de generación? → A: fecha programada entre hoy y hoy + 365 días (incluidos);
  técnico existente, con rol TÉCNICO y activo; duración > 0 y ≤ 40 h con 2 decimales como
  máximo; si no, o si la petición no cambia nada, 400 con el motivo. En el horizonte los
  valores frontera entran (próxima fecha = hoy + 7 días; horas restantes = 50); fecha prevista
  pasada u horas restantes ≤ 0 → la orden se programa para hoy.
- Q: Cuando un activo está dado de baja (sus planes quedan en suspenso), ¿qué pasa con la
  generación y con sus órdenes ya creadas pendientes o en curso? → A: la generación omite los
  planes en suspenso (`planesActivos()` ya los excluye); las órdenes pendientes del activo se
  conservan marcadas «activo de baja», no cuentan en la carga y solo se pueden cancelar
  (cambiar fecha o técnico → 409); las en curso las termina el técnico (spec-005); al
  reactivar el activo las pendientes vuelven a ser reajustables y a contar, y el plan reanuda
  la generación si no tiene orden abierta.
- Q: Cuando se registra una lectura de horas y un plan por horas entra en el umbral de 50 h,
  ¿cuándo se crea su orden y qué pasa si ya tenía una orden abierta? → A: la lectura no genera
  la orden en el momento; el plan entra en la siguiente ejecución diaria o manual y la orden se
  programa para el día de la generación; si el plan ya tiene una orden pendiente o en curso no
  se crea otra y la existente no cambia de fecha ni de prioridad; las lecturas de un activo de
  baja no generan nada (plan en suspenso).

## Escenarios de usuario y pruebas *(obligatorio)*

### Escenario 1 - Generación automática de órdenes preventivas (Prioridad: P1)

Cada día el sistema revisa los planes activos y crea una orden de trabajo preventiva para cada
plan cuya próxima intervención prevista cae dentro de un horizonte de 7 días (planes por tiempo)
o cuyas horas restantes son 50 o menos (planes por horas). El planificador también puede lanzar
la generación a mano. Cada orden hereda el activo, la descripción, la prioridad, la duración
estimada y el checklist del plan, y se asigna automáticamente al técnico activo con menor
porcentaje de ocupación en esa semana.

**Por qué esta prioridad**: es el núcleo de la historia y lo que alimenta el trabajo del técnico
(HU-04, HU-05).

**Prueba independiente**: con un plan por tiempo que vence en 3 días y otro que vence en 20,
lanzar la generación y comprobar que solo se crea la orden del primero.

**Criterios de aceptación**:

- **HU-03-CA1**: **Dado** un plan activo por tiempo cuya próxima intervención es dentro de 3
  días, **cuando** se ejecuta la generación, **entonces** se crea una orden preventiva
  «pendiente» con esa fecha programada, el activo, la prioridad, la duración estimada y el
  checklist del plan.
- **HU-03-CA14**: **Dado** un plan de prioridad MEDIA con una orden pendiente ya generada,
  **cuando** el planificador cambia la prioridad del plan a ALTA, **entonces** la orden
  pendiente conserva la prioridad MEDIA y la siguiente orden de ese plan se genera con ALTA.
- **HU-03-CA2**: **Dado** un plan activo por horas al que le faltan 40 horas de uso, **cuando**
  se ejecuta la generación, **entonces** se crea una orden preventiva con fecha programada el
  día de la generación.
- **HU-03-CA24**: **Dado** un plan por horas al que le faltan 80 h, **cuando** se registra una
  lectura que deja las horas restantes en 30, **entonces** no se crea ninguna orden en ese
  momento y la orden se crea, con fecha programada ese día, en la siguiente ejecución de la
  generación (diaria o lanzada por el planificador).
- **HU-03-CA25**: **Dado** un plan por horas con una orden pendiente, **cuando** se registra una
  lectura que deja sus horas restantes en 0 o menos y se ejecuta la generación, **entonces** no
  se crea una segunda orden y la orden existente conserva su fecha programada y su prioridad.
- **HU-03-CA3**: **Dado** un plan que ya tiene una orden sin cerrar (pendiente o en curso),
  **cuando** se vuelve a ejecutar la generación, **entonces** no se crea una segunda orden para
  ese plan.
- **HU-03-CA4**: **Dado** un plan cuya próxima intervención es dentro de 20 días, o un plan
  inactivo, **cuando** se ejecuta la generación, **entonces** no se crea ninguna orden para él.
- **HU-03-CA5**: **Dado** dos técnicos con 10 h y 4 h de trabajo programado en la semana de la
  orden (ambos con capacidad de 40 h), **cuando** se genera una orden nueva, **entonces** se
  asigna al técnico de 4 h.
- **HU-03-CA15**: **Dado** un técnico A con 10 h de 40 h de capacidad (25 %) y un técnico B
  con 6 h de 20 h (30 %) en la semana de la orden, **cuando** se genera una orden nueva,
  **entonces** se asigna a A, el de menor porcentaje de ocupación.
- **HU-03-CA16**: **Dado** que todos los técnicos activos superarían el 100 % de su capacidad
  con la orden nueva, **cuando** se ejecuta la generación, **entonces** la orden se asigna al
  técnico de menor ocupación y el resultado de la generación incluye un aviso de sobrecarga
  para esa orden.
- **HU-03-CA17**: **Dado** dos técnicos sin carga y tres planes que entran en el horizonte en
  la misma semana, **cuando** se ejecuta la generación, **entonces** las órdenes se reparten
  entre ambos teniendo en cuenta las asignadas en esa misma ejecución (no van todas al mismo
  técnico).

---

### Escenario 2 - Revisar y reajustar órdenes viendo la carga (Prioridad: P1)

El planificador ve las órdenes no cerradas en un calendario o lista por semana y, junto a ellas,
la carga de cada técnico (suma de horas estimadas de sus órdenes de esa semana frente a su
capacidad semanal, 40 h por defecto). Puede cambiar la fecha programada, el técnico o la
duración estimada de una orden pendiente; el sistema recalcula la carga al instante y avisa si
algún técnico supera su capacidad.

**Por qué esta prioridad**: la narrativa insiste en que la realidad obliga a reajustar y en el
reparto equilibrado.

**Prueba independiente**: reasignar una orden de 8 h de un técnico a otro y comprobar que las
cargas de ambos cambian en 8 h.

**Criterios de aceptación**:

- **HU-03-CA6**: **Dado** una semana con órdenes asignadas, **cuando** el planificador consulta
  la carga, **entonces** ve para cada técnico las horas programadas, su capacidad (40 h por
  defecto) y el porcentaje de ocupación.
- **HU-03-CA7**: **Dado** una orden pendiente de 8 h asignada a un técnico A, **cuando** el
  planificador la reasigna al técnico B, **entonces** la orden pasa a B y la carga de A baja 8
  h y la de B sube 8 h.
- **HU-03-CA8**: **Dado** una orden pendiente, **cuando** el planificador cambia su fecha
  programada a otra semana, **entonces** la carga se descuenta de la semana original y se suma
  a la nueva.
- **HU-03-CA9**: **Dado** un técnico con 36 h programadas en una semana, **cuando** el
  planificador le asigna una orden de 8 h en esa semana, **entonces** el sistema permite el
  cambio pero muestra un aviso de sobrecarga (110 %).
- **HU-03-CA10**: **Dado** una orden pendiente, **cuando** el planificador intenta moverla a
  una fecha anterior a hoy o posterior a hoy + 365 días, **entonces** el sistema lo impide e
  indica que la fecha no es válida.
- **HU-03-CA18**: **Dado** una orden pendiente, **cuando** el planificador intenta asignarla a
  un usuario inexistente, inactivo o sin rol técnico, o poner una duración de 0 h, de más de
  40 h o con más de 2 decimales, o envía el reajuste sin ningún cambio, **entonces** el
  sistema lo rechaza indicando el motivo y la orden no cambia.
- **HU-03-CA19**: **Dado** un plan por tiempo cuya próxima intervención es exactamente hoy + 7
  días y un plan por horas al que le faltan exactamente 50 h, **cuando** se ejecuta la
  generación, **entonces** se crea una orden para cada uno.
- **HU-03-CA20**: **Dado** un plan por tiempo con la próxima intervención ya pasada o un plan
  por horas con horas restantes ≤ 0, **cuando** se ejecuta la generación, **entonces** su
  orden se crea con fecha programada hoy.

---

### Escenario 3 - Estados y permisos (Prioridad: P2)

**Criterios de aceptación**:

- **HU-03-CA11**: **Dado** una orden «completada» o «cancelada», **cuando** el planificador
  intenta cambiar su fecha o técnico, **entonces** el sistema lo impide e indica que la orden
  ya está cerrada.
- **HU-03-CA12**: **Dado** una orden pendiente, **cuando** el planificador la cancela indicando
  un motivo, **entonces** la orden pasa a «cancelada», deja de contar en la carga y el plan
  podrá generar la siguiente.
- **HU-03-CA21**: **Dado** un plan activo de un activo dado de baja (plan en suspenso) cuya
  próxima intervención cae dentro del horizonte, **cuando** se ejecuta la generación,
  **entonces** no se crea ninguna orden para él.
- **HU-03-CA22**: **Dado** una orden pendiente de un activo dado de baja, **cuando** el
  planificador intenta cambiar su fecha o su técnico, **entonces** el sistema lo impide
  indicando que el activo está de baja; la orden aparece marcada «activo de baja», no cuenta en
  la carga del técnico y el planificador sí puede cancelarla con motivo.
- **HU-03-CA23**: **Dado** un activo reactivado que tiene una orden pendiente de cuando estaba
  de baja, **cuando** el planificador consulta la carga y reajusta esa orden, **entonces** la
  orden vuelve a contar en la carga y admite cambios de fecha y técnico; su plan no genera una
  segunda orden mientras esa siga abierta.
- **HU-03-CA13**: **Dado** un usuario con rol técnico, responsable de fiabilidad o
  administrador de datos maestros, **cuando** intenta consultar las órdenes o la carga, reajustar,
  cancelar u ordenar generar órdenes, **entonces** el sistema deniega la operación.

---

### Casos límite

- No hay ningún técnico activo: la orden se crea sin técnico asignado y se marca para
  que el planificador la asigne. Los técnicos inactivos nunca reciben órdenes automáticas.
- Empate de ocupación entre técnicos: se asigna al de menor número de órdenes en la semana y,
  si persiste, por orden alfabético del nombre completo.
- Plan por tiempo con fecha prevista ya vencida (en el pasado) o plan por horas con las horas
  restantes ≤ 0 (contador ya pasado): la orden se genera con fecha programada hoy (HU-03-CA20).
- Valores frontera del horizonte (hoy + 7 días exactos, 50 h restantes exactas): sí generan
  orden (HU-03-CA19).
- Una orden que pasa a «en curso» ya no puede reasignarse a otro técnico ni cambiar de fecha o
  duración.
- Si un técnico se desactiva con órdenes pendientes, estas conservan su técnico y siguen en la
  lista, pero no aparecen en la carga (que solo muestra técnicos activos) y la generación no le
  asigna más; el planificador debe reasignarlas.
- Las órdenes correctivas (HU-06) cuentan también en la carga de cada técnico.
- Las órdenes pendientes de un activo dado de baja no cuentan en la carga (HU-03-CA22). Las
  que ya estaban en curso al darlo de baja siguen contando hasta que el técnico las cierre
  (spec-005). Una pendiente de un activo de baja no se puede iniciar: `marcarEnCurso` devuelve
  409 (B4, acordado con Francisco el 2026-11-12; caso límite de spec-005).

## Requisitos *(obligatorio)*

### Requisitos funcionales

- **FR-001**: El sistema DEBE ejecutar la generación de órdenes preventivas automáticamente una
  vez al día y permitir al planificador lanzarla manualmente. Registrar una lectura de horas
  no lanza la generación: los planes por horas que entren en el umbral se recogen en la
  siguiente ejecución, y las órdenes ya abiertas no se modifican.
- **FR-002**: El sistema DEBE crear una orden preventiva por cada plan activo que esté dentro
  del horizonte (próxima fecha ≤ hoy + 7 días para planes por tiempo; 50 horas restantes o
  menos para planes por horas, ambos límites incluidos) y que no tenga otra orden sin cerrar.
- **FR-003**: Cada orden generada DEBE heredar del plan el activo, la descripción, la
  prioridad, la duración estimada y una copia del checklist vigente. La prioridad de una
  preventiva es la del plan en el momento de generarla (ALTA, MEDIA o BAJA, nunca CRÍTICA) y no
  se modifica después; la de una correctiva es la gravedad de su avería (HU-06).
- **FR-004**: El sistema DEBE asignar cada orden generada al técnico activo con menor
  porcentaje de ocupación (carga ÷ capacidad semanal) en la semana de su fecha programada,
  con los desempates de «Casos límite», contando las órdenes asignadas en la misma ejecución
  y avisando (sin bloquear) si la asignación supera el 100 % de la capacidad.
- **FR-005**: El sistema DEBE mostrar, por semana, la carga de cada técnico (horas programadas,
  capacidad y porcentaje).
- **FR-006**: El sistema DEBE permitir al planificador cambiar fecha programada, técnico y
  duración estimada de órdenes pendientes, recalculando la carga, y avisar (sin bloquear)
  cuando un técnico supere el 100 % de su capacidad. Debe rechazar con el motivo: fechas fuera
  de [hoy, hoy + 365 días], técnicos inexistentes, inactivos o sin rol técnico, duraciones que
  no estén en (0, 40] h con 2 decimales como máximo y reajustes sin ningún cambio.
- **FR-007**: El sistema DEBE permitir cancelar órdenes pendientes con un motivo obligatorio.
- **FR-008**: El sistema DEBE impedir modificar órdenes completadas o canceladas.
- **FR-009**: El sistema DEBE restringir estas operaciones al rol planificador.
- **FR-010**: La generación DEBE omitir los planes en suspenso (activo dado de baja). Las
  órdenes pendientes de un activo dado de baja DEBEN mostrarse marcadas «activo de baja», no
  contar en la carga y admitir solo la cancelación; al reactivarse el activo vuelven a su
  tratamiento normal.

### Entidades clave

- **OrdenTrabajo**: tipo (preventiva o correctiva), activo, plan de origen (si es preventiva),
  avería de origen (si es correctiva, HU-06), descripción, prioridad (crítica, alta, media,
  baja; copiada del plan o de la gravedad de la avería y fija desde la creación), fecha
  programada, duración estimada, técnico asignado, estado (pendiente, en curso, completada,
  cancelada), motivo de cancelación, checklist copiado. La marca «activo de baja» se calcula
  (no se guarda) a partir del estado del activo.
- **Usuario** (técnico): capacidad semanal de 40 h por defecto; la ocupación de una semana es
  su carga ÷ su capacidad. Solo los técnicos activos reciben órdenes.

## Criterios de éxito *(obligatorio)*

### Resultados medibles

- **SC-001**: El 100 % de los planes activos que entran en el horizonte tiene su orden generada
  en la siguiente ejecución, sin duplicados.
- **SC-002**: Tras la asignación automática, en técnicos de igual capacidad la diferencia de
  carga semanal entre el más cargado y el menos cargado no supera la duración de la orden más
  larga asignada esa semana.
- **SC-003**: El planificador reasigna una orden y ve la carga actualizada en menos de 30
  segundos.

## Supuestos

- Horizonte de 7 días y umbral de 50 horas, confirmados en clarify (límites incluidos,
  HU-03-CA19); no son configurables en esta spec.
- La generación usa los servicios reales de spec-002: `planesActivos()` (ya excluye los planes
  en suspenso), `proximaIntervencion(plan)` (fecha prevista u horas restantes) y
  `checklistVigente(tipoActivoId)` (copia del checklist en la orden).
- Cada técnico tiene su capacidad semanal (`capacidadSemanalHoras` de la base común, 40 h por
  defecto); esta spec no la edita y no se gestionan vacaciones ni turnos.
- La semana va de lunes a domingo.
- Al completarse una orden preventiva (HU-05), el plan actualiza su última ejecución y su
  próxima intervención prevista.
- Depende de HU-02 (planes) y de HU-01 (activos).

# Especificación: Generación automática y reajuste de órdenes de trabajo

**Identificador**: spec-003 · **Historia**: HU-03 · **Responsable**: Izan Ruzafa

**Rama prevista**: `spec-003` (no creada todavía)

**Creada**: 2026-10-22

**Estado**: Borrador

**Entrada**: narrativa SI-12 (párrafo «A partir de esos planes, el sistema genera
automáticamente órdenes de trabajo…») e historia HU-03 de `docs/historias.md`.

## Historia de usuario

Como planificador, quiero que el sistema genere automáticamente las órdenes de trabajo a partir
de los planes y poder reajustar su fecha o técnico viendo la carga de cada técnico, para no
olvidar ninguna intervención y repartir el trabajo de forma equilibrada.

## Escenarios de usuario y pruebas *(obligatorio)*

### Escenario 1 - Generación automática de órdenes preventivas (Prioridad: P1)

Cada día el sistema revisa los planes activos y crea una orden de trabajo preventiva para cada
plan cuya próxima intervención prevista cae dentro de un horizonte de 7 días (planes por tiempo)
o cuyas horas restantes son 50 o menos (planes por horas). El planificador también puede lanzar
la generación a mano. Cada orden hereda el activo, la descripción, la prioridad, la duración
estimada y el checklist del plan, y se asigna automáticamente al técnico con menos carga en esa
semana.

**Por qué esta prioridad**: es el núcleo de la historia y lo que alimenta el trabajo del técnico
(HU-04, HU-05).

**Prueba independiente**: con un plan por tiempo que vence en 3 días y otro que vence en 20,
lanzar la generación y comprobar que solo se crea la orden del primero.

**Criterios de aceptación**:

- **HU-03-CA1**: **Dado** un plan activo por tiempo cuya próxima intervención es dentro de 3
  días, **cuando** se ejecuta la generación, **entonces** se crea una orden preventiva
  «pendiente» con esa fecha programada, el activo, la prioridad, la duración estimada y el
  checklist del plan.
- **HU-03-CA2**: **Dado** un plan activo por horas al que le faltan 40 horas de uso, **cuando**
  se ejecuta la generación, **entonces** se crea una orden preventiva con fecha programada el
  día de la generación.
- **HU-03-CA3**: **Dado** un plan que ya tiene una orden sin cerrar (pendiente o en curso),
  **cuando** se vuelve a ejecutar la generación, **entonces** no se crea una segunda orden para
  ese plan.
- **HU-03-CA4**: **Dado** un plan cuya próxima intervención es dentro de 20 días, o un plan
  inactivo, **cuando** se ejecuta la generación, **entonces** no se crea ninguna orden para él.
- **HU-03-CA5**: **Dado** dos técnicos con 10 h y 4 h de trabajo programado en la semana de la
  orden, **cuando** se genera una orden nueva, **entonces** se asigna al técnico de 4 h.

---

### Escenario 2 - Revisar y reajustar órdenes viendo la carga (Prioridad: P1)

El planificador ve las órdenes no cerradas en un calendario o lista por semana y, junto a ellas,
la carga de cada técnico (suma de horas estimadas de sus órdenes de esa semana frente a una
capacidad de 40 h semanales). Puede cambiar la fecha programada o el técnico de una orden; el
sistema recalcula la carga al instante y avisa si algún técnico supera su capacidad.

**Por qué esta prioridad**: la narrativa insiste en que la realidad obliga a reajustar y en el
reparto equilibrado.

**Prueba independiente**: reasignar una orden de 8 h de un técnico a otro y comprobar que las
cargas de ambos cambian en 8 h.

**Criterios de aceptación**:

- **HU-03-CA6**: **Dado** una semana con órdenes asignadas, **cuando** el planificador consulta
  la carga, **entonces** ve para cada técnico las horas programadas, su capacidad de 40 h y el
  porcentaje de ocupación.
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
  una fecha anterior a hoy, **entonces** el sistema lo impide e indica que la fecha no es
  válida.

---

### Escenario 3 - Estados y permisos (Prioridad: P2)

**Criterios de aceptación**:

- **HU-03-CA11**: **Dado** una orden «completada» o «cancelada», **cuando** el planificador
  intenta cambiar su fecha o técnico, **entonces** el sistema lo impide e indica que la orden
  ya está cerrada.
- **HU-03-CA12**: **Dado** una orden pendiente, **cuando** el planificador la cancela indicando
  un motivo, **entonces** la orden pasa a «cancelada», deja de contar en la carga y el plan
  podrá generar la siguiente.
- **HU-03-CA13**: **Dado** un usuario con rol técnico, responsable de fiabilidad o
  administrador de datos maestros, **cuando** intenta reajustar, cancelar u ordenar generar
  órdenes, **entonces** el sistema deniega la operación.

---

### Casos límite

- No hay ningún técnico dado de alta: la orden se crea sin técnico asignado y se marca para
  que el planificador la asigne.
- Empate de carga entre técnicos: se asigna al de menor número de órdenes en la semana y, si
  persiste, por orden alfabético.
- Plan por tiempo con fecha prevista ya vencida (en el pasado): la orden se genera con fecha
  programada hoy.
- Una orden que pasa a «en curso» ya no puede reasignarse a otro técnico.
- Las órdenes correctivas (HU-06) cuentan también en la carga de cada técnico.

## Requisitos *(obligatorio)*

### Requisitos funcionales

- **FR-001**: El sistema DEBE ejecutar la generación de órdenes preventivas automáticamente una
  vez al día y permitir al planificador lanzarla manualmente.
- **FR-002**: El sistema DEBE crear una orden preventiva por cada plan activo que esté dentro
  del horizonte (7 días para planes por tiempo; 50 horas restantes o menos para planes por
  horas) y que no tenga otra orden sin cerrar.
- **FR-003**: Cada orden generada DEBE heredar del plan el activo, la descripción, la
  prioridad, la duración estimada y una copia del checklist vigente.
- **FR-004**: El sistema DEBE asignar cada orden generada al técnico con menos horas
  programadas en la semana de su fecha programada.
- **FR-005**: El sistema DEBE mostrar, por semana, la carga de cada técnico (horas programadas,
  capacidad y porcentaje).
- **FR-006**: El sistema DEBE permitir al planificador cambiar fecha programada y técnico de
  órdenes pendientes, recalculando la carga, y avisar (sin bloquear) cuando un técnico supere
  el 100 % de su capacidad.
- **FR-007**: El sistema DEBE permitir cancelar órdenes pendientes con un motivo obligatorio.
- **FR-008**: El sistema DEBE impedir modificar órdenes completadas o canceladas.
- **FR-009**: El sistema DEBE restringir estas operaciones al rol planificador.

### Entidades clave

- **OrdenTrabajo**: tipo (preventiva o correctiva), activo, plan de origen (si es preventiva),
  avería de origen (si es correctiva, HU-06), descripción, prioridad (crítica, alta, media,
  baja), fecha programada, duración estimada, técnico asignado, estado (pendiente, en curso,
  completada, cancelada), motivo de cancelación, checklist copiado.
- **Usuario** (técnico): capacidad semanal de 40 h por defecto.

## Criterios de éxito *(obligatorio)*

### Resultados medibles

- **SC-001**: El 100 % de los planes activos que entran en el horizonte tiene su orden generada
  en la siguiente ejecución, sin duplicados.
- **SC-002**: Tras la asignación automática, la diferencia de carga semanal entre el técnico
  más cargado y el menos cargado no supera la duración de una orden.
- **SC-003**: El planificador reasigna una orden y ve la carga actualizada en menos de 30
  segundos.

## Supuestos

- Horizonte de 7 días y umbral de 50 horas son valores por defecto que se confirmarán en
  clarify.
- Capacidad semanal igual para todos los técnicos (40 h); no se gestionan vacaciones ni turnos.
- La semana va de lunes a domingo.
- Al completarse una orden preventiva (HU-05), el plan actualiza su última ejecución y su
  próxima intervención prevista.
- Depende de HU-02 (planes) y de HU-01 (activos).

# Especificación: Consulta de órdenes asignadas al técnico

**Identificador**: spec-004 · **Historia**: HU-04 · **Responsable**: Francisco Torres

**Rama**: `spec-004` (creada el 2026-10-23 desde `main`)

**Creada**: 2026-10-22

**Estado**: Implementado (2026-10-23; converge 2026-11-12 y 2026-11-19; en `main` con la PR #4).
Segundo converge: `activoDeBaja` del contrato 03 en la lista y el detalle (T038)

**Entrada**: narrativa SI-12 (primer párrafo, «saber qué se espera de él ese día») e historia
HU-04 de `docs/historias.md`.

## Historia de usuario

Como técnico de mantenimiento, quiero consultar mis órdenes de trabajo asignadas, ordenadas por
prioridad y con la ubicación exacta del activo, para saber qué hacer primero y dónde.

## Clarifications

### Session 2026-10-23

- Q: Cuando el técnico filtra por «esta semana» en «mis órdenes», ¿qué órdenes debe incluir
  exactamente ese filtro? (HU-04-CA6) → A: Lunes–domingo de la semana en curso; las retrasadas
  de semanas anteriores NO aparecen en «esta semana» (solo en «Todas» y «Hoy»).
- Q: Si el técnico abre por URL directa (o recarga tras cerrarla en HU-05) el detalle de una
  orden suya que ya está COMPLETADA o CANCELADA, ¿qué debe devolver el sistema?
  (HU-04-CA4/CA9) → A: 404 «No encontrada»: el detalle solo existe para órdenes
  PENDIENTE/EN_CURSO del propio técnico. La UI muestra un aviso «orden cerrada».
- Q: El detalle de una orden correctiva no lleva checklist (base común: solo las preventivas
  copian checklist). ¿Cómo se muestra en el detalle de «mis órdenes»? (HU-04-CA7) → A: Se
  muestra la sección con el mensaje «Esta orden correctiva no tiene checklist» y, debajo, los
  datos de la avería.
- Q: «Mis órdenes» es de solo lectura, pero el técnico necesita un camino para iniciar la
  ejecución. ¿Dónde vive la acción «Iniciar»? (integración 004 ↔ 005) → A: Botón «Iniciar» en
  el detalle de una orden PENDIENTE que **navega** al flujo de ejecución de HU-05 (módulo
  `ejecucion`); spec-004 no modifica la orden.

## Escenarios de usuario y pruebas *(obligatorio)*

### Escenario 1 - Ver mis órdenes ordenadas por prioridad (Prioridad: P1)

Al entrar en el sistema, el técnico ve la lista de sus órdenes sin cerrar (pendientes y en
curso). La lista está ordenada por prioridad (crítica, alta, media, baja) y, dentro de la misma
prioridad, por fecha programada (la más antigua primero). Cada orden muestra tipo (preventiva o
correctiva), descripción, fecha programada, prioridad, estado, duración estimada y la ubicación
completa del activo.

**Por qué esta prioridad**: es lo primero que necesita cada técnico al empezar su jornada.

**Prueba independiente**: con 4 órdenes de prioridades y fechas distintas asignadas a un
técnico, comprobar el orden exacto en que aparecen.

**Criterios de aceptación**:

- **HU-04-CA1**: **Dado** un técnico con órdenes de prioridad baja, crítica y alta, **cuando**
  consulta sus órdenes, **entonces** aparecen en el orden crítica, alta, baja.
- **HU-04-CA2**: **Dado** un técnico con dos órdenes de prioridad alta programadas el día 10 y
  el día 5, **cuando** consulta sus órdenes, **entonces** aparece primero la del día 5.
- **HU-04-CA3**: **Dado** una orden asignada, **cuando** el técnico la ve en la lista,
  **entonces** se muestra la ubicación completa: planta › línea › activo (código y nombre) y la
  descripción de la ubicación del activo.
- **HU-04-CA4**: **Dado** un técnico con órdenes completadas o canceladas, **cuando** consulta
  sus órdenes, **entonces** esas órdenes no aparecen en la lista de trabajo **ni son
  consultables por el detalle** (devuelven «no encontrada»).
- **HU-04-CA5**: **Dado** una orden con fecha programada anterior a hoy y sin cerrar,
  **cuando** el técnico consulta sus órdenes, **entonces** aparece marcada como «retrasada».

---

### Escenario 2 - Filtrar y ver el detalle (Prioridad: P2)

El técnico puede limitar la lista a las órdenes de hoy o de la semana actual y abrir el detalle
de una orden para ver su checklist y los repuestos vinculados al activo antes de ir. El detalle
de una orden PENDIENTE incluye un botón «Iniciar» que navega al flujo de ejecución de HU-05
(módulo `ejecucion`); esta vista no modifica la orden.

**Prueba independiente**: aplicar el filtro «hoy» y abrir el detalle de una orden.

**Criterios de aceptación**:

- **HU-04-CA6**: **Dado** un técnico con órdenes para hoy, una retrasada de la semana anterior
  y otra programada para el lunes de la semana en curso, **cuando** filtra por «hoy», **entonces**
  ve las órdenes de hoy y las retrasadas de cualquier semana; **y cuando** filtra por «esta
  semana», **entonces** solo ve las programadas entre el lunes y el domingo de la semana en
  curso (la retrasada de la semana anterior no aparece en este filtro, aunque sí en «Todas»).
- **HU-04-CA7**: **Dado** una orden de la lista, **cuando** el técnico abre su detalle,
  **entonces** ve el checklist de la orden, los repuestos vinculados al activo y, si es
  correctiva, la descripción y gravedad de la avería de origen; si la orden es correctiva (sin
  checklist), el detalle muestra el mensaje «Esta orden correctiva no tiene checklist» y, debajo,
  los datos de la avería.
- **HU-04-CA8**: **Dado** un técnico sin órdenes asignadas sin cerrar, **cuando** consulta sus
  órdenes, **entonces** ve un mensaje claro de que no tiene trabajo asignado.

---

### Escenario 3 - Privacidad y permisos (Prioridad: P1)

**Criterios de aceptación**:

- **HU-04-CA9**: **Dado** un técnico A, **cuando** intenta ver la lista o el detalle de una
  orden asignada al técnico B, **entonces** el sistema deniega el acceso.
- **HU-04-CA10**: **Dado** un usuario que no tiene rol técnico, **cuando** intenta acceder a
  «mis órdenes», **entonces** el sistema deniega el acceso (el planificador consulta las
  órdenes desde HU-03).

---

### Casos límite

- Una orden reasignada por el planificador (HU-03) desaparece de la lista del técnico anterior
  y aparece en la del nuevo la próxima vez que consulten.
- Una orden correctiva crítica recién creada (HU-06) y asignada aparece la primera de la lista.
- Activo dado de baja con una orden aún abierta: la orden se sigue mostrando con su ubicación,
  marcada como «Activo de baja» en la lista y en el detalle, y el botón «Iniciar» queda
  desactivado, porque esa orden no se puede iniciar (B3 y B4 de spec-003, contrato 03
  `activoDeBaja`; segundo converge, T038; prueba `hu04_ca3_activoDeBaja`).
- Muchas órdenes (más de 50): la lista se pagina sin alterar el orden.

## Requisitos *(obligatorio)*

### Requisitos funcionales

- **FR-001**: El sistema DEBE mostrar al técnico autenticado únicamente las órdenes asignadas a
  él en estado pendiente o en curso.
- **FR-002**: El sistema DEBE ordenar la lista por prioridad (crítica > alta > media > baja) y,
  a igual prioridad, por fecha programada ascendente.
- **FR-003**: Cada orden de la lista DEBE mostrar tipo, descripción, prioridad, estado, fecha
  programada, duración estimada y ubicación completa del activo (planta, línea, código y nombre
  del activo y descripción de la ubicación).
- **FR-004**: El sistema DEBE marcar como retrasadas las órdenes sin cerrar con fecha
  programada anterior a hoy.
- **FR-005**: El sistema DEBE permitir filtrar por «hoy» (incluye las retrasadas de cualquier
  semana) y por «esta semana» (lunes–domingo de la semana en curso; no incluye retrasadas de
  semanas anteriores, que solo aparecen en «Todas» y «Hoy»).
- **FR-006**: El sistema DEBE mostrar el detalle de una orden con su checklist, los repuestos
  vinculados al activo y, si es correctiva, los datos de la avería. El detalle solo existe para
  órdenes PENDIENTE o EN_CURSO del técnico autenticado; una orden de otro técnico devuelve
  «acceso denegado» y una orden cerrada (COMPLETADA o CANCELADA), «no encontrada».
- **FR-007**: El sistema DEBE impedir que un técnico consulte órdenes de otro técnico y que
  otros roles accedan a esta vista.
- **FR-008**: El detalle de una orden PENDIENTE DEBE mostrar un botón «Iniciar» que navegue al
  flujo de ejecución (HU-05, módulo `ejecucion`); esta vista no modifica la orden.

### Entidades clave

- **OrdenTrabajo** (definida en HU-03): se consulta, no se modifica en esta historia.
- **Activo, Linea, Planta** (HU-01): aportan la ubicación.
- **Usuario** (técnico): identifica al propietario de la lista.

## Criterios de éxito *(obligatorio)*

### Resultados medibles

- **SC-001**: Un técnico identifica cuál es su siguiente orden y dónde está el activo en menos
  de 10 segundos tras iniciar sesión.
- **SC-002**: El 100 % de las órdenes mostradas incluye la ubicación completa del activo.
- **SC-003**: En ninguna prueba un técnico puede ver órdenes de otro técnico.

## Supuestos

- La prioridad de las órdenes preventivas viene del plan (HU-02) y la de las correctivas de la
  gravedad de la avería (HU-06).
- La consulta se hace desde el navegador (también en tableta); no se contempla modo sin conexión.
- Depende de HU-03 (órdenes generadas) y HU-01 (ubicación); para desarrollar en paralelo se
  usan órdenes de los datos de ejemplo de la base común.

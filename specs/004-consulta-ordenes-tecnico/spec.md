# Especificación: Consulta de órdenes asignadas al técnico

**Identificador**: spec-004 · **Historia**: HU-04 · **Responsable**: Francisco Torres

**Rama prevista**: `spec-004` (no creada todavía)

**Creada**: 2026-10-22

**Estado**: Borrador

**Entrada**: narrativa SI-12 (primer párrafo, «saber qué se espera de él ese día») e historia
HU-04 de `docs/historias.md`.

## Historia de usuario

Como técnico de mantenimiento, quiero consultar mis órdenes de trabajo asignadas, ordenadas por
prioridad y con la ubicación exacta del activo, para saber qué hacer primero y dónde.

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
  sus órdenes, **entonces** esas órdenes no aparecen en la lista de trabajo.
- **HU-04-CA5**: **Dado** una orden con fecha programada anterior a hoy y sin cerrar,
  **cuando** el técnico consulta sus órdenes, **entonces** aparece marcada como «retrasada».

---

### Escenario 2 - Filtrar y ver el detalle (Prioridad: P2)

El técnico puede limitar la lista a las órdenes de hoy o de la semana actual y abrir el detalle
de una orden para ver su checklist y los repuestos vinculados al activo antes de ir.

**Prueba independiente**: aplicar el filtro «hoy» y abrir el detalle de una orden.

**Criterios de aceptación**:

- **HU-04-CA6**: **Dado** un técnico con órdenes para hoy y para la semana que viene, **cuando**
  filtra por «hoy», **entonces** solo ve las órdenes programadas para hoy y las retrasadas.
- **HU-04-CA7**: **Dado** una orden de la lista, **cuando** el técnico abre su detalle,
  **entonces** ve el checklist de la orden, los repuestos vinculados al activo y, si es
  correctiva, la descripción y gravedad de la avería de origen.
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
- Activo dado de baja con una orden aún abierta: la orden se sigue mostrando con su ubicación.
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
- **FR-005**: El sistema DEBE permitir filtrar por «hoy» (incluye retrasadas) y «esta semana».
- **FR-006**: El sistema DEBE mostrar el detalle de una orden con su checklist, los repuestos
  vinculados al activo y, si es correctiva, los datos de la avería.
- **FR-007**: El sistema DEBE impedir que un técnico consulte órdenes de otro técnico y que
  otros roles accedan a esta vista.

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

# Especificación: Registro de la ejecución de una orden de trabajo

**Identificador**: spec-005 · **Historia**: HU-05 · **Responsable**: Francisco Torres

**Rama**: `spec-005` (creada el 2026-10-23 desde `main`)

**Creada**: 2026-10-22

**Estado**: Implementado (2026-11-12; PR #5 en `main`). Converge del 2026-11-12: quickstart
V1–V11 recorrido en navegador (V11 con spec-006, `tasks.md` T035). Segundo converge del
2026-11-19: `planPorHoras` en la respuesta (acuerdo R4, T036). Analyze final del 2026-11-21
(`memoria/03-analyze-spec-005-v2.md`)

**Entrada**: narrativa SI-12 (segundo párrafo, «Al ejecutar cada orden, el técnico tiene que
documentar lo que ha hecho…») e historia HU-05 de `docs/historias.md`.

## Historia de usuario

Como técnico de mantenimiento, quiero registrar la ejecución de una orden de trabajo con las
tareas hechas según el checklist, el tiempo empleado y los repuestos usados, para dejar
constancia del trabajo y cerrar la orden.

## Clarifications

### Session 2026-10-23

- Q: Al cerrar una preventiva cuyo plan es por horas (HU-05-CA10), ¿es obligatorio registrar
  la lectura del contador? → A: No. `lecturaHoras` es opcional en el cierre; si el técnico la
  introduce, se registra como lectura del contador del activo (se actualiza su `horasUso`) y
  el plan recalcula su próxima intervención con ese valor; si no, el plan usa el `horasUso`
  actual del activo. En el formulario se muestra el campo solo cuando el plan de origen es
  `HORAS`.
- Q: ¿El cierre se confirma en un solo paso o en varios? → A: Un solo paso y atómico:
  `POST /api/ejecuciones/{ordenId}/cierre` guarda checklist, consumos, tiempo, observaciones
  y los efectos sobre plan/avería/activo en una única transacción (`contracts/05-ejecucion.md`).
- Q: Si el tiempo empleado supera el triple de la duración estimada (caso límite), ¿qué
  ocurre? → A: El backend responde 400 con código `CONFIRMACION_REQUERIDA` y la UI muestra un
  diálogo de confirmación; al aceptar, se repite la llamada con `confirmarExceso: true`.
- Q: ¿Se puede desmarcar un punto del checklist ya marcado? → A: Sí, mientras la orden esté
  EN_CURSO, vía `DELETE .../puntos/{posicion}` (también los críticos); al cerrar deben quedar
  todos marcados (los críticos, como «hecho»).
- Q: ¿Puede un técnico ejecutar una orden de otro técnico? → A: No: todos los endpoints de
  `/api/ejecuciones/**` exigen rol TECNICO y que la orden esté asignada al usuario actual
  (403 si no, HU-05-CA12); los estados se validan con 409 según `data-model.md` §«Transiciones».

## Escenarios de usuario y pruebas *(obligatorio)*

### Escenario 1 - Iniciar y completar una orden siguiendo el checklist (Prioridad: P1)

El técnico abre una de sus órdenes pendientes y la inicia (pasa a «en curso», se registra la
hora de inicio). Va marcando cada punto del checklist como «hecho» o «no aplica» (este último
con una observación obligatoria). Al terminar indica el tiempo empleado, unas observaciones
opcionales y cierra la orden, que pasa a «completada».

**Por qué esta prioridad**: sin el cierre de órdenes no hay histórico (HU-07) ni indicadores
(HU-08).

**Prueba independiente**: iniciar una orden con 3 puntos de checklist, marcarlos todos,
indicar 90 minutos y cerrarla.

**Criterios de aceptación**:

- **HU-05-CA1**: **Dado** una orden pendiente asignada al técnico, **cuando** la inicia,
  **entonces** pasa a «en curso» y queda registrada la fecha y hora de inicio.
- **HU-05-CA2**: **Dado** una orden en curso con todos sus puntos de checklist marcados y un
  tiempo empleado de 90 minutos, **cuando** el técnico la cierra, **entonces** la orden pasa a
  «completada» con fecha y hora de fin, el tiempo empleado y el resultado de cada punto.
- **HU-05-CA3**: **Dado** una orden en curso con algún punto crítico sin marcar como «hecho»,
  **cuando** el técnico intenta cerrarla, **entonces** el sistema lo impide e indica qué
  puntos críticos faltan.
- **HU-05-CA4**: **Dado** un punto no crítico, **cuando** el técnico lo marca como «no aplica»
  sin escribir una observación, **entonces** el sistema no acepta la marca hasta que la
  escriba.
- **HU-05-CA5**: **Dado** una orden en curso, **cuando** el técnico intenta cerrarla con un
  tiempo empleado vacío, 0 o negativo, **entonces** el sistema lo impide e indica el error.

---

### Escenario 2 - Registrar los repuestos utilizados (Prioridad: P1)

Durante la ejecución el técnico añade los repuestos que ha usado, eligiéndolos entre los
vinculados al activo (HU-01) e indicando la cantidad.

**Por qué esta prioridad**: la narrativa lo exige y es parte del registro de la intervención.

**Prueba independiente**: añadir 2 unidades de un repuesto vinculado y comprobar que figura en
la orden cerrada.

**Criterios de aceptación**:

- **HU-05-CA6**: **Dado** una orden en curso sobre un activo con repuestos vinculados,
  **cuando** el técnico añade 2 unidades de uno de ellos, **entonces** el consumo queda
  registrado en la orden con repuesto, cantidad y unidad.
- **HU-05-CA7**: **Dado** una orden en curso, **cuando** el técnico intenta registrar una
  cantidad 0, negativa o no numérica, **entonces** el sistema rechaza el consumo.
- **HU-05-CA8**: **Dado** una orden en curso, **cuando** el técnico busca un repuesto no
  vinculado al activo, **entonces** el sistema no lo ofrece; el técnico puede indicarlo en
  observaciones.
- **HU-05-CA9**: **Dado** una orden en curso con consumos registrados, **cuando** el técnico
  elimina uno antes de cerrar, **entonces** deja de figurar en la orden.

---

### Escenario 3 - Efectos del cierre en el resto del sistema (Prioridad: P2)

**Criterios de aceptación**:

- **HU-05-CA10**: **Dado** una orden preventiva en curso, **cuando** el técnico la cierra,
  **entonces** el plan de origen actualiza su última ejecución y su próxima intervención
  prevista (y, si es por horas, el técnico puede registrar en ese momento la lectura del
  contador).
- **HU-05-CA11**: **Dado** una orden correctiva en curso originada por una avería, **cuando**
  el técnico la cierra, **entonces** la avería queda «resuelta» con la fecha y hora de fin de
  la reparación y el activo vuelve a estado «operativo».

---

### Escenario 4 - Estados y permisos (Prioridad: P1)

**Criterios de aceptación**:

- **HU-05-CA12**: **Dado** una orden asignada a otro técnico, **cuando** un técnico intenta
  iniciarla o registrar su ejecución, **entonces** el sistema deniega la operación.
- **HU-05-CA13**: **Dado** una orden completada o cancelada, **cuando** el técnico intenta
  iniciarla, modificar su checklist, sus consumos o volver a cerrarla, **entonces** el sistema
  lo impide e indica que está cerrada.
- **HU-05-CA14**: **Dado** una orden pendiente (no iniciada), **cuando** el técnico intenta
  cerrarla directamente, **entonces** el sistema le pide iniciarla antes.

---

### Casos límite

- Orden pendiente de un activo dado de baja: no se puede iniciar; el sistema indica que el
  activo está dado de baja y no crea el registro de ejecución (409, B4 de spec-003; primer
  converge, T033; prueba `hu05_ca13_activoDeBajaNoSeInicia`).
- Orden sin checklist (tipo de activo sin puntos): se puede cerrar indicando solo tiempo y
  observaciones.
- El técnico abandona la pantalla con la orden en curso: lo registrado (marcas y consumos) se
  conserva y puede continuar después.
- Tiempo empleado muy superior a la duración estimada (más del triple): se permite pero se pide
  confirmación.
- El planificador no puede reasignar una orden en curso (ver HU-03).

## Requisitos *(obligatorio)*

### Requisitos funcionales

- **FR-001**: El sistema DEBE permitir al técnico asignado iniciar una orden pendiente,
  registrando la fecha y hora de inicio.
- **FR-002**: El sistema DEBE permitir marcar cada punto del checklist como «hecho» o «no
  aplica», exigiendo observación en «no aplica» y no permitiendo «no aplica» en puntos críticos.
- **FR-003**: El sistema DEBE permitir registrar consumos de repuestos vinculados al activo con
  cantidad positiva, y eliminarlos mientras la orden esté en curso.
- **FR-004**: El sistema DEBE exigir para el cierre: orden en curso, todos los puntos críticos
  hechos, todos los puntos marcados y tiempo empleado positivo (en minutos).
- **FR-005**: Al cerrar, el sistema DEBE guardar la fecha y hora de fin, el tiempo empleado, las
  observaciones, el resultado del checklist y los consumos, y pasar la orden a «completada».
- **FR-006**: Al cerrar una preventiva, el sistema DEBE actualizar la última ejecución del plan.
- **FR-007**: Al cerrar una correctiva, el sistema DEBE marcar la avería como resuelta con la
  fecha y hora de fin y devolver el activo a «operativo».
- **FR-008**: El sistema DEBE impedir cualquier modificación de órdenes cerradas y restringir
  estas operaciones al técnico asignado.

### Entidades clave

- **RegistroEjecucion**: orden, técnico, inicio, fin, tiempo empleado (minutos), observaciones,
  resultado por punto de checklist (hecho / no aplica + observación).
- **ConsumoRepuesto**: registro de ejecución, repuesto, cantidad.
- **OrdenTrabajo, ChecklistItem, Repuesto, PlanPreventivo, Averia**: se leen o actualizan según
  lo indicado.

## Criterios de éxito *(obligatorio)*

### Resultados medibles

- **SC-001**: Un técnico registra y cierra una orden con 5 puntos de checklist y 2 repuestos en
  menos de 3 minutos.
- **SC-002**: El 100 % de las órdenes completadas tiene todos sus puntos críticos hechos y un
  tiempo empleado registrado.
- **SC-003**: Ninguna orden cerrada puede modificarse posteriormente.

## Supuestos

- El tiempo empleado lo introduce el técnico (minutos de trabajo efectivo); no tiene por qué
  coincidir con fin − inicio.
- No se descuenta stock de repuestos (no se gestiona inventario).
- Una orden la ejecuta un único técnico.
- Depende de HU-03/HU-06 (órdenes), HU-02 (checklist) y HU-01 (repuestos vinculados).

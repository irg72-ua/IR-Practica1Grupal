# Especificación: Jerarquía de activos y catálogo de repuestos

**Identificador**: spec-001 · **Historia**: HU-01 · **Responsable**: Izan Ruzafa

**Rama**: `spec-001`

**Creada**: 2026-10-22

**Estado**: Implementado

**Entrada**: narrativa SI-12 (párrafo final, «datos maestros de la planta») e historia HU-01 de
`docs/historias.md`.

## Historia de usuario

Como administrador de datos maestros, quiero gestionar la jerarquía de activos (planta, línea y
equipo, con su tipo y ubicación) y el catálogo de repuestos de cada activo, para disponer de una
base de activos fiable sobre la que planificar el mantenimiento.

## Clarifications

### Session 2026-10-29

- Q: ¿Qué debe pasar si el administrador retira un activo que todavía tiene órdenes de trabajo
  pendientes o en curso? → A: Se permite: el activo pasa a «de baja», sus órdenes abiertas
  siguen su curso hasta cerrarse y la respuesta incluye un aviso no bloqueante (`avisos`) con
  cuántas órdenes abiertas quedan.
- Q: ¿Se puede modificar o volver a poner en servicio un activo que ya está dado de baja? →
  A: El administrador puede reactivarlo (DE_BAJA → OPERATIVO). Mientras está de baja no se
  puede modificar ni cambiar su vínculo con repuestos. Requiere añadir una transición y un
  endpoint a la base común (principio VIII).
- Q: Si el administrador cambia el tipo de un activo que ya tiene planes preventivos activos,
  ¿qué debe hacer el sistema? → A: Se permite; las órdenes ya generadas conservan su
  checklist, las futuras usan el del tipo nuevo y la respuesta avisa, sin bloquear, de cuántos
  planes activos tiene el activo.
- Q: ¿Se puede eliminar un repuesto del catálogo y, si se puede, en qué condiciones? → A: Se
  puede eliminar si no tiene consumos registrados (si los tiene, se rechaza indicándolo); si
  solo tiene vínculos con activos, se eliminan con él y se avisa de a cuántos activos afectaba.
- Q: Al comprobar si un nombre de planta, línea o tipo de activo está repetido, ¿hay que
  ignorar mayúsculas y espacios al principio y al final, igual que con los códigos? → A: Sí, se
  comparan sin distinguir mayúsculas y sin espacios al inicio o final, pero se guardan tal como
  se escriben (solo se quitan los espacios del principio y del final).

## Escenarios de usuario y pruebas *(obligatorio)*

### Escenario 1 - Mantener la jerarquía planta › línea › activo (Prioridad: P1)

El administrador da de alta plantas, dentro de cada planta sus líneas de producción y dentro de
cada línea sus activos (equipos). Cada activo tiene un código único, un nombre, un tipo de activo
y una ubicación exacta dentro de la línea. La jerarquía se consulta como un árbol.

**Por qué esta prioridad**: el resto de historias (planes, órdenes, averías, indicadores) se
apoyan en los activos; sin ellos no hay sistema.

**Prueba independiente**: crear una planta, una línea y dos activos y comprobar que aparecen
correctamente anidados en el árbol con su tipo y ubicación.

**Criterios de aceptación**:

- **HU-01-CA1**: **Dado** un administrador autenticado, **cuando** crea una planta, una línea
  dentro de ella y un activo dentro de la línea con código, nombre, tipo y ubicación,
  **entonces** el activo aparece en el árbol bajo su planta y línea mostrando esos datos.
- **HU-01-CA2**: **Dado** un activo existente con código «PRN-01», **cuando** el administrador
  intenta crear otro activo con el mismo código, **entonces** el sistema rechaza el alta e
  indica que el código ya existe.
- **HU-01-CA3**: **Dado** el formulario de alta de activo, **cuando** el administrador deja
  vacío el código, el nombre, el tipo, la línea o la ubicación, **entonces** el sistema no
  guarda el activo e indica qué campos faltan.
- **HU-01-CA4**: **Dado** un activo existente, **cuando** el administrador modifica su nombre,
  tipo o ubicación, **entonces** los cambios se guardan y se muestran en el árbol y en la
  ficha del activo. Si cambia el tipo de un activo con planes preventivos activos, el cambio
  se guarda igualmente y el sistema avisa, sin bloquear, de cuántos planes activos tiene: las
  órdenes ya generadas conservan su checklist y las futuras usarán el del tipo nuevo.

---

### Escenario 2 - Baja de elementos sin dejar datos huérfanos (Prioridad: P1)

El administrador puede retirar plantas, líneas o activos, pero el sistema protege la integridad:
no se elimina nada que tenga elementos dependientes, y un activo con historial se da de baja
(deja de estar operativo) en lugar de borrarse.

**Por qué esta prioridad**: la narrativa exige que ninguna orden de trabajo quede huérfana de
la información que necesita.

**Prueba independiente**: intentar eliminar una línea con activos y dar de baja un activo con
órdenes registradas, comprobando los rechazos y el estado resultante.

**Criterios de aceptación**:

- **HU-01-CA5**: **Dado** una línea que contiene al menos un activo, **cuando** el
  administrador intenta eliminarla, **entonces** el sistema lo impide e indica que primero
  debe retirar o mover sus activos (igual para una planta con líneas).
- **HU-01-CA6**: **Dado** un activo con planes, órdenes de trabajo o averías registradas,
  **cuando** el administrador lo retira, **entonces** el activo queda en estado «de baja»,
  conserva todo su historial y deja de estar disponible para nuevos planes y averías. Si tiene
  órdenes pendientes o en curso, la baja se permite igualmente: esas órdenes siguen su curso
  hasta cerrarse y el sistema avisa, sin bloquear, de cuántas órdenes abiertas quedan.
- **HU-01-CA7**: **Dado** un activo sin ningún dato asociado, **cuando** el administrador lo
  elimina, **entonces** desaparece del árbol.
- **HU-01-CA15**: **Dado** un activo dado de baja, **cuando** el administrador intenta
  modificar sus datos o vincularle o desvincularle repuestos, **entonces** el sistema lo
  impide e indica que el activo está de baja.
- **HU-01-CA16**: **Dado** un activo dado de baja, **cuando** el administrador lo reactiva,
  **entonces** el activo vuelve a estado operativo, conserva todo su historial y vuelve a estar
  disponible para nuevos planes y averías.

---

### Escenario 3 - Tipos de activo (Prioridad: P2)

El administrador mantiene el catálogo de tipos de activo (por ejemplo «Prensa hidráulica»,
«Compresor»). El tipo se usa para clasificar activos y, en HU-02, para asociar el checklist.

**Por qué esta prioridad**: es necesario para clasificar activos, pero es un catálogo pequeño.

**Prueba independiente**: crear un tipo, asignarlo a un activo e intentar borrarlo.

**Criterios de aceptación**:

- **HU-01-CA8**: **Dado** un administrador autenticado, **cuando** crea un tipo de activo con
  un nombre no repetido, **entonces** el tipo queda disponible al dar de alta o editar activos.
- **HU-01-CA9**: **Dado** un tipo de activo asignado a algún activo, **cuando** el
  administrador intenta eliminarlo, **entonces** el sistema lo impide e indica cuántos activos
  lo usan.

---

### Escenario 4 - Catálogo de repuestos vinculado a cada activo (Prioridad: P2)

El administrador mantiene un catálogo de repuestos (código, nombre, unidad de medida) y vincula
a cada activo los repuestos que admite. Ese vínculo es el que se ofrece al técnico al registrar
consumos (HU-05).

**Por qué esta prioridad**: el consumo de repuestos depende de este catálogo, pero puede
completarse después de la jerarquía.

**Prueba independiente**: crear dos repuestos, vincular uno a un activo y consultar la ficha
del activo.

**Criterios de aceptación**:

- **HU-01-CA10**: **Dado** un repuesto del catálogo y un activo, **cuando** el administrador
  vincula el repuesto al activo, **entonces** el repuesto aparece en la lista de repuestos de
  la ficha del activo.
- **HU-01-CA11**: **Dado** un repuesto existente con código «RD-6204», **cuando** el
  administrador intenta crear otro repuesto con el mismo código, **entonces** el sistema
  rechaza el alta e indica que el código ya existe.
- **HU-01-CA12**: **Dado** un repuesto vinculado a un activo, **cuando** el administrador lo
  desvincula, **entonces** deja de ofrecerse para ese activo, pero los consumos ya registrados
  con él se conservan.
- **HU-01-CA17**: **Dado** un repuesto con consumos registrados en alguna orden, **cuando** el
  administrador intenta eliminarlo del catálogo, **entonces** el sistema lo impide e indica que
  el repuesto tiene consumos.
- **HU-01-CA18**: **Dado** un repuesto sin consumos vinculado a uno o más activos, **cuando**
  el administrador lo elimina, **entonces** el repuesto y sus vínculos desaparecen y el sistema
  avisa de a cuántos activos afectaba.

---

### Escenario 5 - Control de acceso (Prioridad: P1)

Solo el administrador de datos maestros modifica la jerarquía, los tipos y los repuestos; el
resto de roles solo puede consultarlos.

**Prueba independiente**: iniciar sesión como planificador e intentar crear un activo.

**Criterios de aceptación**:

- **HU-01-CA13**: **Dado** un usuario con rol técnico, planificador o responsable de
  fiabilidad, **cuando** intenta crear, modificar o eliminar una planta, línea, activo, tipo o
  repuesto, **entonces** el sistema deniega la operación y no se produce ningún cambio.
- **HU-01-CA14**: **Dado** un usuario autenticado de cualquier rol, **cuando** consulta el
  árbol de activos o la ficha de un activo, **entonces** puede ver la información en modo
  lectura.

---

### Casos límite

- Código de activo o repuesto con espacios o mayúsculas/minúsculas distintas: se comparan sin
  distinguir mayúsculas y sin espacios al inicio o final («prn-01 » equivale a «PRN-01»).
- Nombre de planta, línea o tipo de activo con espacios o mayúsculas/minúsculas distintas: se
  compara sin distinguir mayúsculas y sin espacios al inicio o final, así que «compresor »
  choca con un tipo «Compresor» ya existente; el nombre se guarda tal como se escribe, solo
  sin los espacios del principio y del final.
- Mover un activo a otra línea: está permitido y conserva su historial.
- Cambiar el tipo de un activo con planes activos: está permitido con aviso no bloqueante; no
  modifica el checklist de las órdenes ya generadas.
- Reactivar un activo que se dio de baja estando en avería: queda operativo aunque su avería
  siga abierta; esa avería se resuelve cuando se cierra su orden correctiva.
- Eliminar un tipo de activo sin activos pero con checklist definido (HU-02): el sistema lo
  impide e indica que el tipo tiene un checklist asociado.
- Retirar un activo sin planes, órdenes ni averías pero con lecturas de contador: las lecturas
  cuentan como historial, así que el activo se da de baja en lugar de borrarse.
- Árbol con muchas líneas y activos: debe poder plegarse y desplegarse por planta y línea.
- Vincular dos veces el mismo repuesto a un activo: el sistema no duplica el vínculo.

## Requisitos *(obligatorio)*

### Requisitos funcionales

- **FR-001**: El sistema DEBE permitir crear, consultar, modificar y eliminar plantas y líneas,
  donde cada línea pertenece exactamente a una planta.
- **FR-002**: El sistema DEBE permitir crear, consultar y modificar activos, cada uno
  perteneciente a una línea, con código único, nombre, tipo de activo y ubicación.
- **FR-003**: El sistema DEBE mostrar la jerarquía completa como árbol planta › línea › activo.
- **FR-004**: El sistema DEBE impedir eliminar plantas con líneas y líneas con activos.
- **FR-005**: El sistema DEBE dar de baja (no borrar) los activos con datos asociados,
  conservando su historial, y excluirlos de nuevas planificaciones y reportes de avería. La
  baja no bloquea ni cancela las órdenes abiertas del activo, que pueden ejecutarse y cerrarse
  con normalidad; el sistema informa de cuántas quedan abiertas. Un activo de baja es de solo
  lectura (no se modifica ni cambia su vínculo con repuestos) hasta que el administrador lo
  reactiva, momento en que vuelve a estado operativo conservando su historial.
- **FR-006**: El sistema DEBE permitir mantener un catálogo de tipos de activo con nombre único
  e impedir borrar tipos en uso.
- **FR-007**: El sistema DEBE permitir mantener un catálogo de repuestos con código único,
  nombre y unidad de medida, y eliminar los repuestos sin consumos registrados (sus vínculos
  con activos se eliminan con ellos, con aviso); un repuesto con consumos no se puede eliminar.
- **FR-008**: El sistema DEBE permitir vincular y desvincular repuestos a cada activo.
- **FR-009**: El sistema DEBE restringir las operaciones de modificación al rol administrador
  de datos maestros y permitir la consulta a todos los roles autenticados.
- **FR-010**: El sistema DEBE validar los campos obligatorios y mostrar mensajes de error
  comprensibles.

### Entidades clave

- **Planta**: instalación industrial; nombre único (comparado sin distinguir mayúsculas y sin
  espacios al inicio o final; se guarda tal como se escribe, sin esos espacios).
- **Linea**: línea de producción de una planta; nombre único dentro de su planta, comparado y
  guardado como el de la planta.
- **Activo**: equipo físico; código único, nombre, tipo, ubicación (descripción de la posición
  exacta dentro de la línea), estado (operativo, en avería, de baja) y horas de uso acumuladas
  (las actualiza HU-02). Transiciones propias de HU-01: alta → operativo; retirada con datos
  asociados → de baja; reactivación de baja → operativo.
- **TipoActivo**: clasificación de activos; nombre único, comparado y guardado como el de la
  planta.
  Agrupa el checklist definido en HU-02.
- **Repuesto**: pieza del catálogo; código único, nombre, unidad de medida. Relación muchos a
  muchos con Activo.

## Criterios de éxito *(obligatorio)*

### Resultados medibles

- **SC-001**: Un administrador da de alta un activo completo (con tipo, ubicación y un
  repuesto vinculado) en menos de 2 minutos.
- **SC-002**: El 100 % de los activos operativos tiene planta, línea, tipo y ubicación
  informados (ningún activo huérfano).
- **SC-003**: El árbol de una planta con 200 activos se muestra y se despliega sin esperas
  apreciables (menos de 2 segundos).
- **SC-004**: Ninguna operación de baja o borrado deja órdenes, planes o averías sin su activo.

## Supuestos

- Una única organización; puede haber varias plantas.
- La ubicación es un texto libre descriptivo (por ejemplo «Nave 2, puesto 14, lado norte»); no
  se usan coordenadas ni planos.
- No se gestiona stock ni compras de repuestos; el catálogo solo identifica piezas.
- Las horas de uso del activo son un dato de este activo, pero su registro se especifica en
  HU-02.
- La reactivación de activos de baja (HU-01-CA16) y la eliminación de repuestos
  (HU-01-CA17/CA18) se añadieron a la base común el 2026-10-29: transición DE_BAJA → OPERATIVO
  en `data-model.md` y `POST /api/activos/{id}/reactivacion` y `DELETE /api/repuestos/{id}` en
  `contracts/01-activos.md`. La eliminación usa `UsoRepuestoVerificador.tieneConsumos`, que
  implementa spec-005. Francisco aceptó estos cambios el 2026-10-29 (principio VIII), junto con
  la regla de que `ActivosService.cambiarEstado` no modifica un activo dado de baja (solo sale
  de la baja con la reactivación), que afecta a spec-005 y spec-006.
- Comparar los nombres de planta, línea y tipo de activo sin distinguir mayúsculas solo
  concreta la regla «único» de `data-model.md`, sin cambiarla: no altera la base común ni los
  datos de ejemplo del §4.2.
- Habrá datos de ejemplo cargados (al menos 1 planta, 2 líneas, 6 activos, 3 tipos y 8
  repuestos) para que el resto de historias puedan desarrollarse en paralelo.

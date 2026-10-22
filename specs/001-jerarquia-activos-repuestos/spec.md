# Especificación: Jerarquía de activos y catálogo de repuestos

**Identificador**: spec-001 · **Historia**: HU-01 · **Responsable**: Izan Ruzafa

**Rama prevista**: `spec-001` (no creada todavía)

**Creada**: 2026-10-22

**Estado**: Borrador

**Entrada**: narrativa SI-12 (párrafo final, «datos maestros de la planta») e historia HU-01 de
`docs/historias.md`.

## Historia de usuario

Como administrador de datos maestros, quiero gestionar la jerarquía de activos (planta, línea y
equipo, con su tipo y ubicación) y el catálogo de repuestos de cada activo, para disponer de una
base de activos fiable sobre la que planificar el mantenimiento.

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
  ficha del activo.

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
  conserva todo su historial y deja de estar disponible para nuevos planes y averías.
- **HU-01-CA7**: **Dado** un activo sin ningún dato asociado, **cuando** el administrador lo
  elimina, **entonces** desaparece del árbol.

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
- Mover un activo a otra línea: está permitido y conserva su historial.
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
  conservando su historial, y excluirlos de nuevas planificaciones y reportes de avería.
- **FR-006**: El sistema DEBE permitir mantener un catálogo de tipos de activo con nombre único
  e impedir borrar tipos en uso.
- **FR-007**: El sistema DEBE permitir mantener un catálogo de repuestos con código único,
  nombre y unidad de medida.
- **FR-008**: El sistema DEBE permitir vincular y desvincular repuestos a cada activo.
- **FR-009**: El sistema DEBE restringir las operaciones de modificación al rol administrador
  de datos maestros y permitir la consulta a todos los roles autenticados.
- **FR-010**: El sistema DEBE validar los campos obligatorios y mostrar mensajes de error
  comprensibles.

### Entidades clave

- **Planta**: instalación industrial; nombre único.
- **Linea**: línea de producción de una planta; nombre único dentro de su planta.
- **Activo**: equipo físico; código único, nombre, tipo, ubicación (descripción de la posición
  exacta dentro de la línea), estado (operativo, en avería, de baja) y horas de uso acumuladas
  (las actualiza HU-02).
- **TipoActivo**: clasificación de activos; nombre único. Agrupa el checklist definido en HU-02.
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
- Habrá datos de ejemplo cargados (al menos 1 planta, 2 líneas, 6 activos, 3 tipos y 8
  repuestos) para que el resto de historias puedan desarrollarse en paralelo.

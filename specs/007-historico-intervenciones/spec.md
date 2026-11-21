# Especificación: Histórico de intervenciones de un activo

**Identificador**: spec-007 · **Historia**: HU-07 · **Responsable**: Izan Ruzafa

**Rama**: `spec-007`

**Creada**: 2026-10-22

**Estado**: Implementado

**Entrada**: narrativa SI-12 (párrafo «Cuando algo se repite, conviene saberlo…») e historia
HU-07 de `docs/historias.md`.

## Historia de usuario

Como planificador, quiero consultar el histórico completo de intervenciones preventivas y
correctivas de un activo, para conocer su estado y tomar decisiones de mantenimiento.

## Clarifications

### Session 2026-11-12

> Respuestas elegidas por Claude con la opción recomendada, confirmadas por Izan el 2026-11-12
> (registro en `memoria/02-clarify-spec-007.md`).

- Q: ¿Sobre qué intervenciones se calcula el resumen del periodo y cómo se desempatan los
  repuestos más consumidos? → A: sobre las mismas intervenciones que muestra la lista filtrada
  (tipo y rango), contando solo las COMPLETADAS (las canceladas no son trabajo realizado); las
  averías por gravedad son las de origen de las correctivas completadas del periodo; los 3
  repuestos se ordenan por cantidad total consumida descendente y, a igualdad, por código.
- Q: ¿Qué filtros y valores de entrada se aceptan y qué ocurre en los límites? → A: tipo
  PREVENTIVA o CORRECTIVA (vacío = ambos); rango opcional y abierto (se puede dar solo «desde»,
  solo «hasta» o ninguno); «desde» = «hasta» es un rango válido de un día; fechas futuras
  permitidas (simplemente no hay resultados); la fecha que se compara es la de la intervención
  (fin del registro o cancelación) y ambos días se incluyen; «desde» > «hasta», un tipo
  desconocido, una fecha mal escrita o un tamaño de página fuera de 1–100 → 400 con el motivo;
  por defecto, página de 20.
- Q: ¿Cómo se localiza y se muestra el histórico de un activo dado de baja? → A: el buscador
  del histórico incluye siempre los activos de baja, marcados «De baja» con su fecha de baja; su
  histórico, detalle y resumen son idénticos a los de un activo operativo; las órdenes
  pendientes que conserva un activo de baja no aparecen (no son intervenciones realizadas); un
  activo que no existe (o que se borró al retirarlo sin datos) da 404.
- Q: ¿Desde dónde se accede al histórico y qué ven los roles sin permiso? → A: desde la opción
  de menú «Histórico» (planificador y responsable de fiabilidad), con un buscador de activos, y
  desde un enlace «Ver histórico» en la ficha del activo (spec-001) visible solo para esos dos
  roles; técnico y administrador no ven ni la opción ni el enlace, y el backend responde 403 en
  los tres endpoints del histórico (lista, resumen y detalle).
- Q: ¿Qué se muestra de una intervención cancelada, también si es una correctiva? → A: la fecha
  de cancelación, el técnico asignado si lo tenía («Sin técnico» si no), el tiempo empleado
  vacío y el motivo; su detalle muestra la cabecera, el motivo y, si es correctiva, la avería
  de origen, sin checklist ni consumos. La avería de una correctiva cancelada sigue ABIERTA, así
  que aparece además en «averías abiertas». El detalle de una orden pendiente o en curso → 409.

## Escenarios de usuario y pruebas *(obligatorio)*

### Escenario 1 - Ver el histórico cronológico de un activo (Prioridad: P1)

El planificador busca un activo (por código o nombre, o desde su ficha en el árbol) y ve todas sus
intervenciones cerradas, de la más reciente a la más antigua. Cada intervención muestra tipo
(preventiva o correctiva), fecha de ejecución, técnico, tiempo empleado, plan de origen o avería
de origen, y si se completó o se canceló.

**Por qué esta prioridad**: es el núcleo de la historia.

**Prueba independiente**: con un activo que tiene 2 preventivas y 1 correctiva cerradas,
comprobar que aparecen las 3 en orden cronológico inverso.

**Criterios de aceptación**:

- **HU-07-CA1**: **Dado** un activo con dos órdenes preventivas y una correctiva completadas,
  **cuando** el planificador consulta su histórico, **entonces** ve las tres intervenciones
  ordenadas de la más reciente a la más antigua, con tipo, fecha, técnico y tiempo empleado.
- **HU-07-CA2**: **Dado** un activo con una orden cancelada, **cuando** el planificador
  consulta su histórico, **entonces** la orden aparece marcada como «cancelada» con su motivo,
  en la posición de su fecha de cancelación, con el técnico asignado (o «Sin técnico») y sin
  tiempo empleado.
- **HU-07-CA20**: **Dado** una correctiva cancelada cuya avería sigue abierta, **cuando** el
  planificador consulta el histórico del activo, **entonces** ve la intervención cancelada en la
  lista y la avería en el apartado «averías abiertas».
- **HU-07-CA3**: **Dado** un activo con órdenes pendientes o en curso, **cuando** el
  planificador consulta su histórico, **entonces** esas órdenes no figuran como intervenciones
  realizadas.
- **HU-07-CA4**: **Dado** un activo sin ninguna intervención, **cuando** el planificador
  consulta su histórico, **entonces** ve un mensaje claro de que no hay intervenciones.
- **HU-07-CA5**: **Dado** un activo dado de baja, **cuando** el planificador consulta su
  histórico, **entonces** lo ve completo igual que el de un activo operativo (lista, detalle y
  resumen), con la marca «De baja» y su fecha de baja en la cabecera.
- **HU-07-CA17**: **Dado** un activo dado de baja, **cuando** el planificador lo busca por
  código o nombre en el histórico, **entonces** aparece en los resultados marcado «De baja».
- **HU-07-CA18**: **Dado** un identificador de activo que no existe, **cuando** se pide su
  histórico, su resumen o el detalle de una orden inexistente, **entonces** el sistema responde
  que no existe (404).

---

### Escenario 2 - Ver el detalle de una intervención (Prioridad: P1)

**Criterios de aceptación**:

- **HU-07-CA6**: **Dado** una intervención completada del histórico, **cuando** el
  planificador abre su detalle, **entonces** ve el resultado de cada punto del checklist, los
  repuestos consumidos con su cantidad, las observaciones y las horas de inicio y fin.
- **HU-07-CA7**: **Dado** una intervención correctiva, **cuando** el planificador abre su
  detalle, **entonces** ve además la avería de origen con su gravedad, descripción, fecha de
  detección y fecha de resolución.
- **HU-07-CA21**: **Dado** una intervención cancelada, **cuando** el planificador abre su
  detalle, **entonces** ve la cabecera, la fecha y el motivo de la cancelación (y la avería de
  origen si es correctiva), sin checklist ni consumos; **y dado** una orden pendiente o en
  curso, **cuando** se pide su detalle de intervención, **entonces** el sistema lo rechaza
  porque no está cerrada (409).

---

### Escenario 3 - Filtrar y detectar patrones (Prioridad: P2)

Para detectar problemas recurrentes, el planificador filtra el histórico por tipo de
intervención y rango de fechas y ve un resumen con el número de preventivas, de correctivas,
las averías por gravedad y los repuestos más consumidos en el periodo.

**Prueba independiente**: filtrar el último trimestre solo correctivas y comprobar el resumen.

**Criterios de aceptación**:

- **HU-07-CA8**: **Dado** un histórico con preventivas y correctivas, **cuando** el planificador
  filtra por «correctivas», **entonces** solo ve las correctivas.
- **HU-07-CA9**: **Dado** un histórico de un año, **cuando** el planificador filtra un rango de
  fechas, **entonces** solo ve las intervenciones ejecutadas dentro de ese rango, ambos días
  incluidos.
- **HU-07-CA10**: **Dado** un rango de fechas con la fecha de inicio posterior a la de fin,
  **cuando** el planificador aplica el filtro, **entonces** el sistema indica que el rango no es
  válido (400) y no muestra resultados.
- **HU-07-CA15**: **Dado** un histórico con intervenciones antes y después de una fecha F,
  **cuando** el planificador filtra solo «desde F» (sin fecha de fin), **entonces** ve las
  intervenciones de F en adelante; y con «desde» = «hasta» = F ve solo las de ese día.
- **HU-07-CA16**: **Dado** una petición del histórico con un tipo desconocido, una fecha mal
  escrita o un tamaño de página de 0 o de 101, **cuando** se envía, **entonces** el sistema la
  rechaza (400) indicando el campo erróneo.
- **HU-07-CA11**: **Dado** el histórico filtrado, **cuando** el planificador consulta el
  resumen, **entonces** ve el número de preventivas y de correctivas completadas, las averías
  de origen de esas correctivas por gravedad y los 3 repuestos más consumidos en esas
  intervenciones, con la cantidad total de cada uno.
- **HU-07-CA14**: **Dado** un periodo con una orden cancelada y dos repuestos con la misma
  cantidad total consumida, **cuando** el planificador consulta el resumen, **entonces** la
  cancelada no cuenta, los repuestos empatados se ordenan por código y, si el filtro es solo
  «preventivas», las averías por gravedad son todas 0.

---

### Escenario 4 - Permisos (Prioridad: P1)

**Criterios de aceptación**:

- **HU-07-CA12**: **Dado** un usuario con rol planificador o responsable de fiabilidad,
  **cuando** consulta el histórico de un activo, **entonces** puede verlo en modo lectura.
- **HU-07-CA13**: **Dado** un usuario con rol técnico o administrador de datos maestros,
  **cuando** intenta consultar el histórico, su resumen o el detalle de una intervención,
  **entonces** el sistema deniega el acceso (403).
- **HU-07-CA19**: **Dado** la ficha de un activo, **cuando** la abre un planificador o un
  responsable de fiabilidad, **entonces** ve el enlace «Ver histórico», que abre el histórico de
  ese activo; un técnico o un administrador no ven ni el enlace ni la opción «Histórico» del
  menú.

---

### Casos límite

- Activo con cientos de intervenciones: el histórico se pagina (20 por página por defecto,
  máximo 100) manteniendo el orden; a igual fecha, primero la orden más reciente (id mayor).
- Rango sin resultados (por ejemplo, fechas futuras): lista vacía con el mensaje de que no hay
  intervenciones en ese periodo y resumen a cero.
- Orden pendiente o en curso de un activo de baja: no figura en el histórico (CA3, CA5).
- Intervención cuyo técnico ya no existe: se muestra el nombre que tenía al ejecutarla.
- Repuesto desvinculado del activo después de usarse: sigue apareciendo en el detalle.
- Un activo movido de línea muestra todo su histórico, también el anterior al traslado.

## Requisitos *(obligatorio)*

### Requisitos funcionales

- **FR-001**: El sistema DEBE permitir localizar un activo por código o nombre (incluidos los
  de baja) desde la opción «Histórico» o desde el enlace «Ver histórico» de la ficha del activo,
  y mostrar su histórico de intervenciones cerradas (completadas y canceladas).
- **FR-002**: El histórico DEBE ordenarse por fecha de la intervención (fin del registro de
  ejecución o fecha de cancelación) descendente y mostrar tipo, fecha, técnico (el nombre
  copiado al ejecutar; en las canceladas, el asignado o «Sin técnico»), tiempo empleado, estado
  y origen (plan o avería). Encima muestra las averías abiertas del activo.
- **FR-003**: El sistema DEBE mostrar el detalle de cada intervención: checklist, consumos,
  observaciones, inicio y fin y, si es correctiva, la avería de origen.
- **FR-004**: El sistema DEBE permitir filtrar por tipo de intervención y por un rango de
  fechas opcional y abierto (ambos días incluidos) y rechazar con 400 un rango invertido, un
  tipo desconocido, una fecha mal escrita o un tamaño de página fuera de 1–100.
- **FR-005**: El sistema DEBE mostrar un resumen de las intervenciones completadas del periodo
  filtrado: número de preventivas y de correctivas, averías de origen de esas correctivas por
  gravedad y los 3 repuestos más consumidos (cantidad total descendente; empate por código).
- **FR-006**: El histórico DEBE ser de solo lectura y accesible solo para planificadores y
  responsables de fiabilidad (403 para los demás roles en lista, resumen y detalle).
- **FR-007**: Un activo dado de baja DEBE mostrar su histórico completo igual que uno
  operativo; las órdenes que aún no se han cerrado nunca figuran como intervenciones.

### Entidades clave

- Solo lectura sobre **OrdenTrabajo**, **RegistroEjecucion**, **ConsumoRepuesto**, **Averia**,
  **Activo** y **Repuesto**; no introduce entidades nuevas.

## Criterios de éxito *(obligatorio)*

### Resultados medibles

- **SC-001**: El planificador localiza un activo y abre su histórico en menos de 20 segundos.
- **SC-002**: El 100 % de las órdenes cerradas de un activo aparece en su histórico.
- **SC-003**: El histórico de un activo con 500 intervenciones se muestra sin esperas
  apreciables (menos de 2 segundos por página).

## Supuestos

- Las averías sin orden cerrada aún (abiertas) se muestran en un apartado aparte «averías
  abiertas» encima del histórico, para dar contexto del estado actual.
- No se exporta el histórico a ficheros en esta versión.
- Depende de los datos que generan HU-03, HU-05 y HU-06; para desarrollar en paralelo se usan
  los datos de ejemplo de la base común.

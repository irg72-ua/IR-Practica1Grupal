# Especificación: Histórico de intervenciones de un activo

**Identificador**: spec-007 · **Historia**: HU-07 · **Responsable**: Izan Ruzafa

**Rama prevista**: `spec-007` (no creada todavía)

**Creada**: 2026-10-22

**Estado**: Borrador

**Entrada**: narrativa SI-12 (párrafo «Cuando algo se repite, conviene saberlo…») e historia
HU-07 de `docs/historias.md`.

## Historia de usuario

Como planificador, quiero consultar el histórico completo de intervenciones preventivas y
correctivas de un activo, para conocer su estado y tomar decisiones de mantenimiento.

## Escenarios de usuario y pruebas *(obligatorio)*

### Escenario 1 - Ver el histórico cronológico de un activo (Prioridad: P1)

El planificador busca un activo (por código o nombre, o desde el árbol) y ve todas sus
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
  consulta su histórico, **entonces** la orden aparece marcada como «cancelada» con su motivo.
- **HU-07-CA3**: **Dado** un activo con órdenes pendientes o en curso, **cuando** el
  planificador consulta su histórico, **entonces** esas órdenes no figuran como intervenciones
  realizadas.
- **HU-07-CA4**: **Dado** un activo sin ninguna intervención, **cuando** el planificador
  consulta su histórico, **entonces** ve un mensaje claro de que no hay intervenciones.
- **HU-07-CA5**: **Dado** un activo dado de baja, **cuando** el planificador consulta su
  histórico, **entonces** lo ve completo igual que el de un activo operativo.

---

### Escenario 2 - Ver el detalle de una intervención (Prioridad: P1)

**Criterios de aceptación**:

- **HU-07-CA6**: **Dado** una intervención completada del histórico, **cuando** el
  planificador abre su detalle, **entonces** ve el resultado de cada punto del checklist, los
  repuestos consumidos con su cantidad, las observaciones y las horas de inicio y fin.
- **HU-07-CA7**: **Dado** una intervención correctiva, **cuando** el planificador abre su
  detalle, **entonces** ve además la avería de origen con su gravedad, descripción, fecha de
  detección y fecha de resolución.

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
  válido.
- **HU-07-CA11**: **Dado** el histórico filtrado, **cuando** el planificador consulta el
  resumen, **entonces** ve el número de preventivas, de correctivas, de averías por gravedad y
  los 3 repuestos más consumidos en el periodo.

---

### Escenario 4 - Permisos (Prioridad: P1)

**Criterios de aceptación**:

- **HU-07-CA12**: **Dado** un usuario con rol planificador o responsable de fiabilidad,
  **cuando** consulta el histórico de un activo, **entonces** puede verlo en modo lectura.
- **HU-07-CA13**: **Dado** un usuario con rol técnico o administrador de datos maestros,
  **cuando** intenta consultar el histórico, **entonces** el sistema deniega el acceso.

---

### Casos límite

- Activo con cientos de intervenciones: el histórico se pagina manteniendo el orden.
- Intervención cuyo técnico ya no existe: se muestra el nombre que tenía al ejecutarla.
- Repuesto desvinculado del activo después de usarse: sigue apareciendo en el detalle.
- Un activo movido de línea muestra todo su histórico, también el anterior al traslado.

## Requisitos *(obligatorio)*

### Requisitos funcionales

- **FR-001**: El sistema DEBE permitir localizar un activo por código, nombre o desde el árbol y
  mostrar su histórico de intervenciones cerradas (completadas y canceladas).
- **FR-002**: El histórico DEBE ordenarse por fecha de ejecución (o de cancelación)
  descendente y mostrar tipo, fecha, técnico, tiempo empleado, estado y origen (plan o avería).
- **FR-003**: El sistema DEBE mostrar el detalle de cada intervención: checklist, consumos,
  observaciones, inicio y fin y, si es correctiva, la avería de origen.
- **FR-004**: El sistema DEBE permitir filtrar por tipo de intervención y rango de fechas y
  validar el rango.
- **FR-005**: El sistema DEBE mostrar un resumen del periodo filtrado (número de preventivas,
  correctivas, averías por gravedad y 3 repuestos más consumidos).
- **FR-006**: El histórico DEBE ser de solo lectura y accesible para planificadores y
  responsables de fiabilidad.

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

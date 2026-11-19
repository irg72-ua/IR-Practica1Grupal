# Clarify de spec-007 (`/speckit-clarify`)

> **Nota**: respuestas elegidas por Claude con la opción recomendada, confirmadas por Izan el 2026-11-12.
> El usuario encargó el ciclo completo de spec-007 sin estar presente
> (2026-11-12).

**Fecha**: 2026-11-12 · **Ámbito**: `specs/007-historico-intervenciones/spec.md` ·
**Responsable**: Izan Ruzafa (con Claude Code, siguiendo el flujo de `.claude/skills/speckit-clarify`)

## Comando utilizado

```text
/speckit-clarify spec-007 (specs/007-historico-intervenciones). El usuario no está: elige la
opción recomendada en cada pregunta y justifícala. 5 preguntas con las 3 situaciones
(habitual, entrada inválida o límite, permisos o estado), incluida la de activos de baja.
```

Lanzado en la rama `spec-007`, al día con `main` (`3e6123c`, que incluye spec-001, spec-002 y
spec-003; `git merge main` en avance rápido desde `b749dea`, sin conflictos), con
`.specify/feature.json` apuntando a `specs/007-historico-intervenciones`.

## Procedimiento

Se recorrió la spec con la taxonomía del skill y se cruzó con:
- la constitución v1.2.0 (principios II, IV, VI y VIII);
- `data-model.md` (§OrdenTrabajo con `motivoCancelacion`/`fechaCancelacion`;
  §RegistroEjecucion con `tecnicoNombre`; §Averia: «si la orden se cancela, la avería sigue
  ABIERTA»; §Activo: un activo de baja «se sigue mostrando en histórico»);
- `contracts/07-historico.md`, `00-convenciones-api.md` (paginación, máximo 100) y
  `01-activos.md` (`ActivoResumen`, búsqueda con `incluirBaja`);
- `servicios-entre-modulos.md` (`OrdenesService.cerradasDeActivo`, `EjecucionService` y
  `AveriasService`, que en `main` siguen lanzando `UnsupportedOperationException`);
- `research.md` R3: `indicadores` es el módulo de consulta de solo lectura;
- los datos de ejemplo (PRN-01: 3 correctivas y 2 preventivas completadas y 1 preventiva
  cancelada; PRN-03 de baja con historial);
- `frontend/src/componentes/menu.js`, que ya tiene la opción «Histórico» para planificador y
  responsable de fiabilidad.

Se plantearon 5 preguntas, cada una con su recomendación razonada. Como el usuario no estaba,
**Claude eligió la opción recomendada (A) en las cinco**. Las respuestas están en la sección
`Clarifications` de la spec y se integraron en los CA, FR y casos límite.

Situaciones cubiertas (enunciado §5.1):
- **Habitual**: Q1 (qué cuenta el resumen) y Q5 (cómo se ve una intervención cancelada).
- **Entrada inválida o límite**: Q2 (filtros, rangos abiertos, paginación).
- **Permisos o estado**: Q3 (activos de baja, **obligatoria**) y Q4 (acceso por rol).

## Preguntas y decisiones

| # | Pregunta | Opciones | Decisión y justificación | Integrada en |
|---|----------|----------|----------|--------------|
| Q1 | ¿Sobre qué intervenciones se calcula el resumen del periodo y cómo se desempatan los repuestos más consumidos? | A) las mismas que la lista filtrada, solo COMPLETADAS; averías = las de origen de las correctivas completadas; top 3 por cantidad desc. y código · B) contar también las canceladas y todas las averías detectadas en el periodo (abiertas incluidas) · C) como A, pero sin desempate definido | **A**. El resumen describe lo que se ve en la lista, así que el planificador puede comprobarlo a mano. Una cancelada no es trabajo hecho, y las averías abiertas ya tienen su propio apartado. Con desempate, la prueba es determinista. | `Clarifications`, HU-07-CA11, CA14 (nuevo), FR-005 |
| Q2 | ¿Qué filtros y valores de entrada se aceptan y qué ocurre en los límites? | A) tipo opcional; rango opcional y abierto; `desde = hasta` válido; fechas futuras permitidas; se compara la fecha de la intervención con ambos días incluidos; 400 para rango invertido, tipo desconocido, fecha mal escrita o tamaño fuera de 1–100 · B) exigir siempre las dos fechas · C) recortar en silencio el tamaño de página a 100 | **A**. Es lo más cómodo: sin filtros se ve todo el histórico. Respeta la convención de paginación (máx. 100) y los 400 de `00-convenciones-api.md`. Recortar en silencio ocultaría errores del cliente. | `Clarifications`, HU-07-CA10, CA15 y CA16 (nuevos), Casos límite, FR-004 |
| Q3 | ¿Cómo se localiza y se muestra el histórico de un activo dado de baja? (**obligatoria**) | A) el buscador incluye siempre los de baja, marcados «De baja» con su fecha; histórico, detalle y resumen idénticos; sus órdenes pendientes no aparecen; activo inexistente → 404 · B) ocultarlos salvo con un interruptor «mostrar de baja» (como el árbol de spec-001) · C) mostrar solo los datos anteriores a la baja | **A**. Lo dice `data-model.md` («se sigue mostrando en histórico»). Además, el histórico de un equipo retirado es justo lo que se consulta al decidir si reemplazarlo. Las pendientes no son intervenciones realizadas (CA3). | `Clarifications`, HU-07-CA5, CA17 y CA18 (nuevos), Casos límite, FR-001, FR-007 (nuevo) |
| Q4 | ¿Desde dónde se accede al histórico y qué ven los roles sin permiso? | A) opción de menú «Histórico» con buscador y enlace «Ver histórico» en la ficha del activo, ambos solo para planificador y responsable de fiabilidad; los demás no los ven y reciben 403 en lista, resumen y detalle · B) solo desde el menú · C) enlace visible para todos y 403 al pulsarlo | **A**. La opción de menú ya existe en `menu.js`. El enlace de la ficha cubre «desde el árbol» (FR-001) sin tocar ficheros comunes, porque la ficha es de spec-001 (Izan). Ocultar lo no permitido es la norma del principio VI. | `Clarifications`, HU-07-CA13, CA19 (nuevo), FR-001, FR-006 |
| Q5 | ¿Qué se muestra de una intervención cancelada, también si es una correctiva? | A) fecha de cancelación, técnico asignado (o «Sin técnico»), sin tiempo, motivo; detalle con cabecera, motivo y avería de origen, sin checklist ni consumos; la avería de una correctiva cancelada sigue ABIERTA y sale también en «averías abiertas»; detalle de una orden no cerrada → 409 · B) ocultar las correctivas canceladas · C) mostrar el checklist vacío de la cancelada | **A**. Coincide con `data-model.md` (la avería sigue ABIERTA si su orden se cancela) y con el 409 del contrato. Una cancelada no tiene registro de ejecución, así que no hay checklist ni consumos que enseñar. | `Clarifications`, HU-07-CA2, CA20 y CA21 (nuevos), FR-002 |

## Cambios de base común (aplicados el 2026-11-12; aceptados por Francisco el 2026-11-19)

El principio VIII exige acordar con la pareja cualquier cambio en `specs/000-base-comun/`. Por
indicación del usuario, **no se aplica ninguno**: se dan por aceptados de forma provisional y se
aplicarán en la Fase final de `tasks.md` (acuerdo con Francisco, aplicar, registrar en
`memoria/cambios-base-comun-izan.md` y commit de base común **después** del de spec-007), igual
que en spec-003.

| # | Origen | Cambio necesario | Afecta a Francisco | Estado |
|---|---|---|---|---|
| B1 | Dependencias (encargo del usuario: no implementar partes de Francisco) | `servicios-entre-modulos.md` y `plan.md` común (D8, D9): spec-007 lee registros de ejecución, resultados del checklist, consumos y averías con **consultas propias de solo lectura** en `indicadores.historico` (sobre las entidades comunes, sin usar repositorios de otros módulos), en lugar de `EjecucionService.registroDeOrden`/`consumosDeActivo` y `AveriasService.abiertasDeActivo`/`deActivoEnPeriodo`. Los cuatro métodos dejan de tener a 007 como consumidor. Encaja con research R3 («`indicadores` es el módulo de consulta de solo lectura») y con R2, que ya preveía consultas de HU-07/HU-08 sobre el modelo común | **Sí**: 005 y 006 ya no tienen que implementarlos para 007; `deActivoEnPeriodo`/`abiertasDeActivo` quedan solo si los quiere 008 | Aplicado el 2026-11-12; aceptado por Francisco el 2026-11-19 |
| B2 | Q1 | `contracts/07-historico.md`, resumen: se calcula sobre las intervenciones **COMPLETADAS** del filtro; `averiasPorGravedad` = averías de origen de esas correctivas; `repuestosMasConsumidos` ordenado por `cantidadTotal` desc. y código | No | Aplicado el 2026-11-12; aceptado por Francisco el 2026-11-19 |
| B3 | Q2 | `contracts/07-historico.md`: `desde` y `hasta` opcionales e independientes (se compara la fecha de la intervención); 400 también para `tipo` desconocido, fecha mal formada y `tamano` fuera de 1–100 (`campos` con el parámetro) | No | Aplicado el 2026-11-12; aceptado por Francisco el 2026-11-19 |
| B4 | Q5 | `contracts/07-historico.md`: en una cancelada, `tecnicoNombre` = nombre actual del técnico asignado (o `null`) y `minutosEmpleados = null`; en su `IntervencionDetalle`, `inicio`, `fin` y `observaciones` = `null` y `puntos` y `consumos` vacíos (con `averia` si es correctiva) | No | Aplicado el 2026-11-12; aceptado por Francisco el 2026-11-19 |
| B5 | Q3 | `contracts/07-historico.md`: el `activo` de la respuesta de la lista es `ActivoResumen` + `fechaBaja`, `linea:{id,nombre}` y `planta:{id,nombre}` (cabecera con la marca «De baja» y su fecha) | No | Aplicado el 2026-11-12; aceptado por Francisco el 2026-11-19 |

**Aplicación (2026-11-12)**: por decisión de Izan, B1–B5 se aplicaron en la Fase 8 de
`tasks.md` (T035–T037) para integrar todo en `main`, con la **aceptación de Francisco pendiente de confirmar** (registro en
`memoria/cambios-base-comun-izan.md`). Francisco los aceptó el 2026-11-19 (T034 cerrada).

Q4 no genera cambios de base común: la opción de menú ya existe y el enlace va en la ficha
del activo (spec-001, de Izan).

## Hallazgos sin pregunta (ya resueltos por la base común o la spec)

- **Técnico que ya no existe o está inactivo**: se muestra `RegistroEjecucion.tecnicoNombre`,
  la copia que se hizo al iniciar (`data-model.md`). Los usuarios nunca se borran (research R4).
- **Repuesto desvinculado después de usarse**: el consumo apunta al repuesto, no al vínculo con
  el activo, así que sigue apareciendo (caso límite ya presente).
- **Activo movido de línea**: las órdenes apuntan al activo, no a la línea (caso límite ya
  presente).
- **Orden de cada intervención**: lo fija `contracts/07-historico.md` (`fechaIntervencion` =
  `fin` del registro o `fechaCancelacion`). En `main`, `OrdenesService.cerradasDeActivo`
  (spec-003, Izan) ordena y filtra por `fechaProgramada`; se corrige en el plan de spec-007 sin
  cambiar su firma.

## Revalidación de la checklist de requisitos

`checklists/requirements.md`: 16/16 → 16/16 ítems en verde; ninguno cambia de estado. Los CA
nuevos (CA14–CA21) siguen el formato Dado/Cuando/Entonces y se pueden comprobar. Se actualizó a
mano el texto del ítem de criterios de aceptación: «13 criterios» → «21 criterios».

## Diff de `spec.md` (antes → después)

Obtenido con `git diff -U1 specs/007-historico-intervenciones/spec.md` respecto a `HEAD` (`3e6123c`): 97 líneas añadidas y 19 eliminadas. Incluye el cambio de la línea «Rama» y la corrección I2 del analyze (`memoria/03-analyze-spec-007.md`).

```diff
diff --git a/specs/007-historico-intervenciones/spec.md b/specs/007-historico-intervenciones/spec.md
index 76d8f6f..6071a3e 100644
--- a/specs/007-historico-intervenciones/spec.md
+++ b/specs/007-historico-intervenciones/spec.md
@@ -4,3 +4,3 @@
 
-**Rama prevista**: `spec-007` (no creada todavía)
+**Rama**: `spec-007`
 
@@ -18,2 +18,37 @@ correctivas de un activo, para conocer su estado y tomar decisiones de mantenimi
 
+## Clarifications
+
+### Session 2026-11-12
+
+> Respuestas elegidas por Claude con la opción recomendada, confirmadas por Izan el 2026-11-12
+> (registro en `memoria/02-clarify-spec-007.md`).
+
+- Q: ¿Sobre qué intervenciones se calcula el resumen del periodo y cómo se desempatan los
+  repuestos más consumidos? → A: sobre las mismas intervenciones que muestra la lista filtrada
+  (tipo y rango), contando solo las COMPLETADAS (las canceladas no son trabajo realizado); las
+  averías por gravedad son las de origen de las correctivas completadas del periodo; los 3
+  repuestos se ordenan por cantidad total consumida descendente y, a igualdad, por código.
+- Q: ¿Qué filtros y valores de entrada se aceptan y qué ocurre en los límites? → A: tipo
+  PREVENTIVA o CORRECTIVA (vacío = ambos); rango opcional y abierto (se puede dar solo «desde»,
+  solo «hasta» o ninguno); «desde» = «hasta» es un rango válido de un día; fechas futuras
+  permitidas (simplemente no hay resultados); la fecha que se compara es la de la intervención
+  (fin del registro o cancelación) y ambos días se incluyen; «desde» > «hasta», un tipo
+  desconocido, una fecha mal escrita o un tamaño de página fuera de 1–100 → 400 con el motivo;
+  por defecto, página de 20.
+- Q: ¿Cómo se localiza y se muestra el histórico de un activo dado de baja? → A: el buscador
+  del histórico incluye siempre los activos de baja, marcados «De baja» con su fecha de baja; su
+  histórico, detalle y resumen son idénticos a los de un activo operativo; las órdenes
+  pendientes que conserva un activo de baja no aparecen (no son intervenciones realizadas); un
+  activo que no existe (o que se borró al retirarlo sin datos) da 404.
+- Q: ¿Desde dónde se accede al histórico y qué ven los roles sin permiso? → A: desde la opción
+  de menú «Histórico» (planificador y responsable de fiabilidad), con un buscador de activos, y
+  desde un enlace «Ver histórico» en la ficha del activo (spec-001) visible solo para esos dos
+  roles; técnico y administrador no ven ni la opción ni el enlace, y el backend responde 403 en
+  los tres endpoints del histórico (lista, resumen y detalle).
+- Q: ¿Qué se muestra de una intervención cancelada, también si es una correctiva? → A: la fecha
+  de cancelación, el técnico asignado si lo tenía («Sin técnico» si no), el tiempo empleado
+  vacío y el motivo; su detalle muestra la cabecera, el motivo y, si es correctiva, la avería
+  de origen, sin checklist ni consumos. La avería de una correctiva cancelada sigue ABIERTA, así
+  que aparece además en «averías abiertas». El detalle de una orden pendiente o en curso → 409.
+
 ## Escenarios de usuario y pruebas *(obligatorio)*
@@ -22,3 +57,3 @@ correctivas de un activo, para conocer su estado y tomar decisiones de mantenimi
 
-El planificador busca un activo (por código o nombre, o desde el árbol) y ve todas sus
+El planificador busca un activo (por código o nombre, o desde su ficha en el árbol) y ve todas sus
 intervenciones cerradas, de la más reciente a la más antigua. Cada intervención muestra tipo
@@ -38,3 +73,8 @@ comprobar que aparecen las 3 en orden cronológico inverso.
 - **HU-07-CA2**: **Dado** un activo con una orden cancelada, **cuando** el planificador
-  consulta su histórico, **entonces** la orden aparece marcada como «cancelada» con su motivo.
+  consulta su histórico, **entonces** la orden aparece marcada como «cancelada» con su motivo,
+  en la posición de su fecha de cancelación, con el técnico asignado (o «Sin técnico») y sin
+  tiempo empleado.
+- **HU-07-CA20**: **Dado** una correctiva cancelada cuya avería sigue abierta, **cuando** el
+  planificador consulta el histórico del activo, **entonces** ve la intervención cancelada en la
+  lista y la avería en el apartado «averías abiertas».
 - **HU-07-CA3**: **Dado** un activo con órdenes pendientes o en curso, **cuando** el
@@ -45,3 +85,9 @@ comprobar que aparecen las 3 en orden cronológico inverso.
 - **HU-07-CA5**: **Dado** un activo dado de baja, **cuando** el planificador consulta su
-  histórico, **entonces** lo ve completo igual que el de un activo operativo.
+  histórico, **entonces** lo ve completo igual que el de un activo operativo (lista, detalle y
+  resumen), con la marca «De baja» y su fecha de baja en la cabecera.
+- **HU-07-CA17**: **Dado** un activo dado de baja, **cuando** el planificador lo busca por
+  código o nombre en el histórico, **entonces** aparece en los resultados marcado «De baja».
+- **HU-07-CA18**: **Dado** un identificador de activo que no existe, **cuando** se pide su
+  histórico, su resumen o el detalle de una orden inexistente, **entonces** el sistema responde
+  que no existe (404).
 
@@ -59,2 +105,7 @@ comprobar que aparecen las 3 en orden cronológico inverso.
   detección y fecha de resolución.
+- **HU-07-CA21**: **Dado** una intervención cancelada, **cuando** el planificador abre su
+  detalle, **entonces** ve la cabecera, la fecha y el motivo de la cancelación (y la avería de
+  origen si es correctiva), sin checklist ni consumos; **y dado** una orden pendiente o en
+  curso, **cuando** se pide su detalle de intervención, **entonces** el sistema lo rechaza
+  porque no está cerrada (409).
 
@@ -79,6 +130,17 @@ las averías por gravedad y los repuestos más consumidos en el periodo.
   **cuando** el planificador aplica el filtro, **entonces** el sistema indica que el rango no es
-  válido.
+  válido (400) y no muestra resultados.
+- **HU-07-CA15**: **Dado** un histórico con intervenciones antes y después de una fecha F,
+  **cuando** el planificador filtra solo «desde F» (sin fecha de fin), **entonces** ve las
+  intervenciones de F en adelante; y con «desde» = «hasta» = F ve solo las de ese día.
+- **HU-07-CA16**: **Dado** una petición del histórico con un tipo desconocido, una fecha mal
+  escrita o un tamaño de página de 0 o de 101, **cuando** se envía, **entonces** el sistema la
+  rechaza (400) indicando el campo erróneo.
 - **HU-07-CA11**: **Dado** el histórico filtrado, **cuando** el planificador consulta el
-  resumen, **entonces** ve el número de preventivas, de correctivas, de averías por gravedad y
-  los 3 repuestos más consumidos en el periodo.
+  resumen, **entonces** ve el número de preventivas y de correctivas completadas, las averías
+  de origen de esas correctivas por gravedad y los 3 repuestos más consumidos en esas
+  intervenciones, con la cantidad total de cada uno.
+- **HU-07-CA14**: **Dado** un periodo con una orden cancelada y dos repuestos con la misma
+  cantidad total consumida, **cuando** el planificador consulta el resumen, **entonces** la
+  cancelada no cuenta, los repuestos empatados se ordenan por código y, si el filtro es solo
+  «preventivas», las averías por gravedad son todas 0.
 
@@ -93,3 +155,8 @@ las averías por gravedad y los repuestos más consumidos en el periodo.
 - **HU-07-CA13**: **Dado** un usuario con rol técnico o administrador de datos maestros,
-  **cuando** intenta consultar el histórico, **entonces** el sistema deniega el acceso.
+  **cuando** intenta consultar el histórico, su resumen o el detalle de una intervención,
+  **entonces** el sistema deniega el acceso (403).
+- **HU-07-CA19**: **Dado** la ficha de un activo, **cuando** la abre un planificador o un
+  responsable de fiabilidad, **entonces** ve el enlace «Ver histórico», que abre el histórico de
+  ese activo; un técnico o un administrador no ven ni el enlace ni la opción «Histórico» del
+  menú.
 
@@ -99,3 +166,7 @@ las averías por gravedad y los repuestos más consumidos en el periodo.
 
-- Activo con cientos de intervenciones: el histórico se pagina manteniendo el orden.
+- Activo con cientos de intervenciones: el histórico se pagina (20 por página por defecto,
+  máximo 100) manteniendo el orden; a igual fecha, primero la orden más reciente (id mayor).
+- Rango sin resultados (por ejemplo, fechas futuras): lista vacía con el mensaje de que no hay
+  intervenciones en ese periodo y resumen a cero.
+- Orden pendiente o en curso de un activo de baja: no figura en el histórico (CA3, CA5).
 - Intervención cuyo técnico ya no existe: se muestra el nombre que tenía al ejecutarla.
@@ -108,14 +179,21 @@ las averías por gravedad y los repuestos más consumidos en el periodo.
 
-- **FR-001**: El sistema DEBE permitir localizar un activo por código, nombre o desde el árbol y
-  mostrar su histórico de intervenciones cerradas (completadas y canceladas).
-- **FR-002**: El histórico DEBE ordenarse por fecha de ejecución (o de cancelación)
-  descendente y mostrar tipo, fecha, técnico, tiempo empleado, estado y origen (plan o avería).
+- **FR-001**: El sistema DEBE permitir localizar un activo por código o nombre (incluidos los
+  de baja) desde la opción «Histórico» o desde el enlace «Ver histórico» de la ficha del activo,
+  y mostrar su histórico de intervenciones cerradas (completadas y canceladas).
+- **FR-002**: El histórico DEBE ordenarse por fecha de la intervención (fin del registro de
+  ejecución o fecha de cancelación) descendente y mostrar tipo, fecha, técnico (el nombre
+  copiado al ejecutar; en las canceladas, el asignado o «Sin técnico»), tiempo empleado, estado
+  y origen (plan o avería). Encima muestra las averías abiertas del activo.
 - **FR-003**: El sistema DEBE mostrar el detalle de cada intervención: checklist, consumos,
   observaciones, inicio y fin y, si es correctiva, la avería de origen.
-- **FR-004**: El sistema DEBE permitir filtrar por tipo de intervención y rango de fechas y
-  validar el rango.
-- **FR-005**: El sistema DEBE mostrar un resumen del periodo filtrado (número de preventivas,
-  correctivas, averías por gravedad y 3 repuestos más consumidos).
-- **FR-006**: El histórico DEBE ser de solo lectura y accesible para planificadores y
-  responsables de fiabilidad.
+- **FR-004**: El sistema DEBE permitir filtrar por tipo de intervención y por un rango de
+  fechas opcional y abierto (ambos días incluidos) y rechazar con 400 un rango invertido, un
+  tipo desconocido, una fecha mal escrita o un tamaño de página fuera de 1–100.
+- **FR-005**: El sistema DEBE mostrar un resumen de las intervenciones completadas del periodo
+  filtrado: número de preventivas y de correctivas, averías de origen de esas correctivas por
+  gravedad y los 3 repuestos más consumidos (cantidad total descendente; empate por código).
+- **FR-006**: El histórico DEBE ser de solo lectura y accesible solo para planificadores y
+  responsables de fiabilidad (403 para los demás roles en lista, resumen y detalle).
+- **FR-007**: Un activo dado de baja DEBE mostrar su histórico completo igual que uno
+  operativo; las órdenes que aún no se han cerrado nunca figuran como intervenciones.
 
```

## Siguiente paso

`/speckit-plan`, `/speckit-tasks` y `/speckit-analyze` (`memoria/03-analyze-spec-007.md`), con
B1–B5 dados por aceptados de forma provisional.

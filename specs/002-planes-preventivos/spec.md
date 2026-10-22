# Especificación: Planes de mantenimiento preventivo

**Identificador**: spec-002 · **Historia**: HU-02 · **Responsable**: Izan Ruzafa

**Rama prevista**: `spec-002` (no creada todavía)

**Creada**: 2026-10-22

**Estado**: Borrador

**Entrada**: narrativa SI-12 (párrafos del planificador y de la lista de comprobación por tipo
de activo) e historia HU-02 de `docs/historias.md`.

## Historia de usuario

Como planificador, quiero definir un plan de mantenimiento preventivo por activo con periodicidad
por tiempo o por horas de uso y un checklist por tipo de activo, para anticiparme a los fallos
con intervenciones regulares.

## Escenarios de usuario y pruebas *(obligatorio)*

### Escenario 1 - Definir un plan por tiempo (Prioridad: P1)

El planificador elige un activo operativo y crea un plan con una descripción, una periodicidad
en días (por ejemplo cada 30 días), una fecha de inicio, una duración estimada de la
intervención y una prioridad. El sistema muestra la fecha de la próxima intervención prevista.

**Por qué esta prioridad**: es la forma más común de preventivo y la base de la generación de
órdenes (HU-03).

**Prueba independiente**: crear un plan cada 30 días con inicio mañana y comprobar que la
próxima intervención prevista es mañana; tras registrar una ejecución, pasa a ser esa fecha + 30
días.

**Criterios de aceptación**:

- **HU-02-CA1**: **Dado** un activo operativo, **cuando** el planificador crea un plan por
  tiempo con descripción, intervalo de 30 días, fecha de inicio, duración estimada y
  prioridad, **entonces** el plan queda activo y muestra como próxima intervención prevista la
  fecha de inicio.
- **HU-02-CA2**: **Dado** el formulario de plan, **cuando** el planificador indica un intervalo
  igual a 0, negativo o no numérico, o deja vacío un campo obligatorio, **entonces** el
  sistema no guarda el plan e indica el error.
- **HU-02-CA3**: **Dado** un activo en estado «de baja», **cuando** el planificador intenta
  crearle un plan, **entonces** el sistema lo impide e indica que el activo no está operativo.

---

### Escenario 2 - Definir un plan por horas de uso (Prioridad: P1)

El planificador crea un plan cuya periodicidad se expresa en horas de uso del activo (por
ejemplo cada 500 horas). Para ello el sistema lleva las horas de uso acumuladas del activo, que
se actualizan registrando lecturas del contador.

**Por qué esta prioridad**: la narrativa pide expresamente las dos modalidades.

**Prueba independiente**: crear un plan cada 500 h sobre un activo con 1.200 h y registrar una
lectura de 1.450 h, comprobando las horas restantes.

**Criterios de aceptación**:

- **HU-02-CA4**: **Dado** un activo con 1.200 horas de uso, **cuando** el planificador crea un
  plan cada 500 horas, **entonces** el plan toma 1.200 h como referencia y muestra la próxima
  intervención prevista a las 1.700 h.
- **HU-02-CA5**: **Dado** un activo con 1.200 horas de uso, **cuando** el planificador o un
  técnico registra una lectura de contador de 1.450 h, **entonces** las horas acumuladas del
  activo pasan a 1.450 h y el plan muestra que faltan 250 h para la próxima intervención.
- **HU-02-CA6**: **Dado** un activo con 1.450 horas de uso, **cuando** se registra una lectura
  inferior (por ejemplo 1.300 h), **entonces** el sistema la rechaza e indica que el contador
  no puede disminuir.

---

### Escenario 3 - Checklist por tipo de activo (Prioridad: P2)

El planificador define, para cada tipo de activo, la lista ordenada de comprobaciones que hay
que hacer en un preventivo (por ejemplo «Revisar nivel de aceite»), marcando cuáles son
críticas. Todos los planes de activos de ese tipo usan ese checklist y el técnico lo seguirá al
ejecutar la orden (HU-05).

**Por qué esta prioridad**: garantiza que ningún paso crítico quede sin hacer, pero un plan
puede existir antes de tener checklist.

**Prueba independiente**: añadir tres puntos al checklist de un tipo, reordenarlos y ver el
checklist desde el plan de un activo de ese tipo.

**Criterios de aceptación**:

- **HU-02-CA7**: **Dado** un tipo de activo, **cuando** el planificador añade puntos de
  checklist con su texto, su orden y la marca de crítico, **entonces** el checklist se muestra
  en ese orden en cualquier plan de un activo de ese tipo.
- **HU-02-CA8**: **Dado** un punto de checklist, **cuando** el planificador lo modifica o lo
  retira, **entonces** el cambio afecta solo a las órdenes que se generen a partir de ese
  momento; las órdenes ya generadas o ejecutadas conservan el checklist que tenían.

---

### Escenario 4 - Mantener los planes (Prioridad: P2)

El planificador consulta los planes por activo, los modifica y los desactiva cuando ya no
aplican, sin perder la información de lo ya ejecutado.

**Prueba independiente**: modificar el intervalo de un plan y desactivar otro.

**Criterios de aceptación**:

- **HU-02-CA9**: **Dado** un plan activo, **cuando** el planificador cambia su intervalo,
  **entonces** la próxima intervención prevista se recalcula con el nuevo intervalo.
- **HU-02-CA10**: **Dado** un plan activo, **cuando** el planificador lo desactiva,
  **entonces** el plan deja de generar órdenes nuevas y las órdenes ya generadas se mantienen.
- **HU-02-CA11**: **Dado** un activo, **cuando** el planificador consulta sus planes,
  **entonces** ve cada plan con su tipo de periodicidad, intervalo, estado y próxima
  intervención prevista.

---

### Escenario 5 - Control de acceso (Prioridad: P1)

**Criterios de aceptación**:

- **HU-02-CA12**: **Dado** un usuario con rol técnico, responsable de fiabilidad o
  administrador de datos maestros, **cuando** intenta crear, modificar o desactivar un plan o
  un checklist, **entonces** el sistema deniega la operación y no se produce ningún cambio.

---

### Casos límite

- Un activo puede tener varios planes a la vez (por ejemplo uno mensual y otro cada 2.000 h).
- Fecha de inicio en el pasado: se permite; la próxima intervención prevista es la fecha de
  inicio y HU-03 la tratará como vencida.
- Tipo de activo sin checklist: el plan se guarda y se avisa de que las órdenes no tendrán
  comprobaciones.
- Cambiar el tipo de activo de un activo (HU-01): los planes pasan a usar el checklist del
  nuevo tipo para las órdenes futuras.

## Requisitos *(obligatorio)*

### Requisitos funcionales

- **FR-001**: El sistema DEBE permitir crear planes preventivos asociados a un único activo
  operativo, con descripción, tipo de periodicidad (tiempo o horas de uso), intervalo positivo,
  duración estimada en horas, prioridad (alta, media o baja) y estado (activo o inactivo).
- **FR-002**: Para planes por tiempo, el sistema DEBE pedir una fecha de inicio y calcular la
  próxima intervención prevista como la fecha de inicio (si no se ha ejecutado ninguna) o la
  fecha de la última ejecución más el intervalo.
- **FR-003**: Para planes por horas, el sistema DEBE calcular la próxima intervención prevista
  como las horas de referencia (horas al crear el plan o en la última ejecución) más el
  intervalo, y mostrar las horas restantes.
- **FR-004**: El sistema DEBE permitir registrar lecturas del contador de horas de un activo,
  con fecha y valor, y rechazar lecturas inferiores a la última.
- **FR-005**: El sistema DEBE permitir definir, por tipo de activo, un checklist ordenado de
  puntos con texto y marca de crítico.
- **FR-006**: El sistema DEBE conservar en cada orden generada una copia del checklist vigente
  en el momento de generarla.
- **FR-007**: El sistema DEBE permitir modificar y desactivar planes sin borrar su historial.
- **FR-008**: El sistema DEBE restringir la gestión de planes y checklists al rol planificador;
  el registro de lecturas de contador lo pueden hacer planificador y técnico.

### Entidades clave

- **PlanPreventivo**: activo, descripción, tipo de periodicidad, intervalo (días u horas),
  fecha de inicio o horas de referencia, duración estimada, prioridad, estado, fecha/horas de la
  última ejecución.
- **ChecklistItem**: punto de comprobación de un tipo de activo; texto, orden, crítico sí/no,
  vigente sí/no.
- **Lectura de contador** (dato del Activo): fecha, valor en horas, usuario que la registra.
  Se modela dentro del modelo común acordado (ver `specs/000-base-comun/`).

## Criterios de éxito *(obligatorio)*

### Resultados medibles

- **SC-001**: Un planificador crea un plan completo en menos de 2 minutos.
- **SC-002**: El 100 % de los planes activos muestra una próxima intervención prevista
  correcta según su periodicidad.
- **SC-003**: Ninguna orden ya ejecutada cambia su checklist al modificarse el checklist del
  tipo de activo.

## Supuestos

- Las horas de uso se introducen a mano (lecturas de contador); no hay conexión con sensores.
- La periodicidad por tiempo se mide en días naturales.
- La prioridad del plan se hereda en las órdenes que genera (HU-03) y se usa para ordenarlas
  (HU-04).
- Depende de HU-01 (activos y tipos de activo).

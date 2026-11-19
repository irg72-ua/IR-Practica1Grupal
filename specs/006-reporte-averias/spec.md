# Especificación: Reporte de averías y aviso urgente

**Identificador**: spec-006 · **Historia**: HU-06 · **Responsable**: Francisco Torres

**Rama**: `spec-006` (creada el 2026-10-23 desde `main`)

**Creada**: 2026-10-22

**Estado**: Implementado (2026-11-12; en `main` con la PR #8). Converge del 2026-11-19: T032
hecha y T031 cerrada por aclaración de HU-06-CA7

**Entrada**: narrativa SI-12 (tercer párrafo, «a veces una máquina falla sin previo aviso…») e
historia HU-06 de `docs/historias.md`.

## Historia de usuario

Como técnico de mantenimiento, quiero reportar una avería imprevista con su gravedad, de forma
que si es crítica se avise urgentemente al planificador y se cree una orden correctiva, para
que las averías graves se atiendan cuanto antes.

## Clarifications

### Session 2026-10-23

- Q: ¿Cómo se entrega el aviso urgente a los planificadores (HU-06-CA6)? → A: Solo dentro de
  la aplicación (bandeja de avisos con contador no leídos y polling de 30 s en el frontend);
  no se envían correos ni SMS (constitución: sin notificaciones externas).
- Q: ¿Quién puede reportar una avería? → A: Técnicos y planificadores
  (`POST /api/averias`, roles TEC y PLAN del contrato 06); el menú ya reserva «Reportar
  avería» a esos roles. RESPONSABLE_FIABILIDAD y ADMIN_DATOS_MAESTROS reciben 403 (HU-06-CA11).
- Q: ¿Qué prioridad tiene la orden correctiva creada? → A: Igual a la gravedad de la avería
  (BAJA→BAJA … CRITICA→CRITICA), según `data-model.md` §«Reglas de prioridad»; la crea
  `OrdenesService.crearCorrectiva` (spec-003) dentro de la misma transacción.
- Q: ¿Se puede reportar una avería sobre un activo que ya está «en avería»? → A: Sí (caso
  límite): se registra igual y la respuesta incluye el campo `avisos` advirtiendo que ya
  tiene una avería abierta; el activo permanece EN_AVERIA y solo vuelve a OPERATIVO cuando no
  le quede ninguna abierta (HU-05 cierra la última).
- Q: ¿Quién marca un aviso como leído y qué ve cada planificador? → A: Cualquier planificador
  (`POST /api/avisos/{id}/lectura`, idempotente); el aviso es único por avería crítica
  (1:1) y su estado `leido`/`leidoPor` es común a todos los planificadores
  (`data-model.md` §«Aviso»).
- Q: ¿Qué fecha tiene la avería por defecto? → A: `fechaDeteccion` = ahora (`Clock`); si el
  técnico indica otra, no puede ser futura (HU-06-CA4); `fechaRegistro` la pone el backend.

### Session 2026-11-19

- Q: ¿Dónde ve el planificador el número de avisos no leídos (HU-06-CA7)? → A: En la bandeja
  «Avisos» del menú, destacado en su cabecera junto a la lista. El menú y la estructura comunes
  (`Layout.jsx`) no se modifican desde esta spec. Cierra la T031 (converge del 2026-11-19).

## Escenarios de usuario y pruebas *(obligatorio)*

### Escenario 1 - Reportar una avería (Prioridad: P1)

El técnico elige el activo averiado, describe el problema, indica la gravedad (baja, media, alta
o crítica) y, si no es el momento actual, la fecha y hora en que se detectó. El sistema registra
la avería como «abierta», marca el activo «en avería» y crea una orden correctiva cuya prioridad
corresponde a la gravedad.

**Por qué esta prioridad**: es la entrada de todo el mantenimiento correctivo y de los
indicadores de fiabilidad (HU-08).

**Prueba independiente**: reportar una avería de gravedad media y comprobar la avería, el
estado del activo y la orden correctiva.

**Criterios de aceptación**:

- **HU-06-CA1**: **Dado** un activo operativo, **cuando** el técnico reporta una avería con
  descripción y gravedad media, **entonces** se registra la avería «abierta» con el técnico, la
  fecha y hora de detección y la gravedad, y el activo pasa a «en avería».
- **HU-06-CA2**: **Dado** una avería recién reportada de gravedad media, **cuando** se
  registra, **entonces** se crea una orden correctiva «pendiente», sin técnico asignado, con
  prioridad media y vinculada a la avería, para que el planificador la asigne.
- **HU-06-CA3**: **Dado** el formulario de avería, **cuando** el técnico no indica activo,
  descripción o gravedad, **entonces** el sistema no registra la avería e indica qué falta.
- **HU-06-CA4**: **Dado** el formulario de avería, **cuando** el técnico indica una fecha de
  detección futura, **entonces** el sistema la rechaza.
- **HU-06-CA5**: **Dado** un activo dado de baja, **cuando** el técnico intenta reportarle una
  avería, **entonces** el sistema no lo ofrece para el reporte.

---

### Escenario 2 - Aviso urgente si la avería es crítica (Prioridad: P1)

Si la gravedad es crítica, además de lo anterior el sistema genera un aviso urgente dirigido a
los planificadores, que lo ven destacado en cuanto entran (o al refrescar) con un contador de
avisos sin leer. Desde el aviso pueden ir a la orden correctiva para asignarla.

**Por qué esta prioridad**: es el requisito explícito de la narrativa para averías críticas.

**Prueba independiente**: reportar una avería crítica y comprobar, con sesión de planificador,
el aviso y la orden de prioridad crítica.

**Criterios de aceptación**:

- **HU-06-CA6**: **Dado** un activo operativo, **cuando** el técnico reporta una avería
  crítica, **entonces** se crea un aviso urgente «no leído» para los planificadores con el
  activo, su ubicación, la descripción y la hora, y la orden correctiva tiene prioridad crítica.
- **HU-06-CA7**: **Dado** un aviso urgente no leído, **cuando** un planificador abre «Avisos»
  en el menú, **entonces** ve destacado el número de avisos no leídos y la lista de avisos con
  los más recientes primero.
- **HU-06-CA8**: **Dado** un aviso urgente, **cuando** el planificador lo abre y lo marca como
  leído, **entonces** deja de contar como no leído y puede ir directamente a la orden
  correctiva asociada.
- **HU-06-CA9**: **Dado** una avería de gravedad baja, media o alta, **cuando** se registra,
  **entonces** no se genera aviso urgente.

---

### Escenario 3 - Consultar mis averías reportadas y permisos (Prioridad: P2)

**Criterios de aceptación**:

- **HU-06-CA10**: **Dado** un técnico que ha reportado averías, **cuando** consulta «mis
  averías», **entonces** ve cada una con su activo, gravedad, estado (abierta o resuelta) y la
  orden correctiva asociada.
- **HU-06-CA11**: **Dado** un usuario con rol responsable de fiabilidad o administrador de
  datos maestros, **cuando** intenta reportar una avería, **entonces** el sistema deniega la
  operación.
- **HU-06-CA12**: **Dado** un usuario que no es planificador, **cuando** intenta ver o marcar
  avisos urgentes, **entonces** el sistema deniega el acceso.

---

### Casos límite

- Avería sobre un activo que ya está «en avería» con otra avería abierta: se permite (puede ser
  otro problema) y se avisa al técnico de que ya existe una avería abierta en ese activo.
- Varios planificadores: el aviso es visible para todos y basta con que uno lo marque como leído.
- La avería se resuelve al cerrar su orden correctiva (HU-05); si se cancela la orden, la
  avería sigue abierta.
- El activo vuelve a «operativo» solo cuando no le queda ninguna avería abierta.

## Requisitos *(obligatorio)*

### Requisitos funcionales

- **FR-001**: El sistema DEBE permitir a técnicos y planificadores reportar una avería sobre un
  activo no dado de baja, con descripción, gravedad (baja, media, alta, crítica) y fecha y hora
  de detección (por defecto, ahora; nunca futura).
- **FR-002**: Al registrar una avería, el sistema DEBE marcar el activo como «en avería» y crear
  una orden correctiva pendiente, sin técnico, vinculada a la avería, con prioridad igual a la
  gravedad.
- **FR-003**: Si la gravedad es crítica, el sistema DEBE crear un aviso urgente no leído para
  los planificadores.
- **FR-004**: El sistema DEBE mostrar a los planificadores el número de avisos no leídos y la
  lista de avisos, y permitir marcarlos como leídos.
- **FR-005**: El sistema DEBE permitir al técnico consultar las averías que ha reportado.
- **FR-006**: El sistema DEBE restringir el reporte a técnicos y planificadores y los avisos a
  planificadores.

### Entidades clave

- **Averia**: activo, técnico que reporta, descripción, gravedad, fecha y hora de detección,
  estado (abierta, resuelta), fecha y hora de resolución (la fija HU-05), orden correctiva.
- **Aviso**: avería, fecha y hora, leído sí/no, quién lo marcó como leído.
- **OrdenTrabajo** (tipo correctiva): ver HU-03.

## Criterios de éxito *(obligatorio)*

### Resultados medibles

- **SC-001**: Un técnico reporta una avería en menos de 1 minuto.
- **SC-002**: El 100 % de las averías críticas genera un aviso visible para los planificadores
  en su siguiente acceso o refresco, como máximo 1 minuto después del reporte.
- **SC-003**: El 100 % de las averías tiene una orden correctiva asociada.

## Supuestos

- El aviso urgente se entrega dentro de la aplicación (bandeja de avisos); no se envían correos
  ni SMS (confirmado en clarify Q1).
- La orden correctiva la asigna el planificador desde HU-03 (reajuste de órdenes).
- Las averías registradas son los «fallos» que usa HU-08 para MTBF y MTTR.
- Depende de HU-01 (activos) y HU-03 (órdenes).

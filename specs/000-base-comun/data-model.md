# Modelo de datos común (spec-000)

**Fecha**: 2026-10-22 · **Estado**: Borrador, pendiente de revisión por ambos integrantes

Modelo ÚNICO para las 8 specs (principio VIII). Las 13 entidades son exactamente las de la
constitución; las colecciones incrustadas (`@ElementCollection`) no son entidades nuevas. Las
decisiones que lo justifican están en `research.md` (R5, R9–R12).

Convenciones:

- Clase Java en singular y español (`OrdenTrabajo`); tabla en `snake_case` (`orden_trabajo`).
- Clave primaria `id bigint` generada (identity). Claves foráneas `<entidad>_id`, sin borrado
  en cascada.
- Enumerados guardados como texto (`varchar`) con el nombre del valor en MAYÚSCULAS.
- Fechas: `LocalDate` ↔ `date`; instantes: `LocalDateTime` (hora de Madrid) ↔ `timestamp`.
- Horas y cantidades decimales: `BigDecimal` ↔ `numeric(10,2)`.
- «Obl.» = obligatorio (`NOT NULL`). Todas las validaciones se repiten en el servicio.

---

## 1. Diagrama de relaciones

```mermaid
erDiagram
    PLANTA ||--o{ LINEA : contiene
    LINEA ||--o{ ACTIVO : contiene
    TIPO_ACTIVO ||--o{ ACTIVO : clasifica
    TIPO_ACTIVO ||--o{ CHECKLIST_ITEM : "define checklist"
    ACTIVO }o--o{ REPUESTO : "admite (activo_repuesto)"
    ACTIVO ||--o{ PLAN_PREVENTIVO : tiene
    ACTIVO ||--o{ ORDEN_TRABAJO : recibe
    ACTIVO ||--o{ AVERIA : sufre
    PLAN_PREVENTIVO ||--o{ ORDEN_TRABAJO : genera
    AVERIA ||--o| ORDEN_TRABAJO : "origina (correctiva)"
    AVERIA ||--o| AVISO : "genera si es crítica"
    USUARIO ||--o{ ORDEN_TRABAJO : "asignada a (técnico)"
    USUARIO ||--o{ AVERIA : reporta
    ORDEN_TRABAJO ||--o| REGISTRO_EJECUCION : "se ejecuta en"
    REGISTRO_EJECUCION ||--o{ CONSUMO_REPUESTO : registra
    REPUESTO ||--o{ CONSUMO_REPUESTO : "se consume en"
```

Colecciones incrustadas (no son entidades):

- `Activo.lecturas` → tabla `activo_lectura_contador`.
- `OrdenTrabajo.checklist` → tabla `orden_checklist` (copia del checklist al generar).
- `RegistroEjecucion.resultados` → tabla `ejecucion_resultado_punto`.
- `Activo.repuestos` → tabla de unión `activo_repuesto` (muchos a muchos).

---

## 2. Entidades por módulo

### Módulo `usuarios`

#### Usuario (`usuario`)

| Campo | Tipo | Reglas |
|---|---|---|
| id | Long | PK |
| username | String(50) | Obl., único, minúsculas |
| nombreCompleto | String(120) | Obl. Se muestra en órdenes e histórico |
| passwordHash | String(100) | Obl., BCrypt. Nunca se devuelve en la API |
| rol | Rol | Obl.: `TECNICO`, `PLANIFICADOR`, `RESPONSABLE_FIABILIDAD`, `ADMIN_DATOS_MAESTROS` |
| capacidadSemanalHoras | BigDecimal | Obl., por defecto 40 (solo relevante para técnicos, spec-003) |
| activo | boolean | Obl., por defecto true. `false` = no puede iniciar sesión ni recibir órdenes; nunca se borra |

Un usuario tiene **un solo rol**. No hay pantallas de gestión de usuarios: se cargan con los
datos de ejemplo (§4).

### Módulo `activos` (spec-001; lecturas de contador: spec-002)

#### Planta (`planta`)

| Campo | Tipo | Reglas |
|---|---|---|
| id | Long | PK |
| nombre | String(100) | Obl., único |

#### Linea (`linea`)

| Campo | Tipo | Reglas |
|---|---|---|
| id | Long | PK |
| planta | Planta | Obl. (N:1) |
| nombre | String(100) | Obl., único dentro de su planta (`UNIQUE(planta_id, nombre)`) |

#### TipoActivo (`tipo_activo`)

| Campo | Tipo | Reglas |
|---|---|---|
| id | Long | PK |
| nombre | String(100) | Obl., único |

#### Activo (`activo`)

| Campo | Tipo | Reglas |
|---|---|---|
| id | Long | PK |
| codigo | String(30) | Obl., único; normalizado (`trim` + mayúsculas) antes de guardar |
| nombre | String(120) | Obl. |
| tipo | TipoActivo | Obl. (N:1) |
| linea | Linea | Obl. (N:1). Se puede cambiar (traslado), conserva historial |
| ubicacion | String(255) | Obl., texto libre («Nave 2, puesto 14, lado norte») |
| estado | EstadoActivo | Obl.: `OPERATIVO`, `EN_AVERIA`, `DE_BAJA` |
| horasUso | BigDecimal | Obl., ≥ 0, por defecto 0. Valor de la última lectura |
| fechaAlta | LocalDateTime | Obl. Instante de alta (lo usa el MTBF de spec-008) |
| fechaBaja | LocalDateTime | Nulo salvo `DE_BAJA` (vuelve a nulo al reactivar) |
| repuestos | Set\<Repuesto\> | N:M vía `activo_repuesto(activo_id, repuesto_id)`, PK compuesta → sin duplicados |
| lecturas | List\<LecturaContador\> | Colección incrustada, ver abajo |

**LecturaContador** (incrustada, tabla `activo_lectura_contador`): `fechaHora` (Obl.),
`valorHoras` (Obl., ≥ última lectura —una igual se acepta—, ≤ 9.999.999 y con 2 decimales
como máximo; HU-02-CA6/CA18), `usuarioId` (Obl., quién la registra).

**Transiciones de estado del activo**:

| De | A | Disparador | Spec |
|---|---|---|---|
| (nuevo) | OPERATIVO | Alta por el administrador | 001 |
| OPERATIVO | EN_AVERIA | Se reporta una avería | 006 |
| EN_AVERIA | OPERATIVO | Se resuelve la última avería abierta del activo | 005 (vía `averias`) |
| OPERATIVO / EN_AVERIA | DE_BAJA | Retirada de un activo con datos asociados | 001 |
| — | (borrado) | Retirada de un activo SIN datos asociados | 001 |
| DE_BAJA | OPERATIVO | Reactivación por el administrador (HU-01-CA16) | 001 |

Un activo `DE_BAJA` no admite planes nuevos (HU-02-CA3) ni averías (HU-06-CA5), pero se
sigue mostrando en histórico, órdenes abiertas e indicadores. Mientras está de baja es de solo
lectura: no se modifica ni cambia su vínculo con repuestos (HU-01-CA15). La baja no cancela
sus órdenes abiertas, que se pueden ejecutar y cerrar (HU-01-CA6). Sus planes `ACTIVO` no
cambian de estado pero quedan **en suspenso**: no generan órdenes, no se modifican ni se
activan (sí se desactivan) y se reanudan solos al reactivar el activo (HU-02-CA13/CA14).

#### Repuesto (`repuesto`)

| Campo | Tipo | Reglas |
|---|---|---|
| id | Long | PK |
| codigo | String(30) | Obl., único, normalizado como el de Activo |
| nombre | String(120) | Obl. |
| unidadMedida | String(20) | Obl. («ud», «l», «kg», «m») |

No hay stock ni compras. Desvincular un repuesto de un activo no afecta a los consumos ya
registrados (HU-01-CA12) porque `ConsumoRepuesto` apunta al repuesto, no al vínculo. Un
repuesto solo se puede eliminar si no tiene consumos (`UsoRepuestoVerificador`); al eliminarlo
se borran también sus filas de `activo_repuesto` (HU-01-CA17/CA18).

### Módulo `planes` (spec-002)

#### ChecklistItem (`checklist_item`)

| Campo | Tipo | Reglas |
|---|---|---|
| id | Long | PK |
| tipoActivo | TipoActivo | Obl. (N:1) |
| texto | String(255) | Obl. |
| posicion | int | Obl., ≥ 1; orden dentro del tipo |
| critico | boolean | Obl. |
| vigente | boolean | Obl., por defecto true. Retirar = `vigente=false` (no se borra) |

El checklist vigente de un tipo = sus puntos con `vigente=true` ordenados por `posicion`.

#### PlanPreventivo (`plan_preventivo`)

| Campo | Tipo | Reglas |
|---|---|---|
| id | Long | PK |
| activo | Activo | Obl. (N:1); al crear, el activo no puede estar `DE_BAJA` |
| descripcion | String(255) | Obl. |
| tipoPeriodicidad | TipoPeriodicidad | Obl.: `TIEMPO`, `HORAS` |
| intervalo | int | Obl., entero > 0: de 1 a 3.650 si TIEMPO (días), de 1 a 100.000 si HORAS (HU-02-CA17) |
| fechaInicio | LocalDate | Obl. si TIEMPO; nulo si HORAS. Puede estar en el pasado |
| horasReferencia | BigDecimal | Obl. si HORAS (horas del activo al crear el plan); nulo si TIEMPO |
| duracionEstimadaHoras | BigDecimal | Obl., > 0 y ≤ 40, con 2 decimales como máximo (HU-02-CA17) |
| prioridad | Prioridad | Obl.: solo `ALTA`, `MEDIA`, `BAJA` |
| estado | EstadoPlan | Obl.: `ACTIVO`, `INACTIVO` |
| fechaUltimaEjecucion | LocalDate | Nulo hasta la primera ejecución (lo fija spec-005) |
| horasUltimaEjecucion | BigDecimal | Nulo hasta la primera ejecución (planes por horas) |

**Valores calculados (no se guardan; los calcula `PlanesService`)**:

- TIEMPO: `proximaFecha = fechaUltimaEjecucion + intervalo` o, si no hay ejecución,
  `fechaInicio`.
- HORAS: `proximasHoras = (horasUltimaEjecucion ?? horasReferencia) + intervalo`;
  `horasRestantes = proximasHoras − activo.horasUso`.
- Cambiar el intervalo recalcula la próxima intervención (HU-02-CA9) porque no se guarda.
- `suspendido = estado == ACTIVO && activo.estado == DE_BAJA` (HU-02-CA13). Un plan
  suspendido no lo devuelve `planesActivos()`, así que no genera órdenes.

### Módulo `ordenes` (spec-003; consultas del técnico: spec-004)

#### OrdenTrabajo (`orden_trabajo`)

| Campo | Tipo | Reglas |
|---|---|---|
| id | Long | PK. Se muestra como «OT-{id}» |
| tipo | TipoOrden | Obl.: `PREVENTIVA`, `CORRECTIVA` |
| activo | Activo | Obl. (N:1) |
| plan | PlanPreventivo | Obl. si PREVENTIVA; nulo si CORRECTIVA |
| averia | Averia | Obl. si CORRECTIVA (1:1, `UNIQUE`); nulo si PREVENTIVA |
| descripcion | String(255) | Obl. (del plan o de la avería) |
| prioridad | Prioridad | Obl.: `CRITICA`, `ALTA`, `MEDIA`, `BAJA` |
| fechaProgramada | LocalDate | Obl. |
| duracionEstimadaHoras | BigDecimal | Obl., > 0 y ≤ 40, con 2 decimales como máximo (correctivas: valor por defecto 2 h, editable por el planificador) (HU-03-CA10/CA18) |
| tecnico | Usuario | Nulo = sin asignar. **Al asignarlo** (generación o reajuste) debe tener rol `TECNICO` y estar activo; si después se desactiva, sus órdenes ya asignadas conservan el técnico |
| estado | EstadoOrden | Obl.: `PENDIENTE`, `EN_CURSO`, `COMPLETADA`, `CANCELADA` |
| motivoCancelacion | String(255) | Obl. si CANCELADA |
| fechaCreacion | LocalDateTime | Obl. |
| fechaCancelacion | LocalDateTime | Obl. si CANCELADA |
| checklist | List\<PuntoChecklistOrden\> | Copia incrustada, ver abajo |
| version | long | Bloqueo optimista |

**PuntoChecklistOrden** (incrustado, tabla `orden_checklist`): `posicion`, `texto`, `critico`.
Se copia del checklist vigente del tipo del activo al crear la orden (preventivas). Las
correctivas no llevan checklist.

Índice único parcial: `ux_orden_plan_abierta ON orden_trabajo(plan_id) WHERE estado IN
('PENDIENTE','EN_CURSO')`.

**Reglas de prioridad**: preventiva → prioridad del plan; correctiva → igual a la gravedad
de la avería (BAJA→BAJA … CRITICA→CRITICA). Orden de mayor a menor: CRITICA > ALTA > MEDIA >
BAJA.

**Valores calculados**: `retrasada = estado ∈ {PENDIENTE, EN_CURSO} ∧ fechaProgramada < hoy`
(spec-004). **Carga** de un técnico en una semana = suma de `duracionEstimadaHoras` de sus
órdenes EN_CURSO y de sus PENDIENTE cuyo activo **no** está `DE_BAJA` (preventivas y
correctivas) con `fechaProgramada` en esa semana (lunes–domingo); ocupación = carga ÷
`capacidadSemanalHoras` (spec-003, HU-03-CA6/CA22). `activoDeBaja = activo.estado == DE_BAJA`
(calculado): una orden PENDIENTE de un activo de baja solo se puede cancelar.

**Asignación automática** (spec-003, HU-03-CA5 y CA15–CA17): cada orden generada se asigna al
técnico activo con menor ocupación en la semana de su `fechaProgramada`; si empatan, al de menos
órdenes en esa semana y, después, por orden alfabético del nombre. Si todos superarían el
100 %, se asigna igualmente al menos ocupado con un aviso de sobrecarga; sin técnicos activos,
queda sin asignar con aviso. Las órdenes de una misma ejecución se asignan una a una, sumando
cada una a la carga antes de asignar la siguiente.

**Transiciones de estado de la orden**:

```text
PENDIENTE ──iniciar (técnico asignado, spec-005)──▶ EN_CURSO ──cerrar (spec-005)──▶ COMPLETADA
    │
    └──cancelar con motivo (planificador, spec-003)──▶ CANCELADA
```

| Operación | Estados permitidos | Si no, | Spec |
|---|---|---|---|
| Reasignar técnico / cambiar fecha / cambiar duración | PENDIENTE y activo no `DE_BAJA` | 409 | 003 |
| Cancelar | PENDIENTE | 409 | 003 |
| Iniciar | PENDIENTE con técnico = usuario actual y activo no `DE_BAJA` | 409 / 403 | 005 |
| Marcar checklist, consumos | EN_CURSO | 409 | 005 |
| Cerrar | EN_CURSO | 409 («iníciela antes» si PENDIENTE) | 005 |

COMPLETADA y CANCELADA son finales: ninguna operación las modifica.

### Módulo `ejecucion` (spec-005)

#### RegistroEjecucion (`registro_ejecucion`)

| Campo | Tipo | Reglas |
|---|---|---|
| id | Long | PK |
| orden | OrdenTrabajo | Obl., 1:1 (`UNIQUE`). Se crea al iniciar la orden |
| tecnico | Usuario | Obl. |
| tecnicoNombre | String(120) | Obl. Copia del nombre al iniciar (HU-07: se muestra aunque el usuario se dé de baja) |
| inicio | LocalDateTime | Obl. |
| fin | LocalDateTime | Obl. al cerrar |
| minutosEmpleados | int | Obl. al cerrar, > 0 |
| observaciones | String(1000) | Opcional |
| resultados | List\<ResultadoPunto\> | Incrustada, ver abajo |

**ResultadoPunto** (incrustado, tabla `ejecucion_resultado_punto`): `posicion` (la del
`PuntoChecklistOrden`), `resultado` (`HECHO`, `NO_APLICA`), `observacion` (String(500); obligatoria si
`NO_APLICA`; `NO_APLICA` prohibido en puntos críticos). Un punto sin fila = sin marcar.

#### ConsumoRepuesto (`consumo_repuesto`)

| Campo | Tipo | Reglas |
|---|---|---|
| id | Long | PK |
| registro | RegistroEjecucion | Obl. (N:1) |
| repuesto | Repuesto | Obl. (N:1). Al registrar debe estar vinculado al activo de la orden |
| cantidad | BigDecimal | Obl., > 0. La unidad es la del repuesto |

Se pueden añadir y quitar mientras la orden está EN_CURSO; después son de solo lectura.

### Módulo `averias` (spec-006)

#### Averia (`averia`)

| Campo | Tipo | Reglas |
|---|---|---|
| id | Long | PK |
| activo | Activo | Obl. (N:1); no puede estar `DE_BAJA` |
| reportadaPor | Usuario | Obl. (técnico o planificador) |
| descripcion | String(1000) | Obl. |
| gravedad | Gravedad | Obl.: `BAJA`, `MEDIA`, `ALTA`, `CRITICA` |
| fechaDeteccion | LocalDateTime | Obl., ≤ ahora (por defecto, ahora) |
| fechaRegistro | LocalDateTime | Obl. |
| estado | EstadoAveria | Obl.: `ABIERTA`, `RESUELTA` |
| fechaResolucion | LocalDateTime | Obl. si RESUELTA = `fin` del registro de su orden correctiva |
| ordenCorrectiva | OrdenTrabajo | Lado inverso (`mappedBy = "averia"`) de la relación 1:1 |
| version | long | Bloqueo optimista |

Transición: `ABIERTA → RESUELTA` solo al cerrar su orden correctiva (spec-005). Si la orden se
cancela, la avería sigue ABIERTA.

#### Aviso (`aviso`)

| Campo | Tipo | Reglas |
|---|---|---|
| id | Long | PK |
| averia | Averia | Obl., 1:1 (`UNIQUE`). Solo se crea si la gravedad es CRITICA |
| fechaHora | LocalDateTime | Obl. |
| leido | boolean | Obl., por defecto false. Común para todos los planificadores |
| leidoPor | Usuario | Nulo hasta que un planificador lo marca |
| fechaLectura | LocalDateTime | Nulo hasta que se marca |
| version | long | Bloqueo optimista |

### Módulo `indicadores` (spec-007 y spec-008)

No tiene entidades: solo consulta. Los indicadores se calculan al consultar:

- **Fallos** de un activo en `[desde, hasta]` = averías con `fechaDeteccion` en el periodo.
- **Horas de alta** = horas de la intersección entre `[desde 00:00, hasta 24:00]` y
  `[fechaAlta, fechaBaja ?? ahora]`.
- **MTBF** = horas de alta ÷ fallos (sin fallos → «sin fallos en el periodo»).
- **MTTR** = media de `fechaResolucion − fechaDeteccion` (en horas) de los fallos RESUELTOS
  (sin resueltos → «sin datos»). Las abiertas se cuentan aparte.
- Por línea: suma de horas de alta de sus activos ÷ suma de fallos; MTTR = media de todas sus
  reparaciones resueltas. Resultado redondeado a 1 decimal.

---

## 3. Qué entidades toca cada spec

L = solo lectura · E = crea o modifica · (B) = la clase y la tabla se crean en la Fase 0 de
base común; la spec añade servicios, controladores y pantallas.

| Entidad / colección | 001 (I) | 002 (I) | 003 (I) | 004 (F) | 005 (F) | 006 (F) | 007 (I) | 008 (F) |
|---|---|---|---|---|---|---|---|---|
| Usuario (B) | L | L | L | L | L | L | L | — |
| Planta, Linea (B) | E | — | L | L | — | L | L | L |
| TipoActivo (B) | E | L | L | — | — | — | — | — |
| Activo (B) | E | L | L | L | E (estado vía averias) | E (estado) | L | L |
| Activo.lecturas | — | E | — | — | E (vía servicio de 002) | — | — | — |
| Repuesto + activo_repuesto (B) | E | — | — | L | L | — | L | — |
| ChecklistItem (B) | — | E | L | — | — | — | — | — |
| PlanPreventivo (B) | — | E | L | — | E (última ejecución, vía servicio de 002) | — | L | — |
| OrdenTrabajo + checklist (B) | — | — | E | L | E (estado, vía servicio de 003) | E (crea correctiva, vía servicio de 003) | L | — |
| RegistroEjecucion + resultados (B) | — | — | — | — | E | — | L | — |
| ConsumoRepuesto (B) | — | — | — | — | E | — | L | — |
| Averia (B) | — | — | — | L | E (resolver, vía servicio de 006) | E | L | L |
| Aviso (B) | — | — | — | — | — | E | — | — |

(I) Izan Ruzafa · (F) Francisco Torres.

---

## 4. Datos de ejemplo (perfil `dev`)

Se cargan con `db/datos-ejemplo/V1_1__datos_ejemplo.sql` (research R5) y, desde el
2026-11-20, con `V1_2__datos_ejemplo_ampliados.sql`, que añade la Planta Valencia (§4.5) sin
cambiar ninguna fila de `V1_1`. Las fechas son relativas a `CURRENT_DATE` (abreviado **D**). Lo que sigue es el contenido mínimo
obligatorio; el SQL puede añadir más filas siempre que conserve estos casos, porque las demos
y las pruebas manuales de cada spec se apoyan en ellos.

### 4.1 Usuarios

**Contraseña de PRUEBA para todos: `demo1234`** (solo desarrollo; no es una credencial
real). Los nombres son ficticios.

| username | Nombre | Rol | Notas |
|---|---|---|---|
| admin | Elena Sanz | ADMIN_DATOS_MAESTROS | |
| planificador | Pablo Ortega | PLANIFICADOR | |
| planificador2 | Irene Molina | PLANIFICADOR | Caso «varios planificadores» (spec-006) |
| fiabilidad | Jorge Vidal | RESPONSABLE_FIABILIDAD | |
| tecnico1 | Ana López | TECNICO | Tiene órdenes de todas las prioridades |
| tecnico2 | Bruno Martín | TECNICO | Orden en curso |
| tecnico3 | Carla Ruiz | TECNICO | Sin órdenes asignadas (HU-04-CA8) |
| tecnico4 | David Pérez | TECNICO | `activo=false`; ejecutó órdenes antiguas (HU-07) |

### 4.2 Datos maestros (spec-001)

- **Plantas**: Planta Alicante, Planta Elche.
- **Líneas**: Estampación y Pintura (Alicante); Montaje y Embalaje (Elche; Embalaje sin
  activos, caso límite de spec-008).
- **Tipos**: Prensa hidráulica, Compresor, Cinta transportadora.
- **Repuestos (8)**: RD-6204 Rodamiento 6204 (ud), FLT-ACE Filtro de aceite (ud), ACE-HLP46
  Aceite hidráulico HLP46 (l), JNT-PRN Juego de juntas de prensa (ud), CRR-CNV Correa de cinta
  (ud), FLT-AIR Filtro de aire (ud), MOT-075 Motor 0,75 kW (ud), GRS-EP2 Grasa EP2 (kg).
- **Activos** (alta hace 2 años salvo indicación):

| Código | Nombre | Tipo | Línea | Estado | Horas | Repuestos vinculados | Notas |
|---|---|---|---|---|---|---|---|
| PRN-01 | Prensa hidráulica 250 t | Prensa | Estampación | OPERATIVO | 1.960 | RD-6204, FLT-ACE, ACE-HLP46, JNT-PRN | Histórico rico; 2 planes |
| PRN-02 | Prensa hidráulica 100 t | Prensa | Estampación | OPERATIVO | 3.400 | FLT-ACE, ACE-HLP46 | |
| CMP-01 | Compresor de tornillo | Compresor | Estampación | OPERATIVO | 5.260 | FLT-AIR, FLT-ACE | Plan por horas a 40 h |
| CMP-02 | Compresor de pistón | Compresor | Pintura | EN_AVERIA | 2.170 | FLT-AIR, MOT-075 | Avería crítica abierta |
| CNV-01 | Cinta de transporte de piezas | Cinta | Pintura | OPERATIVO | 0 | CRR-CNV, RD-6204, GRS-EP2 | |
| CNV-02 | Cinta de secado | Cinta | Pintura | OPERATIVO | 0 | CRR-CNV, GRS-EP2 | Alta hace 4 meses (spec-008) |
| CNV-03 | Cinta de montaje | Cinta | Montaje | EN_AVERIA | 0 | CRR-CNV, MOT-075 | Avería media abierta |
| PRN-03 | Prensa antigua 60 t | Prensa | Montaje | DE_BAJA | 9.800 | JNT-PRN | Baja hace 3 meses, con historial |

Cada activo lleva una ubicación textual («Nave 1, puesto 3, lado norte», etc.).

### 4.3 Checklists y planes (spec-002)

- **Prensa hidráulica**: 1 Comprobar nivel de aceite hidráulico (crítico) · 2 Revisar fugas en
  latiguillos (crítico) · 3 Verificar presión de trabajo · 4 Limpiar zona de trabajo · más un
  punto retirado (`vigente=false`) «Revisar manómetro analógico» que sí figura en órdenes
  antiguas (HU-02-CA8).
- **Compresor**: 1 Purgar condensados (crítico) · 2 Limpiar filtro de aire · 3 Revisar
  válvula de seguridad (crítico).
- **Cinta transportadora**: 1 Revisar tensión de la correa (crítico) · 2 Engrasar rodamientos ·
  3 Comprobar paradas de emergencia (crítico).

| Plan | Activo | Periodicidad | Estado | Situación para la demo |
|---|---|---|---|---|
| PL-1 Revisión mensual | PRN-01 | 30 días, última ejec. D−27 | ACTIVO, ALTA, 2 h | Vence en D+3 y sin orden → la genera spec-003 |
| PL-2 Cambio de aceite | PRN-01 | 2.000 h, ref. 0 h, última a 0 | ACTIVO, ALTA, 3 h | Faltan 40 h y ya tiene OT-c abierta (ALTA, heredada del plan) → no duplica (HU-03-CA3) |
| PL-3 Revisión trimestral | PRN-02 | 90 días, última ejec. D−70 | ACTIVO, MEDIA, 3 h | Vence en D+20 → no genera (HU-03-CA4) |
| PL-4 Mantenimiento 500 h | CMP-01 | 500 h, ref. 4.800 h | ACTIVO, ALTA, 1,5 h | Faltan 40 h → genera (HU-03-CA2) |
| PL-5 Revisión 1.000 h | CMP-02 | 1.000 h, última a 1.200 h | ACTIVO, MEDIA, 2 h | Faltan 30 h y tiene OT-b retrasada → no duplica |
| PL-6 Engrase semanal | CNV-01 | 7 días | ACTIVO, BAJA, 1 h | Tiene orden pendiente OT-a → no duplica (HU-03-CA3) |
| PL-7 Revisión quincenal | CNV-02 | 15 días | ACTIVO, MEDIA, 1 h | Tiene orden en curso OT-d |
| PL-8 Revisión mensual | CNV-03 | 30 días | INACTIVO | No genera (HU-03-CA4) |
| PL-9 Revisión mensual | PRN-03 | 30 días, última ejec. D−120 | INACTIVO, MEDIA, 2 h | Añadido al implementar T045: el esquema exige plan en toda preventiva y PRN-03 (de baja) tiene una preventiva histórica |

Ajuste al implementar (2026-10-22): las averías históricas sin código en este documento se
identifican en el SQL como AV-4 (CNV-01, baja, D−150) y AV-7 (PRN-03, alta, D−200).

### 4.4 Órdenes, ejecuciones y averías (specs 003–008)

Abiertas:

| Orden | Tipo | Activo | Prioridad | Fecha | Técnico | Estado | Para |
|---|---|---|---|---|---|---|---|
| OT-a | Preventiva (PL-6) | CNV-01 | BAJA | D | tecnico1 | PENDIENTE | 004 orden, 005 ejecutar |
| OT-b | Preventiva (PL-5) | CMP-02 | MEDIA | D−2 | tecnico1 | PENDIENTE | 004 retrasada |
| OT-c | Preventiva (PL-2) | PRN-01 | ALTA | D+2 | tecnico1 | PENDIENTE | 004 orden por prioridad |
| OT-d | Preventiva (PL-7) | CNV-02 | MEDIA | D | tecnico2 | EN_CURSO | 005: 1 punto hecho, 1 consumo |
| OT-e | Correctiva (AV-5) | CMP-02 | CRITICA | D | — | PENDIENTE | 003 asignar, 006 aviso |
| OT-f | Correctiva (AV-6) | CNV-03 | MEDIA | D+1 | tecnico2 | PENDIENTE | 003 carga con correctivas |

Cerradas (histórico de 12 meses; spec-007 y spec-008):

- **PRN-01**: averías AV-1 (D−60, media), AV-2 (D−40, alta), AV-3 (D−20, crítica, con su **Aviso leído** por `planificador` el mismo día) resueltas
  en **2 h, 4 h y 6 h** con sus correctivas COMPLETADAS (MTTR esperado 4,0 h); preventivas de
  PL-1 COMPLETADAS en D−57 (por tecnico4, ya de baja) y D−27 (tecnico1) con checklist,
  consumos (p. ej. 2 l de ACE-HLP46, 1 FLT-ACE) y observaciones; una preventiva CANCELADA con
  motivo «Duplicada por error».
- **CMP-01**: preventiva completada en D−100. **CNV-01**: avería baja resuelta en D−150.
- **PRN-03** (de baja): una preventiva y una correctiva completadas antes de la baja
  (HU-07-CA5).

Abiertas: AV-5 (CMP-02, **crítica**, detectada hoy, con **Aviso no leído**) y AV-6 (CNV-03,
media, sin aviso). Las cifras exactas de MTBF esperadas se documentan en el `quickstart.md`
de spec-008 a partir del SQL definitivo.

### 4.5 Datos ampliados: Planta Valencia (`V1_2`, 2026-11-20)

Añadidos para que la demo no quede vacía (con 8 activos el histórico y los indicadores daban
poco que ver). Solo perfil `dev`; se aplican después de `V1_1` y **no cambian ninguno de los
casos de §4.1–§4.4**:

- **sin técnicos ni órdenes abiertas nuevas**: la carga de HU-03 y «Mis órdenes» no cambian;
- **todos los planes nuevos fuera del horizonte**: los de tiempo vencen en D+14 o más tarde y a
  los de horas les faltan 180 h o más, así que «Generar órdenes» sigue creando solo las 2 de
  PL-1 y PL-4 (aunque revisa 23 planes activos en lugar de 7);
- **sin averías abiertas**: los activos nuevos están OPERATIVO y los avisos nuevos (uno por
  avería crítica) están leídos, así que «no leídos» sigue en 1.

**Planta y activos** (alta hace 3 años salvo CNV-17, hace 6 meses; todos OPERATIVO):

| Línea | Activos (horas de uso) |
|---|---|
| Mecanizado | PRN-11 Prensa hidráulica 400 t (7.400 h), PRN-12 Prensa hidráulica 160 t (4.100 h), PRN-13 Prensa de rebarbado 80 t (2.650 h), CMP-11 Compresor de tornillo 37 kW (8.420 h), CNV-11 Cinta de alimentación de chapa, CNV-12 Cinta de evacuación de virutas |
| Soldadura | PRN-14 Prensa de embutición 200 t (5.300 h), CMP-12 Compresor de tornillo 22 kW (6.350 h), CMP-13 Compresor de pistón 7,5 kW (3.900 h), CNV-13 Cinta de la célula de soldadura, CNV-14 Cinta de inspección visual |
| Expedición | CNV-15 Cinta de paletizado, CNV-16 Cinta de embalaje, CMP-14 Compresor de la paletizadora (2.210 h), PRN-15 Prensa compactadora de cartón (1.200 h), CNV-17 Cinta de carga de camiones |

Repuestos vinculados por tipo: prensas FLT-ACE, ACE-HLP46 y JNT-PRN; compresores FLT-AIR,
FLT-ACE y MOT-075; cintas CRR-CNV, RD-6204, GRS-EP2 y MOT-075. Una lectura de contador en D−1
por cada activo con horas.

**Planes** (uno por activo, todos ACTIVO):

| Activo | Periodicidad | Próxima |
|---|---|---|
| PRN-11 | 2.000 h, última a 6.200 h | faltan 800 h |
| CMP-12 | 1.000 h, última a 6.000 h | faltan 650 h |
| CMP-11 | 500 h, última a 8.100 h | faltan 180 h |
| CMP-14 | 500 h, última a 2.000 h | faltan 290 h |
| PRN-12, PRN-14, CNV-11, CNV-12, CNV-13, CNV-15, CNV-17 | 30 días | D+14 a D+21 |
| PRN-13, CMP-13, CNV-16 | 60 días | D+20 a D+32 |
| PRN-15, CNV-14 | 90 días | D+45 y D+60 |

**Histórico de 12 meses** (todo cerrado):

- **133 preventivas COMPLETADAS**: una por periodo de cada plan hacia atrás desde la última
  ejecución, sin pasar de D−365 ni de la fecha de alta. Llevan el checklist vigente del tipo
  (todo HECHO salvo, en algunas cintas, «Engrasar rodamientos» como «no aplica» con motivo),
  un consumo del repuesto del plan y observaciones. Las firman tecnico1–tecnico3, y tecnico4
  (hoy inactivo) algunas de hace más de 6 meses.
- **30 averías RESUELTAS** (AV-V01…AV-V30; 6 bajas, 14 medias, 7 altas y 3 críticas), cada
  una con su correctiva COMPLETADA (prioridad = gravedad), registro de ejecución y un consumo.
  Las 3 críticas (AV-V03 en PRN-11, AV-V11 en CMP-11 y AV-V24 en CMP-13) tienen su aviso,
  leído por `planificador`. CNV-14, CNV-16 y PRN-15 no tienen averías.

**MTBF y MTTR esperados** (periodo por defecto de 12 meses; comprobados en el navegador el
2026-11-20; el MTBF crece unas horas cada día, porque las horas de alta llegan hasta «ahora»):

| Línea | Activos | Fallos | MTBF | MTTR |
|---|---:|---:|---:|---:|
| Mecanizado | 6 | 18 | 2.924,8 h | 3,0 h |
| Soldadura | 5 | 9 | 4.874,7 h | 3,4 h |
| Expedición | 5 | 3 | 13.176,0 h | 2,0 h |

Por activo, por ejemplo: PRN-11 5 fallos (MTBF 1.754,9 h, MTTR 4,6 h), CMP-11 4 fallos
(2.193,6 h; 3,3 h), CNV-17 1 fallo con solo 4.430,4 h de alta (alta hace 6 meses), y CNV-14,
CNV-16 y PRN-15 «Sin fallos en el periodo» / «Sin datos».

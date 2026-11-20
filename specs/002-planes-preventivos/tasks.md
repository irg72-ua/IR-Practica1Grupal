---
description: "Tareas de spec-002 — Planes de mantenimiento preventivo (HU-02)"
---

# Tareas: spec-002 — Planes de mantenimiento preventivo (HU-02)

**Entrada**: `specs/002-planes-preventivos/` (`spec.md` clarificado, `plan.md`,
`quickstart.md`) y la base común (`contracts/02-planes.md`, `contracts/01-activos.md`
§«Lecturas de contador», `contracts/00-convenciones-api.md`, `data-model.md` §«Módulo planes»
y `LecturaContador`, `servicios-entre-modulos.md`).

**Requisitos previos**: `plan.md` y `spec.md`. No hay `data-model.md` ni `contracts/` propios:
las entidades y tablas existen desde la Fase 0 (V1) y los cambios que pidió el clarify ya
están en la base común, aceptados por Francisco el 2026-11-05 (principio VIII).

**Responsable**: Izan Ruzafa. **Revisión**: Francisco Torres (PR a `main`, principio VII).

**Pruebas**: sí, obligatorias (constitución, principio V). Cada criterio `HU-02-CAm` tiene al
menos una prueba con su id en el nombre, y todas se ejecutan en contenedores (R15). Las
pruebas de integración extienden `PruebaIntegracion` y NO usan los datos de ejemplo (R6):
cada una crea sus datos y se revierte.

**Dependencias con otras specs**: necesita spec-001 (ya en `main`: `ActivosService`,
`exigirNoDeBaja`, tipos de activo). spec-003 (Izan) consume `planesActivos`,
`proximaIntervencion` y `checklistVigente`. spec-005 (Francisco) consume `registrarEjecucion`
y `LecturasContadorService.registrar`, que hoy simula con `@MockitoBean`. Esta spec sustituye
las implementaciones provisionales de `PlanesActivosDeActivo` (0) y del `UsoActivoVerificador`
del módulo `planes` (`true`) que creó spec-001.

## Formato: `[ID] [P?] [USn] Descripción`

- **[P]**: se puede hacer en paralelo (ficheros distintos, sin dependencias pendientes).
- **[USn]**: escenario n de `spec.md`:
  - US1: plan por tiempo.
  - US2: plan por horas y lecturas.
  - US3: checklist por tipo.
  - US4: mantener los planes.
  - US5: control de acceso.
- Abreviaturas de rutas:
  - **`BE/`** = `backend/src/main/java/es/ua/si12/mantenimiento/`
  - **`BT/`** = `backend/src/test/java/es/ua/si12/mantenimiento/`
  - **`FE/`** = `frontend/src/`

## Reglas para quien ejecute las tareas

- Todo comando de compilación o prueba se lanza en contenedores (constitución, R15). Por
  ejemplo: `docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest=PlanesTiempoHorasTest`.
- Orden: pruebas del escenario (deben fallar) → backend → frontend → punto de control.
- Id del criterio (`HU-02-CAm`) en el nombre de cada prueba (R6).
- Mensajes de error y textos en español (principio I). Los errores se lanzan con las
  excepciones de `BE/comun/error/`: `EntradaInvalidaException` (400 con `campos`),
  `NoEncontradoException` (404) y `ConflictoEstadoException` (409).
- `planes` solo usa `activos` (a través de `ActivosService`) y `usuarios`: nunca los
  repositorios de otro módulo (principio II, `ArquitecturaModularTest`).
- Interfaz cuidada con Ant Design (tarjetas, etiquetas de color, iconos, estadísticas y diseño
  responsive), como pidió el usuario tras spec-001 (plan §12).

---

## Fase 1: Preparación

- [X] T001 Confirmar en la rama `spec-002` (con `main` fusionado) que existen:
  - `BE/planes/` con `PlanPreventivo`, `ChecklistItem`, `EstadoPlan`, `TipoPeriodicidad`, los
    repositorios vacíos, `PlanesService` y `ChecklistService` con las firmas de la Fase 0, y
    `PlanesActivosActivoPlanes` y `VerificadorUsoActivoPlanes` provisionales.
  - `BE/activos/servicio/LecturasContadorService.java`, que hoy lanza
    `UnsupportedOperationException`.
  - Las tablas `plan_preventivo`, `checklist_item` y `activo_lectura_contador` en
    `backend/src/main/resources/db/migration/V1__esquema_base.sql`.
  - Las rutas `/planes` y `/checklists` (solo PLANIFICADOR) en `FE/componentes/menu.js`.

## Fase 2: Fundamentos del módulo `planes`

**Prueba independiente**: la compilación y `ArquitecturaModularTest` siguen en verde y
`ServiciosPublicosPlanesTest` pasa.

- [X] T002 [P] Crear `BE/planes/web/PlanesDtos.java` con los records de `contracts/02-planes.md`:
  - `PlanEntrada {activoId, descripcion, tipoPeriodicidad, intervalo, fechaInicio,
    duracionEstimadaHoras, prioridad}`. El `intervalo` es `BigDecimal` para detectar
    decimales (plan §2). Validación: `@NotBlank` y `@Size(max=255)` en la descripción,
    `@NotNull` en el tipo, el intervalo, la duración y la prioridad.
  - `PlanDto {id, activo: ActivoResumen, descripcion, tipoPeriodicidad, intervalo,
    fechaInicio, horasReferencia, duracionEstimadaHoras, prioridad, estado,
    fechaUltimaEjecucion, proximaFecha, proximasHoras, horasRestantes, suspendido}`.
  - `PlanDetalleDto` (= `PlanDto` + `checklist: [PuntoDto]`).
  - `PuntoDto {id, posicion, texto, critico}`.
  - `PuntoEntrada {texto (@NotBlank, ≤ 255), critico (@NotNull)}`.
- [X] T003 [P] Crear `BE/planes/servicio/ReglasPlan.java`: valida la entrada de un plan y
  lanza `EntradaInvalidaException` con `campos`:
  - `intervalo` entero, «de 1 a 3.650 si TIEMPO (días), de 1 a 100.000 si HORAS»
    (HU-02-CA2/CA17).
  - `duracionEstimadaHoras` «> 0 y ≤ 40, con 2 decimales como máximo».
  - `prioridad` «solo `ALTA`, `MEDIA`, `BAJA`».
  - `fechaInicio` «Obl. si TIEMPO»; se ignora si HORAS.

- [X] T004 Añadir consultas:
  - En `BE/planes/repositorio/PlanPreventivoRepository.java`:
    - planes de un activo con `JOIN FETCH` del activo y su tipo;
    - `planesActivosNoDeBaja()` = `estado = ACTIVO AND activo.estado <> DE_BAJA`, con
      `JOIN FETCH` del activo y su tipo (para spec-003);
    - `countByActivoIdAndEstado`;
    - `existsByActivoId`.
  - En `BE/planes/repositorio/ChecklistItemRepository.java`: vigentes de un tipo ordenados
    por `posicion` y máxima posición vigente.
- [X] T005 Añadir a `BE/activos/repositorio/ActivoRepository.java` la búsqueda con bloqueo
  pesimista (`@Lock(PESSIMISTIC_WRITE)`, `findByIdParaActualizar`) que usan las lecturas
  (plan §4)
- [X] T006 [P] Crear `BT/planes/PruebaPlanes.java`, la base de las pruebas del módulo con el
  estilo de `BT/activos/PruebaActivos.java`. Tiene utilidades para crear tipo, planta, línea y
  activo (con horas y estado), plan por tiempo o por horas y puntos de checklist, y usuarios
  `planificador`, `tecnico`, `fiabilidad` y `admin` para `with(user(...))`.
- [X] T007 [P] Pruebas de los servicios públicos en `BT/planes/ServiciosPublicosPlanesTest.java`:
  - `proximaIntervencion`: TIEMPO sin ejecución (= fecha de inicio) y con ejecución (= última +
    intervalo); HORAS con referencia y con última ejecución; horas restantes negativas
    (vencido).
  - `planesActivos()`: excluye INACTIVO y los de activos DE_BAJA; los vuelve a incluir tras la
    reactivación (HU-02-CA14).
  - `registrarEjecucion`: fija la fecha; en HORAS guarda las horas recibidas o, si son nulas,
    las `horasUso` del activo; funciona con el activo de baja (**HU-02-CA16**).
  - `PlanesActivosDeActivo.contar`: cuenta solo los ACTIVO.
  - `VerificadorUsoActivoPlanes.tieneDatosAsociados`: `true` con cualquier plan, también
    INACTIVO, y `false` sin planes.
  - `checklistVigente`: vigentes por posición y `[]` si el tipo no tiene puntos.
- [X] T008 Implementar en `BE/planes/servicio/PlanesService.java` `proximaIntervencion`
  (fórmulas de `data-model.md`; `horasRestantes = proximasHoras − activo.horasUso`),
  `planesActivos()` (consulta de T004) y `registrarEjecucion` (plan §7; `@Transactional`; 404
  si el plan no existe). Añadir `esSuspendido(plan)` = «estado == ACTIVO && activo.estado ==
  DE_BAJA».
- [X] T009 Implementar `checklistVigente(tipoActivoId)` en
  `BE/planes/servicio/ChecklistService.java` (vigentes por `posicion`)
- [X] T010 [P] Sustituir las implementaciones provisionales:
  - `BE/planes/servicio/PlanesActivosActivoPlanes.java` → `countByActivoIdAndEstado(id,
    ACTIVO)`.
  - `BE/planes/servicio/VerificadorUsoActivoPlanes.java` → `existsByActivoId(id)`.

  Actualizar sus comentarios: ya no son provisionales.
- [X] T011 Ejecutar `BT/activos/*Test` (regresión de spec-001) y ajustar las pruebas que
  dependieran del `true` o del 0 provisionales sin `@MockitoBean`

**Punto de control**: `ServiciosPublicosPlanesTest` y `activos/*Test` en verde. spec-003 ya
puede usar `planesActivos()` y `checklistVigente()`, y Francisco puede retirar en spec-005 los
mocks de `PlanesService`.

---

## Fase 3: Escenario 1 — Definir un plan por tiempo (P1) 🎯 MVP

**Objetivo**: el planificador crea planes por tiempo sobre activos operativos y ve su próxima
intervención.

**Prueba independiente**: crear un plan cada 30 días con inicio mañana y comprobar que la
próxima intervención prevista es mañana.

### Pruebas del Escenario 1 (escribir primero; deben FALLAR)

- [X] T012 [P] [US1] Prueba **HU-02-CA1** en `BT/planes/PlanesTiempoHorasTest.java`:
  `POST /api/planes` TIEMPO, 30 días, inicio mañana, 2 h, MEDIA → 201 con estado ACTIVO,
  `proximaFecha` = mañana, `horasReferencia` nula y `suspendido=false`. También: con un tipo
  sin checklist → `avisos` «no tiene checklist»; con checklist → sin `avisos`; fecha de inicio
  pasada → se acepta y la `proximaFecha` es esa fecha (casos límite).
- [X] T013 [P] [US1] Prueba **HU-02-CA2** en `BT/planes/PlanesTiempoHorasTest.java`, cada caso
  → 400 `VALIDACION` con el campo en `campos` y nada guardado:
  - intervalo 0, −5 o 1,5;
  - descripción vacía;
  - sin tipo, sin duración o sin prioridad;
  - TIEMPO sin fecha de inicio.

  Con intervalo `"abc"` → 400 (cuerpo ilegible).
- [X] T014 [P] [US1] Prueba **HU-02-CA3** en `BT/planes/PlanesTiempoHorasTest.java`: activo
  DE_BAJA → 409 «está dado de baja» y ningún plan creado; activo EN_AVERIA → 201
- [X] T015 [P] [US1] Prueba **HU-02-CA17** en `BT/planes/PlanesTiempoHorasTest.java`, cada caso
  → 400 con el límite en el mensaje del campo:
  - TIEMPO con intervalo 3.651 (3.650 se acepta);
  - HORAS con intervalo 100.001 (100.000 se acepta);
  - duración 0, 40,01 o 2,555 (40 se acepta).

### Implementación del Escenario 1

- [X] T016 [US1] Crear `BE/planes/servicio/GestionPlanesService.java` con:
  - `crear(PlanEntrada)` (plan §1): `ActivosService.exigirNoDeBaja`, `ReglasPlan`, TIEMPO con
    `fechaInicio` y `horasReferencia=null`, HORAS con `horasReferencia = activo.horasUso` y
    `fechaInicio=null`, estado ACTIVO, y `ConAvisos` si `checklistVigente(tipo)` está vacío.
  - `listarPorActivo(activoId)`: 404 si el activo no existe (`ActivosService.obtener`);
    ordena ACTIVO antes que INACTIVO y después por próxima intervención.
  - `detalle(id)`: 404, con el checklist vigente del tipo.
  - El mapeo a `PlanDto` usa `PlanesService.proximaIntervencion` y `esSuspendido`.
- [X] T017 [US1] Crear `BE/planes/web/PlanesController.java` con `GET /api/planes?activoId=`,
  `GET /api/planes/{id}` y `POST /api/planes` (201 con `avisos` si los hay). Lleva
  `@PreAuthorize("hasRole('PLANIFICADOR')")` en cada método y `@Valid` en la entrada.
- [X] T018 [P] [US1] Crear `FE/api/planes.js` con las llamadas de `contracts/02-planes.md` y de
  `contracts/01-activos.md` §Lecturas:
  - planes: listar, detalle, crear, modificar, desactivar, activar;
  - checklist: obtener, añadir, modificar, retirar, reordenar;
  - lecturas: listar y registrar.
- [X] T019 [P] [US1] Crear `FE/modulos/planes/utilidades.js`:
  - textos de la próxima intervención («en 3 días», «hoy», «vencido hace 2 días», «faltan 250
    h», «vencido por 10 h»);
  - etiquetas de estado con color: verde Activo, gris Inactivo, naranja «Suspendido: activo de
    baja»;
  - iconos según la periodicidad.
- [X] T020 [US1] Crear `FE/modulos/planes/FormularioPlan.jsx`, un `Modal` con `Form`:
  - descripción;
  - `Segmented` Tiempo/Horas;
  - intervalo con `InputNumber` entero (`precision=0`), mínimo 1 y máximo 3.650 o 100.000
    según el tipo;
  - `DatePicker` de fecha de inicio solo en Tiempo; en Horas, el texto «Se tomarán N h del
    activo como referencia»;
  - duración (`precision=2`, mínimo 0,01, máximo 40);
  - prioridad con `Select` (Alta, Media, Baja).

  Los errores de `campos` del backend se muestran en cada campo y los `avisos` con
  `message.warning`.
- [X] T021 [US1] Crear `FE/modulos/planes/PlanesPagina.jsx`:
  - `Select` con búsqueda de activos (`GET /api/activos?incluirBaja=true`; muestra código,
    nombre y estado).
  - `Card` de cabecera del activo: tipo, línea y estado con `Tag`, y horas de uso con
    `Statistic`.
  - Rejilla responsive (`Row`/`Col` `xs=24 md=12 xl=8`) de `Card` por plan: icono de
    periodicidad, descripción, intervalo, prioridad, etiqueta de estado y próxima
    intervención (en planes por horas, una barra `Progress` del consumo del intervalo).
  - Botón «Nuevo plan», oculto si el activo está de baja.
  - Estado vacío con `Empty`.
- [X] T022 [US1] Añadir `'/planes': PlanesPagina, // spec-002` al mapa `PAGINAS` de
  `FE/componentes/PaginaDeOpcion.jsx`; `FE/App.jsx` no se toca
- [X] T023 [P] [US1] Crear `FE/modulos/planes/FormularioPlan.test.jsx`: muestra la fecha de
  inicio solo en Tiempo; los errores de `campos` (intervalo, duración) aparecen en su campo;
  el aviso de «sin checklist» se muestra tras guardar

**Punto de control**: V1, V2, V4 y V5 del quickstart; pruebas de US1 en verde.

---

## Fase 4: Escenario 2 — Plan por horas de uso y lecturas de contador (P1)

**Objetivo**: planes por horas que toman como referencia las horas del activo; lecturas de
contador que recalculan las horas restantes.

**Prueba independiente**: crear un plan cada 500 h sobre un activo con 1.200 h, registrar una
lectura de 1.450 h y comprobar que faltan 250 h.

### Pruebas del Escenario 2 (escribir primero; deben FALLAR)

- [X] T024 [P] [US2] Prueba **HU-02-CA4** en `BT/planes/PlanesTiempoHorasTest.java`: activo
  con 1.200 h, plan HORAS cada 500 h con `fechaInicio` informada → 201 con
  `horasReferencia=1200`, `proximasHoras=1700`, `horasRestantes=500` y `fechaInicio` nula
- [X] T025 [P] [US2] Prueba **HU-02-CA5** en `BT/planes/LecturasContadorTest.java`: como
  planificador y como técnico, `POST /api/activos/{id}/lecturas {valorHoras:1450}` → 201
  `{horasUso:1450}`. El plan de CA4 da `horasRestantes=250` y `GET .../lecturas` devuelve
  primero la más reciente, con fecha y nombre del usuario.
- [X] T026 [P] [US2] Prueba **HU-02-CA6** en `BT/planes/LecturasContadorTest.java`: con 1.450
  h, lectura de 1.300 → 400 «el contador no puede disminuir» y las horas no cambian. Además,
  con el activo DE_BAJA → 409 (contrato 01).
- [X] T027 [P] [US2] Prueba **HU-02-CA15** en `BT/planes/LecturasContadorTest.java`: dos
  planes HORAS (500 y 2.000 h, referencia 1.200) y una lectura de 1.450 → 250 h y 1.750 h
  restantes en `GET /api/planes?activoId=`
- [X] T028 [P] [US2] Prueba **HU-02-CA16** en `BT/planes/LecturasContadorTest.java`. Simula el
  cierre de spec-005 en una transacción: `LecturasContadorService.registrar(1680)` +
  `PlanesService.registrarEjecucion(plan, hoy, 1680)` → referencia 1.680 y próxima 2.180.
  Sin lectura (`null`) → la referencia son las `horasUso` actuales.
- [X] T029 [P] [US2] Prueba **HU-02-CA18** en `BT/planes/LecturasContadorTest.java`: una
  lectura igual a la última → 201 y queda registrada; 1.450,555 → 400; 10.000.000 → 400;
  9.999.999 → 201

### Implementación del Escenario 2

- [X] T030 [US2] Implementar en `BE/activos/servicio/LecturasContadorService.java` (plan §4):
  - `registrar(activoId, horas, usuario)`, `@Transactional`:
    - bloqueo con `findByIdParaActualizar` (T005); 404 si no existe;
    - 409 si DE_BAJA;
    - 400 si `horas < horasUso` (`valorHoras` «≥ última lectura»), si pasa de 9.999.999 o si
      tiene más de 2 decimales;
    - añade la `LecturaContador(ahora, horas, usuario.id)` y pone `horasUso = horas`.
  - `listar(activoId)`: más reciente primero.

  La validación numérica de la lectura vive solo en `activos`: `activos` no puede usar
  `ReglasPlan` porque está en `planes` (grafo R9; analyze I3).
- [X] T031 [US2] Crear `BE/activos/web/LecturasController.java`:
  - `GET /api/activos/{id}/lecturas` → `[{fechaHora, valorHoras, usuario}]`. Para el nombre
    del usuario hace falta un método de lectura por id en `UsuariosService`, que hoy no existe.
    Es un **cambio de base común PENDIENTE de acordar con Francisco** (analyze U1). Mientras
    no se acuerde, `usuario` es `{id}` y el frontend muestra «Usuario n.º id»;
  - `POST /api/activos/{id}/lecturas {valorHoras}` → 201 `{horasUso}`, registrando con
    `UsuariosService.usuarioActual()`;
  - `@PreAuthorize("hasAnyRole('PLANIFICADOR','TECNICO')")` en los dos.
- [X] T032 [US2] Crear `FE/modulos/activos/LecturasActivo.jsx`, la sección «Horas de uso» de
  la ficha:
  - `Statistic` con las horas actuales;
  - formulario con `InputNumber` (`precision=2`, mínimo = horas actuales, máximo 9.999.999),
    oculto si el activo está de baja;
  - `Table` de las últimas lecturas (fecha, valor, usuario);
  - errores del backend con `message.error`.

  Integrarla en `FE/modulos/activos/FichaActivo.jsx`, visible solo para PLANIFICADOR y
  TECNICO, y refrescar las horas de la ficha tras registrar.
- [X] T033 [US2] Completar `FE/modulos/planes/PlanesPagina.jsx` y `FormularioPlan.jsx` para los
  planes por horas: referencia, próximas horas, horas restantes y `Progress` (verde, naranja
  si faltan ≤ 10 % del intervalo, rojo si está vencido)
- [X] T034 [P] [US2] Crear `FE/modulos/activos/LecturasActivo.test.jsx`: registrar una lectura
  actualiza las horas; el 400 «no puede disminuir» se muestra; la sección no aparece para
  ADMIN_DATOS_MAESTROS ni con el activo de baja (formulario oculto)

**Punto de control**: V3, V12, V13 y V18 del quickstart; pruebas de US2 en verde.

---

## Fase 5: Escenario 5 — Control de acceso (P1)

**Objetivo**: solo el planificador consulta y gestiona planes y checklists; lecturas solo para
planificador y técnico.

**Prueba independiente**: con técnico, fiabilidad y administrador, cada endpoint de planes y
checklists da 403 y la BD no cambia.

- [X] T035 [P] [US5] Prueba **HU-02-CA12** en `BT/planes/PermisosPlanesTest.java`: para
  TECNICO, RESPONSABLE_FIABILIDAD y ADMIN_DATOS_MAESTROS dan 403 `ACCESO_DENEGADO`, y el número
  de planes y puntos y sus datos no cambian:
  - `POST /api/planes`, `PUT /api/planes/{id}`, `…/desactivacion`, `…/activacion`;
  - `POST`, `PUT` y `DELETE` de puntos y `PUT …/orden`.

  Sin sesión → 401.
- [X] T036 [P] [US5] Prueba **HU-02-CA21** en `BT/planes/PermisosPlanesTest.java`: los mismos
  tres roles reciben 403 en `GET /api/planes?activoId=`, `GET /api/planes/{id}` y
  `GET /api/checklists/{tipoActivoId}`; el planificador, 200
- [X] T037 [P] [US5] Prueba **HU-02-CA22** en `BT/planes/PermisosPlanesTest.java`:
  RESPONSABLE_FIABILIDAD y ADMIN_DATOS_MAESTROS reciben 403 en `POST` y `GET
  /api/activos/{id}/lecturas`, y `horasUso` no cambia; TECNICO y PLANIFICADOR, 201
- [X] T038 [US5] Revisar que todos los métodos de `PlanesController`, `ChecklistsController` y
  `LecturasController` llevan `@PreAuthorize` (principio VI) y que el frontend no muestra
  «Planes», «Checklists» ni «Horas de uso» a otros roles (`menu.js` ya lo hace con las dos
  primeras)

**Punto de control**: V19 y V20 del quickstart; `PermisosPlanesTest` en verde.

---

## Fase 6: Escenario 4 — Mantener los planes (P2)

**Objetivo**: modificar, desactivar y activar planes; suspensión automática con el activo de
baja.

**Prueba independiente**: modificar el intervalo de un plan y desactivar otro.

### Pruebas del Escenario 4 (escribir primero; deben FALLAR)

- [X] T039 [P] [US4] Prueba **HU-02-CA9** en `BT/planes/PlanesTiempoHorasTest.java`: plan
  TIEMPO con última ejecución en D−70 y 90 días; `PUT` con 60 días → `proximaFecha` = D−10.
  También con un plan HORAS al cambiar de 500 a 300 h.
- [X] T040 [P] [US4] Prueba **HU-02-CA19** en `BT/planes/PlanesTiempoHorasTest.java`:
  - TIEMPO → HORAS cada 500 h con el activo a 1.200 h → `horasReferencia=1200`,
    `fechaInicio` nula y próxima a 1.700;
  - HORAS → TIEMPO sin fecha → 400 `campos.fechaInicio`; con fecha → `horasReferencia` nula;
  - un `PUT` con `activoId` distinto no cambia el activo.
- [X] T041 [P] [US4] Prueba **HU-02-CA20** en `BT/planes/PlanesTiempoHorasTest.java`: crea con
  `JdbcTemplate` una `orden_trabajo` PENDIENTE del plan, con su prioridad, duración y
  descripción. Tras un `PUT` que cambia intervalo, duración, prioridad y descripción, la
  orden conserva sus valores.
- [X] T042 [P] [US4] Prueba **HU-02-CA10** en `BT/planes/EstadoPlanesTest.java`:
  `…/desactivacion` → INACTIVO, el plan no aparece en `planesActivos()` y la orden PENDIENTE
  creada con `JdbcTemplate` sigue intacta; repetirlo → 200 (idempotente). `…/activacion` →
  ACTIVO.
- [X] T043 [P] [US4] Prueba **HU-02-CA11** en `BT/planes/PlanesTiempoHorasTest.java`:
  `GET /api/planes?activoId=` devuelve cada plan con tipo de periodicidad, intervalo, estado
  y próxima intervención; los ACTIVO van primero. Activo inexistente → 404.
- [X] T044 [P] [US4] Prueba **HU-02-CA13** en `BT/planes/EstadoPlanesTest.java`: con el activo
  dado de baja (`DELETE /api/activos/{id}` como admin; el activo tiene planes y no se borra):
  - el plan sigue ACTIVO con `suspendido=true`;
  - no aparece en `planesActivos()`;
  - `PUT` y `…/activacion` (de un plan INACTIVO) → 409 «el activo está dado de baja»;
  - `…/desactivacion` → 200.
- [X] T045 [P] [US4] Prueba **HU-02-CA14** en `BT/planes/EstadoPlanesTest.java`: tras la
  reactivación (`POST /api/activos/{id}/reactivacion`), el plan tiene `suspendido=false`,
  vuelve a `planesActivos()` y, con la última ejecución hace más de un intervalo,
  `proximaFecha` < hoy (vencido)

### Implementación del Escenario 4

- [X] T046 [US4] Añadir a `BE/planes/servicio/GestionPlanesService.java`:
  - `modificar(id, PlanEntrada)` (plan §5): 404; 409 si el activo está DE_BAJA; `ReglasPlan`;
    `activoId` ignorado. Paso a HORAS → `horasReferencia = activo.horasUso` y `fechaInicio =
    null`; paso a TIEMPO → `fechaInicio` obligatoria y `horasReferencia = null`; si sigue en
    HORAS, la referencia se conserva; conserva las últimas ejecuciones.
  - `desactivar(id)`: siempre permitido e idempotente.
  - `activar(id)`: 409 si el activo está DE_BAJA.
- [X] T047 [US4] Añadir a `BE/planes/web/PlanesController.java` `PUT /api/planes/{id}`,
  `POST /api/planes/{id}/desactivacion` y `POST /api/planes/{id}/activacion`, con
  `@PreAuthorize("hasRole('PLANIFICADOR')")`
- [X] T048 [US4] Completar `FE/modulos/planes/PlanesPagina.jsx`:
  - acciones por tarjeta: Editar (`FormularioPlan` en modo edición, sin cambiar el activo),
    Desactivar (`Popconfirm`) y Activar;
  - con el activo de baja, solo Desactivar y la etiqueta naranja «Suspendido: activo de
    baja»;
  - interruptor «Mostrar inactivos» (encendido por defecto).
- [X] T049 [P] [US4] Crear `FE/modulos/planes/PlanesPagina.test.jsx`: lista las tarjetas con
  sus etiquetas (Activo, Inactivo, Suspendido); con el activo de baja no se ofrecen «Nuevo
  plan», «Editar» ni «Activar»; desactivar refresca el estado

**Punto de control**: V6–V9, V14 y V15 del quickstart; pruebas de US4 en verde.

---

## Fase 7: Escenario 3 — Checklist por tipo de activo (P2)

**Objetivo**: checklist ordenado por tipo, con puntos críticos, que se ve en los planes y cuyos
cambios solo afectan a las órdenes futuras.

**Prueba independiente**: añadir tres puntos al checklist de un tipo, reordenarlos y ver el
checklist desde el plan de un activo de ese tipo.

### Pruebas del Escenario 3 (escribir primero; deben FALLAR)

- [X] T050 [P] [US3] Prueba **HU-02-CA7** en `BT/planes/ChecklistTest.java`:
  - añadir tres puntos (uno crítico) → posiciones 1, 2 y 3;
  - `PUT …/orden` con [3, 1, 2] → `GET /api/checklists/{tipo}` en ese orden;
  - `GET /api/planes/{id}` de un plan de un activo de ese tipo muestra el mismo checklist;
  - una lista con ids que faltan, sobran o son de otro tipo → 400;
  - texto vacío → 400 `campos.texto`;
  - tipo inexistente → 404.
- [X] T051 [P] [US3] Prueba **HU-02-CA8** en `BT/planes/ChecklistTest.java`. Prepara con
  `JdbcTemplate` una orden y su `orden_checklist` copiada del checklist. Al modificar el texto
  de un punto y retirar otro:
  - las filas de `orden_checklist` no cambian (SC-003);
  - el retirado queda con `vigente=false` y sale de `checklistVigente`;
  - las posiciones vigentes se renumeran 1…n.

  Un punto de otro tipo → 404.

### Implementación del Escenario 3

- [X] T052 [US3] Añadir a `BE/planes/servicio/ChecklistService.java` (plan §8):
  - `listar(tipoId)`: 404 si el tipo no existe. Se comprueba con el método público
    `CatalogoService.tipos()` de `activos` (servicio, no repositorio: lo permiten el principio
    II y `ArquitecturaModularTest`; sin cambiar firmas, analyze I2).
  - `anadir(tipoId, entrada)`: `posicion = máx + 1`.
  - `modificar(tipoId, puntoId, entrada)`: 404 si el punto no es del tipo o no está vigente.
  - `retirar(tipoId, puntoId)`: `vigente=false` y renumeración.
  - `reordenar(tipoId, ids)`: deben ser exactamente los vigentes; posiciones 1…n.

  Todos `@Transactional` y validados con `PuntoEntrada`.
- [X] T053 [US3] Crear `BE/planes/web/ChecklistsController.java` con
  `GET /api/checklists/{tipoActivoId}`, `POST …/puntos` (201), `PUT …/puntos/{puntoId}`,
  `DELETE …/puntos/{puntoId}` (204) y `PUT …/orden`, con
  `@PreAuthorize("hasRole('PLANIFICADOR')")` en cada método
- [X] T054 [US3] Crear `FE/modulos/planes/ChecklistsPagina.jsx`:
  - `Select` de tipo (`GET /api/tipos-activo`);
  - `Card` con la lista numerada de puntos: `Tag` rojo «Crítico» con icono, botones
    subir/bajar (llaman a `…/orden`), edición en `Modal` (texto + `Switch` crítico) y retirada
    con `Popconfirm`, que avisa de que las órdenes ya generadas conservan su checklist;
  - formulario «Añadir punto»;
  - estado vacío con `Empty`.

  Añadir `'/checklists': ChecklistsPagina, // spec-002` a `FE/componentes/PaginaDeOpcion.jsx`.
  Mostrar también el checklist en el detalle de un plan desde `PlanesPagina.jsx` (`Drawer` o
  sección desplegable).
- [X] T055 [P] [US3] Crear `FE/modulos/planes/ChecklistsPagina.test.jsx`: muestra los puntos
  en orden con la etiqueta de crítico; «subir» envía el nuevo orden; retirar pide
  confirmación

**Punto de control**: V10 y V11 del quickstart; pruebas de US3 en verde.

---

## Fase 8: Cierre y validación

- [X] T056 Ejecutar en contenedores el backend completo (incluido `ArquitecturaModularTest`:
  `planes` solo usa `activos` y `usuarios`, y `activos` no usa `planes`) y el frontend (Vitest,
  `vite build` y `oxlint`); todo en verde
- [X] T057 Recorrer `specs/002-planes-preventivos/quickstart.md` §3 (V1–V20) en el navegador y
  anotar las desviaciones en la guía o en la spec. Medir **SC-001** (cronometrar el alta
  completa de un plan por tiempo y otro por horas: < 2 min cada uno) y comprobar **SC-002**
  (en los planes PL-1…PL-8 de los datos de ejemplo, la próxima intervención coincide con la
  §4.3 de `data-model.md`). Anotar los resultados en el quickstart.
  **Nota (2026-11-05)**: pendiente: recorrido en navegador del usuario. La parte por API se hizo
  en el converge (20/20, `memoria/04-converge-spec-002.md` §3.1).
  **Hecha (2026-11-19; anotada el 2026-11-20)**: recorrido N1–N12 en el navegador con
  Playwright contra `main` `35f228e`: **11/12 OK**. El único fallo, N10 (desplazamiento
  horizontal a 390 px por el `Sider` del `Layout` común, no de spec-002), pasa a **OK tras la
  PR #13**. SC-001: alta por tiempo 0,8 s y por horas 0,7 s (automatizado, no cronometraje
  humano). SC-002: cubierto por API en §3.1. Sin errores de JavaScript en la consola. Detalle
  en `memoria/04-converge-spec-002.md` §3.2 y en el quickstart §5.
- [X] T058 Avisar a Francisco (en `memoria/cambios-base-comun-izan.md` y en la PR) de lo que
  afecta a sus specs:
  - `PlanesService.registrarEjecucion` y `LecturasContadorService.registrar` ya son reales y
    puede retirar sus `@MockitoBean` en spec-005;
  - una `lecturaHoras` del cierre fuera de los límites, o inferior a la última, se rechaza con
    400;
  - `registrarEjecucion` funciona con el activo de baja;
  - la regla de suspensión de los planes de activos de baja.
- [X] T059 Marcar el estado real de todas las tareas de este fichero, cambiar el `Estado` de
  `spec.md` a «Implementado» y abrir la PR de `spec-002` → `main` con la trazabilidad criterio
  → tarea → prueba; espera la revisión de Francisco (principio VII)
  **Hecha**: la PR #1 fusionó `spec-002` en `main` el 2026-11-05 (`d292cbe`); marcada y
  `spec.md` en «Implementado» el 2026-11-19.

---

## Estado de la implementación (2026-11-05; actualizado el 2026-11-20)

- **2026-11-20**: anotada T057 (recorrido en el navegador, 11/12 y N10 OK tras la PR #13) →
  **61/61**; spec-002 no tiene tareas abiertas.
- **2026-11-19**: hechas T059, T060 y T061 → **60/61**; solo queda **T057** (recorrido en el
  navegador). Las notas de abajo sobre `horasUltimaEjecucion` y `usuario: {id}` son del
  2026-11-05: el plan §5 ya recoge lo primero (T061) y las lecturas devuelven
  `usuario: {id, nombre}` (T060, con U1 aplicado en la base común).

- **Hechas**: T001–T056 y T058 (57/59). Pruebas en contenedores:
  - backend 83/83 (30 nuevas de spec-002: `ServiciosPublicosPlanesTest` 6,
    `PlanesTiempoHorasTest` 10, `LecturasContadorTest` 5, `EstadoPlanesTest` 3, `ChecklistTest` 3,
    `PermisosPlanesTest` 3), con la regresión de spec-001 (53) y `ArquitecturaModularTest` en verde;
  - frontend 33/33 (13 nuevas: `FormularioPlan` 3, `PlanesPagina` 3, `ChecklistsPagina` 3,
    `LecturasActivo` 4);
  - `vite build` correcto y `oxlint` sin avisos en el código de spec-002 (queda uno anterior en
    el fichero común `FE/auth/AuthContext.jsx`).
- **Pendientes**: T057 (recorrido del quickstart en el navegador y cronometraje de SC-001; el
  recorrido por API se hace en `/speckit-converge`) y T059 (PR a `main`; sin commits por
  decisión del usuario).
- **TDD**: las pruebas se escribieron por escenario junto con el código y pasaron a la primera,
  así que no se llegó a ver su fallo previo. El «antes» se comprueba en el converge, ejecutando
  las mismas pruebas sobre `HEAD`, donde el módulo solo tenía stubs.
- **Desviaciones respecto al plan** (sin efecto en contratos ni base común):
  - `ReglasPlan` es una clase de utilidades estática (no un bean).
  - `PlanesDtos.ActivoResumen` repite el formato del contrato 01, porque el
    `ActivoResumen.de` de `activos.web` es privado de su paquete.
  - `LecturasContadorService.registrar` sigue devolviendo `void` (firma de la Fase 0 que simula
    spec-005); se añade `horasUso(activoId)` para la respuesta del `POST`.
  - Al cambiar la periodicidad de un plan se **descarta `horasUltimaEjecucion`**. El plan §5
    decía que se conservaba, pero entonces un plan HORAS → TIEMPO → HORAS seguiría usando la
    referencia antigua y no las horas actuales del activo, como pide HU-02-CA19.
    `fechaUltimaEjecucion` sí se conserva.
  - El listado de planes ordena ACTIVO → INACTIVO, después TIEMPO antes que HORAS, por próxima
    fecha u horas restantes y por id.
  - Las lecturas devuelven `usuario: {id}` y la ficha muestra «Usuario n.º id» mientras siga
    pendiente U1 (cambio de base común por acordar con Francisco).

## Dependencias y orden de ejecución

### Dependencias de fase

- **Fase 1**: sin dependencias.
- **Fase 2**: depende de la 1; bloquea las siguientes. Desbloquea spec-003 y spec-005.
- **Fase 3 (US1)**: depende de la 2. Es el MVP.
- **Fase 4 (US2)**: depende de la 3 (alta de planes y `PlanesPagina`). Lecturas (T030–T032) se
  pueden hacer tras la Fase 2.
- **Fase 5 (US5)**: depende de que existan los endpoints que prueba (fases 3, 4, 6 y 7); sus
  pruebas se pueden escribir antes y ampliarse.
- **Fase 6 (US4)**: depende de la 3.
- **Fase 7 (US3)**: depende de la 2 (`checklistVigente`); el detalle del plan con checklist
  depende de la 3.
- **Fase 8**: depende de las fases 3–7.

### Dentro de cada fase

1. Pruebas del escenario (deben fallar).
2. Backend: repositorio → servicio → controlador.
3. Frontend: api → página → rutas → pruebas de componente.
4. Punto de control en verde antes de pasar.

### Oportunidades de paralelismo

- En paralelo: T002, T003 y T006–T007 en la Fase 2, y T010 tras T004.
- Dentro de su fase: T012–T015, T024–T029, T035–T037, T039–T045 y T050–T051.
- Backend y frontend de un mismo escenario, una vez fijados los DTO (T002, T018).
- US3 (Fase 7) en paralelo con US1/US2, porque solo comparte `PaginaDeOpcion.jsx`.

### Ejemplo de paralelismo (Escenario 1)

```text
T012 HU-02-CA1 · T013 HU-02-CA2 · T014 HU-02-CA3 · T015 HU-02-CA17
→ T016 GestionPlanesService → T017 PlanesController ‖ T018 FE/api/planes.js · T019 utilidades
→ T020 FormularioPlan → T021 PlanesPagina → T022 PaginaDeOpcion → T023
```

## Estrategia de implementación

### MVP (servicios públicos + Escenario 1)

1. Fases 1 y 2: fundamentos, servicios públicos e interfaces reales (desbloquean spec-003 y
   los mocks de spec-005).
2. Fase 3: planes por tiempo con su página.
3. **PARAR Y VALIDAR**: V1, V2, V4 y V5 con `planificador` en el navegador, y
   `PlanesTiempoHorasTest` en verde.
4. Fases 4–7 por prioridad (P1: horas y permisos; P2: mantenimiento y checklist).
5. Fase 8: batería completa, quickstart y PR.

## Notas

- Ningún otro módulo usa los repositorios de `planes`: todo pasa por `PlanesService` y
  `ChecklistService` (principio II).
- **Comprobar la existencia del tipo de activo** (T052): `planes` no puede usar
  `TipoActivoRepository`. Usa el método público `CatalogoService.tipos()` del módulo `activos`
  (Izan): no cambia ninguna firma ni la base común (analyze I2).
- **Nombre del usuario en las lecturas** (T031): necesita un método nuevo en `UsuariosService`
  (base común). Está **pendiente de acordar con Francisco** (analyze U1).
- Con los verificadores de `ordenes` (spec-003) y `averias` (spec-006) aún provisionales
  (`true`), retirar un activo sigue dándolo de baja aunque no tenga planes. El verificador real
  de `planes` no cambia ese comportamiento hasta que lleguen los otros.
- La copia del checklist en la orden (`orden_checklist`) la hace spec-003. Aquí solo se
  garantiza que modificar el checklist no toca las copias (pruebas con `JdbcTemplate`).

---

## Fase 9: Convergencia

Añadida por `/speckit-converge` el 2026-11-05 (registro en `memoria/04-converge-spec-002.md`).
Responsable: **Izan Ruzafa**. Revisión: **Francisco Torres**.

- [X] T060 Mostrar el nombre de quien registró cada lectura en `GET /api/activos/{id}/lecturas`
  (`usuario: {id, nombre}`) y en `FE/modulos/activos/LecturasActivo.jsx`. Usa el método de
  lectura por id de `UsuariosService`, que antes hay que **acordar con Francisco** y aplicar en
  la base común (analyze U1); añadir la comprobación del nombre a `LecturasContadorTest` (CA5).
  Origen: contracts/01-activos.md §Lecturas y plan §4 (partial). **Hecha el 2026-11-19**: U1
  aceptado por Francisco ese día; `UsuariosService.obtener(id)`, el controlador lee cada
  usuario una sola vez por petición, la ficha muestra el nombre y lo comprueban
  `LecturasContadorTest` (CA5) y `LecturasActivo.test.jsx` (CA5).
- [X] T061 Actualizar `specs/002-planes-preventivos/plan.md` §Decisiones 5 para que diga que
  `horasUltimaEjecucion` se descarta al cambiar la periodicidad, como hace
  `GestionPlanesService.modificar` (lo exige HU-02-CA19). Origen: plan §5 (partial).
  **Hecha el 2026-11-19.**

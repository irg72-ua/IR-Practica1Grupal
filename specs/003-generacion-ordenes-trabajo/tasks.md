---
description: "Tareas de spec-003 — Generación automática y reajuste de órdenes de trabajo (HU-03)"
---

# Tareas: spec-003 — Generación automática y reajuste de órdenes de trabajo (HU-03)

**Entrada**: `specs/003-generacion-ordenes-trabajo/` (`spec.md` clarificado, `plan.md`,
`quickstart.md`) y la base común (`contracts/03-ordenes.md`, `contracts/00-convenciones-api.md`,
`data-model.md` §«Módulo ordenes», §PlanPreventivo y §4.3–4.4, `servicios-entre-modulos.md`,
`research.md` R7, R8, R9 y R11).

**Requisitos previos**: `plan.md` y `spec.md`. No hay `data-model.md` ni `contracts/` propios:
la entidad y las tablas existen desde la Fase 0 (V1). Los cambios de base común **B1–B6** del
clarify se dan por aceptados de forma **provisional**: el código se hace como si estuvieran
aplicados, pero `specs/000-base-comun/` no se toca hasta la **Fase 7** (acuerdo con Francisco).

**Responsable**: Izan Ruzafa. **Revisión**: Francisco Torres (PR a `main`, principio VII).

**Pruebas**: sí, obligatorias (constitución, principio V). Cada criterio `HU-03-CAn` tiene al
menos una prueba con su id en el `@DisplayName`/`it(...)` y en el nombre del método
(`hu03_caN_…`). Todas se ejecutan **solo en contenedores** (R15). Las pruebas de integración
extienden `PruebaOrdenes` (que extiende `PruebaIntegracion`) y NO usan los datos de ejemplo
(R6): cada una crea sus datos y se revierte. Reloj fijo: **hoy = miércoles 2026-11-11**.

**Dependencias con otras specs**: necesita spec-001 y spec-002 (ya en `main`:
`ActivosService`, `PlanesService.planesActivos()`, `proximaIntervencion()`,
`ChecklistService.checklistVigente()`, `UsuariosService.tecnicosActivos()`). spec-004
(Francisco, sin fusionar) toca `OrdenTrabajoRepository`, crea `OrdenResumen`/`OrdenDetalle` y
modifica `App.jsx` y `test/setup.js`: spec-003 **no** toca ninguno de esos ficheros (plan,
decisión 13 y tabla de ficheros comunes). spec-005 y spec-006 consumen los métodos públicos de
`OrdenesService` que se implementan aquí.

## Formato: `[ID] [P?] [USn] Descripción`

- **[P]**: se puede hacer en paralelo (ficheros distintos, sin dependencias pendientes).
- **[USn]**: escenario n de `spec.md`:
  - US1: generación automática de órdenes preventivas (P1).
  - US2: revisar y reajustar órdenes viendo la carga (P1).
  - US3: estados y permisos (P2).
- Abreviaturas de rutas:
  - **`BE/`** = `backend/src/main/java/es/ua/si12/mantenimiento/`
  - **`BT/`** = `backend/src/test/java/es/ua/si12/mantenimiento/`
  - **`FE/`** = `frontend/src/`

## Reglas para quien ejecute las tareas

- Todo comando de compilación o prueba se lanza en contenedores (constitución, R15). Por
  ejemplo: `docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest=GeneracionOrdenesTest`.
- Orden: pruebas del escenario (deben fallar) → backend → frontend → punto de control.
- Mensajes de error y textos en español (principio I). Errores con las excepciones de
  `BE/comun/error/`: `EntradaInvalidaException` (400 con `campos`), `NoEncontradoException`
  (404) y `ConflictoEstadoException` (409). Avisos que no bloquean en `avisos: ["…"]`
  (`contracts/00` §4).
- `ordenes` solo usa `planes` (`PlanesService`, `ChecklistService`), `activos`
  (`ActivosService`) y `usuarios` (`UsuariosService`); nunca los repositorios de otro módulo
  (principio II, `ArquitecturaModularTest`).
- Todos los servicios de `ordenes` usan el `Clock` común (`LocalDate.now(clock)`), nunca
  `LocalDate.now()`.
- **Ficheros comunes**: solo se modifica `FE/componentes/PaginaDeOpcion.jsx` (2 líneas). **No**
  se tocan `FE/App.jsx`, `FE/test/setup.js`, `FE/componentes/menu.js`, `Layout.jsx`, el tema
  global, `BE/comun/**`, `application.yml`, `docker-compose.yml`, `BE/ordenes/repositorio/OrdenTrabajoRepository.java`
  ni se crean `BE/ordenes/web/OrdenResumen.java` u `OrdenDetalle.java`.
- Interfaz cuidada con Ant Design (tarjetas, etiquetas de color, iconos, barras de ocupación,
  estadísticas, diseño responsive) según el plan, decisión 14.

---

## Fase 1: Preparación

- [X] T001 Confirmar en la rama `spec-003` (al día con `main` = `d292cbe`) que existen:
  - `BE/ordenes/dominio/` con `OrdenTrabajo` (setters de fecha, técnico, duración, estado,
    motivo y fecha de cancelación; `version`), `PuntoChecklistOrden`, `EstadoOrden`,
    `TipoOrden`; `BE/ordenes/servicio/OrdenesService.java` con las firmas de la Fase 0 que
    lanzan `UnsupportedOperationException`; `OrdenesAbiertasActivoOrdenes` (0) y
    `VerificadorUsoActivoOrdenes` (`true`) provisionales.
  - En `backend/src/main/resources/db/migration/V1__esquema_base.sql`: `orden_trabajo` (con los
    `CHECK` «preventiva ⇔ plan; correctiva ⇔ avería» y «CANCELADA ⇒ motivo y fecha»),
    `orden_checklist` y `ux_orden_plan_abierta ON orden_trabajo (plan_id) WHERE estado IN
    ('PENDIENTE','EN_CURSO')`.
  - `app.generacion.automatica` en `backend/src/main/resources/application.yml` (`false` por
    defecto; `true` en el contenedor `backend` y `false` en `backend-test`).
  - La ruta `/ordenes` («Órdenes y carga», solo PLANIFICADOR) en `FE/componentes/menu.js`.

## Fase 2: Fundamentos del módulo `ordenes`

**Prueba independiente**: la compilación y `ArquitecturaModularTest` siguen en verde y
`ServiciosPublicosOrdenesTest` pasa.

- [X] T002 [P] Crear `BE/ordenes/web/OrdenesDtos.java` con records que reproducen **exactamente**
  el JSON de `contracts/03-ordenes.md` (plan, decisión 13):
  - `OrdenResumenDto {id, tipo, descripcion, prioridad, estado, fechaProgramada,
    duracionEstimadaHoras, retrasada, tecnico:{id,nombreCompleto}|null, activo:{id, codigo,
    nombre, ubicacion, linea:{id,nombre}, planta:{id,nombre}}, activoDeBaja}`.
    - `retrasada = estado ∈ {PENDIENTE, EN_CURSO} ∧ fechaProgramada < hoy`.
    - `activoDeBaja = activo.estado == DE_BAJA` (B3).
  - `OrdenDetalleDto` = resumen + `{planId, motivoCancelacion, checklist:[{posicion, texto,
    critico}], repuestosActivo:[RepuestoDto], averia:{id, descripcion, gravedad,
    fechaDeteccion, estado}|null}`.
  - Entradas:
    - `ReajusteEntrada {fechaProgramada?, tecnicoId?, duracionEstimadaHoras?}`, con
      `BigDecimal` en la duración.
    - `CancelacionEntrada {motivo}`, con `@NotBlank` y `@Size(max=255)`.
  - Salidas:
    - `CargaTecnicoDto {tecnico:{id,nombreCompleto}, horasProgramadas, capacidad, porcentaje,
      numOrdenes}`.
    - `ResultadoGeneracionDto {ordenesCreadas:[OrdenResumenDto], planesRevisados,
      planesConOrdenAbierta, avisos}` (B5).
  - Método estático `desde(OrdenTrabajo, LocalDate hoy)` para montar cada DTO.
- [X] T003 [P] Crear `BE/ordenes/repositorio/GestionOrdenesRepository.java`
  (`extends Repository<OrdenTrabajo, Long>`; **no** modificar `OrdenTrabajoRepository`, que
  toca spec-004) con:
  - `findById` y `buscarConActivo(id)` (`JOIN FETCH` activo → línea → planta, y avería).
  - `planesConOrdenAbierta(): List<Long>` (`plan_id` de las PENDIENTE/EN_CURSO).
  - `insertarPreventivaSiNoHayAbierta(...)`: sentencia nativa `INSERT INTO orden_trabajo
    (tipo, activo_id, plan_id, descripcion, prioridad, fecha_programada,
    duracion_estimada_horas, tecnico_id, estado, fecha_creacion, version) VALUES
    ('PREVENTIVA', …, 'PENDIENTE', …, 0) ON CONFLICT (plan_id) WHERE estado IN
    ('PENDIENTE','EN_CURSO') DO NOTHING RETURNING id` → `Optional<Long>` (plan, decisión 2).
  - `insertarPuntoChecklist(ordenId, posicion, texto, critico)` (nativa).
  - `cargaPorTecnico(lunes, domingo)`: `tecnico.id`, `SUM(duracionEstimadaHoras)` y
    `COUNT`, con `estado = EN_CURSO OR (estado = PENDIENTE AND activo.estado <> DE_BAJA)`
    (B1), agrupado por técnico.
  - `buscar(desde, hasta, estados, tecnicoId, sinTecnico, Pageable)` con fetch de
    activo/línea/planta y orden `fechaProgramada` asc, prioridad desc (CRITICA > ALTA > MEDIA >
    BAJA), id.
  - `contarAbiertasDeActivo(activoId)`, `existePorActivo(activoId)` y
    `cerradasDeActivo(activoId, tipo, desde, hasta, Pageable)`.
  - **Hecho (2026-11-12)**: el `INSERT … ON CONFLICT … RETURNING id` funciona como `@Query` nativa (devuelve `List<Long>`), así que **no** hizo falta la alternativa con `JdbcTemplate` del plan §2. Se añadió `CargaFila` (record de la consulta agregada) y `flush()`.
- [X] T004 [P] Crear `BE/ordenes/servicio/ReglasOrden.java`, que valida un `ReajusteEntrada`
  frente a la orden y a `hoy` y lanza un único 400 `VALIDACION` con `campos` (clarify Q3; B6):
  - `fechaProgramada` fuera de [hoy, hoy + 365] → «la fecha debe estar entre hoy y dentro de
    365 días».
  - `duracionEstimadaHoras` ≤ 0, > 40 o con escala > 2 → «la duración debe ser mayor que 0 y
    como máximo 40 h, con 2 decimales».
  - Petición sin campos, o con todos los valores iguales a los actuales → «no hay cambios»
    (campo `general`).
  - El técnico lo valida `GestionOrdenesService` (T030).
  - **Desviación menor**: «no hay cambios» se devuelve como 400 con mensaje «No hay cambios que guardar.» y sin `campos` (no hay un campo concreto al que asociarlo).
- [X] T005 Crear `BT/ordenes/RelojFijoPruebas.java` y `BT/ordenes/PruebaOrdenes.java`
  (plan, decisión 9):
  - `RelojFijoPruebas`: clase de primer nivel con `@TestConfiguration` y `@Bean @Primary
    Clock relojFijo()` = `Clock.fixed(2026-11-11T08:00 Europe/Madrid)`, más la constante
    `HOY`. **No** anidarla en la clase base (Spring no la detectaría). No se toca
    `BE/comun/ClockConfig.java`.
  - `PruebaOrdenes`: abstracta, `extends PruebaIntegracion`, con
    `@Import(RelojFijoPruebas.class)`.
  - Utilidades, siguiendo el estilo de `BT/planes/PruebaPlanes.java`: crear planta, línea,
    tipo con checklist, activo (estado y horas), técnico (`capacidadSemanalHoras` y
    activo/inactivo), plan TIEMPO/HORAS (por servicio o repositorio de su módulo **solo
    desde la prueba**) y orden preventiva/correctiva con estado, fecha, duración y técnico.
- [X] T006 Implementar los métodos públicos de `BE/ordenes/servicio/OrdenesService.java`
  (plan, decisión 11) con el `Clock` común:
  - `crearCorrectiva(averia)` (spec-006): CORRECTIVA, activo y descripción de la avería
    (recortada a 255), `prioridad = Prioridad.valueOf(gravedad.name())`, `fechaProgramada =
    hoy`, duración 2 h, **sin técnico**, PENDIENTE, sin checklist.
  - `obtener(id)` → 404 «la orden no existe».
  - `marcarEnCurso(id)` → 409 si no está PENDIENTE; 409 «el activo está dado de baja» si su
    activo está `DE_BAJA` (**B4, provisional**).
  - `marcarCompletada(id)` → 409 si no está EN_CURSO.
  - `cerradasDeActivo(...)` → COMPLETADA y CANCELADA del activo, filtradas por tipo opcional
    y por `fechaProgramada` en [desde, hasta], de más reciente a más antigua.
- [X] T007 [P] Sustituir los provisionales por implementaciones reales:
  - `BE/ordenes/servicio/OrdenesAbiertasActivoOrdenes.java`: `contar` = PENDIENTE + EN_CURSO
    del activo.
  - `BE/ordenes/servicio/VerificadorUsoActivoOrdenes.java`: `tieneDatosAsociados` = ¿existe
    alguna orden del activo?
- [X] T008 Escribir `BT/ordenes/ServiciosPublicosOrdenesTest.java` (extiende `PruebaOrdenes`):
  - `HU-06-CA2`: `crearCorrectiva` (prioridad = gravedad, sin técnico, hoy, 2 h).
  - `obtener` (404).
  - `HU-05-CA1`: `marcarEnCurso` (409 si no está PENDIENTE). `HU-03-CA22`: 409 si el activo
    está de baja (B4).
  - `HU-05-CA2`: `marcarCompletada` (409 si no está EN_CURSO).
  - `cerradasDeActivo` (solo cerradas, filtros de tipo y fechas).
  - `HU-01-CA6`: `contar`. `HU-01-CA7`: el verificador (false sin órdenes, true con una
    cancelada).
- [X] T009 Punto de control: ejecutar `ServiciosPublicosOrdenesTest` y la regresión
  `es.ua.si12.mantenimiento.activos.*Test` en contenedores. Con el verificador real, las
  pruebas de retirada de spec-001 siguen en verde, porque el de `averias` aún devuelve `true`.

---

## Fase 3: Escenario 1 — Generación automática de órdenes preventivas (P1) 🎯 MVP

**Objetivo**: generar a diario o a mano una orden por plan dentro del horizonte, sin
duplicados, con prioridad, duración y checklist del plan, asignada al técnico de menor
ocupación.

**Prueba independiente**: con un plan por tiempo que vence en 3 días y otro que vence en 20,
lanzar la generación: solo se crea la orden del primero, asignada al técnico menos ocupado.

### Pruebas del Escenario 1 (escribir primero; deben FALLAR)

- [X] T010 [P] [US1] `BT/ordenes/GeneracionOrdenesTest.java` (extiende `PruebaOrdenes`; reloj
  2026-11-11):
  - `HU-03-CA1`:
    - Un plan TIEMPO con próxima 2026-11-14 crea una orden PENDIENTE con fecha 2026-11-14,
      el activo, la prioridad y la duración del plan.
    - El checklist se copia en orden y con `critico`; no se copian los puntos con
      `vigente=false`.
  - `HU-03-CA2`: un plan HORAS al que le faltan 40 h crea la orden con fecha 2026-11-11.
  - `HU-03-CA3`: una segunda generación no duplica; `planesConOrdenAbierta = 1`.
  - `HU-03-CA4`: no generan ni un plan con próxima 2026-12-01 ni un plan INACTIVO.
  - `HU-03-CA14`: cambiar la prioridad del plan MEDIA → ALTA no cambia la orden pendiente;
    tras cancelarla, la siguiente nace ALTA.
  - `HU-03-CA19`: con la próxima en 2026-11-18 y con 50,00 h restantes se generan; con
    2026-11-19 y con 50,01 h, no.
  - `HU-03-CA20`: con la próxima en 2026-11-01 y con −10 h restantes, la orden se programa
    el 2026-11-11.
  - `HU-03-CA21`: un plan ACTIVO de un activo `DE_BAJA` no genera.
  - `HU-03-CA24`: al registrar una lectura (`LecturasContadorService.registrar`) que deja
    30 h restantes no se crea ninguna orden; la siguiente generación crea la orden con fecha
    de hoy.
  - `HU-03-CA25`: con una orden pendiente y una lectura que deja ≤ 0 h, generar no crea otra
    y la existente conserva su fecha y su prioridad.
- [X] T011 [P] [US1] `BT/ordenes/AsignacionCargaTest.java` (extiende `PruebaOrdenes`):
  - `HU-03-CA5`: técnicos de 40 h con 10 h y 4 h → la orden va al de 4 h.
  - `HU-03-CA15`: A tiene 10/40 h y B 6/20 h → la orden va a A.
  - `HU-03-CA16`: si todos superarían el 100 %, la orden se asigna al menos ocupado y hay un
    aviso con su OT-id y su porcentaje.
  - `HU-03-CA17`: con 2 técnicos sin carga y 3 planes de la **misma duración** en la misma
    semana, las órdenes se reparten 2 y 1 (se cuenta el acumulado de la ejecución).
  - `SC-002`: con 3 técnicos de 40 h y 7 planes de duraciones distintas en la misma semana,
    la diferencia de carga entre el más y el menos cargado no supera la duración de la orden
    más larga.
  - Caso límite «sin ningún técnico activo»: solo hay un técnico inactivo → la orden se crea
    con `tecnico = null`, aparece en `GET /api/ordenes?sinTecnico=true` y hay un aviso
    «sin técnico» (prueba propia, petición del usuario).
  - Caso límite «empate»: con la misma ocupación, gana el de menos órdenes en la semana y,
    después, el primero por `nombreCompleto`.
  - Caso límite «correctivas»: una correctiva PENDIENTE de 8 h cuenta en la carga y desvía
    la asignación.
  - B1: una PENDIENTE de un activo `DE_BAJA` no cuenta; una EN_CURSO de ese activo sí.
  - Un técnico inactivo nunca recibe órdenes.
- [X] T012 [P] [US1] `BT/ordenes/ConcurrenciaGeneracionTest.java`: `@SpringBootTest` **sin**
  `@Transactional` (no extiende `PruebaIntegracion`). `@Import(RelojFijoPruebas.class)` y limpieza en
  `@AfterEach` con `JdbcTemplate` de todo lo creado, en orden inverso de claves foráneas.
  `HU-03-CA3 (concurrencia)`:
  - Datos ya confirmados: 3 planes en el horizonte.
  - Dos hilos (`CountDownLatch` para arrancar a la vez) llaman a
    `GeneracionOrdenesService.generar()`.
  - Esperado: ninguna excepción, exactamente 1 orden abierta por plan y
    `creadas₁ + creadas₂ = 3`; lo que uno no crea lo cuenta en `planesConOrdenAbierta`.
  - Y por la web: dos `POST /api/ordenes/generacion` en paralelo responden 200 (nunca 500).
- [X] T013 [P] [US1] `BT/ordenes/GeneracionProgramadaTest.java` (unitaria con
  `ApplicationContextRunner`, sin BD). `HU-03-CA1 (generación diaria, FR-001)`:
  - Con `app.generacion.automatica=true` existe el bean `GeneracionProgramada` y su método
    `@Scheduled(cron = "0 0 6 * * *", zone = "Europe/Madrid")` llama a `generar()` (mock).
  - Con `false`, o sin la propiedad, el bean no existe.

### Implementación del Escenario 1

- [X] T014 [US1] Crear `BE/ordenes/servicio/AsignacionTecnicos.java` (plan, decisión 3):
  - Se construye por ejecución con `tecnicosActivos()` y un mapa
    `semana → (tecnicoId → {horas, numOrdenes})`, cargado perezosamente con
    `GestionOrdenesRepository.cargaPorTecnico`.
  - `elegir(fechaProgramada, duracion)` devuelve el técnico (o vacío si no hay ninguno) y un
    aviso opcional. Criterio: mínima ocupación (`horas / capacidad`, `BigDecimal` escala 4
    `HALF_UP`), luego menos órdenes y luego `nombreCompleto`.
  - Si `(horas + duración) / capacidad > 1`, añade el aviso «OT-{id} asignada a {nombre}:
    {p} % de ocupación en la semana del {lunes dd/MM}».
  - Después suma la orden al acumulado.
- [X] T015 [US1] Crear `BE/ordenes/servicio/GeneracionOrdenesService.java`, con
  `generar(): ResultadoGeneracion` en una sola transacción `@Transactional` (plan, decisiones 1
  y 2):
  1. Obtener `planesActivos()` y `planesConOrdenAbierta()`. Los planes con orden abierta se
     cuentan y se saltan.
  2. Calcular `proximaIntervencion(plan)` y aplicar el horizonte:
     - TIEMPO: `fecha ≤ hoy + 7`, y `fechaProgramada = max(fecha, hoy)`.
     - HORAS: `horasRestantes ≤ 50`, y `fechaProgramada = hoy`.
  3. Pedir el técnico a `AsignacionTecnicos`.
  4. Insertar con `insertarPreventivaSiNoHayAbierta`:
     - Si no devuelve `id`, contar el plan como «ya tenía orden» (sin excepción).
     - Si lo devuelve, copiar `checklistVigente(activo.tipo.id)` con
       `insertarPuntoChecklist`.
  5. Devolver las órdenes creadas como `OrdenResumenDto`, `planesRevisados`,
     `planesConOrdenAbierta` y `avisos` (los de sobrecarga y «sin técnico: no hay técnicos
     activos»).
  - **Añadido al implementar**: los planes se recorren ordenados por id para que dos generaciones simultáneas esperen en el mismo orden y no se interbloqueen en PostgreSQL (lo comprueba T012).
- [X] T016 [US1] Crear `BE/ordenes/servicio/GeneracionProgramada.java` (plan, decisión 8):
  - Anotaciones: `@Component`, `@EnableScheduling` y
    `@ConditionalOnProperty(name="app.generacion.automatica", havingValue="true")`.
  - Método `@Scheduled(cron = "0 0 6 * * *", zone = "Europe/Madrid")` que llama a
    `generar()` y escribe en el log «Generación diaria: N órdenes creadas, M planes ya con
    orden».
  - No toca la clase principal ni `application.yml`.
- [X] T017 [US1] Crear `BE/ordenes/web/OrdenesController.java` (`/api/ordenes`, todos los
  métodos con `@PreAuthorize("hasRole('PLANIFICADOR')")`) con `POST /api/ordenes/generacion`
  → 200 `ResultadoGeneracionDto`.
- [X] T018 [P] [US1] Crear `FE/api/ordenes.js` con las llamadas de `contracts/03-ordenes.md`
  §Gestión sobre `FE/api/cliente.js`: `generar()`, `listar({semana, estado, tecnicoId,
  sinTecnico, pagina, tamano})`, `detalle(id)`, `carga(semana)`, `reajustar(id, cambios)` y
  `cancelar(id, motivo)`.
- [X] T019 [P] [US1] Crear `FE/modulos/ordenes/utilidades.js` y `FE/modulos/ordenes/entornoPruebas.js`:
  - Colores de prioridad: CRITICA `red`, ALTA `orange`, MEDIA `blue`, BAJA `green`.
  - Color de ocupación: `< 80` verde (`success`), `80–100` naranja, `> 100` rojo
    (`exception`).
  - `lunesDe(fecha)` y `diasDeSemana(lunes)` con dayjs.
  - Textos de tipo y estado.
  - `entornoPruebas.js`: sustituto de `ResizeObserver`, como
    `FE/modulos/activos/entornoPruebas.js`. **No** se toca `FE/test/setup.js`.
- [X] T020 [US1] Crear `FE/modulos/ordenes/OrdenesPagina.jsx` (primera versión; plan,
  decisión 14):
  - Cabecera «Órdenes y carga» con selector de semana (`DatePicker picker="week"`, ‹ ›,
    «Esta semana»).
  - Botón primario «Generar órdenes» con `Popconfirm` (icono `ThunderboltOutlined`).
  - `Modal` de resultado con `Statistic` («Creadas», «Planes revisados», «Ya con orden
    abierta») y la lista de `avisos` en `Alert type="warning"`.
  - Tabla de órdenes de la semana con `Tag` de prioridad, «Sin asignar», «Retrasada» y
    «Activo de baja».
- [X] T021 [US1] Enganchar la página en `FE/componentes/PaginaDeOpcion.jsx` (**fichero
  común**): una línea `import OrdenesPagina from '../modulos/ordenes/OrdenesPagina.jsx'` y
  otra `'/ordenes': OrdenesPagina, // spec-003`. **No** tocar `FE/App.jsx` ni `menu.js`.
- [X] T022 [P] [US1] `FE/modulos/ordenes/OrdenesPagina.test.jsx` (Vitest, importa
  `./entornoPruebas.js`, simula `FE/api/ordenes.js`):
  - `HU-03-CA1`: «Generar órdenes» pide confirmación y muestra el resumen con las cifras.
  - `HU-03-CA16`: los avisos de sobrecarga aparecen en un `Alert`.
  - `HU-03-CA3`: con 0 creadas se muestra «ya con orden abierta».
  - Las prioridades se ven con su color y aparece la etiqueta «Sin asignar».
  - **Fichero común añadido al implementar**: `frontend/vite.config.js` (`testTimeout: 20000`, una línea). Con los 12 workers en paralelo de Docker sobre Windows, la primera prueba de cada fichero pasaba de 5 s y fallaban 5 de las 33 pruebas anteriores (con `--maxWorkers=2` pasaban todas). `origin/spec-004` no toca ese fichero; hay que avisar a Francisco (T047).
- [X] T023 [US1] Punto de control: `GeneracionOrdenesTest`, `AsignacionCargaTest`,
  `ConcurrenciaGeneracionTest`, `GeneracionProgramadaTest` y `OrdenesPagina.test.jsx` en verde
  en contenedores; recorrido V1–V4 del quickstart con `planificador`.

---

## Fase 4: Escenario 2 — Revisar y reajustar órdenes viendo la carga (P1)

**Objetivo**: ver por semana las órdenes y la ocupación de cada técnico, y cambiar fecha,
técnico o duración de una pendiente con recálculo y aviso de sobrecarga.

**Prueba independiente**: reasignar una orden de 8 h de A a B: la carga de A baja 8 h y la de
B sube 8 h.

### Pruebas del Escenario 2 (escribir primero; deben FALLAR)

- [X] T024 [P] [US2] `BT/ordenes/CargaReajusteTest.java` (extiende `PruebaOrdenes`):
  - `HU-03-CA6`: `GET /api/ordenes/carga?semana=2026-11-12` lista **todos** los técnicos
    activos, también los que están a 0, con `horasProgramadas`, `capacidad`, `porcentaje`
    (entero) y `numOrdenes`. Sin `semana` → 400. `GET /api/ordenes?semana=` devuelve las no
    cerradas de la semana, ordenadas.
  - `HU-03-CA7`: reasignar una de 8 h de A a B cambia las cargas en −8 y +8.
  - `HU-03-CA8`: mover la fecha a la semana siguiente descuenta en una semana y suma en la
    otra.
  - `HU-03-CA9`: con 36 h, añadir 8 h → 200 con un aviso de «110 %».
  - `HU-03-CA10`: fecha 2026-11-10 o 2027-11-12 → 400 `campos.fechaProgramada`; 2026-11-11
    y 2027-11-11 sí se aceptan.
  - `HU-03-CA18` → 400 con su `campo` y la orden sin cambios en estos casos:
    - `tecnicoId` inexistente, de un técnico inactivo o de un usuario PLANIFICADOR (**400,
      no 404**).
    - Duración 0, 40,01 o 1,555.
    - `{}` o los mismos valores que ya tiene.
  - Orden inexistente → **404**.
  - `HU-03-CA23`: un activo reactivado vuelve a contar su pendiente en la carga y admite el
    `PATCH`; generar no duplica.
  - Caso límite «en curso»: `PATCH` de una EN_CURSO (fecha, técnico o duración) → **409**.
  - Caso límite «técnico desactivado»: su orden pendiente sigue en `GET /api/ordenes` con su
    técnico, no aparece en `GET …/carga` y se puede reasignar a un técnico activo.
- [X] T025 [P] [US2] `FE/modulos/ordenes/CargaTecnicos.test.jsx`:
  - `HU-03-CA6`: cada técnico con su barra y «h / capacidad · n órdenes».
  - `HU-03-CA9`: verde por debajo del 80 %, naranja en 80–100 % y rojo con icono por encima
    del 100 %.
  - La tarjeta «Sin asignar» filtra la lista.
- [X] T026 [P] [US2] `FE/modulos/ordenes/ReajusteOrden.test.jsx`:
  - `HU-03-CA10`: el calendario deshabilita ayer y los días a más de 365.
  - `HU-03-CA18`: los errores 400 con `campos` se muestran en su campo, y el `InputNumber`
    limita la duración a 40.
  - `HU-03-CA7`: al guardar se llama a `reajustar` solo con los campos cambiados y se recarga
    la carga.
  - `HU-03-CA9`: los `avisos` se muestran como notificación de aviso.
  - El `Select` de técnico muestra la ocupación de cada uno.

### Implementación del Escenario 2

- [X] T027 [US2] Crear `BE/ordenes/servicio/CargaService.java` (plan, decisión 4):
  - `cargaSemana(fecha)`: calcula el lunes y el domingo; cruza `tecnicosActivos()` con
    `cargaPorTecnico` (los que no tienen carga salen a 0); `porcentaje` entero `HALF_UP`.
  - `ocupacion(tecnico, lunes)` con el cociente exacto, que usa el reajuste.
- [X] T028 [US2] Crear `BE/ordenes/servicio/GestionOrdenesService.java` (consultas):
  - `listar(semana?, estado?, tecnicoId?, sinTecnico?, pageable)`. Por defecto PENDIENTE y
    EN_CURSO; un `estado` no válido → 400.
  - `detalle(id)`: checklist, `ActivosService.repuestosDe(activoId)` y avería si es
    correctiva.
- [X] T029 [US2] En `BE/ordenes/web/OrdenesController.java` añadir `GET /api/ordenes`
  (`PaginaDto` común), `GET /api/ordenes/{id}` y `GET /api/ordenes/carga?semana=` (obligatoria
  → 400 si falta o no es una fecha).
- [X] T030 [US2] En `GestionOrdenesService` añadir `reajustar(id, entrada)`, `@Transactional`
  (plan, decisión 5), con las comprobaciones en este orden:
  1. 404 si la orden no existe.
  2. 409 si no está PENDIENTE: «la orden ya está cerrada» si COMPLETADA/CANCELADA; «la orden
     está en curso y no se puede reajustar» si EN_CURSO.
  3. 409 «el activo está dado de baja: la orden solo se puede cancelar» (B2).
  4. Validaciones de `ReglasOrden` (400).
  5. `tecnicoId` que no esté en `tecnicosActivos()` → 400 `campos.tecnicoId` «no es un
     técnico activo». Sin método nuevo en `UsuariosService`.

  Si todo es válido, aplica los cambios (`tecnicoId: null` = no cambiar). Si el técnico
  resultante pasa de su capacidad en la semana resultante, devuelve el aviso de sobrecarga.
  Responde 200 con `OrdenResumenDto` + `avisos`.
- [X] T031 [US2] En `OrdenesController` añadir `PATCH /api/ordenes/{id}` (`ReajusteEntrada`) →
  200 con `{orden, avisos}` (formato de avisos de `contracts/00` §4).
  - **Concreción**: la respuesta es el `OrdenResumen` con un campo `avisos` al mismo nivel (`@JsonUnwrapped`), como dice el contrato («`OrdenResumen` + `avisos`»).
- [X] T032 [P] [US2] Crear `FE/modulos/ordenes/CargaTecnicos.jsx`:
  - Una `Card` por técnico en `Row`/`Col` (`xs=24 sm=12 lg=6`) con avatar e iniciales y
    `Progress` con el color de `utilidades.js`; por encima del 100 %,
    `WarningOutlined` y `Tooltip` «sobrecargado».
  - Texto «36 / 40 h · 5 órdenes».
  - Tarjeta «Sin asignar» con un `Badge` del número de órdenes sin técnico (clic →
    `sinTecnico`).
- [X] T033 [P] [US2] Crear `FE/modulos/ordenes/VistaSemana.jsx`:
  - 7 columnas lunes–domingo con tarjetas compactas (OT-id, activo, técnico, duración, borde
    del color de la prioridad), el día de hoy resaltado y «Activo de baja» en gris.
  - En móvil (`xs`), apilado por días.
- [X] T034 [US2] Crear `FE/modulos/ordenes/ReajusteOrden.jsx` (`Modal` + `Form`):
  - `DatePicker` con `disabledDate` fuera de [hoy, hoy + 365].
  - `Select` de técnicos con su ocupación en la semana elegida (llama a `carga(semana)`).
  - `InputNumber` de 0,01 a 40 con `precision=2`.
  - Errores de `campos` en cada campo. Al guardar, `notification.warning` con los `avisos` y
    recarga de la carga y la lista.
- [X] T035 [US2] Completar `FE/modulos/ordenes/OrdenesPagina.jsx`:
  - `CargaTecnicos` arriba.
  - `Segmented` «Lista | Semana» (`Table` / `VistaSemana`).
  - Acción «Reajustar» que abre `ReajusteOrden`, deshabilitada con `Tooltip` si la orden no
    está PENDIENTE o si `activoDeBaja`.
  - Filtros de estado, técnico y «sin asignar».
- [X] T036 [US2] Punto de control: `CargaReajusteTest`, `CargaTecnicos.test.jsx` y
  `ReajusteOrden.test.jsx` en verde en contenedores; recorrido V5–V9 y V13 del quickstart.

---

## Fase 5: Escenario 3 — Estados y permisos (P2)

**Objetivo**: cancelar pendientes con motivo, impedir cambios en órdenes cerradas o de activos
de baja (salvo cancelar) y limitar todo al planificador.

**Prueba independiente**: cancelar una pendiente con motivo la saca de la carga y permite al
plan generar la siguiente; un técnico recibe 403 en todos los endpoints.

### Pruebas del Escenario 3 (escribir primero; deben FALLAR)

- [X] T037 [P] [US3] `BT/ordenes/EstadoOrdenesTest.java` (extiende `PruebaOrdenes`):
  - `HU-03-CA11`: `PATCH` de una COMPLETADA y de una CANCELADA → 409 «la orden ya está
    cerrada», y la orden no cambia.
  - `HU-03-CA12`:
    - Cancelar con motivo → CANCELADA, `motivoCancelacion`, `fechaCancelacion` =
      2026-11-11T08:00 y fuera de la carga; la siguiente generación crea otra orden para el
      plan.
    - Sin motivo, con solo espacios o con más de 255 caracteres → 400.
    - Cancelar una que no está PENDIENTE → 409; una inexistente → 404.
  - `HU-03-CA22`:
    - Pendiente de un activo `DE_BAJA`: `PATCH` → 409, `activoDeBaja=true` en
      `GET /api/ordenes` y no cuenta en `GET …/carga`.
    - Cancelarla con motivo sí funciona.
- [X] T038 [P] [US3] `BT/ordenes/PermisosOrdenesTest.java`. `HU-03-CA13`:
  - `tecnico`, `fiabilidad` y `admin` reciben **403** en los 6 endpoints
    (`POST …/generacion`, `GET /api/ordenes`, `GET …/{id}`, `GET …/carga`, `PATCH …/{id}`,
    `POST …/{id}/cancelacion`); sin sesión, 401.
  - La BD no cambia (número de órdenes y estado iguales).
  - `planificador` obtiene 200.
- [X] T039 [P] [US3] `FE/modulos/ordenes/CancelarOrden.test.jsx`:
  - `HU-03-CA12`: el motivo es obligatorio (no envía si está vacío), tiene contador de 255 y
    al confirmar se llama a `cancelar` y se recarga.
  - `HU-03-CA22`: en `OrdenesPagina`, una orden con `activoDeBaja` muestra el `Tag` «Activo
    de baja» y solo permite «Cancelar».
  - `HU-03-CA11`: una cerrada no tiene acciones.

### Implementación del Escenario 3

- [X] T040 [US3] En `GestionOrdenesService` añadir `cancelar(id, motivo)`, `@Transactional`
  (plan, decisión 6):
  - 404 si la orden no existe; 409 si no está PENDIENTE.
  - Se permite aunque el activo esté de baja.
  - Recorta el motivo (`trim`), pone CANCELADA, el motivo y `fechaCancelacion =
    LocalDateTime.now(clock)`.
- [X] T041 [US3] En `OrdenesController` añadir `POST /api/ordenes/{id}/cancelacion`
  (`@Valid CancelacionEntrada`) → 200 `OrdenResumenDto`. Revisar que los 6 métodos tienen
  `@PreAuthorize("hasRole('PLANIFICADOR')")`.
- [X] T042 [US3] Crear `FE/modulos/ordenes/CancelarOrden.jsx` (`Modal` con `Input.TextArea`
  obligatoria, `maxLength=255` y `showCount`) y enlazarlo desde `OrdenesPagina.jsx`:
  - Acción «Cancelar» con icono `StopOutlined` solo para las PENDIENTE.
  - Acciones ocultas en las cerradas; en las de activo de baja, solo «Cancelar».
- [X] T043 [US3] Punto de control: `EstadoOrdenesTest`, `PermisosOrdenesTest` y
  `CancelarOrden.test.jsx` en verde; recorrido V10–V12 y V14–V18 del quickstart (con `admin`
  para retirar y reactivar CNV-01).

---

## Fase 6: Cierre y validación

- [X] T044 Batería completa en contenedores: `docker compose --profile test run --rm
  backend-test` (incluye `ArquitecturaModularTest`: `ordenes` solo depende de `planes`,
  `activos` y `usuarios`) y `docker compose --profile test run --rm frontend-test`. Anotar los
  totales (antes: backend 83 y frontend 33).
  - **Hecho (2026-11-12)**: backend **131/131** (+48, `ArquitecturaModularTest` en verde) y
    frontend **53/53** (+20, 14 ficheros), con los comandos por defecto.
- [X] T045 Recorrido completo V1–V18 de `quickstart.md` en el navegador con
  `docker compose down -v` y `up --build` (datos de ejemplo frescos), comprobación SQL de que no
  hay duplicados y SC-003 (reasignar y ver la carga en < 30 s). **Lo hace el usuario** y pasa
  los resultados a Claude para anotarlos.
  - **Hecho (2026-11-12)**: recorrido en el navegador N1–N17 de `memoria/04-converge-spec-003.md`
    §3.2, **17/17 OK** según el usuario (el recorrido por API, el SQL y SC-003 ya estaban en la §3.1).
- [X] T046 Revisar los ficheros comunes con `git diff --stat main`:
  - Solo debe aparecer `FE/componentes/PaginaDeOpcion.jsx` (2 líneas).
  - No deben aparecer `App.jsx`, `test/setup.js`, `menu.js`, `Layout.jsx`, el tema,
    `BE/comun/**`, `application.yml`, `docker-compose.yml`, `OrdenTrabajoRepository.java`,
    `OrdenResumen.java`, `OrdenDetalle.java` ni nada de `specs/000-base-comun/`.
  - Comprobar con `git merge-file` o con una fusión de prueba contra `origin/spec-004` que no
    hay conflictos.
  - **Hecho (2026-11-12)**: ficheros comunes tocados: `PaginaDeOpcion.jsx` (+2) y
    `frontend/vite.config.js` (+3, `testTimeout`, ya justificado en T022); ninguno de la lista
    prohibida. Fusión de prueba `git merge --no-commit --no-ff origin/spec-004` (`6316059`) en
    un worktree temporal con una foto del árbol de trabajo, y después `git merge --abort`:
    **sin conflictos** y sin ficheros en común (spec-004 toca `App.jsx`, `test/setup.js`,
    `OrdenTrabajoRepository`, `OrdenResumen`/`OrdenDetalle`, que spec-003 no toca).
- [X] T047 Avisar a Francisco:
  - Ya puede quitar los `@MockitoBean` de `OrdenesService` en spec-005 y spec-006, con los
    errores 409 de `marcarEnCurso` y `marcarCompletada` (B4 incluido).
  - Al fusionar spec-004 hay que unificar `OrdenResumen`/`OrdenDetalle` con los
    `OrdenResumenDto`/`OrdenDetalleDto` de spec-003 (plan, decisión 13).
  - **Texto preparado el 2026-11-12** (B1–B6, BC1, E1–E4 y `vite.config.js`); lo envía el
    usuario. **Enviado por el usuario el 2026-11-12.**
- [X] T048 Actualizar `estado_proyecto.md` y hacer el **commit de spec-003** en la rama
  `spec-003` (specs, código, pruebas y memorias de 003; **sin** `specs/000-base-comun/`).

---

## Fase 7: Base común B1–B6 (final)

Responsable: **Izan Ruzafa**. Revisión: **Francisco Torres**. Los cambios están descritos en
`plan.md` §«Cambios de base común pendientes de acuerdo con Francisco» y en
`memoria/02-clarify-spec-003.md` (tabla B1–B6). Hasta esta fase, `specs/000-base-comun/` no se
toca.

- [X] T049 Confirmar con Francisco el acuerdo sobre B1–B6 (y BC1 del analyze: la regla del
  técnico activo se aplica «al asignar»), sobre todo B3 (campo `activoDeBaja`
  en el DTO compartido que usan 004–007) y B4 (409 al iniciar una orden de un activo de baja,
  en spec-005). Si rechaza alguno, ajustar antes el código y las pruebas de spec-003 afectados
  (p. ej., sin B4, quitar el 409 de `marcarEnCurso` y su prueba en
  `ServiciosPublicosOrdenesTest`) y anotar la decisión en `plan.md`.
  - **Hecho**: acordado con Francisco el 2026-11-12; acepta B1–B6 y BC1 tal como se propusieron.
    No hay que ajustar código ni pruebas.
- [X] T050 Aplicar los cambios aceptados en la base común:
  - `specs/000-base-comun/data-model.md` §OrdenTrabajo:
    - B1: carga sin las PENDIENTE de activos `DE_BAJA` y asignación por ocupación con los
      desempates.
    - B6: `duracionEstimadaHoras` > 0 y ≤ 40, con 2 decimales.
    - BC1 (si se acepta): «el técnico debe tener rol TECNICO y estar activo **al asignarlo**».
  - `specs/000-base-comun/contracts/03-ordenes.md`:
    - B2: 409 por activo de baja en el `PATCH`.
    - B3: `activoDeBaja` en `OrdenResumen`.
    - B5: `avisos` y `planesConOrdenAbierta` en la generación.
    - B6: nuevos 400 del `PATCH`.
  - `specs/000-base-comun/contracts/servicios-entre-modulos.md`: B4 en la fila de
    `marcarEnCurso`.
  - **Hecho (2026-11-12)**: aplicados todos. B4 también en la tabla de transiciones de
    `data-model.md` (fila «Iniciar»). `plan.md`, `quickstart.md` y `research.md` de la base común
    no citan nada que cambie. Revisado el código de spec-003: coincide con lo escrito.
- [X] T051 Registrar los cambios en `memoria/cambios-base-comun-izan.md`: qué cambia, por qué
  (clarify Q2–Q4 de spec-003), a quién afecta (spec-004 a spec-007 por B3; spec-005 por B4) y la
  fecha del acuerdo. Marcar B1–B6 como aplicados en `memoria/02-clarify-spec-003.md` y en
  `plan.md`.
  - **Hecho (2026-11-12)**: entrada en `cambios-base-comun-izan.md`; tabla B1–B6 con estado
    «aceptado y aplicado» en `02-clarify-spec-003.md` (diff de `spec.md` sin cambios); C1, BC1
    y E3 cerrados en `03-analyze-spec-003.md`.
- [X] T052 Hacer un **commit aparte de base común** («base común: … de spec-003») que vaya
  **después** del commit de spec-003 (T048), como en spec-002 (`93d036f` → `d64a15e`). Así
  cada commit compila. Después, push y PR de `spec-003` a `main` con los dos commits, revisada
  por Francisco.
  - **Hecho (2026-11-12)**: commit de base común después de `98b359c`, push y PR de
    `spec-003` a `main` (los números y el merge están en `estado_proyecto.md`).

---

## Dependencias y orden de ejecución

### Dependencias de fase

- **Fase 1**: sin dependencias.
- **Fase 2**: depende de la 1 y bloquea las siguientes. Desbloquea los mocks de spec-005 y
  spec-006.
- **Fase 3 (US1)**: depende de la 2. Es el MVP.
- **Fase 4 (US2)**: depende de la 2 (DTO, repositorio, reglas). El frontend completa la
  página de la Fase 3 (T020 → T035).
- **Fase 5 (US3)**: depende de la 4 (el `PATCH` y la página completa). Las pruebas de permisos
  (T038) se pueden escribir antes y ampliarse.
- **Fase 6**: depende de las fases 3–5.
- **Fase 7**: depende de la 6 (T048: commit de spec-003) y del acuerdo con Francisco (T049).

### Dentro de cada fase

1. Pruebas del escenario (deben fallar).
2. Backend: repositorio → servicio → controlador.
3. Frontend: api → componentes → página → pruebas de componente.
4. Punto de control en verde antes de pasar.

### Oportunidades de paralelismo

- Fase 2: T002, T003, T004 y T007 en paralelo; T005 en paralelo con todas ellas.
- Fase 3: pruebas T010–T013 en paralelo; T018 y T019 (frontend) en paralelo con T014–T017.
- Fase 4: T024–T026 en paralelo; T032 y T033 en paralelo con T027–T031.
- Fase 5: T037–T039 en paralelo.

### Ejemplo de paralelismo (Escenario 1)

```text
T010 GeneracionOrdenesTest · T011 AsignacionCargaTest · T012 ConcurrenciaGeneracionTest · T013 GeneracionProgramadaTest
→ T014 AsignacionTecnicos → T015 GeneracionOrdenesService → T016 GeneracionProgramada → T017 OrdenesController
‖ T018 FE/api/ordenes.js · T019 utilidades + entornoPruebas → T020 OrdenesPagina → T021 PaginaDeOpcion → T022 → T023
```

## Estrategia de implementación

### MVP (servicios públicos + Escenario 1)

1. Fases 1 y 2: fundamentos, servicios públicos e interfaces reales (desbloquean los mocks de
   Francisco).
2. Fase 3: generación con asignación por ocupación y su botón.
3. **PARAR Y VALIDAR**: V1–V4 con `planificador` y las 4 pruebas de la Fase 3 en verde.
4. Fases 4 y 5 por prioridad (P1 reajuste y carga; P2 estados y permisos).
5. Fase 6: batería completa, quickstart y commit de spec-003.
6. Fase 7: acuerdo y commit de base común; PR.

## Notas

- Ningún otro módulo usa los repositorios de `ordenes`: todo pasa por `OrdenesService` y las
  interfaces de `activos` (principio II).
- **Validación del técnico en el `PATCH`**: se hace contra `tecnicosActivos()`, así que no
  hace falta el método de lectura por id de `UsuariosService` (U1 de spec-002, todavía
  pendiente con Francisco).
- **Concurrencia**: la inserción `ON CONFLICT … DO NOTHING RETURNING id` es la forma de
  «capturar» el conflicto con `ux_orden_plan_abierta` sin abortar la transacción de
  PostgreSQL (plan, decisión 2).
- **Unificación de DTO con spec-004**: pendiente hasta que spec-004 entre en `main` (T047).
- La copia del checklist se hace al generar, con los puntos vigentes del tipo del activo
  (`checklistVigente`); modificar el checklist después no cambia las órdenes (spec-002,
  HU-02-CA8).

---

## Fase 8: Convergencia

Añadida por `/speckit-converge` el 2026-11-12 (registro en `memoria/04-converge-spec-003.md`).
Responsable: **Izan Ruzafa**. Revisión: **Francisco Torres**.

- [X] T053 [US2] Añadir en `FE/modulos/ordenes/DetalleOrden.jsx` un `Drawer` con el detalle de una orden (`GET /api/ordenes/{id}`): datos, checklist copiado con la marca de punto crítico, repuestos del activo y, en las correctivas, la avería. Abrirlo desde el número OT-id de la tabla y desde las tarjetas de la vista «Semana», con los botones «Reajustar» y «Cancelar» según el estado. Prueba en `DetalleOrden.test.jsx` (`HU-03-CA1`: se ve el checklist copiado) per plan §10 y quickstart V4 (partial)


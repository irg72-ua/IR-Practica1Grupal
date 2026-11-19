---
description: "Tareas de spec-007 — Histórico de intervenciones de un activo (HU-07)"
---

# Tareas: spec-007 — Histórico de intervenciones de un activo (HU-07)

**Entrada**: `specs/007-historico-intervenciones/` (`spec.md` clarificado, `plan.md`,
`quickstart.md`) y la base común:
- `contracts/07-historico.md`, `00-convenciones-api.md`, `01-activos.md`, `05-ejecucion.md`
  (`ConsumoDto`) y `06-averias.md` (`AveriaDto`);
- `data-model.md` §OrdenTrabajo, §RegistroEjecucion, §ConsumoRepuesto, §Averia y §4.4;
- `servicios-entre-modulos.md` y `research.md` R2, R3, R6, R9 y R10.

**Requisitos previos**: `plan.md` y `spec.md`. No hay `data-model.md` ni `contracts/` propios:
las entidades y tablas existen desde la Fase 0 (V1). Los cambios de base común **B1–B5** del
clarify se dan por aceptados de forma **provisional**: el código se hace como si estuvieran
aplicados, pero `specs/000-base-comun/` no se toca hasta la **Fase 8** (acuerdo con Francisco,
del 2026-11-19).
Las respuestas del clarify las eligió Claude y están **confirmadas por Izan el 2026-11-12**.

**Responsable**: Izan Ruzafa. **Revisión**: Francisco Torres (PR a `main`, principio VII).

**Pruebas**: sí, obligatorias (constitución, principio V).
- Cada criterio `HU-07-CAn` tiene al menos una prueba con su id en el `@DisplayName`/`it(...)` y
  en el nombre del método (`hu07_caN_…`).
- Todas se ejecutan **solo en contenedores** (R15).
- Las pruebas de integración extienden `PruebaHistorico` (que extiende `PruebaIntegracion`) y no
  usan los datos de ejemplo (R6): cada una crea sus datos y se revierte.

**Dependencias con otras specs**:
- Necesita spec-001 (`ActivosService.obtener`, búsqueda `GET /api/activos?incluirBaja=true`) y
  spec-003 (`OrdenesService.cerradasDeActivo` y `obtener`), ya en `main`.
- spec-005 y spec-006 (Francisco) **no** tienen código en `main`. spec-007 no usa
  `EjecucionService` ni `AveriasService` (B1): lee las entidades comunes con su propio
  repositorio de solo lectura.
- spec-004 (sin fusionar) no toca ningún fichero de esta spec (plan, tabla de ficheros comunes).

## Formato: `[ID] [P?] [USn] Descripción`

- **[P]**: se puede hacer en paralelo (ficheros distintos, sin dependencias pendientes).
- **[USn]**: escenario n de `spec.md`:
  - US1: ver el histórico cronológico de un activo (P1).
  - US2: ver el detalle de una intervención (P1).
  - US3: filtrar y resumen del periodo (P2).
  - US4: permisos y acceso (P1).
- Abreviaturas de rutas:
  - **`BE/`** = `backend/src/main/java/es/ua/si12/mantenimiento/`
  - **`BT/`** = `backend/src/test/java/es/ua/si12/mantenimiento/`
  - **`FE/`** = `frontend/src/`
  - **`HI/`** = `BE/indicadores/historico/` y **`HT/`** = `BT/indicadores/historico/`

## Reglas para quien ejecute las tareas

- Todo comando de compilación o prueba se lanza en contenedores (constitución, R15). Por
  ejemplo: `docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest=HistoricoListaTest`.
- Orden: pruebas del escenario (deben fallar) → backend → frontend → punto de control.
- Mensajes y textos en español (principio I). Errores con `BE/comun/error/`:
  `EntradaInvalidaException` (400 con `campos`), `NoEncontradoException` (404) y
  `ConflictoEstadoException` (409).
- `indicadores.historico` solo usa `ActivosService`, `OrdenesService` y su propio
  `HistoricoRepository`; nunca los repositorios de otro módulo (principio II,
  `ArquitecturaModularTest`).
- **No se implementa nada de Francisco**: ni `EjecucionService` ni `AveriasService`.
- **Ficheros comunes**: solo se modifica `FE/componentes/PaginaDeOpcion.jsx` (2 líneas). **No**
  se tocan `FE/App.jsx`, `FE/test/setup.js`, `FE/componentes/menu.js`, `Layout.jsx`, el tema,
  `frontend/vite.config.js`, `BE/comun/**`, `application.yml`, `docker-compose.yml`,
  `BE/ordenes/repositorio/OrdenTrabajoRepository.java` ni nada de `BE/ejecucion/**` y
  `BE/averias/**`.
- Si aparecen los errores intermitentes `window is not defined` de las pruebas de
  `modulos/activos`, **no se corrigen aquí** (rama `spec-001-pruebas-intermitentes`, PR #3):
  solo se anotan.
- Interfaz cuidada con Ant Design (tarjetas, etiquetas de color, iconos, estadísticas, línea de
  tiempo o tabla con filtros, responsive) según el plan, decisión 12. **Sin `message`**: los
  errores van en `Alert`.

---

## Fase 1: Preparación

- [X] T001 Confirmar en la rama `spec-007` (al día con `main` = `3e6123c`) que existen:
  - `BE/ejecucion/dominio/RegistroEjecucion` (`orden` 1:1, `tecnicoNombre`, `inicio`, `fin`,
    `minutosEmpleados`, `observaciones`, `resultados` con `posicion`), `ConsumoRepuesto`
    (`registro`, `repuesto`, `cantidad`), `ResultadoChecklist {HECHO, NO_APLICA}`;
    `BE/averias/dominio/Averia` (`estado`, `gravedad`, `fechaDeteccion`, `fechaResolucion`,
    `ordenCorrectiva`).
  - `BE/ordenes/servicio/OrdenesService.cerradasDeActivo(activoId, tipo, desde, hasta,
    pageable)` y `obtener(id)` implementados (spec-003).
  - `BE/indicadores/historico/package-info.java` vacío de código.
  - La ruta `/historico` («Histórico», PLANIFICADOR y RESPONSABLE_FIABILIDAD) en
    `FE/componentes/menu.js`.

## Fase 2: Fundamentos

**Prueba independiente**: la compilación, `ArquitecturaModularTest` y
`ServiciosPublicosOrdenesTest` siguen en verde.

- [X] T002 [P] Prueba de regresión en `BT/ordenes/ServiciosPublicosOrdenesTest.java`:
  `cerradasDeActivo` ordena y filtra por la fecha de la intervención. Una completada con
  `fechaProgramada` = HOY−30 y registro con `fin` = HOY−5 va **antes** que una cancelada el
  HOY−10. Con `desde = hasta = HOY−5` solo sale la completada. La prueba existente sigue en
  verde (plan, decisión 2).
- [X] T003 Modificar `cerradasDeActivo` en `BE/ordenes/repositorio/GestionOrdenesRepository.java`
  (consulta y `countQuery`), **sin cambiar** la firma de `OrdenesService`:
  - `left join RegistroEjecucion r on r.orden = o`;
  - fecha de la intervención = `coalesce(r.fin, o.fechaCancelacion,
    cast(o.fechaProgramada as LocalDateTime))`;
  - filtro `cast(<fecha> as LocalDate) between :desde and :hasta`;
  - orden `<fecha> desc, o.id desc`;
  - `left join fetch o.plan left join fetch o.averia left join fetch o.tecnico` en la consulta
    (no en la `countQuery`) para evitar N+1 en las páginas y en el resumen (analyze P1);
  - si Hibernate no admite la unión por entidad o el `cast`, usar una consulta nativa
    equivalente con la misma firma (analyze L1);
  - actualizar el comentario de `OrdenesService.cerradasDeActivo`.
- [X] T004 [P] Crear `HI/web/HistoricoDtos.java` con records que siguen
  `contracts/07-historico.md` más B4 y B5 (plan, decisión 9):
  - `ActivoHistoricoDto {id, codigo, nombre, tipo:{id,nombre}, estado, ubicacion, fechaBaja,
    linea:{id,nombre}, planta:{id,nombre}}`.
  - `AveriaAbiertaDto {id, activo:{id, codigo, nombre, tipo, estado, ubicacion}, descripcion,
    gravedad, fechaDeteccion, estado, fechaResolucion, reportadaPor:{id,nombreCompleto},
    ordenCorrectiva:{id, estado, prioridad}|null}` (forma de `AveriaDto`).
  - `IntervencionResumenDto {ordenId, tipo, estado, fechaIntervencion, tecnicoNombre,
    minutosEmpleados, origen:{planId, descripcionPlan}|{averiaId, gravedad},
    motivoCancelacion}`.
  - `IntervencionDetalleDto` = resumen + `{inicio, fin, observaciones, puntos:[{posicion,
    texto, critico, resultado, observacion}], consumos:[{id, repuesto:{id, codigo, nombre,
    unidadMedida}, cantidad}], averia:{descripcion, gravedad, fechaDeteccion,
    fechaResolucion}|null}`.
  - `HistoricoActivoDto {activo, averiasAbiertas, intervenciones: PaginaDto<…>}`.
  - `ResumenHistoricoDto {numPreventivas, numCorrectivas, averiasPorGravedad:{BAJA, MEDIA,
    ALTA, CRITICA}, repuestosMasConsumidos:[{repuesto, cantidadTotal}]}`.
- [X] T005 [P] Crear `HI/repositorio/HistoricoRepository.java`
  (`extends Repository<RegistroEjecucion, Long>`, solo lectura; plan, decisión 3). Consultas:
  - `registrosDeOrdenes(Collection<Long> ordenIds)`;
  - `registroDeOrden(Long ordenId): Optional<RegistroEjecucion>`;
  - `consumosDeRegistro(Long registroId)`, con `join fetch c.repuesto`, ordenado por código;
  - `totalesRepuestos(Collection<Long> ordenIds, Pageable)`: `select c.repuesto,
    sum(c.cantidad) … group by c.repuesto order by sum(c.cantidad) desc, c.repuesto.codigo
    asc`;
  - `averiasAbiertas(Long activoId)`: `estado = ABIERTA`, ordenadas por `fechaDeteccion` desc.
- [X] T006 [P] Crear `HI/servicio/FiltroHistorico.java` (record `tipo`, `desde`, `hasta`,
  `pagina`, `tamano`) con `de(String tipo, String desde, String hasta, String pagina,
  String tamano)`. Reglas (Q2, B3):
  - vacíos → sin filtro; por defecto, página 0 y tamaño 20;
  - `tipo` ∉ {PREVENTIVA, CORRECTIVA} → 400 `campos.tipo` «tipo de intervención desconocido»;
  - fecha no ISO → 400 `campos.desde`/`hasta` «fecha no válida (AAAA-MM-DD)»;
  - `pagina` < 0 o no numérica → 400 `campos.pagina`;
  - `tamano` fuera de 1–100 → 400 `campos.tamano`;
  - `desde > hasta` → 400 `campos.desde` «el rango de fechas no es válido: la fecha de inicio
    es posterior a la de fin».
- [X] T007 Crear `HT/PruebaHistorico.java` (abstracta, extiende `PruebaIntegracion`).
  Constructores de datos con los repositorios de cada módulo:
  - planta, línea, tipo, `activo(codigo)`, `darDeBaja(activo)`, `tecnico(username, nombre)`,
    `plan(activo, descripcion)`, `repuesto(codigo)`;
  - `preventivaCompletada(activo, plan, fin, tecnico, minutos, resultados, consumos)`, que
    crea orden, checklist copiado, registro y consumos;
  - `correctivaCompletada(activo, averia, fin, …)` y `averia(activo, gravedad, deteccion,
    estado)`;
  - `cancelada(activo, plan|averia, fechaCancelacion, motivo, tecnico|null)` y
    `pendiente(activo, plan)`;
  - `entrar(username)` con sesión por `POST /api/auth/login`.
  Fechas fijas de 2026, sin reloj.
- [X] T008 [P] Crear `FE/api/historico.js`:
  - `buscarActivos(texto)` → `GET /api/activos?texto=&incluirBaja=true`;
  - `historico(activoId, {tipo, desde, hasta, pagina, tamano})`, `resumen(activoId, {tipo,
    desde, hasta})` y `detalle(ordenId)`, con el cliente común `FE/api/cliente.js`.
- [X] T009 [P] Crear `FE/modulos/historico/utilidades.js` (colores y etiquetas de tipo,
  estado y gravedad; `formatearMinutos(95)` → «1 h 35 min»; formato de fecha `DD/MM/YYYY HH:mm`)
  y `FE/modulos/historico/entornoPruebas.js` (`ResizeObserver` local; no toca
  `FE/test/setup.js`).

## Fase 3: US1 — Histórico cronológico de un activo (P1) 🎯 MVP

**Objetivo**: ver las intervenciones cerradas de un activo, de la más reciente a la más
antigua, y sus averías abiertas.

**Prueba independiente**: con un activo con 2 preventivas y 1 correctiva cerradas, aparecen las
3 en orden cronológico inverso.

- [X] T010 [P] [US1] Pruebas en `HT/HistoricoListaTest.java`:
  - HU-07-CA1: 2 preventivas y 1 correctiva completadas → 3 en orden desc. por `fin`, con
    tipo, fecha, técnico (`tecnicoNombre`) y minutos.
  - HU-07-CA2: cancelada en su posición por `fechaCancelacion`, con motivo, técnico asignado
    (y `null` sin técnico) y `minutosEmpleados` nulo.
  - HU-07-CA3: pendiente y en curso no figuran.
  - HU-07-CA4: activo sin intervenciones → página vacía (`totalElementos = 0`).
  - HU-07-CA5: activo de baja → mismo histórico, `activo.estado = DE_BAJA` y `fechaBaja`.
  - HU-07-CA18: activo inexistente → 404.
  - HU-07-CA20: correctiva cancelada con avería ABIERTA → en `intervenciones` y en
    `averiasAbiertas`.
  - Casos límite: paginación (25 intervenciones, `tamano=10` → 3 páginas sin repetir); técnico
    inactivo con su nombre copiado; empate de fecha → id mayor primero.
- [X] T011 [US1] Crear `HI/servicio/HistoricoService.java` (`@Transactional(readOnly = true)`)
  con `historico(activoId, FiltroHistorico)`:
  - `ActivosService.obtener` (404);
  - `OrdenesService.cerradasDeActivo`;
  - registros de la página con `registrosDeOrdenes`;
  - conversión a `IntervencionResumenDto` (plan, decisión 4);
  - `averiasAbiertas`;
  - devuelve `HistoricoActivoDto` ya convertido.
- [X] T012 [US1] Crear `HI/web/HistoricoController.java` (`/api/historico`):
  `GET /activos/{activoId}` con `@RequestParam(required = false) String tipo, desde, hasta,
  pagina, tamano` → `FiltroHistorico.de(...)` → servicio; `@PreAuthorize("hasAnyRole(
  'PLANIFICADOR','RESPONSABLE_FIABILIDAD')")`. Actualizar el comentario de `HI/package-info.java`
  (B1).
- [X] T013 [P] [US1] Crear `FE/modulos/historico/ListaIntervenciones.jsx`:
  - `Segmented` «Línea de tiempo» / «Tabla»;
  - `Timeline` con color por tipo (preventiva azul, correctiva rojo, cancelada gris), icono,
    fecha, técnico («Sin técnico»), tiempo, origen y motivo;
  - `Table` con las mismas columnas y paginación del servidor (`total`, `pageSize`);
  - `Empty` «No hay intervenciones» o, con filtros, «No hay intervenciones en ese periodo»;
  - `onAbrir(ordenId)`.
- [X] T014 [US1] Crear `FE/modulos/historico/HistoricoPagina.jsx`:
  - buscador `AutoComplete` (opciones con código, nombre y `Tag` de estado, «De baja» en gris);
  - `?activo=ID` con `useSearchParams`;
  - cabecera `Card` (código, nombre, tipo, planta › línea, ubicación, `Tag` de estado y fecha
    de baja);
  - `Alert` de averías abiertas con `Tag` de gravedad y estado de su orden;
  - `ListaIntervenciones`;
  - errores (404, 400, red) en `Alert` sin `message`;
  - `Skeleton` mientras carga; diseño responsive (`Row`/`Col`).
- [X] T015 [US1] Añadir en `FE/componentes/PaginaDeOpcion.jsx` el import de `HistoricoPagina` y
  la entrada `'/historico': HistoricoPagina, // spec-007` (2 líneas; fichero común).
- [X] T016 [P] [US1] Pruebas en `FE/modulos/historico/ListaIntervenciones.test.jsx` (HU-07-CA1,
  CA2, CA4: orden, cancelada con motivo y «Sin técnico», vacío, cambio a tabla) y en
  `FE/modulos/historico/HistoricoPagina.test.jsx` (HU-07-CA5 y CA17: buscador con «De baja»,
  cabecera de baja; HU-07-CA20: averías abiertas; HU-07-CA18: 404 en `Alert`). Cada prueba
  espera al estado final.

## Fase 4: US2 — Detalle de una intervención (P1)

**Objetivo**: ver checklist, consumos, observaciones, horas y avería de origen.

**Prueba independiente**: abrir una correctiva completada y ver su avería con fechas.

- [X] T017 [P] [US2] Pruebas en `HT/DetalleIntervencionTest.java`:
  - HU-07-CA6: puntos del checklist con su resultado y observación por posición, consumos con
    cantidad, observaciones, inicio y fin.
  - HU-07-CA7: correctiva → `averia` con gravedad, descripción, detección y resolución.
  - HU-07-CA21: cancelada → cabecera y motivo, `puntos` y `consumos` vacíos e `inicio`/`fin`
    nulos (con `averia` si es correctiva); pendiente o en curso → 409.
  - HU-07-CA18: orden inexistente → 404.
  - Casos límite: repuesto desvinculado del activo después de usarse sigue en el detalle.
- [X] T018 [US2] Añadir a `HI/servicio/HistoricoService.java` `detalle(ordenId)` (plan, decisión
  8): `OrdenesService.obtener` (404); 409 «la orden no está cerrada: todavía no forma parte del
  histórico»; checklist de la orden unido a `registro.resultados` por posición; consumos;
  avería. Añadir `GET /intervenciones/{ordenId}` a `HI/web/HistoricoController.java` con el
  mismo `@PreAuthorize`.
- [X] T019 [US2] Crear `FE/modulos/historico/DetalleIntervencion.jsx`: `Drawer` (ancho completo
  en móvil) con:
  - `Descriptions` (tipo, estado, fecha, técnico, tiempo, inicio y fin);
  - tabla del checklist (`Tag` «Hecho» verde, «No aplica» dorado con su observación, icono de
    punto crítico);
  - tabla de consumos (código, nombre, cantidad y unidad);
  - tarjeta de la avería de origen con su gravedad;
  - motivo de la cancelación.
  Conectarlo en `HistoricoPagina.jsx` al pulsar una intervención.
- [X] T020 [P] [US2] Pruebas en `FE/modulos/historico/DetalleIntervencion.test.jsx` (HU-07-CA6,
  CA7, CA21).

## Fase 5: US3 — Filtrar y resumen del periodo (P2)

**Objetivo**: filtrar por tipo y rango y ver el resumen.

**Prueba independiente**: filtrar solo correctivas de un trimestre y comprobar el resumen.

- [X] T021 [P] [US3] Pruebas en `HT/FiltrosHistoricoTest.java`:
  - HU-07-CA8: `tipo=CORRECTIVA` → solo correctivas.
  - HU-07-CA9: rango → solo las de dentro, ambos días incluidos (fecha de la intervención, no
    la programada).
  - HU-07-CA10: `desde > hasta` → 400 con `campos.desde`.
  - HU-07-CA15: solo `desde`, solo `hasta` y `desde = hasta`.
  - HU-07-CA16: `tipo=OTRA`, `desde=01/02/2026`, `tamano=0`, `tamano=101`, `pagina=-1` → 400
    con el campo.
- [X] T022 [P] [US3] Pruebas en `HT/ResumenHistoricoTest.java`:
  - HU-07-CA11: conteos de preventivas y correctivas completadas, averías por gravedad (las
    cuatro claves) y top 3 con cantidad total.
  - HU-07-CA14: la cancelada no cuenta; empate de cantidades → por código; con
    `tipo=PREVENTIVA` las gravedades son 0; sin intervenciones → todo a 0 y lista vacía.
  - El resumen respeta el mismo rango que la lista.
- [X] T023 [US3] Añadir a `HI/servicio/HistoricoService.java` `resumen(activoId,
  FiltroHistorico)` (plan, decisión 7: `cerradasDeActivo` con `Pageable.unpaged()`, completadas,
  gravedades y `totalesRepuestos` con `PageRequest.of(0, 3)`, sin consulta si no hay ids) y
  `GET /activos/{activoId}/resumen` a `HI/web/HistoricoController.java`.
- [X] T024 [US3] Crear `FE/modulos/historico/ResumenPeriodo.jsx` (`Statistic` de preventivas y
  correctivas con iconos, `Tag` de color por gravedad y top 3 de repuestos con cantidad y
  unidad, en `Card` responsive). En `HistoricoPagina.jsx`, añadir:
  - los filtros `Segmented` (Todas / Preventivas / Correctivas) y `RangePicker` con `allowEmpty`;
  - la recarga de lista y resumen con los mismos filtros, volviendo a la página 1;
  - el 400 del servidor en un `Alert`.
- [X] T025 [P] [US3] Pruebas en `FE/modulos/historico/HistoricoPagina.test.jsx`:
  - HU-07-CA8 y CA11: el filtro «Correctivas» llama a la API con `tipo=CORRECTIVA` y muestra el
    resumen.
  - HU-07-CA10: el rango rechazado muestra el motivo del servidor.

## Fase 6: US4 — Permisos y acceso (P1)

**Objetivo**: solo planificador y responsable de fiabilidad consultan el histórico.

**Prueba independiente**: un técnico recibe 403 y no ve la opción ni el enlace.

- [X] T026 [P] [US4] Pruebas en `HT/PermisosHistoricoTest.java`:
  - HU-07-CA12: PLANIFICADOR y RESPONSABLE_FIABILIDAD → 200 en los 3 endpoints.
  - HU-07-CA13: TECNICO y ADMIN_DATOS_MAESTROS → 403 `ACCESO_DENEGADO` en los 3; sin sesión,
    401.
- [X] T027 [US4] Añadir en `FE/modulos/activos/FichaActivo.jsx` el botón «Ver histórico»
  (`href="/historico?activo=ID"`, icono `HistoryOutlined`), visible solo si `rol` es
  PLANIFICADOR o RESPONSABLE_FIABILIDAD. Sin cambiar nada más de la ficha.
- [X] T028 [P] [US4] Prueba HU-07-CA19 en un fichero nuevo
  `FE/modulos/activos/FichaActivoHistorico.test.jsx`. Es nuevo para no chocar con la PR #3, que
  modifica `ArbolActivosPagina.test.jsx` (analyze I1). Con `rol="PLANIFICADOR"` y con
  `"RESPONSABLE_FIABILIDAD"` aparece el enlace con su `href`; con `"TECNICO"` y
  `"ADMIN_DATOS_MAESTROS"`, no. Esperar a que la ficha termine de cargar (detalle y repuestos)
  antes de acabar cada prueba.

## Fase 7: Cierre y validación

- [X] T029 Batería completa en contenedores: `docker compose --profile test run --rm
  backend-test` (incluye `ArquitecturaModularTest`) y `docker compose --profile test run --rm
  frontend-test`. Anotar los totales (antes: backend 131 y frontend 53). Si salen los errores
  intermitentes `window is not defined` de `modulos/activos`, solo anotarlos (se corrigen en la
  PR #3).
  - **Hecho (2026-11-12)**: backend **157/157** (+26, `ArquitecturaModularTest` en verde) y
    frontend **71/71** (+18) en **3 pasadas seguidas** con el comando por defecto; `vite build` OK.
    **No ha salido ningún error `window is not defined`** en ninguna pasada de la sesión de spec-007.
  - **Batería final antes del commit (2026-11-12)**: backend **157/157** (0 fallos, 0 errores) y
    frontend **71/71** (18 ficheros), los dos con exit 0 y sin errores `window is not defined`.
- [X] T030 Recorrido V1–V21 de `quickstart.md`: por API con
  `memoria/recorridos/recorrido_spec007.py` (converge) y en el navegador con la tabla N1–Nn de
  `memoria/04-converge-spec-007.md` §3.2. **El recorrido en el navegador lo hace el usuario**,
  que pasa los resultados a Claude para anotarlos. Medir SC-003 con 500 intervenciones (por
  API) y SC-001 (localizar y abrir en < 20 s, en el navegador). SC-002 lo cubre la prueba de
  paginación de T010 (todas las cerradas aparecen una sola vez; analyze G1).
  - **Cerrada sin recorrido en el navegador (2026-11-12)**: por decisión de Izan, el recorrido en
    el navegador no se realizó. La cobertura queda en el recorrido por API V1–V20 (18/18) y en
    las pruebas del frontend (71/71). La parte solo visual (V4, V18, V20 y N19–N20) queda sin
    comprobar manualmente. SC-003 medido por API
    con 500 intervenciones: ~20–29 ms. La tabla N1–N20 queda «no realizado».
- [X] T031 Revisar los ficheros comunes con `git diff --stat main`:
  - solo debe aparecer `FE/componentes/PaginaDeOpcion.jsx` (2 líneas);
  - fusión de prueba con `origin/spec-004` en un worktree temporal, sin tocar el árbol real.
  - **Hecho (2026-11-12)**: de los ficheros comunes, solo cambia `PaginaDeOpcion.jsx` (+2).
    Fuera de los ficheros de spec-007 se tocan `GestionOrdenesRepository.java` y el comentario de
    `OrdenesService.cerradasDeActivo` (spec-003) y `FichaActivo.jsx` (spec-001), los tres de Izan.
    Nada de `specs/000-base-comun/`, `ejecucion` ni `averias`. Fusión de prueba `git merge
    --no-commit --no-ff origin/spec-004` en un worktree temporal con una foto del árbol de trabajo,
    y después `merge --abort` y `worktree remove`: **sin conflictos**.
- [X] T032 Avisar a Francisco de B1–B5 y de E1–En del analyze. **Texto preparado por Claude; lo
  envía el usuario.**
  - **Texto preparado (2026-11-12)**, en `estado_proyecto.md` (spec-007, «Aviso a Francisco»).
    Marcada como preparada: el aviso lo envía Izan.
- [X] T033 Actualizar `estado_proyecto.md` y hacer el **commit de spec-007** en la rama `spec-007`
  (specs, código, pruebas y memorias de 007; **sin** `specs/000-base-comun/`). **Solo después
  del recorrido del usuario** (encargo del 2026-11-12: sin commit, push ni PR hasta entonces).
  - **Hecho (2026-11-12)**, por encargo de Izan tras cerrar T030 sin el recorrido en el
    navegador: commit `spec-007: …` con la identidad de Izan y push de la rama `spec-007`.
    **Sin PR** hasta que Francisco acepte B1–B5 (Fase 8), como en spec-003.

---

## Fase 8: Base común B1–B5 (final)

Responsable: **Izan Ruzafa**. Revisión: **Francisco Torres**. Los cambios están descritos en
`plan.md` §«Cambios de base común acordados con Francisco» y en
`memoria/02-clarify-spec-007.md` (tabla B1–B5). Hasta esta fase, `specs/000-base-comun/` no se
toca.

- [X] T034 Confirmar con Francisco el acuerdo sobre B1–B5, sobre todo B1: 007 no usa
  `EjecucionService.registroDeOrden`/`consumosDeActivo` ni `AveriasService.abiertasDeActivo`/
  `deActivoEnPeriodo`. Si rechaza alguno, ajustar antes el código y las pruebas afectados y
  anotar la decisión en `plan.md`.
  - **Hecho (2026-11-19)**: Francisco aceptó B1–B5 el 2026-11-19. No hay que tocar código,
    pruebas ni base común (ya estaban aplicados en `main`, commit `7d6dda8`). Con B1, el
    histórico mantiene sus consultas propias de solo lectura en `indicadores.historico` (R3 de
    `memoria/integracion-main.md`, cerrado); Francisco conserva `registroDeOrden`/`consumosDeActivo`.
  - Situación anterior (2026-11-12): Francisco aún no había contestado al aviso. Por decisión de Izan, para
    integrar todo en `main`, B1–B5 se aplican sin esperar (T035–T037) con la **aceptación de Francisco pendiente de confirmar**.
    Si Francisco rechaza alguno, se ajusta con un commit nuevo (código, pruebas y base común).
- [X] T035 Aplicar los cambios aceptados en la base común:
  - B1 en `specs/000-base-comun/contracts/servicios-entre-modulos.md`, en la columna «Lo usa»
    de las cuatro filas;
  - B1 en `specs/000-base-comun/plan.md` (D8, D9);
  - B2–B5 en `specs/000-base-comun/contracts/07-historico.md`.
  - **Hecho (2026-11-12)**: B1 en las filas de `abiertasDeActivo`/`deActivoEnPeriodo`,
    `registroDeOrden` y `consumosDeActivo` (con una nota) y en D8/D9 del `plan.md` común; B2–B5
    en `contracts/07-historico.md` (apartados «Filtros», «Resumen», «Activos de baja»,
    `ActivoHistorico` y «Canceladas»). El código ya los seguía: no se toca.
- [X] T036 Registrar los cambios en `memoria/cambios-base-comun-izan.md`: qué cambia, por qué
  (clarify Q1, Q2, Q3 y Q5 de spec-007), a quién afecta (B1 a spec-005, 006 y 008) y la fecha
  del acuerdo. Marcar B1–B5 como aplicados en `memoria/02-clarify-spec-007.md` y en `plan.md`.
  - **Hecho (2026-11-12)**, con «aceptación de Francisco pendiente de confirmar» en lugar de la fecha del acuerdo.
    Fecha del acuerdo: 2026-11-19.
- [X] T037 Hacer un **commit aparte de base común** («base común: … de spec-007») que vaya
  **después** del commit de spec-007 (T033), como en spec-002 y spec-003. Así cada commit
  compila. Después, push y PR de `spec-007` a `main` con los dos commits, revisada por Francisco.
  - **Hecho (2026-11-12)**: commit de base común después de `5e1d2e2` y push. La PR se abre
    después de `git merge main` (con spec-004 y spec-005), con la revisión de Francisco a
    posteriori.

---

## Fase 9: Convergencia

Añadida por `/speckit-converge` el 2026-11-12 (registro en `memoria/04-converge-spec-007.md`).
Responsable: **Izan Ruzafa**; revisión: **Francisco Torres**.

- [X] T038 Alinear `memoria/recorridos/recorrido_spec007.py` con `quickstart.md`: las comprobaciones
  de errores de entrada y 404 son la §4 del quickstart, no un «V22» (F1, plan: Validación)

---

## Estado de la implementación (2026-11-12)

- **Hechas**: T001–T028 (28/37). Pruebas en contenedores:
  - backend **157/157** (+26: 25 en `indicadores/historico/` y 1 de regresión en
    `ServiciosPublicosOrdenesTest`), con `ArquitecturaModularTest` en verde;
  - frontend **71/71** (+18 en 4 ficheros nuevos);
  - `vite build` OK y `oxlint` sin avisos en el código de spec-007 (los 2 que quedan son
    anteriores: `OrdenesPagina.jsx` de spec-003 y `AuthContext`).
  En las pasadas del frontend de esta fase no ha salido ningún error `window is not defined` de
  `modulos/activos`.
- **Pendientes**: ninguna. **Tareas 38/38** desde el 2026-11-19, cuando se cerró T034 (Francisco
  aceptó B1–B5 el 2026-11-19; ya estaban aplicados con T035–T037). T029–T033 se cerraron el
  2026-11-12 (T030 sin recorrido en el navegador, por decisión de Izan).
- **Desviaciones respecto al plan** (sin efecto en contratos ni base común):
  - Los records de respuesta están en `HI/servicio/HistoricoDtos.java` y no en `HI/web/`:
    `open-in-view` está desactivado, así que la conversión se hace dentro de la transacción del
    servicio y así este no depende de la capa web (decisiones 9 y 11).
  - `HistoricoRepository.totalesRepuestos` devuelve `List<Object[]>` (`{Repuesto, BigDecimal}`)
    en vez de un record anidado en la consulta JPQL.
  - La consulta corregida de `cerradasDeActivo` (unión por entidad y `cast`) funciona en JPQL; no
    hizo falta la alternativa nativa (analyze L1).
  - `PruebaHistorico.pedir()` hace `flush()` + `clear()` del `EntityManager` antes de cada
    petición. La prueba y la petición comparten transacción, y sin vaciar el contexto el lado
    inverso `Averia.ordenCorrectiva` llegaba vacío (CA20).
  - El top 3 del resumen se pinta con filas `Flex`, no con `List`, que está deprecado en antd 6.6.
  - Los resultados de las peticiones del frontend se guardan con la clave de lo pedido, en lugar
    de limpiar el estado dentro del efecto (regla `set-state-in-effect` de oxlint).

## Dependencias y orden de ejecución

### Dependencias de fase

- **Fase 1**: sin dependencias.
- **Fase 2**: depende de la 1 y bloquea las siguientes (DTO, repositorio, filtro, consulta de
  `cerradasDeActivo`, base de pruebas y API del frontend).
- **Fase 3 (US1)**: depende de la 2. Es el MVP.
- **Fase 4 (US2)**: depende de la 3 (servicio, controlador y página).
- **Fase 5 (US3)**: depende de la 3. Se puede hacer en paralelo con la 4 si no se toca a la vez
  `HistoricoService`.
- **Fase 6 (US4)**: las pruebas de permisos (T026) necesitan los 3 endpoints (T012, T018, T023);
  T027 y T028 son independientes.
- **Fase 7**: depende de las fases 3–6.
- **Fase 8**: depende de la 7 (T033: commit de spec-007) y del acuerdo con Francisco (T034).

### Dentro de cada fase

1. Pruebas del escenario (deben fallar).
2. Backend: repositorio → servicio → controlador.
3. Frontend: api → componentes → página → pruebas de componente.
4. Punto de control en verde antes de pasar.

### Oportunidades de paralelismo

- T004, T005, T006, T008 y T009 en paralelo (ficheros distintos); T002 antes de T003.
- Pruebas de backend de cada escenario (T010, T017, T021, T022 y T026) en paralelo entre sí.
- Frontend (T013, T019 y T024) en paralelo con el backend de su escenario cuando los DTO estén
  fijados (T004).

### Ejemplo de paralelismo (Escenario 1)

```text
T010 HistoricoListaTest ‖ T013 ListaIntervenciones ‖ T016 pruebas Vitest
→ T011 HistoricoService.historico → T012 controlador → T014 HistoricoPagina → T015 PaginaDeOpcion
```

## Estrategia de implementación

### MVP (Escenario 1)

1. Fases 1–2: fundamentos (consulta corregida, DTO, repositorio y filtro).
2. Fase 3: lista cronológica con averías abiertas.
3. **PARAR Y VALIDAR**: V1, V2, V15–V17 del quickstart + `HistoricoListaTest` en verde.
4. Fases 4–6 (detalle, filtros y resumen, permisos y enlace).
5. Fase 7: batería, recorridos y revisión de ficheros comunes.
6. Fase 8 tras el acuerdo con Francisco.

## Notas

- Ningún otro módulo depende de `indicadores.historico` (R3).
- Si spec-005 o spec-006 cambian el significado de los datos (p. ej., cancelar una orden en
  curso con registro), el histórico seguirá mostrando lo que haya en las entidades: revisar los
  hallazgos E* del analyze.

# Cambios de base común y ficheros comunes tocados por Izan

Registro para Francisco Torres de los cambios que hace Izan Ruzafa fuera de sus módulos
(principio VIII y revisión cruzada del principio VII). Más reciente arriba.

## 2026-11-20 · Datos de ejemplo · `V1_2`: Planta Valencia con 12 meses de historia (PENDIENTE de la revisión de Francisco a posteriori)

Commit directo en `main`, sin PR: Izan decidió el 2026-11-20 no abrir más PR y avisar a
Francisco para que revise después. Solo datos del perfil `dev` y scripts de recorrido; no
cambia código, esquema, API ni pruebas automáticas (las pruebas del backend no cargan los datos
de ejemplo).

| # | Fichero | Qué cambia | Por qué | A quién afecta |
|---|---|---|---|---|
| D1 | `BE/resources/db/datos-ejemplo/V1_2__datos_ejemplo_ampliados.sql` (nuevo) | Planta Valencia con 3 líneas (Mecanizado, Soldadura, Expedición) y 16 activos OPERATIVO; un plan ACTIVO por activo, todos fuera del horizonte de generación; 133 preventivas y 30 averías resueltas (con su correctiva, registro, consumos y, en las 3 críticas, aviso leído) en los últimos 12 meses. **`V1_1` no se toca** | Con 8 activos la demo del histórico (HU-07) y de los indicadores (HU-08) quedaba vacía | Demos de todos. No cambia la carga de HU-03, «Mis órdenes», los avisos no leídos ni las órdenes que crea «Generar órdenes» (2). Sí cambia: más filas en Activos, Indicadores e Histórico; la búsqueda «PRN» da 8 activos; la generación revisa 23 planes en lugar de 7; los técnicos ven más averías en «Mis averías» |
| D2 | `specs/000-base-comun/data-model.md` §4 | Nueva §4.5 con el contenido de `V1_2` y las cifras de MTBF/MTTR esperadas por línea | Documentar los datos que usan las demos | Nadie (documentación) |
| D3 | `memoria/recorridos/recorrido_spec003.py` y `recorrido_spec007.py` | spec-003: `planesRevisados` suma los 16 planes de `V1_2` (`PLANES_V1_2`), y V14/V16 descuentan las demás órdenes de Ana en la semana siguiente (fallaban en viernes, sábado o domingo, cuando la orden de PL-1 en D+3 cae en esa semana; no era por `V1_2`). spec-007: la búsqueda «PRN» incluye PRN-11…PRN-15 | Ajustar las comprobaciones a los datos nuevos | Solo scripts de Izan |

Comprobación (2026-11-20, `main` + `V1_2`, con `down -v` + `up --build` antes de cada recorrido):
`recorrido_integracion.py` 19/19, `recorrido_spec002.py` 20/20, `recorrido_spec003.py` 19/19 y
`recorrido_spec007.py` 18/18; backend en Docker 232/232. MTBF/MTTR de la Planta Valencia en el
navegador (Playwright, usuario `fiabilidad`), iguales al cálculo por SQL (tabla de §4.5).

**Aviso a Francisco**: «Francisco: he subido a `main` `V1_2__datos_ejemplo_ampliados.sql`
(Planta Valencia, 16 activos y 12 meses de preventivas y averías resueltas) para que la demo
tenga datos. No toca `V1_1` ni crea técnicos ni órdenes abiertas, así que tus casos de 004, 005,
006 y 008 siguen igual; en Indicadores salen 3 líneas más. Detalle en `data-model.md` §4.5.
¿Le echas un vistazo cuando puedas?»

## 2026-11-19 · Frontend · Tema «industrial oscuro», `Layout` común y arreglo de N10 (PENDIENTE de la revisión de Francisco)

Rama `frontend-tema-industrial` (desde `main` `369d782`), **con PR y revisor Francisco
(`fte4-ua`); no se fusiona sin su revisión**. Encargo de Izan: dar a la app una identidad visual
propia. Solo presentación: no cambia la API, los roles, los textos de los módulos, los
`aria-label` existentes ni la estructura de los formularios.

| # | Fichero | Qué cambia | Por qué | A quién afecta |
|---|---|---|---|---|
| T1 | `FE/src/estilos/tema.js` (nuevo) y `FE/src/main.jsx` | `ConfigProvider theme={TEMA}`: base gris acero (`#1f2933`/`#323f4b`), primario naranja `#c2410c` (contraste AA 5,2:1 sobre blanco; el naranja vivo `#f97316` solo como adorno), fondo `#eef1f4`, radios 8/10, sombras algo más marcadas, Menu oscuro y Table/Card ajustados. Éxito, aviso y error siguen siendo los semánticos de Ant Design | Identidad visual común; antes era el tema por defecto | Todos los módulos (el azul primario pasa a naranja en botones, enlaces, pestañas e interruptores) |
| T2 | `FE/package.json` y `package-lock.json` | Dependencia nueva `@fontsource/inter` (^5.3.0), importada en `main.jsx` (pesos 400–800). Se sirve desde el propio bundle, sin CDN: funciona sin internet | Tipografía Inter | Nadie más (las pruebas no cargan `main.jsx`) |
| T3 | `FE/src/estilos/tema.css` (nuevo) | Fuente del `body`, números tabulares (`Statistic`, tablas, `Progress`, `Badge`), cabecera de página uniforme (el primer `h3`/`h4` de cada página con barra naranja), tarjetas con sombra y **borde de acento a la izquierda según la etiqueta de estado** de su cabecera (`:has()` sobre `.ant-card-extra .ant-tag-*`: verde, aviso, error, informativo), estilos del `Layout` y del login | Detalles comunes sin tocar la lógica de los módulos | Todos los módulos, solo en lo visual |
| T4 | `FE/src/componentes/Layout.jsx` y `Logotipo.jsx` (nuevo) | `Sider` oscuro (`theme="dark"`, acero, rejilla tenue y franja de seguridad), elemento activo en naranja con barra a la izquierda, logotipo SVG en línea (engranaje + llave) con «SI-12 / Mantenimiento». Cabecera con avatar, nombre y **etiqueta (`Tag`) de rol** (antes «nombre · rol» en texto), y «Cerrar sesión» con icono. **Arreglo de N10** (recorrido T057 de spec-002): `breakpoint="md"`, `collapsedWidth={0}`, `trigger={null}` y botón «Abrir menú» en la cabecera; por debajo de 768 px el menú se abre encima del contenido con un velo y se cierra al elegir una opción | N10: a 390 px había desplazamiento horizontal en todas las páginas | Todos los módulos (estructura común); `Layout.test.jsx` pasa sin cambios |
| T5 | `FE/src/auth/LoginPage.jsx` | Panel de marca con fondo de acero, rejilla, engranaje y franja de seguridad (CSS + SVG) y el formulario en una tarjeta con borde naranja; en móvil el panel pasa arriba. El formulario, sus etiquetas y el botón «Entrar» no cambian | Pantalla de entrada con más presencia | Nadie (fichero común de la base) |
| T6 | `FE/src/modulos/planes/ChecklistsPagina.jsx`, `modulos/ordenes/CargaTecnicos.jsx`, `modulos/ordenes/VistaSemana.jsx` | Solo 3 colores fijos que eran el azul primario antiguo: número de punto no crítico (`#1677ff` → acero `#323f4b`), borde del filtro «Sin asignar» activo (`#1677ff` → `#c2410c`) y fondo del día de hoy (`#e6f4ff` → `#fff7ed`). Los colores semánticos (prioridades, urgencia, errores) no se tocan | Chocaban con el primario naranja | Solo módulos de Izan (spec-002/003) |

Comprobación (2026-11-19):
- Pruebas en Docker: frontend 121/121 y backend 231/231, exit 0, sin `window is not defined`
  (frontend en 2 pasadas). `oxlint`: 0 errores, los 3 avisos que ya había. `vite build` correcto (imagen
  de `docker compose up --build`).
- Navegador (Playwright, 1440×900 y 390×844; capturas revisadas por Izan, fuera del repo): login, Activos,
  Planes (PRN-01), Checklists, Mis órdenes (`tecnico1`) e Indicadores. En móvil,
  `document.documentElement.scrollWidth <= clientWidth` en todas (390 = 390), y el menú se
  abre con el botón y se cierra al navegar. **N10 queda resuelto.**

**Aviso a Francisco**: «Francisco: en la rama `frontend-tema-industrial` (PR con tu revisión) he
cambiado el tema global y el `Layout` común: tema "industrial oscuro" (acero y naranja) en
`main.jsx` con `src/estilos/tema.js`, CSS común en `src/estilos/tema.css`, fuente Inter con
`@fontsource` (dependencia nueva), `Sider` oscuro plegable en móvil (arreglo de N10) y login
nuevo. No cambian textos, roles ni `aria-label`, y tus pruebas pasan sin tocarlas. Si en tus
módulos no hay colores fijos que choquen (solo rojos y grises semánticos); en lo nuevo, mejor
los del tema (`theme.useToken()`) que el azul `#1677ff`. ¿Me la revisas?»

## 2026-11-19 · spec-002 · `UsuariosService.obtener` (U1 de spec-002, aceptado por Francisco el 2026-11-19)

Origen: hallazgo U1 de `memoria/03-analyze-spec-002.md`. Se aplica en un commit de base común
**anterior** al de spec-002 (T060 lo necesita para compilar), rama `spec-002`, fusionada
directamente en `main` por decisión de Izan (revisión de Francisco a posteriori, principio VII).

| # | Fichero | Qué cambia | Por qué | A quién afecta |
|---|---|---|---|---|
| U1 | `BE/usuarios/servicio/UsuariosService.java` y `contracts/servicios-entre-modulos.md` (fila nueva de `usuarios`) | Método nuevo de solo lectura `obtener(Long id): Usuario`: devuelve el usuario esté activo o no; `NoEncontradoException` (404) si no existe. No cambia ninguna firma existente | `LecturaContador` solo guarda `usuarioId`, y `GET /api/activos/{id}/lecturas` debe dar `usuario: {id, nombre}` (T060 de spec-002) | Solo spec-002 lo usa; disponible para cualquier módulo (todos pueden usar `usuarios`, research R9) |

También se actualiza `contracts/01-activos.md` §Lecturas (`usuario: {id, nombre}`); es contrato
de Izan (módulo `activos`) y compatible hacia atrás: solo añade el campo `nombre`.

## 2026-11-13 · Pruebas del frontend · Limpieza común de avisos (ACEPTADO por Francisco el 2026-11-13)

Rama `frontend-pruebas-mensajes`. Solo se tocan pruebas y su configuración; ningún componente.

| # | Fichero | Qué cambia | Por qué | A quién afecta |
|---|---|---|---|---|
| M1 | `FE/test/setup.js` (común) | Añade `cerrarMensajes()` y un `afterEach` global que primero llama a `cleanup()` de Testing Library y después cierra los avisos `message` de Ant Design: `message.destroy()` en `act`, emite `transitionend` a mano y espera a que `.ant-message` desaparezca. El `cleanup()` explícito hace que el cierre vaya siempre después del desmontaje, sin depender del orden de los `afterEach` de Vitest. El `cleanup()` automático que viene detrás no hace nada | Con las 8 specs en `main`, el frontend salía a veces con exit 1 por `ReferenceError: window is not defined`, aunque pasaran las 121 pruebas. Lo provocaban avisos `message` con su temporizador de 3 s aún vivo cuando se desmontaba jsdom. Es la misma causa que la PR #3 arregló solo en `modulos/activos`, y ahora aparecía en `averias` (006) y `planes` (002) | Todas las pruebas del frontend (Izan y Francisco) |
| M2 | `FE/modulos/activos/entornoPruebas.js` y 4 pruebas de `activos` (`ArbolActivosPagina`, `FormularioActivo`, `LecturasActivo`, `RepuestosPagina`) | Sale de aquí `cerrarMensajes` y se quitan sus `afterEach` locales, que ya sobran. Las pruebas importan `entornoPruebas.js` solo por `asyncUtilTimeout` y `ResizeObserver` | Evitar tener el mismo código dos veces | Solo spec-001 |

No ha hecho falta añadir esperas al estado final en ninguna prueba.

**Cifras en Docker (`frontend-test`)**:

| Momento | Pasadas | Exit 1 | Origen de `window is not defined` |
|---|---|---|---|
| Antes, `main` `ab12630`, sesión anterior | 5 | 3 | `averias/ReportarAveriaPagina.test.jsx` (1 pasada) y `planes/PlanesPagina.test.jsx` (2 pasadas) |
| Antes, esta rama sin el cambio (`227787a`) | 9 válidas | 1 | `planes/PlanesPagina.test.jsx` |
| **Después**, con el cambio | 10 (+1 de prueba) | **0** | ninguno; 121/121 en todas |

- La pasada 1 del «antes» de esta rama no cuenta: se editó `setup.js` mientras se ejecutaba,
  porque el contenedor monta `./frontend` en vivo.
- Además, con el cambio: backend 231/231 y `oxlint` con 0 errores. Hay 3 avisos que ya estaban
  antes, en `OrdenesPagina.jsx`, `MisOrdenesPagina.jsx` y `AuthContext.jsx`, que no se han tocado.

## 2026-11-12 · spec-007 · Clarify (APLICADO; aceptados por Francisco el 2026-11-19)

Origen: `memoria/02-clarify-spec-007.md` (Q1, Q2, Q3 y Q5; tabla B1–B5). Francisco recibió el
aviso (T032) y **aceptó B1–B5 el 2026-11-19** (T034 de spec-007 cerrada). Por decisión de Izan, para integrar todo en `main`, se
aplicaron en la Fase 8 de `specs/007-historico-intervenciones/tasks.md` (T035–T037), en un commit
de base común **posterior** al de spec-007 (`5e1d2e2`). El código de spec-007 ya los seguía, así
que no hubo que tocarlo. **Si Francisco rechaza alguno, se ajusta con un commit nuevo.**

| # | Fichero | Qué cambia | Por qué | A quién afecta |
|---|---|---|---|---|
| B1 | `contracts/servicios-entre-modulos.md` (filas de `AveriasService.abiertasDeActivo`/`deActivoEnPeriodo`, `EjecucionService.registroDeOrden` y `consumosDeActivo`, más una nota) y `plan.md` común (D8, D9) | 007 lee registros de ejecución, resultados del checklist, consumos y averías abiertas con **consultas propias de solo lectura** en `indicadores.historico`, sobre las entidades comunes; los cuatro métodos dejan de tener a 007 como consumidor | Encargo de no implementar partes de Francisco; research R2 y R3 (`indicadores` es de solo lectura sobre el modelo común) | **spec-005** (E1: `registroDeOrden`/`consumosDeActivo` ya no hacen falta para 007; Francisco ya los implementó; decidido el 2026-11-19: 007 no los usa (R3 cerrado) y Francisco los conserva) y **spec-006/008** (`abiertasDeActivo`/`deActivoEnPeriodo` solo si los quiere 008) |
| B2 | `contracts/07-historico.md` («Resumen») | Solo las COMPLETADAS del filtro; averías de origen de esas correctivas (4 gravedades siempre); top 3 por `cantidadTotal` desc. y código | Q1 | Solo spec-007 |
| B3 | `contracts/07-historico.md` («Filtros») | `tipo`, `desde` y `hasta` opcionales e independientes; `tamano` 20 por defecto; 400 con `campos` por rango invertido, `tipo` desconocido, fecha mal formada, `pagina` negativa o `tamano` fuera de 1–100 | Q2 | Solo spec-007 |
| B4 | `contracts/07-historico.md` («Canceladas») | Técnico asignado o `null`, `minutosEmpleados = null`; detalle sin `inicio`, `fin`, observaciones, puntos ni consumos | Q5 | Solo spec-007 |
| B5 | `contracts/07-historico.md` (`ActivoHistorico`, «Activos de baja») | `activo` = `ActivoResumen` + `fechaBaja`, `linea` y `planta`; histórico de un activo de baja igual que el de uno operativo | Q3 | Solo spec-007 |

Avisos a Francisco del analyze de spec-007, que no cambian la base común:
- **E1**: ver B1.
- **E2** (spec-005): el histórico muestra tal cual lo que guarda spec-005 al cerrar una orden:
  `tecnicoNombre`, `fin`, minutos, resultados por posición, consumos y la avería RESUELTA con
  `fechaResolucion = fin`.
- **E3** (spec-006 y 008): «avería abierta» sigue siendo `estado = ABIERTA`.
- Ficheros comunes: solo `FE/componentes/PaginaDeOpcion.jsx` (+2 líneas, `/historico`).

## 2026-11-12 · spec-003 · Clarify y analyze (ACEPTADO por Francisco el 2026-11-12 y aplicado)

Origen: `memoria/02-clarify-spec-003.md` (Q2, Q3 y Q4; tabla B1–B6) y BC1 de
`memoria/03-analyze-spec-003.md`. Francisco los aceptó tal como se propusieron. Se aplicaron en
la Fase 7 de `specs/003-generacion-ordenes-trabajo/tasks.md` (T050), en un commit de base común
**posterior** al de spec-003 (`98b359c`), para que cada commit compile. El código de spec-003
ya los seguía, así que no hubo que tocarlo.

| # | Fichero | Qué cambia | Por qué | A quién afecta |
|---|---|---|---|---|
| B1 | `data-model.md` §OrdenTrabajo | La **carga** cuenta las EN_CURSO y solo las PENDIENTE cuyo activo no está `DE_BAJA`; valor calculado `activoDeBaja`; nueva regla de **asignación automática**: técnico activo de menor ocupación en la semana, después el de menos órdenes y después por orden alfabético; si todos pasan del 100 %, al menos ocupado con aviso; sin técnicos activos, sin asignar con aviso; una a una dentro de la ejecución | Q2 («carga equilibrada») y Q4 (pendientes de un activo de baja) | Solo spec-003 muestra la carga (indirecto para 006: sus correctivas cuentan) |
| B2 | `contracts/03-ordenes.md` | `PATCH /api/ordenes/{id}`: 409 si el activo está de baja (la cancelación sigue permitida, también se indica en `POST …/cancelacion`) | Q4 | Solo spec-003 |
| B3 | `contracts/03-ordenes.md` §DTO compartidos | Campo nuevo `activoDeBaja` (boolean, calculado) en `OrdenResumen` y, por tanto, en `OrdenDetalle`; compatible hacia atrás | Q4 | **spec-004 a spec-007** (usan el DTO). Al fusionar spec-004 hay que unificar sus `OrdenResumen`/`OrdenDetalle` con los `OrdenResumenDto`/`OrdenDetalleDto` de spec-003 (E2) |
| B4 | `servicios-entre-modulos.md` (fila `marcarEnCurso`) y tabla de transiciones de `data-model.md` (fila «Iniciar») | `OrdenesService.marcarEnCurso`: 409 si el activo de la orden está `DE_BAJA`; las ya en curso se pueden cerrar | Q4: un activo de baja es de solo lectura | **spec-005** (E3): su `plan.md` debe esperar este 409 |
| B5 | `contracts/03-ordenes.md` | Respuesta de `POST /api/ordenes/generacion`: añade `planesConOrdenAbierta` y `avisos` (sobrecarga o «sin técnico activo») | Q2 | Solo spec-003 |
| B6 | `data-model.md` §OrdenTrabajo y `contracts/03-ordenes.md` | `duracionEstimadaHoras` > 0 y ≤ 40 con 2 decimales; 400 del `PATCH`: fecha fuera de [hoy, hoy + 365], técnico inexistente, inactivo o sin rol TECNICO, duración fuera de rango y petición sin cambios. Además se fija el orden 404 → 409 → 409 → 400 | Q3 | Indirecto: la duración por defecto de las correctivas de spec-006 (2 h) está dentro del rango |
| BC1 | `data-model.md` §OrdenTrabajo (campo `tecnico`) | La regla «rol TECNICO y activo» se aplica **al asignar**; si el técnico se desactiva después, sus órdenes conservan el técnico | Analyze de spec-003 (la regla antigua dejaba en estado inválido las pendientes de un técnico desactivado) | spec-004 y spec-005 (las órdenes de un técnico inactivo siguen siendo suyas) |

Otros avisos enviados a Francisco el mismo día (T047), que no cambian la base común:
- **E1** (spec-006): su `plan.md` llama a `crearCorrectiva(averiaId, prioridad)`, pero la firma
  común es `crearCorrectiva(Averia)`. Además, HU-06-CA2 pide orden correctiva también con
  gravedad media.
- **E4** (spec-005 y spec-006): ya puede quitar los `@MockitoBean` de `OrdenesService`.
- **Fichero común** `frontend/vite.config.js`: `testTimeout: 20000`, para que la suite del
  frontend no falle por tiempo con 12 workers en Docker sobre Windows. Junto con
  `FE/componentes/PaginaDeOpcion.jsx` (dos líneas, `/ordenes`), son los únicos ficheros comunes
  que toca spec-003. **No** se toca `App.jsx`, `test/setup.js`, `menu.js`, `Layout.jsx` ni el
  tema.

## 2026-11-05 · spec-002 · Implementación: lo que afecta a Francisco (T058)

Rama `spec-002`, sin commit todavía.

- **Servicios reales para spec-005**: `PlanesService.registrarEjecucion` y
  `LecturasContadorService.registrar` ya están implementados (mismas firmas que la Fase 0;
  `registrar` sigue devolviendo `void`). Cuando spec-002 entre en `main` se pueden retirar sus
  `@MockitoBean`. Comportamiento que verán sus pruebas:
  - `registrar` rechaza con **400** una lectura menor que la última (mensaje «El contador no
    puede disminuir.», `campos.valorHoras`), con más de 2 decimales o de más de 9.999.999 h, y
    con **409** si el activo está de baja. Una lectura igual a la última se acepta.
  - `registrarEjecucion(planId, fecha, horas)`: fija `fechaUltimaEjecucion`; en planes por
    horas, `horasUltimaEjecucion = horas` o, si llega `null`, las horas actuales del activo.
    Funciona aunque el activo esté de baja.
- **Planes de un activo de baja**: siguen ACTIVO pero en suspenso (`suspendido=true`), no salen
  en `planesActivos()` y vuelven solos al reactivar el activo (ya aceptado en el clarify).
- **Ficheros comunes del frontend**:
  - `FE/componentes/PaginaDeOpcion.jsx`: dos líneas nuevas en `PAGINAS` (`/planes` y
    `/checklists`) y sus dos `import`.
  - **No** se ha tocado `Layout.jsx`, el tema global, `App.jsx`, `menu.js` ni `test/setup.js`.
- **Pendiente U1** (analyze de spec-002): sigue sin acordar el método de lectura por id en
  `UsuariosService`. Mientras tanto, `GET /api/activos/{id}/lecturas` devuelve `usuario: {id}`
  y la ficha muestra «Usuario n.º id».

## 2026-11-05 · spec-002 · Clarify (ACEPTADO por Francisco y aplicado)

Origen: `memoria/02-clarify-spec-002.md` (Q1 y Q3). Aplicado sin commit todavía.

- `data-model.md`: los planes ACTIVO de un activo `DE_BAJA` quedan en suspenso (no generan
  órdenes, no se modifican ni activan, sí se desactivan; se reanudan al reactivar); valor
  calculado `suspendido`; límites de `intervalo` (1–3.650 días o 1–100.000 h),
  `duracionEstimadaHoras` (≤ 40, 2 decimales) y `LecturaContador.valorHoras` (≤ 9.999.999,
  2 decimales, igual a la última se acepta).
- `contracts/02-planes.md`: 409 «activo de baja» en `PUT /api/planes/{id}` y campo
  `suspendido` en `PlanDto`.
- `contracts/servicios-entre-modulos.md`: `PlanesService.planesActivos()` excluye los planes de
  activos `DE_BAJA`.
- **Efecto en spec-005 (Francisco)**: una `lecturaHoras` del cierre fuera de esos límites se
  rechaza igual que una lectura suelta; `registrarEjecucion` sigue funcionando aunque el activo
  esté de baja (la orden abierta se puede cerrar).

## 2026-10-29 · spec-001 · Ficheros comunes del frontend (T046/T049) — RESUELTO SIN CONFLICTO

**Actualización (T049)**: en lugar de pedir a spec-004 que cambie, `spec-001` se ha adaptado
para que la fusión sea automática:

- `frontend/src/test/setup.js`: `spec-001` ya **no lo modifica** (queda como en `main`); su
  sustituto de `ResizeObserver` está en `frontend/src/modulos/activos/entornoPruebas.js`, que
  importan solo sus pruebas y que no hace nada si el global ya existe. Al fusionar se queda el
  bloque que añade spec-004.
- `frontend/src/App.jsx`: `spec-001` solo cambia dos líneas que spec-004 no toca (el import de
  `PaginaPendiente` → `PaginaDeOpcion` y la línea que la pinta dentro del `map`). El mapa
  ruta → página vive en el nuevo `frontend/src/componentes/PaginaDeOpcion.jsx`.
- Comprobado con `git merge-file` (base `main`, `spec-001` y `origin/spec-004`): **0
  conflictos** en los dos ficheros; el `App.jsx` resultante conserva las rutas de spec-004
  (`/mis-ordenes`, `/mis-ordenes/:id`, `RUTAS_IMPLEMENTADAS`) y usa `PaginaDeOpcion` para el
  resto.
- Opcional para más adelante (no bloquea): spec-004 podría añadir `'/mis-ordenes'` a `PAGINAS`
  de `PaginaDeOpcion.jsx` y quitar `RUTAS_IMPLEMENTADAS`; dejaría una línea por ruta en un solo
  sitio.

### Situación original (registro)

**Aviso**: spec-001 (rama `spec-001`, sin commit todavía) y spec-004 (rama `origin/spec-004`)
modifican **los mismos dos ficheros comunes de formas distintas**. Al fusionar la segunda rama
en `main` habrá conflicto.

| Fichero | spec-001 (Izan) | spec-004 (Francisco) |
|---|---|---|
| `frontend/src/App.jsx` | Mapa `PAGINAS = { ruta → componente }`; el `map` de `OPCIONES_MENU` pinta la página del mapa o `PaginaPendiente` | `RUTAS_IMPLEMENTADAS = new Set(['/mis-ordenes'])`, dos `<Route>` explícitas (`/mis-ordenes` y `/mis-ordenes/:id`) y filtra esas rutas del `map` |
| `frontend/src/test/setup.js` | Sustituto de `ResizeObserver` (lo usan `Tree` y `Popconfirm`) | El mismo sustituto (`rc-table`), con otro comentario |

**Propuesta** (para que cada spec añada una línea y no haya más conflictos):

1. `App.jsx`: quedarse con el mapa `PAGINAS` de spec-001 para todas las rutas del menú y
   añadir aparte solo las rutas que **no** están en el menú (hoy `/mis-ordenes/:id`; mañana
   `/ejecucion/ordenes/:id` de spec-005):

   ```jsx
   const PAGINAS = {
     '/activos': ArbolActivosPagina,
     '/tipos-activo': TiposActivoPagina,
     '/repuestos': RepuestosPagina,
     '/mis-ordenes': MisOrdenesPagina,
   }
   // …dentro del <Route> con Layout, después del map de OPCIONES_MENU:
   <Route
     path="/mis-ordenes/:id"
     element={
       <RutaProtegida roles={['TECNICO']}>
         <MisOrdenDetalle />
       </RutaProtegida>
     }
   />
   ```

   Con esto sobra `RUTAS_IMPLEMENTADAS` y la ruta explícita de `/mis-ordenes` (los roles salen
   de `OPCIONES_MENU`, igual que ahora).
2. `setup.js`: dejar **un solo** bloque `if (!window.ResizeObserver) { … }`, con el comentario
   «jsdom tampoco implementa ResizeObserver y Ant Design lo usa (Tree, Popconfirm, tablas…)»,
   y quitar el duplicado.
3. Quien fusione en segundo lugar resuelve el conflicto así; el otro lo revisa en la PR.
   Comprobación: `docker compose --profile test run --rm frontend-test` en verde (hoy 18/18 en
   `spec-001`).

Tarea de seguimiento: T049 de `specs/001-jerarquia-activos-repuestos/tasks.md` (hecha: ver la
actualización de arriba).

## 2026-10-29 · spec-001 · Base común (ACEPTADO por Francisco el 2026-10-29)

- `specs/000-base-comun/data-model.md`: transición DE_BAJA → OPERATIVO (reactivación,
  HU-01-CA16), `fechaBaja` vuelve a nulo; un activo de baja es de solo lectura (HU-01-CA15) y
  su baja no cancela órdenes abiertas (HU-01-CA6); un repuesto solo se elimina sin consumos y
  arrastra sus vínculos (HU-01-CA17/CA18).
- `specs/000-base-comun/contracts/01-activos.md`: `POST /api/activos/{id}/reactivacion`,
  `DELETE /api/repuestos/{id}`, `avisos` en `PUT`/`DELETE` de activos y 409 en vínculos de
  activos de baja.
- `specs/000-base-comun/contracts/servicios-entre-modulos.md`: interfaces
  `OrdenesAbiertasDeActivo` (la implementará spec-003) y `PlanesActivosDeActivo` (spec-002),
  y regla de `ActivosService.cambiarEstado`: **no modifica un activo DE_BAJA** (afecta a
  spec-005 y spec-006).
- Avisado el 2026-10-29 (E1 de `memoria/03-analyze-spec-001.md`, cerrado): su
  `specs/006-reporte-averias/plan.md` dice que `exigirNoDeBaja` da 400; la base común y la
  implementación de spec-001 dan **409**.
- Para Francisco: `ActivosService` ya está implementado en `spec-001`; cuando entre en `main`
  puede retirar los `@MockitoBean` de `ActivosService` de 004/005/006/008.

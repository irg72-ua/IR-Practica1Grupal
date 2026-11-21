# Plan técnico: Histórico de intervenciones de un activo

**Identificador**: spec-007 · **Rama**: `spec-007` · **Fecha**: 2026-11-12 ·
**Responsable**: Izan Ruzafa · **Revisor**: Francisco Torres

**Entrada**: `specs/007-historico-intervenciones/spec.md` (clarificado el 2026-11-12, con las
respuestas elegidas por Claude, confirmadas por Izan el 2026-11-12) · constitución v1.2.0 · base
común `specs/000-base-comun/` (`plan.md` D8/D9, `research.md` R2, R3, R4, R6, R9, R10,
`data-model.md` §OrdenTrabajo, §RegistroEjecucion, §ConsumoRepuesto, §Averia y §4.4 de datos
de ejemplo, `contracts/00`, `01-activos.md`, `05-ejecucion.md` (`ConsumoDto`),
`06-averias.md` (`AveriaDto`), `07-historico.md` y `servicios-entre-modulos.md`) · código de
spec-001/002/003 ya en `main` (`ActivosService.obtener`, `OrdenesService.cerradasDeActivo` y
`obtener`).

**Nota**: este plan solo concreta la base común y no la contradice (principio VIII), salvo en
los cambios **B1–B5** del clarify, que se dan por aceptados de forma **provisional**: el plan se
diseña como si estuvieran aplicados, pero `specs/000-base-comun/` no se toca hasta el acuerdo
con Francisco (§«Cambios de base común acordados con Francisco» y Fase final de
`tasks.md`). Igual que spec-001, 002 y 003, no tiene `research.md`, `data-model.md` ni
`contracts/` propios: no queda ningún «NEEDS CLARIFICATION» y las decisiones de implementación
están en §«Decisiones técnicas».

> **Actualización 2026-11-21 (analyze final, `memoria/03-analyze-spec-007-v2.md`)**: B1–B5 ya no
> son provisionales: se aplicaron el 2026-11-12 y Francisco los aceptó el 2026-11-19 (T034). Los
> métodos de `EjecucionService` y `AveriasService` ya no lanzan `UnsupportedOperationException`;
> el histórico sigue usando su repositorio propio de solo lectura (B1, R3 cerrado). El texto se
> conserva como la decisión que se tomó en su momento.

## Resumen

Consulta de solo lectura, para planificador y responsable de fiabilidad, del histórico de
intervenciones cerradas (completadas y canceladas) de un activo:
- lista paginada, de la más reciente a la más antigua;
- averías abiertas encima;
- filtros por tipo y rango de fechas;
- resumen del periodo (preventivas, correctivas, averías por gravedad, top 3 de repuestos);
- detalle de cada intervención (checklist con resultados, consumos, observaciones, avería de
  origen).

Se accede desde la opción de menú «Histórico» (ya en `menu.js`) y desde un enlace «Ver
histórico» en la ficha del activo.

Enfoque:
- Las órdenes cerradas salen de **`OrdenesService.cerradasDeActivo`** (spec-003, Izan). Su
  firma no cambia, pero se corrige para que filtre y ordene por la **fecha de la intervención**
  que fija el contrato.
- Los registros de ejecución, resultados del checklist, consumos y averías abiertas se leen con
  un **repositorio propio de solo lectura** en `indicadores.historico` sobre las entidades
  comunes (B1). Así no se depende de `EjecucionService`/`AveriasService`, que son de Francisco
  y en `main` lanzan `UnsupportedOperationException`.
- Sin entidades ni migraciones nuevas. En el frontend, una página `/historico` con buscador,
  cabecera, resumen, línea de tiempo o tabla y un panel de detalle.

## Contexto técnico

Heredado de la base común; nada nuevo:

- **Lenguaje/versión**: Java 21; JavaScript con JSX / Node 24.
- **Dependencias principales**: Spring Boot 4.0.x (Web, Data JPA, Security); React 19, Vite,
  Ant Design 6, React Router, dayjs, iconos de `@ant-design/icons`. Componentes de Ant Design:
  - estructura: `Card`, `Row`/`Col` responsive, `Flex`, `Descriptions`, `Drawer`, `Empty`;
  - datos: `Statistic`, `Table`, `Timeline`, `Tag`, `Badge`, `Alert`, `Tooltip`, `Skeleton`;
  - filtros y búsqueda: `AutoComplete`, `Segmented`, `DatePicker.RangePicker`.
  **Sin dependencias nuevas.**
- **Almacenamiento**: PostgreSQL 16; **sin migraciones**. Las tablas `orden_trabajo`,
  `registro_ejecucion` (con `orden_id` único), `ejecucion_resultado_punto`,
  `consumo_repuesto` (índice por `registro_id`) y `averia` (índice por `activo_id`) existen
  en V1.
- **Pruebas**: JUnit 5 + Spring Boot Test + MockMvc contra `db-test` (`PruebaIntegracion`:
  cada prueba crea sus datos y se revierte; sin datos de ejemplo, R6). Las pruebas pueden
  preparar datos con repositorios de otros módulos (`ArquitecturaModularTest` las excluye).
  Vitest + React Testing Library. El id `HU-07-CAn` va en el nombre de cada prueba. Todo
  **solo en contenedores** (R15).
- **Reloj**: spec-007 no depende de «hoy»; no necesita `Clock`.
- **Plataforma objetivo**: `docker compose up --build`; navegador en `http://localhost:8080`.
- **Objetivos de rendimiento**: SC-003, una página del histórico de un activo con 500
  intervenciones en < 2 s. Una página son 3 consultas (página de órdenes con su `count`,
  registros de esas ≤ 100 órdenes y averías abiertas), más 1 consulta agregada para el
  resumen. SC-001 (< 20 s localizar y abrir) lo da el buscador con autocompletado.
- **Escala/alcance**: decenas o cientos de intervenciones por activo; 3 endpoints REST; 1 página
  nueva con 5 componentes; unos 6 ficheros de backend y 10 de frontend.

## Comprobación de la constitución

*Puerta obligatoria (flujo de trabajo, punto 3). Referencia: constitución v1.2.0.*

| Principio | Cómo lo cumple spec-007 | Antes | Después |
|---|---|---|---|
| I. Idioma español | DTOs, mensajes («el rango de fechas no es válido», «la orden no está cerrada», «tipo de intervención desconocido»), textos de UI y comentarios en español | ✅ | ✅ |
| II. Pila obligatoria | Spring Boot en el módulo `indicadores` (subpaquete `historico`, R3); React + Ant Design; sin dependencias nuevas. `indicadores.historico` usa solo los servicios públicos `ActivosService` y `OrdenesService` (a su izquierda en el grafo R9) y **su propio** repositorio; no usa repositorios de otros módulos (ArchUnit Q13) | ✅ | ✅ |
| III. Capas | Controlador: convierte y valida parámetros (`tipo`, fechas, página), comprueba el rol y delega. Reglas (rango, qué es intervención, fecha y técnico de cada una, resumen, desempates, 409 de una orden no cerrada) en `HistoricoService`. Repositorio: solo consultas | ✅ | ✅ |
| IV. SDD | Spec clarificada → plan → tareas → código. `HU-07-CA1…CA21` trazados a endpoints y pruebas | ✅ | ✅ |
| V. Pruebas por criterio | Cada CA con al menos una prueba JUnit o Vitest con su id en el nombre; todo en contenedores | ✅ | ✅ |
| VI. Seguridad por roles | `hasAnyRole('PLANIFICADOR','RESPONSABLE_FIABILIDAD')` en los 3 métodos de `HistoricoController`; 403 a TEC y ADMIN_DATOS_MAESTROS y 401 sin sesión (CA12, CA13). El frontend oculta la opción y el enlace (CA19) | ✅ | ✅ |
| VII. Trabajo trazable | Rama `spec-007`; PR revisada por Francisco; el commit de base común (B1–B5) va aparte y **después** del de spec-007, como en spec-002 y spec-003 | ✅ | ✅ |
| VIII. Base común | Sin entidades ni migraciones nuevas; ninguna firma pública cambia (`cerradasDeActivo` mantiene la suya). B1–B5 se diseñan como aceptados **provisionalmente** y quedan **pendientes de acuerdo con Francisco**; no se aplican hasta entonces (Fase final). Aplicados el 2026-11-12 y **aceptados por Francisco el 2026-11-19** | ✅ | ✅ (B1–B5 aceptados el 2026-11-19) |

**Resultado**: puerta superada sin incumplimientos; no hay tabla de complejidad que justificar.

### Coherencia con la base común

| Punto | Base común | spec-007 |
|---|---|---|
| Ubicación | R3: `indicadores.historico`, solo lectura, nadie depende de él | Igual: `servicio/`, `repositorio/`, `web/` dentro de `indicadores.historico` |
| Endpoints y roles | `contracts/07-historico.md` (3 endpoints, PLAN y RF) | Los 3, con 400/404/409 (más B2–B5) |
| Orden y fecha | `fechaIntervencion` = `fin` del registro o `fechaCancelacion`; ambos días incluidos | Igual; se corrige `cerradasDeActivo`, que en `main` usa `fechaProgramada` (decisión 2) |
| Técnico | `RegistroEjecucion.tecnicoNombre` (copia al iniciar) | Igual; en canceladas, el técnico asignado (B4) |
| Fuentes de datos | `servicios-entre-modulos.md`: `EjecucionService.registroDeOrden`/`consumosDeActivo`, `AveriasService.abiertasDeActivo`/`deActivoEnPeriodo` | **B1**: consultas propias de solo lectura (decisión 3) |
| DTOs | `ActivoResumen`, `AveriaDto`, `ConsumoDto`, `RepuestoDto` | Mismo JSON; `activo` ampliado con `fechaBaja`, `linea` y `planta` (B5) |
| Paginación | `{contenido, pagina, tamano, totalElementos, totalPaginas}`, máx. 100 | `PaginaDto` común; 400 fuera de 1–100 (B3) |
| Activo de baja | «se sigue mostrando en histórico» | Igual (Q3); buscador con `incluirBaja=true` |
| Frontend | Ruta `/historico` («Histórico», PLAN y RF) ya en `menu.js` | Una entrada en `PaginaDeOpcion.jsx` |

## Estructura del proyecto

### Documentación (esta spec)

```text
specs/007-historico-intervenciones/
├── spec.md                       # ya existente (clarificado)
├── checklists/requirements.md    # ya existente
├── plan.md                       # ESTE fichero
├── quickstart.md                 # validación de la historia
└── tasks.md                      # /speckit-tasks
```

### Código fuente (a crear o modificar)

```text
backend/src/main/java/es/ua/si12/mantenimiento/
├── indicadores/historico/
│   ├── package-info.java                        # MODIFICA: comentario (B1: consultas propias)
│   ├── repositorio/HistoricoRepository.java     # NUEVO: Repository<RegistroEjecucion, Long>, solo lectura
│   ├── servicio/FiltroHistorico.java            # NUEVO: tipo y rango validados (Q2)
│   ├── servicio/HistoricoService.java           # NUEVO: lista, resumen y detalle
│   └── web/
│       ├── HistoricoController.java             # NUEVO: /api/historico
│       └── HistoricoDtos.java                   # NUEVO: records de salida
└── ordenes/repositorio/GestionOrdenesRepository.java  # MODIFICA: cerradasDeActivo por fecha de la intervención

backend/src/test/java/es/ua/si12/mantenimiento/
├── indicadores/historico/
│   ├── PruebaHistorico.java                     # NUEVO: base con constructores de datos
│   ├── HistoricoListaTest.java                  # NUEVO: CA1–CA5, CA17, CA18, CA20, orden y paginación
│   ├── FiltrosHistoricoTest.java                # NUEVO: CA8–CA10, CA15, CA16
│   ├── ResumenHistoricoTest.java                # NUEVO: CA11, CA14
│   ├── DetalleIntervencionTest.java             # NUEVO: CA6, CA7, CA21
│   └── PermisosHistoricoTest.java               # NUEVO: CA12, CA13
└── ordenes/ServiciosPublicosOrdenesTest.java    # MODIFICA: + prueba del orden por fecha de la intervención

frontend/src/api/historico.js                    # NUEVO: 3 llamadas + búsqueda de activos con incluirBaja
frontend/src/modulos/historico/
├── HistoricoPagina.jsx                          # NUEVO: buscador, cabecera, filtros, resumen y lista
├── ResumenPeriodo.jsx                           # NUEVO: estadísticas, gravedades y top 3
├── ListaIntervenciones.jsx                      # NUEVO: línea de tiempo o tabla, paginada
├── DetalleIntervencion.jsx                      # NUEVO: Drawer con checklist, consumos y avería
├── utilidades.js                                # NUEVO: colores, etiquetas y formato de tiempo
├── entornoPruebas.js                            # NUEVO: ResizeObserver local (no toca test/setup.js)
├── HistoricoPagina.test.jsx                     # NUEVO
├── ListaIntervenciones.test.jsx                 # NUEVO
└── DetalleIntervencion.test.jsx                 # NUEVO
frontend/src/modulos/activos/FichaActivo.jsx     # MODIFICA: enlace «Ver histórico» (PLAN y RF)
frontend/src/modulos/activos/FichaActivoHistorico.test.jsx  # NUEVO: prueba CA19 (no se toca ArbolActivosPagina.test.jsx, que cambia en la PR #3)
frontend/src/componentes/PaginaDeOpcion.jsx      # MODIFICA: 2 líneas (import y '/historico')
```

### Ficheros comunes y riesgo de conflicto con spec-004 (Francisco)

Revisado `git diff --stat main...origin/spec-004` (20 ficheros) el 2026-11-12.

| Fichero | ¿Lo toca spec-007? | ¿Lo toca spec-004? | Medida |
|---|---|---|---|
| `frontend/src/componentes/PaginaDeOpcion.jsx` | Sí: 1 import + 1 entrada `'/historico'` | No | Líneas propias: fusión sin conflicto (como 001–003) |
| `frontend/src/App.jsx`, `test/setup.js`, `menu.js`, `Layout.jsx`, tema, `vite.config.js` | **No** | `App.jsx` y `setup.js`, sí | Ninguna |
| `BE/ordenes/repositorio/OrdenTrabajoRepository.java` | **No** | Sí | spec-007 toca `GestionOrdenesRepository` (de spec-003) |
| `BE/ordenes/web/OrdenResumen.java`, `OrdenDetalle.java` | **No** (spec-007 tiene sus propios DTO) | Sí | Ninguna |
| `BE/ordenes/servicio/OrdenesService.java` | **No** (la firma y el cuerpo de `cerradasDeActivo` no cambian; cambia la consulta) | No | Ninguna |
| `frontend/src/modulos/activos/FichaActivo.jsx` | Sí (spec-001, de Izan) | No | Ninguna |
| `BE/ejecucion/**`, `BE/averias/**` (de Francisco) | **No** | No | B1 evita tocarlos |

## Decisiones técnicas

1. **Ubicación y dependencias** (R3, R9). Todo en `indicadores.historico`.
   `HistoricoService` usa `ActivosService.obtener` (404 si no existe), `OrdenesService`
   (`cerradasDeActivo` y `obtener`) y `HistoricoRepository`. Nadie depende de él.
   ArchUnit lo cubre: ningún repositorio ajeno y grafo de servicios acíclico.

2. **Selección y orden de las intervenciones** (HU-07-CA1–CA3, CA9, CA15; FR-002).
   - La lista y el resumen usan **la misma** llamada:
     `OrdenesService.cerradasDeActivo(activoId, tipo, desde, hasta, pageable)`, que solo
     devuelve COMPLETADA y CANCELADA (las pendientes y en curso nunca entran, CA3).
   - Se corrige su consulta en `GestionOrdenesRepository` sin cambiar la firma (spec-003, de
     Izan). La fecha de la intervención es
     `coalesce(r.fin, o.fechaCancelacion, o.fechaProgramada a las 00:00)`, con
     `left join RegistroEjecucion r on r.orden = o` (unión por entidad de JPQL; no crea
     ninguna dependencia de clases Java).
   - Se filtra por `cast(… as LocalDate) between :desde and :hasta` y se ordena por esa fecha
     desc. y por `o.id` desc. La `countQuery` usa la misma unión.
   - La consulta trae con `left join fetch` el plan, la avería y el técnico de cada orden.
     Así no hay N+1 ni en una página (≤ 100) ni en el resumen (hasta cientos), y el `count` va
     sin `fetch`.
   - Si Hibernate no admitiera la unión por entidad o el `cast` en JPQL, se usaría una consulta
     nativa equivalente con la misma firma (riesgo L1 del analyze).
   - La tercera alternativa (`fechaProgramada`) solo cubre datos anómalos: una completada sin
     registro, que con spec-005 no se da, o las órdenes de las pruebas de spec-003. Así la
     prueba existente de `cerradasDeActivo` sigue en verde.
   - *Alternativas descartadas*: dejar `fechaProgramada`, que contradice el contrato y ordena
     mal una orden que se ejecutó días después de su fecha; o una consulta de órdenes propia en
     `historico`, que duplicaría la regla «qué es una intervención».

3. **Datos de la ejecución y averías: consultas propias de solo lectura** (B1; HU-07-CA6,
   CA11, CA20). `HistoricoRepository extends Repository<RegistroEjecucion, Long>`, con
   consultas JPQL sobre las entidades comunes (R2: referencias JPA entre módulos permitidas):
   - `registrosDeOrdenes(Collection<Long> ordenIds)`: los registros de una página (≤ 100 ids;
     `orden_id` es único);
   - `registroDeOrden(Long ordenId)`: `Optional`;
   - `consumosDeRegistro(Long registroId)`: con `join fetch` del repuesto, ordenados por código;
   - `totalesRepuestos(Collection<Long> ordenIds, Pageable top3)`: `sum(c.cantidad)` por
     repuesto, ordenado por suma desc. y código;
   - `averiasAbiertas(Long activoId)`: estado ABIERTA, la más reciente primero, con su orden
     correctiva si la tiene.
   - *Alternativas descartadas*:
     - `EjecucionService.registroDeOrden`/`consumosDeActivo` y `AveriasService.abiertasDeActivo`:
       son de Francisco, siguen sin implementar en `main` y el usuario pidió no implementarlos;
       con *mocks*, la aplicación real devolvería 500.
     - Navegar desde `OrdenTrabajo`: no tiene el lado inverso del registro, y añadirlo cambia
       una entidad común.

4. **Cada intervención** (`IntervencionResumen`; HU-07-CA1, CA2; Q5, B4):
   - **completada**: fecha = `registro.fin`, técnico = `registro.tecnicoNombre`, minutos =
     `registro.minutosEmpleados`;
   - **cancelada**: fecha = `fechaCancelacion`, técnico = `orden.tecnico.nombreCompleto` o
     `null` (la UI muestra «Sin técnico»), minutos = `null`, `motivoCancelacion`;
   - **completada sin registro** (anómalo): fecha = `fechaProgramada`, técnico de la orden,
     minutos `null`;
   - `origen`: `{planId, descripcionPlan}` (preventiva) o `{averiaId, gravedad}` (correctiva).

5. **Averías abiertas** (FR-002, CA20): se devuelven en la respuesta de la lista, en la forma de
   `AveriaDto` (`activo` como `ActivoResumen`, `reportadaPor`, `ordenCorrectiva` con su estado
   y prioridad o `null`). Una correctiva cancelada deja su avería ABIERTA (`data-model.md`),
   así que aparece en los dos sitios.

6. **Filtros y validación** (HU-07-CA10, CA15, CA16; Q2, B3).
   - El controlador recibe `tipo`, `desde`, `hasta`, `pagina` y `tamano` como `String` y los
     pasa a `FiltroHistorico.de(...)`, que los convierte. Un fallo da `EntradaInvalidaException`
     con `campos` (`tipo`: «tipo de intervención desconocido»; `desde`/`hasta`: «fecha no
     válida (AAAA-MM-DD)»; `tamano`: «entre 1 y 100»; `pagina`: «≥ 0»).
   - `desde > hasta` → 400 con `campos.desde` = «el rango de fechas no es válido: la fecha de
     inicio es posterior a la de fin».
   - Se reciben como `String` porque un `LocalDate`/`enum` directo daría el 400 genérico de
     Spring, sin el formato `ApiError` ni `campos`.
   - Vacíos → sin filtro. Por defecto, página 0 de tamaño 20.

7. **Resumen** (HU-07-CA11, CA14; Q1, B2). `cerradasDeActivo(…, Pageable.unpaged())` con el
   mismo filtro, y en memoria:
   - solo COMPLETADA: `numPreventivas` y `numCorrectivas`;
   - `averiasPorGravedad`: las cuatro claves `BAJA, MEDIA, ALTA, CRITICA` siempre presentes, a
     partir de `orden.averia.gravedad` de las correctivas completadas;
   - `repuestosMasConsumidos`: `totalesRepuestos(ids de las completadas, top 3)`; sin ids, lista
     vacía, sin consulta.
   Con 500 intervenciones son 2 consultas y 500 objetos en memoria: dentro de SC-003.

8. **Detalle** (HU-07-CA6, CA7, CA21; `GET /api/historico/intervenciones/{ordenId}`).
   - `OrdenesService.obtener` (404 «la orden no existe»). Si no está COMPLETADA ni CANCELADA,
     409 «la orden no está cerrada: todavía no forma parte del histórico».
   - Completada: `puntos` = checklist copiado en la orden (posición, texto, crítico) unido por
     posición con `registro.resultados` (R10: resultado y observación; `null` si falta);
     `consumos` como `ConsumoDto` (`{id, repuesto:RepuestoDto, cantidad}`); `inicio`, `fin` y
     `observaciones` del registro.
   - Cancelada: sin `puntos` ni `consumos`; `inicio`, `fin` y `observaciones` a `null`.
   - `averia`: `{descripcion, gravedad, fechaDeteccion, fechaResolucion}` si es correctiva.

9. **DTO** (`HistoricoDtos`, records; B4, B5). `HistoricoActivoDto {activo:
   ActivoHistoricoDto, averiasAbiertas: [AveriaAbiertaDto], intervenciones:
   PaginaDto<IntervencionResumenDto>}`, `ResumenHistoricoDto`,
   `IntervencionDetalleDto`. `ActivoHistoricoDto` = `ActivoResumen` + `fechaBaja`, `linea`,
   `planta`. Son propios de `indicadores.historico`: no se reutilizan los de otros paquetes
   `web` para no acoplarse a ellos.

10. **Seguridad** (HU-07-CA12, CA13). `@PreAuthorize("hasAnyRole('PLANIFICADOR',
    'RESPONSABLE_FIABILIDAD')")` en los 3 métodos. La búsqueda de activos es la de spec-001
    (`GET /api/activos?texto=&incluirBaja=true`, cualquier usuario autenticado), así que no
    hace falta endpoint nuevo.

11. **Transacciones**: `HistoricoService` es `@Transactional(readOnly = true)`; las relaciones
    perezosas (activo, línea, planta, plan, avería, técnico, resultados) se leen dentro de la
    transacción y se convierten a DTO en el servicio, que devuelve objetos ya convertidos.

12. **Frontend** (HU-07-CA1–CA21; interfaz cuidada como en `planes` y `ordenes`).
    - `HistoricoPagina`:
      - buscador `AutoComplete` contra `GET /api/activos?texto=&incluirBaja=true`; cada
        opción con código, nombre y `Tag` de estado («De baja» en gris, CA17);
      - lee `?activo=ID` de la URL (`useSearchParams`) para abrir directamente el activo desde
        la ficha (CA19);
      - cabecera `Card` con código, nombre, tipo, planta › línea, ubicación y `Tag` de estado
        con la fecha de baja (CA5);
      - `Alert` de averías abiertas con su gravedad y estado de la orden (CA20);
      - filtros `Segmented` (Todas / Preventivas / Correctivas) y `RangePicker` con
        `allowEmpty` en los dos extremos (CA15). Un 400 del servidor (CA10, CA16) se muestra
        en un `Alert` con el mensaje.
    - `ResumenPeriodo`: `Statistic` de preventivas y correctivas con iconos; `Tag` de color por
      gravedad (BAJA verde, MEDIA dorado, ALTA naranja, CRÍTICA rojo); top 3 de repuestos con
      su cantidad y unidad.
    - `ListaIntervenciones`:
      - `Segmented` «Línea de tiempo» / «Tabla»;
      - `Timeline` con puntos de color por tipo (preventiva azul, correctiva rojo, cancelada
        gris) o `Table` con columnas fecha, tipo, estado, técnico, tiempo y origen;
      - paginación del servidor;
      - `Empty` «No hay intervenciones» (CA4) o «No hay intervenciones en ese periodo».
    - `DetalleIntervencion`: `Drawer` con `Descriptions`, tabla del checklist (`Tag` «Hecho»
      verde, «No aplica» dorado con su observación, icono de crítico), tabla de consumos y
      tarjeta de la avería (CA6, CA7, CA21). Responsive con `Row`/`Col` y `Drawer` a ancho
      completo en móvil.
    - **Sin `message` de Ant Design**: los errores se muestran en `Alert` dentro de la página.
      Además de ser lo más claro para una consulta, evita el aviso con temporizador que causa
      los errores intermitentes `window is not defined` de las pruebas de activos (se corrigen
      en la rama `spec-001-pruebas-intermitentes`, PR #3, no aquí).
    - `FichaActivo`: botón «Ver histórico» (`href="/historico?activo=ID"`, icono
      `HistoryOutlined`) solo si `rol` es PLANIFICADOR o RESPONSABLE_FIABILIDAD (la ficha ya
      recibe `rol`). Un enlace normal no obliga a meter la ficha en un `Router` en sus
      pruebas. nginx ya devuelve `index.html` para las rutas de la SPA.
    - `PaginaDeOpcion.jsx`: 1 import + `'/historico': HistoricoPagina, // spec-007`.

13. **Pruebas**:
    - **Backend**: `PruebaHistorico` (base) crea planta, línea, tipo, activos, técnicos, planes,
      órdenes, registros con resultados, consumos y averías con los repositorios de cada módulo
      (permitido en pruebas) y entra con cada rol por `POST /api/auth/login` (como
      `PruebaOrdenes`). Las fechas son fijas (2026), sin reloj.
    - **Frontend**: Vitest con la API simulada (`vi.mock('../../api/historico.js')`) y
      `MemoryRouter` en `HistoricoPagina`; las pruebas esperan al estado final de cada acción.
    - **Regresión**: `ServiciosPublicosOrdenesTest.cerradasDeActivo` debe seguir en verde; se
      añade una prueba con registro (`fin` posterior a `fechaProgramada`) que demuestra el orden
      por la fecha de la intervención.

14. **Datos de ejemplo** (validación manual y recorrido por API): no cambian. Casos de PRN-01:
    - 3 correctivas completadas: AV-1, AV-2 y AV-3;
    - 2 preventivas completadas, en D−57 (tecnico4, hoy inactivo) y D−27 (un punto «No
      aplica»);
    - 1 preventiva cancelada («Duplicada por error»);
    - además, una preventiva pendiente (OT-c) que no debe salir.
    Otros activos: PRN-03 (de baja) tiene una correctiva y una preventiva; CNV-02 tiene una
    orden en curso y ninguna cerrada (CA4); CMP-02 tiene una avería abierta (AV-5).

## Cambios de base común acordados con Francisco

> **Aplicados el 2026-11-12** (Fase 8, T035–T037) por decisión de Izan y **aceptados por Francisco el 2026-11-19** (T034).
> Registro en `memoria/cambios-base-comun-izan.md`.

Vienen del clarify (`memoria/02-clarify-spec-007.md`, tabla B1–B5). Se dan por **aceptados de
forma provisional**: el diseño de este plan ya los asume, pero **no** se aplican en
`specs/000-base-comun/` hasta que Francisco los confirme. Ese trabajo está en la **Fase final**
de `tasks.md` (responsable Izan, revisor Francisco):
1. confirmar el acuerdo;
2. aplicarlos en `servicios-entre-modulos.md`, `plan.md` común y `contracts/07-historico.md`;
3. registrarlos en `memoria/cambios-base-comun-izan.md`;
4. hacer un **commit aparte de base común, después del de spec-007**.

| # | Fichero de base común | Cambio | Dónde lo usa este plan |
|---|---|---|---|
| B1 | `servicios-entre-modulos.md` (filas de `EjecucionService` y `AveriasService`), `plan.md` común (D8, D9) y `indicadores/historico/package-info.java` | 007 lee registros, resultados, consumos y averías con consultas propias de solo lectura en `indicadores.historico`; los cuatro métodos dejan de tener a 007 como consumidor | Decisión 3 |
| B2 | `contracts/07-historico.md` (resumen) | Solo COMPLETADAS del filtro; averías de origen de esas correctivas; top 3 por cantidad desc. y código | Decisión 7 |
| B3 | `contracts/07-historico.md` (errores) | `desde`/`hasta` opcionales e independientes; 400 por `tipo` desconocido, fecha mal formada y `tamano` fuera de 1–100, con `campos` | Decisión 6 |
| B4 | `contracts/07-historico.md` (`IntervencionResumen`/`Detalle`) | Canceladas: técnico asignado o `null`, `minutosEmpleados = null`, sin puntos ni consumos | Decisiones 4 y 8 |
| B5 | `contracts/07-historico.md` (respuesta de la lista) | `activo` = `ActivoResumen` + `fechaBaja`, `linea`, `planta` | Decisión 9 |

Si Francisco rechaza alguno, se ajustan el código y las pruebas afectadas antes de la PR. Por
ejemplo, sin B1, 007 tendría que esperar a que 005 y 006 implementen sus métodos. Si al
implementar surge algo más, se apunta aquí como **pendiente de acordar con Francisco**.

## Dependencias con Francisco (hallazgos E*, detalle en el analyze)

- spec-005 no tiene que implementar `registroDeOrden` ni `consumosDeActivo` para 007 (B1). Sí
  tiene que dejar el registro completo al cerrar (`fin`, `minutosEmpleados`,
  `tecnicoNombre`, resultados por posición) y la avería RESUELTA con `fechaResolucion = fin`
  (`contracts/05-ejecucion.md`), porque el histórico lo lee tal cual.
- spec-006 implementa `abiertasDeActivo`/`deActivoEnPeriodo` para 008. Si las cambia de
  significado, 007 no se ve afectado, porque tiene su consulta propia; pero conviene que
  «avería abierta» siga siendo `estado = ABIERTA`.

## Trazabilidad (resumen; el detalle va en tasks.md)

| Criterio | Backend | Frontend |
|---|---|---|
| HU-07-CA1, CA2, CA3 | `cerradasDeActivo` por fecha de intervención; `IntervencionResumen` (decisión 4) | `ListaIntervenciones` (línea de tiempo / tabla) |
| HU-07-CA4 | página vacía | `Empty` «No hay intervenciones» |
| HU-07-CA5, CA17 | activo de baja sin trato especial; `ActivoHistoricoDto.fechaBaja` | cabecera con `Tag` «De baja»; buscador con `incluirBaja=true` |
| HU-07-CA6, CA7, CA21 | `detalle()`: puntos + resultados, consumos, avería; 409 si no cerrada | `DetalleIntervencion` |
| HU-07-CA8, CA9, CA15 | `FiltroHistorico` + `cerradasDeActivo` | `Segmented` y `RangePicker` |
| HU-07-CA10, CA16 | 400 con `campos` | `Alert` con el motivo |
| HU-07-CA11, CA14 | `resumen()` (decisión 7) | `ResumenPeriodo` |
| HU-07-CA12, CA13 | `@PreAuthorize` PLAN y RF; 403/401 | menú ya limitado |
| HU-07-CA18 | 404 de `ActivosService.obtener` / `OrdenesService.obtener` | `Alert` «el activo no existe» |
| HU-07-CA19 | — | botón «Ver histórico» en `FichaActivo` + `?activo=` |
| HU-07-CA20 | `averiasAbiertas` en la respuesta | `Alert` de averías abiertas |
| SC-003 | 3 + 1 consultas por página | — (medido en converge con 500 intervenciones) |

## Validación

`quickstart.md` recoge los escenarios ejecutables:
- arranque y pruebas en contenedores;
- recorrido con `planificador` y `fiabilidad` sobre los datos de ejemplo;
- comprobaciones de API con curl, incluidos los 400, 403, 404 y 409.
No queda ningún «NEEDS CLARIFICATION».

## Seguimiento de complejidad

No hay incumplimientos de la constitución que justificar.

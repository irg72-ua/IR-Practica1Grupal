# Plan técnico: Consulta de órdenes asignadas al técnico

**Identificador**: spec-004 · **Rama**: `spec-004` · **Fecha**: 2026-10-23 ·
**Responsable**: Francisco Torres

**Entrada**: `specs/004-consulta-ordenes-tecnico/spec.md` (clarificado el 2026-10-23) ·
constitución v1.2.0 · base común `specs/000-base-comun/` (plan, `data-model.md`,
`contracts/00`, `contracts/03`, `servicios-entre-modulos.md`).

**Nota**: este plan solo concreta la base común y no la contradice (principio VIII). No hay
`research.md` propio: no queda ningún «NEEDS CLARIFICATION» ni decisión técnica nueva — todo
lo técnico ya está resuelto en `specs/000-base-comun/research.md` (R1–R15).

## Resumen

Pantalla «Mis órdenes» del técnico: lista paginada de sus órdenes PENDIENTE/EN_CURSO ordenada
por prioridad y fecha, con filtros Todas/Hoy/Esta semana, marca de «retrasada», y detalle de
una orden (checklist copiado, repuestos del activo, avería si es correctiva) con botón
«Iniciar» que navega al flujo de HU-05. Es una historia de **solo lectura**: no escribe nada
en la base de datos.

Enfoque: `MisOrdenesService` + `MisOrdenesController` en el módulo `ordenes` (clases propias
de esta spec, sin tocar las de spec-003), una consulta JPQL/criterios en
`OrdenTrabajoRepository` con fetch joins para evitar N+1, mapeo a los DTO ya definidos
(`OrdenResumen`, `OrdenDetalle` de `contracts/03`), y frontend en `modulos/mis-ordenes/` con
Ant Design sobre el cliente de API existente.

## Contexto técnico

Heredado de la base común (plan.md de `000-base-comun/`); nada nuevo:

- **Lenguaje/versión**: Java 21 (backend); JavaScript con JSX / Node 24 (frontend).
- **Dependencias principales**: Spring Boot 4.0.x (Web, Data JPA, Security, Validation);
  React 19, Vite, Ant Design, React Router, dayjs.
- **Almacenamiento**: PostgreSQL 16 (servicio `db`); esta spec no crea tablas ni migraciones.
- **Pruebas**: JUnit 5 + Spring Boot Test + MockMvc contra `db-test`; Vitest + React Testing
  Library. Id del criterio `HU-04-CAm` en el nombre (R6). Ejecución solo en contenedores (R15).
- **Plataforma objetivo**: `docker compose up --build`; navegador en `http://localhost:8080`.
- **Tipo de proyecto**: aplicación web (backend REST + SPA).
- **Objetivos de rendimiento**: lista de ~50 órdenes en < 1 s (SC-001: el técnico identifica su
  siguiente orden en < 10 s); se consigue con una única consulta paginada e índices ya
  existentes (`orden_trabajo(tecnico_id, estado)`, claves foráneas en V1).
- **Restricciones**: una sola zona horaria (`Europe/Madrid`, bean `Clock` de `comun`); sin
  notificaciones externas; sin modo sin conexión.
- **Escala/alcance**: decenas de técnicos, cientos de órdenes abiertas; 2 endpoints, 1 vista de
  lista + 1 vista de detalle, ~6 ficheros backend y ~6 frontend.

## Comprobación de la constitución

*Puerta obligatoria (flujo de trabajo, punto 3). Referencia: constitución v1.2.0.*

| Principio | Cómo lo cumple spec-004 | Antes | Después |
|---|---|---|---|
| I. Idioma español | DTOs, mensajes de error, textos de UI y comentarios en español; rutas `/api/mis-ordenes` | ✅ | ✅ |
| II. Pila obligatoria | Spring Boot dentro del módulo `ordenes` existente; React + Ant Design; sin dependencias nuevas; sin acceder a repositorios de otros módulos (usa `ActivosService.repuestosDe` y `UsuariosService.usuarioActual`) | ✅ | ✅ |
| III. Capas | `MisOrdenesController` solo valida entrada, aplica `@PreAuthorize` y delega; todas las reglas (filtros, orden, retrasada, propiedad) en `MisOrdenesService`; repositorio solo consulta | ✅ | ✅ |
| IV. SDD | Spec → plan → tareas → código; criterios `HU-04-CA1…CA10` trazados a endpoints y pruebas | ✅ | ✅ |
| V. Pruebas por criterio | Cada CA con al menos una prueba JUnit (backend) o Vitest (frontend) con el id en el nombre; ejecutadas en contenedores | ✅ | ✅ |
| VI. Seguridad por roles | `@PreAuthorize("hasRole('TECNICO')")` en ambos endpoints; propiedad de la orden comprobada en el servicio → 403; 401 sin sesión | ✅ | ✅ |
| VII. Trabajo trazable | Todo el trabajo en la rama `spec-004`; PR revisada por Izan antes de `main` | ✅ | ✅ |
| VIII. Base común | Sin entidades nuevas; sin cambios en V1 ni datos de ejemplo; sin tocar contratos 00/03 (solo se concretan campos ya previstos); clases propias en `ordenes` sin pisar las de spec-003 | ✅ | ✅ |

**Resultado**: puerta superada sin incumplimientos; no hay tabla de complejidad que justificar.

### Coherencia con la base común

| Punto | Base común | spec-004 |
|---|---|---|
| Endpoints y roles | `contracts/03-ordenes.md` §«Mis órdenes» | Se implementan tal cual: `GET /api/mis-ordenes` y `GET /api/mis-ordenes/{id}`, solo TEC |
| DTOs | `OrdenResumen`, `OrdenDetalle` (contrato 03) | Mapeo exacto; sin campos nuevos |
| Retrasada | `data-model.md`: `estado ∈ {PENDIENTE, EN_CURSO} ∧ fechaProgramada < hoy` | Calculada en el servicio con el bean `Clock` (no se persiste) |
| Paginación | `contracts/00` §3: `?pagina=0&tamano=20`, máx. 100, `PaginaDto` | Idéntica en la lista |
| Errores | `contracts/00` §4: 400/401/403/404, cuerpo `ApiError` | 400 filtro inválido, 403 orden de otro técnico o rol sin permiso, 404 inexistente o cerrada |
| Repuestos del activo | `ActivosService.repuestosDe` (`servicios-entre-modulos.md`) | Único modo de leerlos (principio II) |
| Usuario actual | `UsuariosService.usuarioActual()` | Único modo de saber quién consulta |
| Semana | Clarificación Q1: lunes–domingo con `Clock` Europe/Madrid | `DayOfWeek.MONDAY` como inicio |
| Frontend | `modulos/mis-ordenes/`; menú ya creado en Fase 0 (T041) | Sustituye la página «Pendiente de spec-004» |

## Estructura del proyecto

### Documentación (esta spec)

```text
specs/004-consulta-ordenes-tecnico/
├── spec.md                       # ya existente (clarificado)
├── checklists/requirements.md    # ya existente
├── plan.md                       # ESTE fichero
├── quickstart.md                 # validación de la historia
└── tasks.md                      # /speckit-tasks (siguiente fase)
```

### Código fuente (a crear o modificar)

```text
backend/src/main/java/es/ua/si12/mantenimiento/ordenes/
├── servicio/MisOrdenesService.java     # NUEVO: lógica de consulta (propiedad, filtros, orden)
├── web/MisOrdenesController.java       # NUEVO: GET /api/mis-ordenes[/{id}]
├── web/OrdenResumen.java               # NUEVO: record DTO (contrato 03)
├── web/OrdenDetalle.java               # NUEVO: record DTO (contrato 03)
└── repositorio/OrdenTrabajoRepository.java  # MODIFICA: +1 método de consulta (clase propia)

backend/src/test/java/es/ua/si12/mantenimiento/ordenes/
└── MisOrdenesTest.java                 # NUEVO: pruebas de integración HU-04-CA1…CA10

frontend/src/api/mis-ordenes.js         # NUEVO: getMisOrdenes, getMisOrden
frontend/src/modulos/mis-ordenes/
├── MisOrdenesPagina.jsx                # NUEVO: lista + filtros + paginación
├── MisOrdenesPagina.test.jsx           # NUEVO: pruebas Vitest
├── MisOrdenDetalle.jsx                 # NUEVO: detalle + botón «Iniciar»
└── MisOrdenDetalle.test.jsx            # NUEVO: pruebas Vitest
frontend/src/App.jsx                    # MODIFICA: +2 rutas (/mis-ordenes, /mis-ordenes/:id)
```

**Decisión de estructura**: se respetan los paquetes ya fijados en el plan común
(`ordenes.servicio.MisOrdenesService`, `ordenes.web.MisOrdenesController`,
`modulos/mis-ordenes`). Los DTO van en `ordenes.web` junto al controlador (mismo patrón que
`usuarios.web.TecnicoDto`). No se crea ningún paquete ni módulo nuevo.

## Decisiones técnicas

1. **Consulta única paginada** (HU-04-CA1, CA2, CA4, CA5): método nuevo en
   `OrdenTrabajoRepository`, p. ej.
   `findByTecnicoAndEstadoIn(tecnicoId, estados, Pageable)` con `Pageable` ya ordenado por
   `CASE prioridad` descendente y `fechaProgramada` ascendente (y `id` ascendente como
   desempate). La marca `retrasada` se calcula en el servicio al mapear cada fila (campo
   derivado del DTO, no persistido).
2. **Fetch joins en la misma consulta** para `activo`, `activo.linea`, `activo.linea.planta` y,
   en el detalle, `averia`: evita el problema N+1 sin cachés (R2, capas). El checklist es una
   colección incrustada ya cargada con la entidad.
3. **Semana (HU-04-CA6)**: lunes–domingo de la semana en curso según el bean `Clock`
   (`Europe/Madrid`). El filtro se resuelve en el servicio a un par de fechas
   `[lunes, domingo]` y se añade a la consulta; «Hoy» = `fechaProgramada == hoy OR retrasada`.
4. **Detalle (HU-04-CA4, CA7, CA9)**: una única consulta por id + técnico + estado abierto;
   no encontrada o cerrada → `NoEncontradoException` (404); encontrada pero de otro técnico →
   `AccesoDenegadoException` (403). Los repuestos llegan vía
   `ActivosService.repuestosDe(activoId)`; la avería solo si `tipo == CORRECTIVA`. El checklist
   vacío de una correctiva se serializa como `[]` y la UI muestra el mensaje acordado en
   clarify (Q3). `OrdenResumen` y `OrdenDetalle` llevan además `activoDeBaja` (calculado:
   `activo.estado == DE_BAJA`, contrato 03; añadido en el segundo converge, T038).
5. **Seguridad (HU-04-CA10)**: `@PreAuthorize("hasRole('TECNICO')")` en ambos métodos del
   controlador; la propiedad sobre la orden se comprueba en el servicio (403). El frontend ya
   protege la ruta con `RutaProtegida` (solo comodidad, principio VI).
6. **Botón «Iniciar» (clarify Q4, FR-008)**: en el detalle, si `estado == PENDIENTE`, botón
   que navega a `/ejecucion/ordenes/{id}` (ruta de HU-05). spec-004 no llama a ningún endpoint
   de modificación. Si `activoDeBaja` es cierto, el botón queda desactivado con un aviso, porque
   spec-005 rechaza iniciar esa orden (409, B4 de spec-003). La ruta de HU-05 existe desde la
   PR #5.
7. **Frontend**: una página de lista con `Segmented` o `Radio.Group` para el filtro
   (Todas/Hoy/Esta semana), `Table` de Ant Design con paginación servidor
   (`onChange` → `?pagina=&tamano=`), etiquetas reutilizando `EtiquetaPrioridad` y
   `EtiquetaEstado` de `componentes/` si ya existen; estado vacío con `Result` (CA8); detalle
   con `Descriptions`, lista de checklist, repuestos y bloque de avería. Si `activoDeBaja`, la
   lista y el detalle muestran la etiqueta «Activo de baja».
8. **Errores de UI**: el cliente ya lanza `ErrorApi`, que guarda el `mensaje` del backend en
   `error.message`; las páginas muestran ese texto (400/403/404) en español y sin traducir (leer
   `error.mensaje` dejaba la alerta vacía: F1 del primer converge, T037).

## Trazabilidad (resumen; el detalle va en tasks.md)

| Criterio | Backend | Frontend |
|---|---|---|
| HU-04-CA1, CA2 | orden de la consulta | columnas de la tabla |
| HU-04-CA3 | `OrdenResumen.activo` completo y `activoDeBaja` | `UbicacionActivo`/columna ubicación; etiqueta «Activo de baja» |
| HU-04-CA4 | filtro de estados + 404 en detalle | — |
| HU-04-CA5 | cálculo de `retrasada` | insignia «Retrasada» |
| HU-04-CA6 | filtros HOY/SEMANA | `Segmented` de filtros |
| HU-04-CA7 | `OrdenDetalle` completo | página de detalle (checklist/avería) |
| HU-04-CA8 | lista vacía → 200 `contenido: []` | `Result` de estado vacío |
| HU-04-CA9 | 403 en servicio | — |
| HU-04-CA10 | `@PreAuthorize` | `RutaProtegida` + menú |

## Validación

`quickstart.md` recoge los escenarios ejecutables (arranque, login como `tecnico1`, llamadas
curl a los dos endpoints y recorrido en navegador) y los comandos de pruebas en contenedores.
Ningún «NEEDS CLARIFICATION» queda pendiente.

## Seguimiento de complejidad

No hay incumplimientos de la constitución que justificar.

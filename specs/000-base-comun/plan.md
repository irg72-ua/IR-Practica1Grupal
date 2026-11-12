# Plan técnico común: base de las specs 001–008

**Identificador**: spec-000 (base común) | **Fecha**: 2026-10-22 | **Rama**: `main` (principio VII: la base común va directa a main)

**Entrada**: las 8 specs `specs/001-jerarquia-activos-repuestos` … `specs/008-indicadores-fiabilidad` (no hay `spec.md` propio) y la constitución v1.2.0.

**Autores**: Izan Ruzafa y Francisco Torres (debe revisarlo y aprobarlo cada uno antes de la Fase 0).

**Estado**: Borrador

## Resumen

SI-12 es una aplicación web de mantenimiento preventivo de activos industriales con cuatro
roles. Este plan fija lo que comparten las 8 specs para que los dos integrantes trabajen en
paralelo sin pisarse: pila y versiones, estructura de módulos y carpetas, modelo de datos (13
entidades), convenciones de la API, autenticación por rol, datos de ejemplo, contratos entre
módulos y dependencias entre specs. El plan de cada spec (`/speckit-plan` en su carpeta) solo
concreta lo que aquí se fija y no puede contradecirlo (principio VIII).

Enfoque técnico: backend Spring Boot de un solo proyecto Maven con un paquete por dominio
(controlador → servicio → repositorio), reglas de módulo vigiladas con ArchUnit; PostgreSQL en
Docker con esquema y datos de ejemplo versionados con Flyway; frontend React + Vite + Ant
Design que solo muestra datos y llama a la API; autenticación por sesión con Spring Security y
`@PreAuthorize` por endpoint. La aplicación se ejecuta **exclusivamente con Docker** con un
único comando, `docker compose up --build` (servicios `db`, `backend` y `frontend` con nginx);
las pruebas también corren en contenedores (R15).

Artefactos de esta carpeta:

| Fichero | Contenido |
|---|---|
| `research.md` | 15 decisiones técnicas con su justificación y alternativas (R1–R15) |
| `data-model.md` | Entidades, campos, relaciones, estados, qué entidades toca cada spec y datos de ejemplo |
| `contracts/00-convenciones-api.md` | Rutas, formato JSON, paginación, errores, autenticación y roles |
| `contracts/01-…08-*.md` | Endpoints de cada módulo con roles, errores y criterios que cubren |
| `contracts/servicios-entre-modulos.md` | Métodos de servicio que un módulo ofrece a otro (contrato entre integrantes) |
| `quickstart.md` | Cómo arrancar y validar la base común |

## Contexto técnico

**Lenguaje/versión**: Java 21 (backend); JavaScript con JSX, compilado con Node 24 dentro de la
imagen `node:24-alpine` (frontend) — R1, R13.

**Dependencias principales**: Spring Boot 4.0.x (Web, Data JPA, Security, Validation), Flyway,
driver PostgreSQL; React 19, Vite, Ant Design, React Router, dayjs — R1.

**Almacenamiento**: PostgreSQL 16 en Docker (servicio `db`, volumen persistente y
healthcheck), esquema con Flyway y `ddl-auto=validate` — R5, R15.

**Pruebas**: JUnit 5, Spring Boot Test, MockMvc, spring-security-test, Mockito, ArchUnit
contra el PostgreSQL 16 del servicio `db-test`; Vitest + React Testing Library. Se ejecutan en
contenedores (`backend-test` con JDK 21, `frontend-test` con Node). Id del criterio en el
nombre — R6, R15.

**Plataforma objetivo**: contenedores Docker (`docker compose up --build`) en la máquina de
cada integrante (Windows con Docker Desktop); no hay modo de ejecución local. Cliente:
navegador de escritorio y tableta en `http://localhost:8080`.

**Ejecución**: `db` (postgres:16-alpine) → `backend` (Dockerfile multi-etapa: compila con
`mvnw` y JDK 21, ejecuta con JRE 21; arranca cuando `db` está sana; configuración por variables
de entorno) → `frontend` (build de Vite servido por nginx, que reenvía `/api` al backend).
Variables con valores de prueba por defecto en `docker-compose.yml` (los mismos de
`.env.example`), así que un clon limpio arranca sin `.env`; un `.env` local opcional permite
cambiarlos y está en `.gitignore` — R15.

**Tipo de proyecto**: aplicación web (backend REST + SPA).

**Objetivos de rendimiento** (de los criterios de éxito de las specs): árbol de 200 activos
< 2 s (001-SC-003); página de histórico de un activo con 500 intervenciones < 2 s
(007-SC-003); indicadores de 200 activos y 2.000 averías < 3 s (008-SC-003). Se consiguen con
consultas agregadas en PostgreSQL, índices en las claves foráneas y en
`averia(fecha_deteccion)`, y paginación.

**Restricciones**: una sola organización y zona horaria (Europe/Madrid); sin correo/SMS (avisos
dentro de la app); sin stock de repuestos; sin modo sin conexión; sin credenciales reales en
el repositorio.

**Escala/alcance**: decenas de usuarios, cientos de activos, miles de órdenes; 8 specs con 100
criterios de aceptación; ~15 pantallas.

No queda ningún «NEEDS CLARIFICATION»: todo está resuelto en `research.md`. Los supuestos de
dominio de las specs (horizonte de 7 días, 40 h/semana, etc.) se revisarán en
`/speckit-clarify` de cada spec; si clarify cambia alguno que afecte al modelo, se modifica
primero este plan (principio VIII).

## Comprobación de la constitución

*Puerta: se comprueba antes de la investigación y de nuevo tras el diseño. Referencia:
constitución v1.2.0 (`.specify/memory/constitution.md`).*

| Principio | Cómo lo cumple la base común | Antes | Después del diseño |
|---|---|---|---|
| I. Idioma español | Documentos, nombres de dominio, rutas, mensajes de error y UI en español (`contracts/00`, R13) | ✅ | ✅ |
| II. Pila obligatoria | React+Vite+Ant Design; Spring Boot con los 7 módulos de la constitución (+ `comun` de infraestructura, sin dominio); PostgreSQL 16 en Docker (servicio `db`). JDK 21 y `mvnw` se usan **solo dentro de las imágenes** (`eclipse-temurin:21-jdk` en la etapa de compilación del `backend` y en `backend-test`); Node, solo en `node:24-alpine`; nada instalado en la máquina salvo Docker (R1, R15). Ejecución exclusivamente con Docker (ver «Restricciones técnicas»). Un módulo no usa repositorios de otro, solo sus servicios públicos, verificado con ArchUnit (R2, R9) | ✅ | ✅ |
| III. Capas | Paquetes `web` → `servicio` → `repositorio`; reglas (generación, carga, periodicidad, MTBF/MTTR, prioridad, avisos) en servicios; ordenar la tabla de indicadores en el frontend es solo presentación de valores ya calculados | ✅ | ✅ |
| IV. SDD | Este plan precede a todo código; nomenclatura HU-0N / HU-0N-CAm / spec-00N respetada; los contratos citan los criterios que cubre cada endpoint | ✅ | ✅ |
| V. Pruebas por criterio | JUnit + Spring Boot Test contra PostgreSQL real (`db-test`) y Vitest para el frontend; id `HU-0N-CAm` en el nombre de cada prueba (R6); cada spec las aplica a sus criterios. Todas se ejecutan **en contenedores** (`backend-test`, `frontend-test`), que es la única ejecución que cuenta como superada (R15, `quickstart.md` §4) | ✅ | ✅ |
| VI. Seguridad por roles | 4 roles exactos; `@PreAuthorize` en cada endpoint; 401 sin sesión y 403 sin permiso, en JSON; propiedad de órdenes en servicio; frontend solo oculta opciones; contraseña de prueba `demo1234` documentada como tal; sin credenciales reales en el repo (`.env.example` con valores de prueba, `.env` en `.gitignore`) (R4, R15) | ✅ | ✅ |
| VII. Trabajo trazable | Base común en `main`; cada spec en su rama `spec-00N` con PR revisada por el otro; ficheros repartidos por spec (§«Propiedad de ficheros») | ✅ | ✅ |
| VIII. Base común | Exactamente las 13 entidades; colecciones incrustadas en lugar de entidades nuevas (R10, R12); procedimiento de cambio definido | ✅ | ✅ |
| Restricciones técnicas | **Ejecución exclusivamente con Docker**: `db`, `backend` y `frontend` arrancan con un único comando, `docker compose up --build`, desde la raíz, siguiendo solo el `README.md`; no se documenta ningún modo local (R15, `quickstart.md` §1). Pruebas en contenedores con comandos documentados (`quickstart.md` §4). Configuración por variables de entorno (`application.yml` sin credenciales por defecto); `.env.example` solo con valores de prueba y `.env` en `.gitignore`. Esquema (Flyway V1) y datos de ejemplo (perfil `dev`, activado por el contenedor `backend`) se cargan de forma reproducible al arrancar (R5). Rutas `/api/<dominio>` en JSON; códigos 400/401/403/404/409 (`contracts/00`); sin dependencias superfluas | ✅ | ✅ |
| Flujo de trabajo y puertas de calidad | Base común (constitución, 8 specs y `000-base-comun/`) directa a `main`; secuencia por spec y orden de dependencias respetados (§«Orden de integración»); el plan de cada spec incluirá su propia comprobación de constitución y de coherencia con esta base; evidencias en `memoria/`; antes de cada PR, pruebas superadas en contenedores y tareas con su estado real | ✅ | ✅ |
| Gobernanza | Cambios en la base común solo por acuerdo de ambos (principio VIII); incumplimientos detectados en revisión o `/speckit-analyze` se registran como hallazgo | ✅ | ✅ |

**Resultado**: puerta superada con la constitución v1.2.0, sin incumplimientos. Notas:

- El paquete `comun` no es un módulo de dominio (solo errores, enumerados compartidos,
  configuración y `Clock`), por lo que no amplía la lista del principio II.
- El histórico (spec-007) vive en el módulo `indicadores` (R3) para no crear un octavo módulo
  ni un ciclo de dependencias.
- ArchUnit y Flyway son dependencias justificadas por el principio II y la restricción de
  carga reproducible, respectivamente. nginx no es un framework nuevo: solo sirve el build
  estático de Vite y hace de proxy de `/api` (R15).
- Las pruebas no se ejecutan durante el `docker build` (no hay base de datos en esa fase); se
  ejecutan en los contenedores del perfil `test`, lo que sigue cumpliendo «las pruebas también
  se ejecutan en contenedores» (R15).

## Estructura del proyecto

### Documentación

```text
specs/
├── 000-base-comun/                 # ESTE plan (común)
│   ├── plan.md · research.md · data-model.md · quickstart.md
│   └── contracts/
│       ├── 00-convenciones-api.md
│       ├── 01-activos.md · 02-planes.md · 03-ordenes.md (incluye 004)
│       ├── 05-ejecucion.md · 06-averias.md · 07-historico.md · 08-indicadores.md
│       └── servicios-entre-modulos.md
└── 00N-<nombre>/                   # una por historia
    ├── spec.md · checklists/
    ├── plan.md · research.md (solo si hay decisiones propias) · quickstart.md   # /speckit-plan de la spec
    └── tasks.md                                                                 # /speckit-tasks
memoria/                            # evidencias de clarify, analyze, converge (constitución)
```

### Código fuente

```text
docker-compose.yml                  # db, backend, frontend + perfil test: db-test, backend-test, frontend-test
.env.example                        # variables de PRUEBA (sin credenciales reales); el .env real va en .gitignore
.gitignore                          # .env, target/, node_modules/, dist/
.gitattributes                      # eol=lf para mvnw, *.sh y nginx.conf
README.md                           # cómo arrancar (= quickstart)

backend/
├── Dockerfile                      # multi-etapa: eclipse-temurin:21-jdk (mvnw package) → eclipse-temurin:21-jre
├── .dockerignore
├── mvnw · .mvn/ · pom.xml          # mvnw solo se invoca dentro de las imágenes (sh ./mvnw)
└── src/
    ├── main/java/es/ua/si12/mantenimiento/
    │   ├── MantenimientoApplication.java
    │   ├── comun/                  # base común: errores (ApiError, excepciones, @RestControllerAdvice),
    │   │                           #   enumerados compartidos (Prioridad, Gravedad), ClockConfig, PaginaDto
    │   ├── usuarios/               # base común
    │   │   ├── dominio/            #   Usuario, Rol
    │   │   ├── repositorio/
    │   │   ├── servicio/           #   UsuariosService, UserDetailsService
    │   │   ├── seguridad/          #   SecurityConfig, manejadores 401/403
    │   │   └── web/                #   AuthController, UsuariosController
    │   ├── activos/                # spec-001 (+ LecturasContadorService de spec-002)
    │   │   ├── dominio/            #   Planta, Linea, TipoActivo, Activo, Repuesto, LecturaContador, EstadoActivo
    │   │   ├── repositorio/  ├── servicio/  └── web/
    │   ├── planes/                 # spec-002: dominio/ PlanPreventivo, ChecklistItem, TipoPeriodicidad, EstadoPlan
    │   ├── ordenes/                # spec-003 (+ MisOrdenesService/Controller de spec-004)
    │   │                           #   dominio/ OrdenTrabajo, PuntoChecklistOrden, TipoOrden, EstadoOrden
    │   ├── averias/                # spec-006: dominio/ Averia, Aviso, EstadoAveria
    │   ├── ejecucion/              # spec-005: dominio/ RegistroEjecucion, ResultadoPunto, ConsumoRepuesto
    │   └── indicadores/
    │       ├── historico/          # spec-007 (servicio/ + web/)
    │       └── fiabilidad/         # spec-008 (servicio/ + web/)
    │   (todos los módulos siguen el mismo patrón dominio/ repositorio/ servicio/ web/)
    ├── main/resources/
    │   ├── application.yml · application-dev.yml   # conexión y opciones por variables de entorno
    │   └── db/
    │       ├── migration/          # V1__esquema_base.sql (+ V2__…, V3__… acordadas)
    │       └── datos-ejemplo/      # V1_1__datos_ejemplo.sql (solo perfil dev)
    └── test/java/es/ua/si12/mantenimiento/
        ├── ArquitecturaModularTest.java
        ├── soporte/                # clase base de integración (db-test, @Transactional), login y datos de prueba
        └── <modulo>/               # pruebas por spec: p. ej. activos/Hu01ActivosTest.java

frontend/
├── Dockerfile                      # multi-etapa: node:24-alpine (npm ci, npm run build) → nginx:stable-alpine
├── nginx.conf                      # sirve dist/ (fallback a index.html) y reenvía /api/ → http://backend:8080
├── .dockerignore
├── package.json · vite.config.js   # "test": "vitest run"
└── src/
    ├── main.jsx · App.jsx          # ConfigProvider es_ES, rutas
    ├── api/                        # cliente.js (fetch + errores + 401) y un fichero por módulo
    ├── auth/                       # AuthContext, LoginPage, RutaProtegida (por rol)
    ├── componentes/                # Layout con menú por rol, EtiquetaPrioridad, EtiquetaEstado, UbicacionActivo
    └── modulos/
        ├── activos/                # spec-001: árbol, ficha, tipos, repuestos
        ├── planes/                 # spec-002: planes, checklist, lecturas
        ├── ordenes/                # spec-003: órdenes por semana y carga
        ├── mis-ordenes/            # spec-004
        ├── ejecucion/              # spec-005
        ├── averias/                # spec-006: reportar, mis averías, avisos
        ├── historico/              # spec-007
        └── indicadores/            # spec-008
    (pruebas junto al componente: *.test.jsx)
```

**Decisión de estructura**: aplicación web con `backend/` y `frontend/` en la raíz del repo.
Una carpeta por módulo en ambos lados, así cada spec trabaja casi siempre en carpetas propias.

## Fase 0 de implementación: lo que se construye antes de las specs (en `main`)

Para que las specs puedan desarrollarse en paralelo, la base común entrega antes de abrir
ninguna rama `spec-00N`:

1. Infraestructura Docker (R15): `docker-compose.yml` con `db` (PostgreSQL 16, volumen,
   healthcheck), `backend`, `frontend` y los servicios de perfil `test`; `Dockerfile` y
   `.dockerignore` de backend y frontend; `nginx.conf`; `.env.example`, `.gitignore`,
   `.gitattributes`; `README.md` con los comandos de `quickstart.md`.
2. Esqueleto Spring Boot con `mvnw`, paquete `comun` (errores, `Clock`, paginación,
   enumerados compartidos) y `ArquitecturaModularTest`.
3. Módulo `usuarios` completo: entidad, login/logout/yo, seguridad 401/403, `tecnicos`.
4. Las **13 entidades** y colecciones incrustadas de `data-model.md` con sus repositorios
   vacíos, y `V1__esquema_base.sql` con tablas, claves, índices (incluido el parcial).
5. `V1_1__datos_ejemplo.sql` con los casos de `data-model.md` §4.
6. Clases de servicio con las firmas de `contracts/servicios-entre-modulos.md` (sin lógica) y
   verificadores provisionales.
7. Esqueleto React + Vite + Ant Design: login, `AuthContext`, layout con menú por rol, cliente
   de API, carpetas vacías por módulo.
8. Pruebas de la Fase 0 (arquitectura, contexto, autenticación) en verde ejecutadas con
   `docker compose --profile test run --rm backend-test` y `… frontend-test`.

Reparto de la Fase 0 (detalle por tarea en `tasks.md` §«Reparto»): Izan → compose de
ejecución, Dockerfile del backend, esqueleto backend y `comun` (1, 2), entidades y V1 (4),
firmas de servicios y `ArquitecturaModularTest` (6); Francisco → servicios de prueba del
compose, nginx y Dockerfile del frontend (1), usuarios y seguridad (3), datos de ejemplo (5),
esqueleto del frontend (7) e infraestructura de pruebas (8). Cada uno revisa lo del otro antes
de subir a `main`. Tras la Fase 0 se crean las ramas `spec-00N`.

## Qué toca cada spec

| Spec | Resp. | Módulo backend (paquetes propios) | Entidades que escribe | Entidades que lee | Frontend | Contrato |
|---|---|---|---|---|---|---|
| 001 Jerarquía y repuestos | Izan | `activos` (todo salvo lecturas) | Planta, Linea, TipoActivo, Activo, Repuesto, activo_repuesto | — | `modulos/activos` | 01 |
| 002 Planes preventivos | Izan | `planes`; `activos.servicio.LecturasContadorService` | PlanPreventivo, ChecklistItem, Activo.lecturas/horasUso | Activo, TipoActivo | `modulos/planes` | 01 (lecturas), 02 |
| 003 Generación de OT | Izan | `ordenes` (salvo MisOrdenes*) | OrdenTrabajo (+ checklist copiado) | PlanPreventivo, ChecklistItem, Activo, Usuario | `modulos/ordenes` | 03 |
| 004 Consulta del técnico | Francisco | `ordenes.servicio.MisOrdenesService`, `ordenes.web.MisOrdenesController` | — | OrdenTrabajo, Activo, Linea, Planta, Repuesto, Averia | `modulos/mis-ordenes` | 03 |
| 005 Registro de ejecución | Francisco | `ejecucion` | RegistroEjecucion (+ resultados), ConsumoRepuesto; vía servicios: OrdenTrabajo.estado, PlanPreventivo.última ejecución, Averia.estado, Activo.lecturas | Repuesto, ChecklistItem copiado | `modulos/ejecucion` | 05 |
| 006 Reporte de averías | Francisco | `averias` | Averia, Aviso; vía servicios: OrdenTrabajo correctiva, Activo.estado | Activo, Usuario | `modulos/averias` (+ insignia de avisos en el layout) | 06 |
| 007 Histórico | Izan | `indicadores.historico` | — | OrdenTrabajo, RegistroEjecucion, ConsumoRepuesto, Averia, Activo, Repuesto | `modulos/historico` | 07 |
| 008 Indicadores | Francisco | `indicadores.fiabilidad` | — | Averia, Activo, Linea, Planta | `modulos/indicadores` | 08 |

Detalle por entidad en `data-model.md` §3.

### Propiedad de ficheros (para evitar conflictos de fusión)

- Cada spec solo crea o modifica ficheros de sus paquetes/carpetas de la tabla anterior.
- Las entidades, la migración `V1` y los datos de ejemplo son de la base común: un cambio se
  propone en `data-model.md`, se aprueba por ambos y se aplica en una PR de base común (o una
  migración nueva numerada, R5), nunca de pasada dentro de la PR de una spec.
- Ficheros compartidos que varias specs tocan (rutas en `App.jsx`, menú en `Layout`,
  `api/<modulo>.js`): cambios pequeños y solo añadiendo líneas; el conflicto se resuelve en la
  PR.
- `ordenes` lo comparten 003 (Izan) y 004 (Francisco) en clases distintas; `indicadores` lo
  comparten 007 (Izan) y 008 (Francisco) en subpaquetes distintos.

## Dependencias entre specs

### Dependencias de datos y de servicio

```text
             Izan                                   Francisco
  spec-001 ───────▶ spec-002 ───────▶ spec-003
     │  activos       │ planes          │ ordenes
     │                │                 ├─────────────▶ spec-004 (lee órdenes)
     │                │                 ├─────────────▶ spec-006 (crearCorrectiva)
     │                └─────────────────┼─────────────▶ spec-005 (registrarEjecucion, lecturas)
     ├──────────────────────────────────┼─────────────▶ spec-005 (repuestos vinculados), 006 (estado activo), 008 (agrupar por línea)
     │                                  └─────────────▶ spec-005 (marcarEnCurso / marcarCompletada)
  spec-007 ◀────────────────────────────────────────── spec-005 (registros, consumos), spec-006 (averías)
                                                       spec-006 ───▶ spec-005 ───▶ spec-008 (averías resueltas)
```

### Dependencias que cruzan de un integrante al otro

| # | Spec que necesita | Necesita de | Qué exactamente | Cómo se trabaja en paralelo |
|---|---|---|---|---|
| D1 | 004 (F) | 003 (I) | Órdenes existentes y `OrdenDetalle` | Usa las órdenes de los datos de ejemplo (OT-a…OT-f); no llama a ningún servicio de 003 |
| D2 | 005 (F) | 003 (I) | `OrdenesService.marcarEnCurso / marcarCompletada` | Firma creada en la Fase 0; si 003 aún no la implementó, Francisco la implementa en una PR pequeña revisada por Izan (son 2 transiciones simples) |
| D3 | 005 (F) | 002 (I) | `PlanesService.registrarEjecucion`, `LecturasContadorService.registrar` | Firma de la Fase 0; pruebas de 005 con Mockito hasta que 002 esté en `main` |
| D4 | 005 (F) | 001 (I) | `ActivosService.repuestoVinculado / repuestosDe` | Datos de ejemplo con vínculos; 001 es la primera en integrarse |
| D5 | 006 (F) | 003 (I) | `OrdenesService.crearCorrectiva` | Igual que D2 |
| D6 | 006 (F) | 001 (I) | `ActivosService.exigirNoDeBaja / cambiarEstado` | Igual que D4 |
| D7 | 008 (F) | 001 (I) | `ActivosService.activosConUbicacion` | Igual que D4 |
| D8 | 007 (I) | 005 (F) | Registros de ejecución y consumos (tablas comunes) | **Sin llamada a servicios de 005** (B1 de spec-007): 007 los lee con consultas propias de solo lectura en `indicadores.historico`; solo depende de que 005 guarde los datos como fija `data-model.md` (E2 de spec-007) |
| D9 | 007 (I) | 006 (F) | Averías (tabla común) | Igual que D8: sin llamada a `AveriasService`; «avería abierta» = `estado = ABIERTA` (E3 de spec-007) |
| D10 | 003 (I) | 006 (F) | Las correctivas cuentan en la carga | Solo lee `OrdenTrabajo` (tabla común); los datos de ejemplo ya tienen correctivas |

Reglas para las dependencias:

- Si una firma de `servicios-entre-modulos.md` no basta, se cambia primero el contrato (acuerdo
  de ambos) y luego el código.
- Ningún integrante implementa la lógica de una spec ajena salvo los casos D2/D5 previstos, y
  siempre en una PR que revisa el propietario.

### Orden de integración recomendado en `main`

1. Base común (Fase 0).
2. En paralelo: **001** (Izan) y **004** (Francisco, solo depende de datos de ejemplo).
3. **002** (Izan) y **006** (Francisco).
4. **003** (Izan) y **005** (Francisco).
5. **007** (Izan) y **008** (Francisco).
6. Verificación integrada (recorridos que cruzan 006 → 003 → 004 → 005 → 007/008).

Coincide con el orden de la constitución (001 → … → 008) pero emparejado por integrante para
que ninguno espere al otro.

## Seguimiento de complejidad

No hay incumplimientos de la constitución que justificar.

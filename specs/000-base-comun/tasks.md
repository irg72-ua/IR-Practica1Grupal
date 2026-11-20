---
description: "Tareas de la base común (Fase 0) de SI-12"
---

# Tareas: base común (spec-000) — Fase 0

**Entrada**: documentos de diseño de `specs/000-base-comun/` (`plan.md`, `research.md`,
`data-model.md`, `contracts/`, `quickstart.md`) y constitución v1.2.0.

**Requisitos previos**: `plan.md` y `data-model.md`. No hay `spec.md`: la base común no tiene
historias de usuario propias.

**Alcance**: SOLO la base común. Ninguna tarea implementa funcionalidad de HU-01…HU-08: no hay
CRUD de activos, planes, órdenes, ejecución, averías, histórico ni indicadores. Los servicios
entre módulos se crean solo con su firma (cuerpo `UnsupportedOperationException`) y el
frontend solo con páginas «Pendiente de spec-00N».

**Pruebas**: sí se incluyen. El `plan.md` (Fase 0, punto 8) y el `quickstart.md` (Q13, Q14)
exigen pruebas de arquitectura, de esquema y de autenticación, ejecutadas en contenedores
(constitución v1.2.0). Se nombran con la comprobación del quickstart que cubren (`Q2`, `Q13`…),
porque la base común no tiene criterios `HU-0N-CAm`.

**Organización**: en la base común no hay historias, así que las etiquetas `[US1]`…`[US4]`
identifican **bloques de entrega** de la Fase 0 (no confundir con HU-0N):

| Etiqueta | Bloque | Responsable | Revisa |
|---|---|---|---|
| — | Fase 1 Preparación y Fase 2 Fundamentos | Ambos (indicado en cada tarea) | El otro |
| [US1] | Modelo de datos común: 13 entidades + esquema V1 | Izan | Francisco |
| [US2] | Inicio de sesión con los 4 roles (backend + frontend) | Francisco | Izan |
| [US3] | Datos de ejemplo | Francisco | Izan |
| [US4] | Contratos entre módulos y regla de arquitectura | Izan | Francisco |
| — | Fase 7 Cierre (README, validación) | Ambos | El otro |

Cada tarea indica su responsable entre paréntesis. La base común va directa a `main`
(principio VII), pero cada bloque lo revisa el otro integrante antes de subirlo.

## Formato: `[ID] [P?] [Bloque] Descripción`

- **[P]**: se puede hacer en paralelo (ficheros distintos, sin dependencias pendientes).
- **[USn]**: bloque de entrega de la tabla anterior.
- Rutas: `backend/src/main/java/es/ua/si12/mantenimiento/` se abrevia **`BE/`**;
  `backend/src/test/java/es/ua/si12/mantenimiento/` se abrevia **`BT/`**;
  `backend/src/main/resources/` se abrevia **`BR/`**; `frontend/src/` se abrevia **`FE/`**.

## Reglas para quien ejecute las tareas

- No se instala JDK, Maven, Node ni PostgreSQL en la máquina: todo comando de compilación,
  instalación o prueba se ejecuta en un contenedor (constitución v1.2.0, R15).
- Código, comentarios, mensajes y textos de interfaz en español (principio I).
- Los campos, longitudes, obligatoriedad y valores de enumerados salen de `data-model.md`; si
  algo no cuadra, se corrige primero `data-model.md` con acuerdo de ambos (principio VIII).

---

## Fase 1: Preparación (infraestructura compartida)

**Propósito**: crear los proyectos y los ficheros de raíz.

- [X] T001 (Izan) Crear `.gitignore` en la raíz con: `.env`, `backend/target/`, `frontend/node_modules/`, `frontend/dist/`, `.idea/`, `.vscode/`, `*.iml`; y `.gitattributes` con `* text=auto`, `mvnw text eol=lf`, `*.sh text eol=lf`, `frontend/nginx.conf text eol=lf`
- [X] T002 [P] (Izan) Crear `.env.example` en la raíz con exactamente estas variables de PRUEBA y un comentario inicial «Valores solo de prueba. Opcional: copiar a .env solo para cambiarlos; sin .env, docker-compose.yml usa estos mismos valores por defecto»: `POSTGRES_DB=si12`, `POSTGRES_USER=si12`, `POSTGRES_PASSWORD=cambiar_solo_pruebas`, `SPRING_PROFILES_ACTIVE=dev`, `APP_GENERACION_AUTOMATICA=true`, `FRONTEND_PUERTO=8080`, `TZ=Europe/Madrid`
- [X] T003 (Izan) Generar el proyecto backend en `backend/` desde https://start.spring.io (sin JDK local): Maven, Java 21, Spring Boot 4.0.x estable, groupId `es.ua.si12`, artifactId `mantenimiento`, paquete `es.ua.si12.mantenimiento`; dependencias Spring Web, Spring Data JPA, Spring Security, Validation, Flyway Migration, PostgreSQL Driver. Añadir a mano en `backend/pom.xml`: `org.flywaydb:flyway-database-postgresql`, y en `test` `org.springframework.security:spring-security-test` y `com.tngtech.archunit:archunit-junit5` (última 1.x estable). Comprobar que el `pom.xml` incluye los *starters* de prueba que Spring Boot 4 necesita para MockMvc (`@AutoConfigureMockMvc`) y para JPA, y añadirlos si Initializr no lo hizo. Borrar `backend/mvnw.cmd` y el `src/main/resources/application.properties` generado. Clase principal `BE/MantenimientoApplication.java`
- [X] T004 [P] (Francisco) Generar el proyecto frontend en `frontend/` dentro de un contenedor interactivo (el asistente de Vite puede hacer preguntas): `docker run -it --rm -v "${PWD}:/app" -w /app node:24-alpine npm create vite@latest frontend -- --template react`; después, también en contenedor (`-v "${PWD}/frontend:/app"`), `npm install antd @ant-design/icons react-router-dom dayjs` y `npm install -D vitest jsdom @testing-library/react @testing-library/jest-dom @testing-library/user-event`. En `frontend/package.json` dejar el script `"test": "vitest run"`. Borrar el contenido de ejemplo de Vite (`FE/App.css`, `FE/assets/`, logos de `frontend/public/`). Subir `frontend/package-lock.json`
- [X] T005 [P] (Izan) Crear `backend/.dockerignore` (`target/`, `.idea/`, `*.iml`) y `frontend/.dockerignore` (`node_modules/`, `dist/`)

---

## Fase 2: Fundamentos (bloquean todo lo demás)

**Propósito**: arranque con `docker compose up --build`, configuración, errores comunes,
infraestructura de pruebas en contenedores y esqueleto del frontend.

**⚠️ CRÍTICO**: ningún bloque [US1]–[US4] empieza hasta terminar esta fase.

### Docker

- [X] T006 (Izan) Crear `backend/Dockerfile` multi-etapa (R15): etapa `compilacion` `FROM eclipse-temurin:21-jdk`, `WORKDIR /app`, copiar `mvnw`, `.mvn/` y `pom.xml`, `RUN sh ./mvnw -B dependency:go-offline`, copiar `src/`, `RUN sh ./mvnw -B package -DskipTests`; etapa final `FROM eclipse-temurin:21-jre`, crear usuario sin privilegios `app`, copiar `/app/target/*.jar` como `app.jar`, `USER app`, `EXPOSE 8080`, `ENTRYPOINT ["java","-jar","/app/app.jar"]`. Comentario explicando que las pruebas no se ejecutan en el build porque no hay base de datos
- [X] T007 [P] (Francisco) Crear `frontend/nginx.conf`: `listen 80`; `root /usr/share/nginx/html`; `location /api/ { proxy_pass http://backend:8080; proxy_set_header Host $host; proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for; proxy_set_header X-Forwarded-Proto $scheme; }` (sin barra final en `proxy_pass`, para conservar el prefijo `/api`); `location / { try_files $uri $uri/ /index.html; }`
- [X] T008 [P] (Francisco) Crear `frontend/Dockerfile` multi-etapa: `FROM node:24-alpine AS compilacion`, `WORKDIR /app`, copiar `package.json` y `package-lock.json`, `RUN npm ci`, copiar el resto, `RUN npm run build`; final `FROM nginx:stable-alpine`, copiar `nginx.conf` a `/etc/nginx/conf.d/default.conf` y `/app/dist` a `/usr/share/nginx/html`
- [X] T009 (Izan) Crear `docker-compose.yml` en la raíz con los servicios de ejecución (R15): toda variable con el valor de prueba de `.env.example` como valor por defecto, para que funcione sin `.env` (C2-A, R15): `db` (`postgres:16-alpine`; `environment` `POSTGRES_DB: ${POSTGRES_DB:-si12}`, `POSTGRES_USER: ${POSTGRES_USER:-si12}`, `POSTGRES_PASSWORD: ${POSTGRES_PASSWORD:-cambiar_solo_pruebas}`, `TZ: ${TZ:-Europe/Madrid}`; volumen `datos-postgres:/var/lib/postgresql/data`; `healthcheck` `["CMD-SHELL","pg_isready -U $${POSTGRES_USER} -d $${POSTGRES_DB}"]` cada 5 s, 10 reintentos; sin `ports`); `backend` (`build: ./backend`; `depends_on: db: condition: service_healthy`; `environment` `SPRING_DATASOURCE_URL: jdbc:postgresql://db:5432/${POSTGRES_DB:-si12}`, `SPRING_DATASOURCE_USERNAME: ${POSTGRES_USER:-si12}`, `SPRING_DATASOURCE_PASSWORD: ${POSTGRES_PASSWORD:-cambiar_solo_pruebas}`, `SPRING_PROFILES_ACTIVE: ${SPRING_PROFILES_ACTIVE:-dev}`, `APP_GENERACION_AUTOMATICA: ${APP_GENERACION_AUTOMATICA:-true}`, `TZ: ${TZ:-Europe/Madrid}`; sin `ports`); `frontend` (`build: ./frontend`; `depends_on: [backend]`; `ports: "${FRONTEND_PUERTO:-8080}:80"`); volúmenes con nombre `datos-postgres` y `cache-maven`
- [X] T010 (Francisco) Añadir a `docker-compose.yml` los servicios de perfil `test` (R15): `db-test` (`postgres:16-alpine`, `profiles: [test]`, `environment` `POSTGRES_DB: si12_test`, `POSTGRES_USER: ${POSTGRES_USER:-si12}`, `POSTGRES_PASSWORD: ${POSTGRES_PASSWORD:-cambiar_solo_pruebas}`, `TZ: ${TZ:-Europe/Madrid}`; `tmpfs: /var/lib/postgresql/data`, mismo healthcheck); `backend-test` (`image: eclipse-temurin:21-jdk`, `profiles: [test]`, `working_dir: /app`, volúmenes `./backend:/app` y `cache-maven:/root/.m2`, `depends_on: db-test: condition: service_healthy`, `environment` `SPRING_DATASOURCE_URL: jdbc:postgresql://db-test:5432/si12_test`, `SPRING_DATASOURCE_USERNAME: ${POSTGRES_USER:-si12}`, `SPRING_DATASOURCE_PASSWORD: ${POSTGRES_PASSWORD:-cambiar_solo_pruebas}`, `APP_GENERACION_AUTOMATICA: "false"`, `TZ: ${TZ:-Europe/Madrid}`; `command: ["sh","./mvnw","-B","test"]`); `frontend-test` (`image: node:24-alpine`, `profiles: [test]`, `working_dir: /app`, volúmenes `./frontend:/app` y volumen anónimo `/app/node_modules`, `command: ["sh","-c","npm ci && npm test"]`)

### Configuración y paquete `comun` del backend

- [X] T011 (Izan) Crear `BR/application.yml`: `spring.datasource.url/username/password` = `${SPRING_DATASOURCE_URL}`, `${SPRING_DATASOURCE_USERNAME}`, `${SPRING_DATASOURCE_PASSWORD}` (sin valores por defecto); `spring.jpa.hibernate.ddl-auto: validate`; `spring.jpa.open-in-view: false`; `spring.jpa.properties.hibernate.jdbc.time_zone: Europe/Madrid`; `spring.flyway.locations: classpath:db/migration`; `spring.jackson.serialization.write-dates-as-timestamps: false`; `server.servlet.session.cookie.http-only: true`; `server.servlet.session.cookie.same-site: strict`; `app.generacion.automatica: ${APP_GENERACION_AUTOMATICA:false}`; `app.zona-horaria: Europe/Madrid`. Crear carpeta `BR/db/migration/` (vacía de momento)
- [X] T012 [P] (Izan) Crear `BR/application-dev.yml` con `spring.flyway.locations: classpath:db/migration,classpath:db/datos-ejemplo` y la carpeta `BR/db/datos-ejemplo/` (R5)
- [X] T013 [P] (Izan) Crear en `BE/comun/`: `ClockConfig.java` (bean `java.time.Clock` con zona `Europe/Madrid`, R7), `PaginaDto.java` (record genérico `contenido, pagina, tamano, totalElementos, totalPaginas` con método estático desde `Page<T>`, `contracts/00` §3), `Prioridad.java` (enum `CRITICA, ALTA, MEDIA, BAJA`, en ese orden de mayor a menor) y `Gravedad.java` (enum `BAJA, MEDIA, ALTA, CRITICA`)
- [X] T014 (Izan) Crear en `BE/comun/error/`: `ApiError.java` (record `estado, codigo, mensaje, campos` con `campos` omitido si es nulo), excepciones `EntradaInvalidaException` (400 `VALIDACION`), `NoEncontradoException` (404 `NO_ENCONTRADO`), `ConflictoEstadoException` (409 `CONFLICTO`), `AccesoDenegadoException` (403 `ACCESO_DENEGADO`), `ConfirmacionRequeridaException` (400 `CONFIRMACION_REQUERIDA`), y `ManejadorErrores.java` (`@RestControllerAdvice`) que traduce además `MethodArgumentNotValidException` → 400 con `campos` por campo, `HttpMessageNotReadableException` → 400, `ObjectOptimisticLockingFailureException` → 409 «Otro usuario ha modificado el dato; recargue» y `AccessDeniedException` → 403; mensajes en español (`contracts/00` §4, R14)

### Infraestructura de pruebas en contenedores

- [X] T015 (Francisco) Crear `BT/soporte/PruebaIntegracion.java`: clase abstracta con `@SpringBootTest`, `@AutoConfigureMockMvc`, `@Transactional` (revierte cada prueba, R6), `MockMvc` y `ObjectMapper` inyectados; y `BT/ArranqueContextoTest.java` con `@DisplayName("Q13: el contexto arranca contra db-test con el esquema validado")` que extiende la clase base y comprueba que el contexto carga
- [X] T016 [P] (Francisco) Configurar Vitest en `frontend/vite.config.js` (`test: { environment: 'jsdom', globals: true, setupFiles: './src/test/setup.js', passWithNoTests: true }`) y crear `FE/test/setup.js` que importa `@testing-library/jest-dom/vitest`

### Esqueleto del frontend

- [X] T017 (Francisco) Crear `FE/api/cliente.js`: función `peticion(metodo, ruta, cuerpo)` con `fetch` sobre rutas relativas `/api/...`, `credentials: 'include'`, cabeceras JSON; si la respuesta no es correcta lanza `ErrorApi` con `estado, codigo, mensaje, campos` leídos del cuerpo común; ante 401 fuera de `/api/auth/` emite el evento de ventana `sesion-caducada`; atajos `get`, `post`, `put`, `patch`, `del`
- [X] T018 (Francisco) Reescribir `FE/main.jsx` (`ConfigProvider` de Ant Design con `locale` `es_ES`, `dayjs.locale('es')`, `BrowserRouter`) y `FE/App.jsx` mínimo («SI-12 Mantenimiento»); poner `<html lang="es">` y el título en `frontend/index.html`

**Punto de control**: `docker compose up --build` arranca `db` (healthy), `backend` y
`frontend`; http://localhost:8080 muestra la página base. `docker compose --profile test run
--rm backend-test` ejecuta `ArranqueContextoTest` y `… frontend-test` ejecuta Vitest (sin
pruebas todavía no falla gracias a `passWithNoTests: true` de T016).

---

## Fase 3: [US1] Modelo de datos común (Prioridad: P1) 🎯 MVP

**Objetivo**: las 13 entidades de `data-model.md` con sus colecciones incrustadas,
repositorios vacíos y la migración `V1__esquema_base.sql`, validada por Hibernate.

**Prueba independiente**: `docker compose --profile test run --rm backend-test` pasa
`ArranqueContextoTest` (con `ddl-auto=validate`) y `EsquemaBaseTest`;
`docker compose exec db psql -U si12 -d si12 -c "\dt"` lista 17 tablas de dominio (13
entidades + `activo_repuesto`, `activo_lectura_contador`, `orden_checklist`,
`ejecucion_resultado_punto`) más `flyway_schema_history`.

### Pruebas de [US1]

- [X] T019 [US1] (Izan) Crear `BT/EsquemaBaseTest.java` (extiende `PruebaIntegracion`): `@DisplayName("Q13: existen las 17 tablas del modelo común")` consultando `information_schema.tables` con `JdbcTemplate`; y dos métodos separados (en PostgreSQL la transacción queda abortada tras una violación, así que no se pueden comprobar ambos casos en el mismo método): `@DisplayName("R11: una segunda orden PENDIENTE del mismo plan viola ux_orden_plan_abierta")` insertando por SQL una planta, línea, tipo, activo, plan y dos `orden_trabajo` `PENDIENTE` del mismo plan (la segunda debe lanzar `DataIntegrityViolationException`); y `@DisplayName("R11: una orden COMPLETADA del mismo plan sí se admite junto a una abierta")`. Debe fallar hasta T028

### Implementación de [US1]

Convenciones comunes de todas las entidades (`data-model.md`): `id` `Long` con
`@GeneratedValue(strategy = IDENTITY)`; enumerados con `@Enumerated(EnumType.STRING)`;
relaciones `@ManyToOne(fetch = LAZY)` sin `cascade` de borrado; `BigDecimal` con
`precision = 10, scale = 2`; constructores y getters/setters sin lógica de negocio
(principio III).

- [X] T020 [P] [US1] (Izan) Crear `BE/usuarios/dominio/Rol.java` (enum `TECNICO`, `PLANIFICADOR`, `RESPONSABLE_FIABILIDAD`, `ADMIN_DATOS_MAESTROS`) y `BE/usuarios/dominio/Usuario.java` (tabla `usuario`): `username` String(50) «Obl., único, minúsculas»; `nombreCompleto` String(120) Obl.; `passwordHash` String(100) «Obl., BCrypt. Nunca se devuelve en la API»; `rol` Rol Obl.; `capacidadSemanalHoras` BigDecimal «Obl., por defecto 40»; `activo` boolean «Obl., por defecto true»
- [X] T021 [P] [US1] (Izan) Crear `BE/activos/dominio/Planta.java` (`planta`: `nombre` String(100) «Obl., único») y `BE/activos/dominio/Linea.java` (`linea`: `planta` Obl. N:1; `nombre` String(100) «Obl., único dentro de su planta (`UNIQUE(planta_id, nombre)`)»)
- [X] T022 [P] [US1] (Izan) Crear `BE/activos/dominio/TipoActivo.java` (`tipo_activo`: `nombre` String(100) «Obl., único») y `BE/activos/dominio/Repuesto.java` (`repuesto`: `codigo` String(30) «Obl., único, normalizado como el de Activo»; `nombre` String(120) Obl.; `unidadMedida` String(20) «Obl. («ud», «l», «kg», «m»)»)
- [X] T023 [US1] (Izan) Crear `BE/activos/dominio/EstadoActivo.java` (`OPERATIVO`, `EN_AVERIA`, `DE_BAJA`), `BE/activos/dominio/LecturaContador.java` (`@Embeddable`: `fechaHora` LocalDateTime Obl., `valorHoras` BigDecimal Obl., `usuarioId` Long Obl.) y `BE/activos/dominio/Activo.java` (`activo`): `codigo` String(30) «Obl., único; normalizado (`trim` + mayúsculas) antes de guardar»; `nombre` String(120) Obl.; `tipo` TipoActivo Obl. N:1; `linea` Linea Obl. N:1; `ubicacion` String(255) Obl.; `estado` EstadoActivo Obl.; `horasUso` BigDecimal «Obl., ≥ 0, por defecto 0»; `fechaAlta` LocalDateTime Obl.; `fechaBaja` LocalDateTime nulo; `repuestos` `Set<Repuesto>` `@ManyToMany` con `@JoinTable(name = "activo_repuesto")`; `lecturas` `@ElementCollection` en tabla `activo_lectura_contador` (depende de T021, T022)
- [X] T024 [P] [US1] (Izan) Crear en `BE/planes/dominio/`: `TipoPeriodicidad.java` (`TIEMPO`, `HORAS`), `EstadoPlan.java` (`ACTIVO`, `INACTIVO`), `ChecklistItem.java` (`checklist_item`: `tipoActivo` Obl. N:1; `texto` String(255) Obl.; `posicion` int «Obl., ≥ 1»; `critico` boolean Obl.; `vigente` boolean «Obl., por defecto true») y `PlanPreventivo.java` (`plan_preventivo`: `activo` Obl. N:1; `descripcion` String(255) Obl.; `tipoPeriodicidad` Obl.; `intervalo` int «Obl., > 0»; `fechaInicio` LocalDate «Obl. si TIEMPO; nulo si HORAS»; `horasReferencia` BigDecimal «Obl. si HORAS; nulo si TIEMPO»; `duracionEstimadaHoras` BigDecimal «Obl., > 0»; `prioridad` Prioridad «solo `ALTA`, `MEDIA`, `BAJA`»; `estado` EstadoPlan Obl.; `fechaUltimaEjecucion` LocalDate nulo; `horasUltimaEjecucion` BigDecimal nulo). Sin campos calculados persistidos
- [X] T025 [US1] (Izan) Crear en `BE/averias/dominio/`: `EstadoAveria.java` (`ABIERTA`, `RESUELTA`), `Averia.java` (`averia`: `activo` Obl. N:1; `reportadaPor` Usuario Obl. N:1; `descripcion` String(1000) Obl.; `gravedad` Gravedad Obl.; `fechaDeteccion` LocalDateTime Obl.; `fechaRegistro` LocalDateTime Obl.; `estado` Obl.; `fechaResolucion` LocalDateTime «Obl. si RESUELTA»; `ordenCorrectiva` `@OneToOne(mappedBy = "averia")`; `version` `@Version` long) y `Aviso.java` (`aviso`: `averia` «Obl., 1:1 (`UNIQUE`)»; `fechaHora` Obl.; `leido` boolean «Obl., por defecto false»; `leidoPor` Usuario nulo; `fechaLectura` nulo; `version` `@Version`). Compila junto con T026 (referencia mutua)
- [X] T026 [US1] (Izan) Crear en `BE/ordenes/dominio/`: `TipoOrden.java` (`PREVENTIVA`, `CORRECTIVA`), `EstadoOrden.java` (`PENDIENTE`, `EN_CURSO`, `COMPLETADA`, `CANCELADA`), `PuntoChecklistOrden.java` (`@Embeddable`: `posicion` int, `texto` String(255), `critico` boolean) y `OrdenTrabajo.java` (`orden_trabajo`): `tipo` Obl.; `activo` Obl. N:1; `plan` «Obl. si PREVENTIVA; nulo si CORRECTIVA»; `averia` `@OneToOne` «Obl. si CORRECTIVA (1:1, `UNIQUE`); nulo si PREVENTIVA»; `descripcion` String(255) Obl.; `prioridad` Prioridad Obl.; `fechaProgramada` LocalDate Obl.; `duracionEstimadaHoras` BigDecimal «Obl., > 0»; `tecnico` Usuario «Nulo = sin asignar»; `estado` Obl.; `motivoCancelacion` String(255) «Obl. si CANCELADA»; `fechaCreacion` LocalDateTime Obl.; `fechaCancelacion` «Obl. si CANCELADA»; `checklist` `@ElementCollection` en tabla `orden_checklist` ordenada por `posicion`; `version` `@Version` (depende de T023, T024, T025)
- [X] T027 [US1] (Izan) Crear en `BE/ejecucion/dominio/`: `ResultadoChecklist.java` (`HECHO`, `NO_APLICA`), `ResultadoPunto.java` (`@Embeddable`: `posicion` int, `resultado` ResultadoChecklist, `observacion` String(500) «obligatoria si `NO_APLICA`»), `RegistroEjecucion.java` (`registro_ejecucion`: `orden` «Obl., 1:1 (`UNIQUE`)»; `tecnico` Usuario Obl.; `tecnicoNombre` String(120) Obl.; `inicio` Obl.; `fin` nulo hasta cerrar; `minutosEmpleados` Integer «> 0» nulo hasta cerrar; `observaciones` String(1000); `resultados` `@ElementCollection` en tabla `ejecucion_resultado_punto`) y `ConsumoRepuesto.java` (`consumo_repuesto`: `registro` Obl. N:1; `repuesto` Obl. N:1; `cantidad` BigDecimal «Obl., > 0»)
- [X] T028 [US1] (Izan) Escribir `BR/db/migration/V1__esquema_base.sql` coherente con T020–T027: las 17 tablas con `id bigint generated always as identity`, `NOT NULL` según «Obl.», `UNIQUE` (usuario.username, planta.nombre, linea(planta_id, nombre), tipo_activo.nombre, activo.codigo, repuesto.codigo, orden_trabajo.averia_id, aviso.averia_id, registro_ejecucion.orden_id), PK compuesta en `activo_repuesto(activo_id, repuesto_id)`, `CHECK` con los valores de cada enumerado y las reglas «> 0» / «≥ 0», `CHECK` de coherencia tipo/plan/avería en `orden_trabajo`, claves foráneas sin `ON DELETE CASCADE`, índice único parcial `ux_orden_plan_abierta ON orden_trabajo(plan_id) WHERE estado IN ('PENDIENTE','EN_CURSO')`, índices en todas las claves foráneas y en `averia(fecha_deteccion)`. Comentario de cabecera: «No editar tras subir a main; cambios en V2__… acordados (principio VIII)»
- [X] T029 [P] [US1] (Izan) Crear los repositorios vacíos (`extends JpaRepository<Entidad, Long>`, sin métodos todavía): `BE/usuarios/repositorio/UsuarioRepository.java` (con `Optional<Usuario> findByUsername(String)`, que necesita [US2]), `BE/activos/repositorio/{Planta,Linea,TipoActivo,Activo,Repuesto}Repository.java`, `BE/planes/repositorio/{ChecklistItem,PlanPreventivo}Repository.java`, `BE/ordenes/repositorio/OrdenTrabajoRepository.java`, `BE/ejecucion/repositorio/{RegistroEjecucion,ConsumoRepuesto}Repository.java`, `BE/averias/repositorio/{Averia,Aviso}Repository.java`

**Punto de control**: T019 y `ArranqueContextoTest` en verde dentro de `backend-test`;
`docker compose down -v && docker compose up --build` aplica V1 sin errores de validación.

---

## Fase 4: [US2] Inicio de sesión con los 4 roles (Prioridad: P1)

**Objetivo**: autenticación por sesión, 401/403 en JSON, `GET /api/usuarios/tecnicos` y
frontend con login, contexto de usuario, rutas protegidas y menú por rol con páginas
pendientes (`contracts/00` §5–§6, R4).

**Prueba independiente**: Q2–Q5 y Q7–Q10 de `quickstart.md`; `AutenticacionTest` en
`backend-test`; `LoginPage.test.jsx` y `Layout.test.jsx` en `frontend-test`.

**Dependencias**: el backend necesita `Usuario`, `UsuarioRepository` y V1 de [US1]; el
frontend (T037–T043) puede empezar en cuanto termine la Fase 2, en paralelo con [US1].

### Pruebas de [US2]

- [X] T030 [P] [US2] (Francisco) Crear `BT/usuarios/AutenticacionTest.java` (extiende `PruebaIntegracion`; crea sus usuarios con `PasswordEncoder` dentro de la prueba): `Q2: GET /api/auth/yo sin sesión devuelve 401 NO_AUTENTICADO`; `Q3: login correcto devuelve el usuario con su rol y /api/auth/yo responde con la misma sesión` (probar los 4 roles); `Q4: contraseña errónea devuelve 401`; `Q4: usuario inactivo devuelve 401`; `Q5: TECNICO en GET /api/usuarios/tecnicos devuelve 403 ACCESO_DENEGADO`; `Q5: PLANIFICADOR recibe solo técnicos activos`; `logout invalida la sesión (después /api/auth/yo da 401)`; la respuesta nunca contiene `passwordHash`; y `Principio VI: todos los métodos de @RestController declaran @PreAuthorize salvo POST /api/auth/login` (recorre por reflexión los controladores del paquete `es.ua.si12.mantenimiento`)
- [X] T031 [P] [US2] (Francisco) Crear `FE/auth/LoginPage.test.jsx` (`Q7: muestra el formulario en español`; `Q7: muestra el mensaje del servidor ante 401`; simulando `FE/api/auth.js` con `vi.mock`) y `FE/componentes/Layout.test.jsx` (`Q8/Q9: el menú muestra exactamente las opciones de cada uno de los 4 roles`)

### Implementación backend de [US2]

- [X] T032 [US2] (Francisco) Crear `BE/usuarios/servicio/UsuariosService.java`: `Usuario usuarioActual()` (desde el `SecurityContext`; `NoEncontradoException` si no existe) y `List<Usuario> tecnicosActivos()` (rol `TECNICO` y `activo = true`, por `nombreCompleto`) — firmas de `contracts/servicios-entre-modulos.md`
- [X] T033 [US2] (Francisco) Crear `BE/usuarios/seguridad/DetallesUsuarioService.java` (`UserDetailsService`): busca por `username` en minúsculas, autoridad `ROLE_<rol>`, `disabled` si `activo = false`
- [X] T034 [P] [US2] (Francisco) Crear `BE/usuarios/seguridad/PuntoEntradaNoAutenticado.java` (`AuthenticationEntryPoint`, 401 con `ApiError` `NO_AUTENTICADO` «Debe iniciar sesión») y `BE/usuarios/seguridad/ManejadorAccesoDenegado.java` (`AccessDeniedHandler`, 403 `ACCESO_DENEGADO` «No tiene permiso para esta operación»)
- [X] T035 [US2] (Francisco) Crear `BE/usuarios/seguridad/SecurityConfig.java`: `@EnableMethodSecurity`; `SecurityFilterChain` con CSRF desactivado (justificación de R4 en un comentario), `formLogin` y `httpBasic` desactivados, sesión `IF_REQUIRED`, `POST /api/auth/login` y `/error` públicos (`/error` para que un error no controlado no se convierta en 401), `anyRequest().authenticated()`, manejadores de T034; beans `PasswordEncoder` (BCrypt), `AuthenticationManager` y `SecurityContextRepository` (`HttpSessionSecurityContextRepository`)
- [X] T036 [US2] (Francisco) Crear `BE/usuarios/web/AuthController.java` y DTO `LoginEntrada` (record `usuario`, `contrasena` con `@NotBlank`) y `UsuarioActualDto` (record `id, username, nombreCompleto, rol`): `POST /api/auth/login` (público por `SecurityConfig`; comentario en el método indicándolo) autentica, cambia el id de sesión y guarda el contexto con el `SecurityContextRepository`, 401 si falla; `POST /api/auth/logout` con `@PreAuthorize("isAuthenticated()")` invalida la sesión → 204; `GET /api/auth/yo` con `@PreAuthorize("isAuthenticated()")` → `UsuarioActualDto`. Ningún método de controlador queda sin declaración de acceso (principio VI). Y `BE/usuarios/web/UsuariosController.java`: `GET /api/usuarios/tecnicos` con `@PreAuthorize("hasRole('PLANIFICADOR')")` → `[{id, nombreCompleto, capacidadSemanalHoras}]`

### Implementación frontend de [US2]

- [X] T037 [P] [US2] (Francisco) Crear `FE/api/auth.js` (`entrar(usuario, contrasena)`, `salir()`, `yo()` sobre `cliente.js`)
- [X] T038 [US2] (Francisco) Crear `FE/auth/AuthContext.jsx`: proveedor que al montar llama a `yo()` (401 → sin usuario), expone `usuario`, `cargando`, `entrar`, `salir` y escucha `sesion-caducada` para vaciar el usuario
- [X] T039 [US2] (Francisco) Crear `FE/auth/LoginPage.jsx`: `Form` de Ant Design con «Usuario» y «Contraseña» obligatorios, botón «Entrar», muestra `mensaje` del `ErrorApi` con `Alert`; tras entrar navega a la primera opción del menú de su rol
- [X] T040 [US2] (Francisco) Crear `FE/auth/RutaProtegida.jsx`: sin usuario → `/login`; con prop `roles` y rol no incluido → `Result` 403 «No tiene permiso para ver esta página» (solo comodidad, principio VI)
- [X] T041 [US2] (Francisco) Crear `FE/componentes/menu.js` con las opciones por rol (ruta, etiqueta, spec, roles): Activos `/activos` (todos, spec-001); Tipos de activo `/tipos-activo` y Repuestos `/repuestos` (ADMIN_DATOS_MAESTROS, 001); Planes `/planes` y Checklists `/checklists` (PLANIFICADOR, 002); Órdenes y carga `/ordenes` (PLANIFICADOR, 003); Mis órdenes `/mis-ordenes` (TECNICO, 004); Reportar avería `/averias/nueva` (TECNICO, PLANIFICADOR, 006); Mis averías `/averias/mias` (TECNICO, 006); Avisos `/avisos` (PLANIFICADOR, 006); Histórico `/historico` (PLANIFICADOR, RESPONSABLE_FIABILIDAD, 007); Indicadores `/indicadores` (PLANIFICADOR, RESPONSABLE_FIABILIDAD, 008)
- [X] T042 [US2] (Francisco) Crear `FE/componentes/Layout.jsx` (cabecera con nombre del usuario, rol en español y botón «Cerrar sesión»; menú lateral filtrado con `menu.js`; `Outlet`) y `FE/componentes/PaginaPendiente.jsx` (`Result` «Pendiente de implementar en spec-00N»). Crear las carpetas `FE/modulos/{activos,planes,ordenes,mis-ordenes,ejecucion,averias,historico,indicadores}/` con un `.gitkeep`
- [X] T043 [US2] (Francisco) Completar `FE/App.jsx`: `AuthProvider`; ruta `/login`; rutas de `menu.js` dentro de `Layout` + `RutaProtegida` con sus roles, cada una con `PaginaPendiente`; `/` redirige a la primera opción del rol; ruta comodín → 404 de Ant Design

**Punto de control**: Q2–Q5 y Q7–Q10 correctos; `AutenticacionTest`, `LoginPage.test.jsx` y
`Layout.test.jsx` en verde en sus contenedores.

---

## Fase 5: [US3] Datos de ejemplo (Prioridad: P2)

**Objetivo**: `BR/db/datos-ejemplo/V1_1__datos_ejemplo.sql` con todos los casos de
`data-model.md` §4, cargado solo con el perfil `dev`.

**Prueba independiente**: `docker compose down -v && docker compose up --build`; Q3 con los
usuarios de §4.1 y Q6 (`select count(*)`: 8 activos, 8 repuestos, 8 usuarios, 6 órdenes
`PENDIENTE`/`EN_CURSO`); las pruebas de `backend-test` siguen pasando (no cargan estos datos).

**Reglas del SQL**: fechas relativas a `CURRENT_DATE` (D) y `CURRENT_TIMESTAMP`; NO fijar
ids: referenciar con subconsultas por clave natural (`(select id from activo where codigo =
'PRN-01')`, `username`, nombre…); insertar las averías antes que sus órdenes correctivas;
`fechaResolucion` de cada avería resuelta = `fin` del registro de su correctiva. Todas las
tareas de esta fase editan el mismo fichero, en este orden (sin [P]).

- [X] T044 [US3] (Francisco) En `BR/db/datos-ejemplo/V1_1__datos_ejemplo.sql`: comentario de cabecera «Datos de PRUEBA, contraseña demo1234 (no es una credencial real)»; `CREATE EXTENSION IF NOT EXISTS pgcrypto`; los 8 usuarios de §4.1 con `password_hash = crypt('demo1234', gen_salt('bf', 10))` (`tecnico4` con `activo = false`); plantas, líneas (Embalaje sin activos), 3 tipos, 8 repuestos y 8 activos de §4.2 con su ubicación, estado, horas, `fecha_alta` (hace 2 años; CNV-02 hace 4 meses), `fecha_baja` de PRN-03 (hace 3 meses), vínculos `activo_repuesto` de la tabla y una lectura de contador (con el valor de sus horas) por cada activo con horas > 0
- [X] T045 [US3] (Francisco) Añadir al mismo fichero los checklists de §4.3 (incluido el punto retirado «Revisar manómetro analógico» con `vigente = false`) y los planes PL-1…PL-8 con los valores exactos de la tabla de §4.3 (periodicidad, intervalo, `fecha_ultima_ejecucion`/`horas_referencia`/`horas_ultima_ejecucion`, prioridad, duración, estado)
- [X] T046 [US3] (Francisco) Añadir las averías de §4.4: AV-1 (D−60, media), AV-2 (D−40, alta), AV-3 (D−20, crítica) de PRN-01, avería baja de CNV-01 (D−150) y las de PRN-03 antes de su baja, todas `RESUELTA`; AV-5 (CMP-02, crítica, hoy) y AV-6 (CNV-03, media) `ABIERTA`; el `aviso` no leído de AV-5 y el `aviso` de AV-3 con `leido = true`, `leido_por` = `planificador` y `fecha_lectura` el mismo día de la avería (toda avería crítica tiene aviso)
- [X] T047 [US3] (Francisco) Añadir las órdenes abiertas OT-a…OT-f de §4.4 (tipo, activo, plan o avería, prioridad, fecha relativa, técnico, estado), con el checklist vigente copiado en `orden_checklist` para las preventivas, y el `registro_ejecucion` de OT-d (inicio hoy, `tecnico_nombre` 'Bruno Martín', un punto `HECHO`, un `consumo_repuesto` de un repuesto vinculado a CNV-02)
- [X] T048 [US3] (Francisco) Añadir el histórico cerrado de §4.4: correctivas `COMPLETADA` de AV-1…AV-3 con reparación de exactamente 2 h, 4 h y 6 h (`fin − fecha_deteccion`); preventivas de PL-1 completadas en D−57 (`tecnico4`, `tecnico_nombre` 'David Pérez', con el punto retirado en su checklist) y D−27 (`tecnico1`), con resultados de checklist, consumos (2 l de ACE-HLP46, 1 FLT-ACE) y observaciones; una preventiva `CANCELADA` en PRN-01 con motivo «Duplicada por error»; preventiva completada de CMP-01 (D−100); correctiva de CNV-01; una preventiva y una correctiva completadas de PRN-03 antes de su baja
- [X] T049 [US3] (Francisco) Verificar con `docker compose down -v`, `docker compose up --build -d` y `docker compose exec db psql …` los recuentos de Q6 y cada caso de la tabla de §4 (orden abierta por plan, horas restantes 40 de PL-4 y PL-2 y 30 de PL-5, OT-b retrasada, aviso no leído, MTTR 4,0 h de PRN-01); anotar en `data-model.md` §4 cualquier ajuste acordado

**Punto de control**: Q3 y Q6 correctos; las demos de todas las specs disponen de datos.

---

## Fase 6: [US4] Contratos entre módulos y regla de arquitectura (Prioridad: P2)

**Objetivo**: las firmas de `contracts/servicios-entre-modulos.md` existen (sin lógica), los
verificadores provisionales están registrados y ArchUnit hace cumplir los principios II y III.

**Prueba independiente**: `ArquitecturaModularTest` en verde en `backend-test`; el proyecto
compila con todas las firmas.

### Pruebas de [US4]

- [X] T050 [US4] (Izan) Crear `BT/ArquitecturaModularTest.java` (ArchUnit, `@AnalyzeClasses(packages = "es.ua.si12.mantenimiento", importOptions = ImportOption.DoNotIncludeTests.class)`, porque las pruebas sí pueden preparar datos con repositorios de otros módulos): `Q13/principio II: los repositorios de cada módulo solo se usan desde ese módulo` (una regla por módulo: clases de `..<modulo>.repositorio..` solo accedidas desde `..<modulo>..`); `Q13/principio III: los controladores (..web..) no dependen de repositorios`; `R9: los servicios no forman ciclos entre módulos` (`slices().matching("es.ua.si12.mantenimiento.(*).servicio..").should().beFreeOfCycles()` y, para `indicadores`, `(*).(*).servicio..`)

### Implementación de [US4]

Todas las clases son `@Service`; cada método no implementado lanza
`new UnsupportedOperationException("Pendiente de spec-00N")` con el número de la spec que lo
implementa; los parámetros y tipos de retorno usan las entidades de [US1]. Ninguna tarea
añade lógica.

- [X] T051 [P] [US4] (Izan) Crear en `BE/activos/servicio/`: `ActivosService.java` (`Activo obtener(Long id)`, `Activo exigirNoDeBaja(Long id)`, `void cambiarEstado(Long id, EstadoActivo estado)`, `boolean repuestoVinculado(Long activoId, Long repuestoId)`, `List<Repuesto> repuestosDe(Long activoId)`, `List<Activo> activosConUbicacion(Long plantaId, Long lineaId)` → spec-001; recibe `List<UsoActivoVerificador>` por constructor), `LecturasContadorService.java` (`void registrar(Long activoId, BigDecimal horas, Usuario usuario)` → spec-002), e interfaces `UsoActivoVerificador.java` (`boolean tieneDatosAsociados(Long activoId)`) y `UsoRepuestoVerificador.java` (`boolean tieneConsumos(Long repuestoId)`)
- [X] T052 [P] [US4] (Izan) Crear en `BE/planes/servicio/`: `ProximaIntervencion.java` (record `fecha`, `horas`, `horasRestantes`), `PlanesService.java` (`void registrarEjecucion(Long planId, LocalDate fecha, BigDecimal horasActivo)`, `List<PlanPreventivo> planesActivos()`, `ProximaIntervencion proximaIntervencion(PlanPreventivo plan)` → spec-002), `ChecklistService.java` (`List<ChecklistItem> checklistVigente(Long tipoActivoId)` → spec-002) y `VerificadorUsoActivoPlanes.java` (implementa `UsoActivoVerificador`, devuelve `true` provisionalmente)
- [X] T053 [P] [US4] (Izan) Crear en `BE/ordenes/servicio/`: `OrdenesService.java` (`OrdenTrabajo crearCorrectiva(Averia averia)`, `OrdenTrabajo obtener(Long id)`, `void marcarEnCurso(Long id)`, `void marcarCompletada(Long id)`, `Page<OrdenTrabajo> cerradasDeActivo(Long activoId, TipoOrden tipo, LocalDate desde, LocalDate hasta, Pageable pageable)` → spec-003) y `VerificadorUsoActivoOrdenes.java` (devuelve `true`)
- [X] T054 [P] [US4] (Izan) Crear en `BE/averias/servicio/`: `AveriasService.java` (`void resolverPorOrden(Long ordenId, LocalDateTime fin)`, `List<Averia> abiertasDeActivo(Long activoId)`, `List<Averia> deActivoEnPeriodo(Long activoId, LocalDate desde, LocalDate hasta)`, `List<Averia> averiasEnPeriodo(LocalDate desde, LocalDate hasta, Long plantaId)` → spec-006) y `VerificadorUsoActivoAverias.java` (devuelve `true`)
- [X] T055 [P] [US4] (Izan) Crear en `BE/ejecucion/servicio/`: `EjecucionService.java` (`Optional<RegistroEjecucion> registroDeOrden(Long ordenId)`, `List<ConsumoRepuesto> consumosDeActivo(Long activoId, LocalDate desde, LocalDate hasta)` → spec-005) y `VerificadorUsoRepuestoEjecucion.java` (implementa `UsoRepuestoVerificador`, devuelve `true`)
- [X] T056 [P] [US4] (Izan) Crear `BE/indicadores/historico/package-info.java` y `BE/indicadores/fiabilidad/package-info.java` con un comentario Javadoc que indica la spec, el responsable (007 Izan, 008 Francisco) y que el módulo es de solo lectura (R3)

**Punto de control**: `ArquitecturaModularTest` en verde; las firmas coinciden una a una con
`contracts/servicios-entre-modulos.md`.

---

## Fase 7: Cierre y aspectos transversales

- [X] T057 (Izan) Reescribir `README.md` de la raíz: qué es SI-12 y el reparto; requisito único Docker; arrancar con un único comando (`docker compose up --build`, http://localhost:8080; `.env` opcional, solo para cambiar los valores de prueba), parar, reiniciar la base de datos desde cero y ejecutar las pruebas con los comandos exactos de `quickstart.md`; usuarios de prueba con la contraseña `demo1234` marcada como de prueba; estructura de carpetas y enlaces a `specs/`
- [X] T058 [P] (Francisco) Revisar que no hay credenciales reales: `git status` no muestra `.env`, `git check-ignore .env` lo confirma y una búsqueda en el repositorio de `password`/`contrasena` solo encuentra los valores de prueba documentados
- [X] T059 [P] (Izan) Guardar en `memoria/01-analyze-base-comun.md` el informe de `/speckit-analyze` de la base común (hallazgos con id, gravedad, evidencia, decisión, responsable y estado) y las correcciones aplicadas, como evidencia del refinamiento (constitución, flujo punto 4)
- [X] T060 (Izan) Validar `quickstart.md` Q1–Q14 desde un clon limpio (sin `.env`, solo `docker compose up --build`) en la máquina de Izan y guardar el resultado (fecha, comprobación, OK/fallo, evidencia) en `memoria/fase0-validacion.md`
- [X] T061 (Francisco; hecha el 2026-11-19) Repetir Q1–Q14 en la máquina de Francisco y añadir su columna a `memoria/fase0-validacion.md`
- [X] T062 (Izan; cerrada el 2026-11-20) Marcar en este `tasks.md` el estado real de cada tarea, actualizar `estado_proyecto.md` y subir la base común a `main` (commits de cada autor con sus propias tareas); después crear las ramas `spec-001`…`spec-008`. **Hecha**: base común en `main` con `73c8314` (2026-10-22) y ramas `spec-001`…`spec-008` creadas; T061 de Francisco (Q1–Q14, con Q7–Q9 en navegador) hecha el 2026-11-19; las 62 tareas quedan marcadas (62/62)

---

## Dependencias y orden de ejecución

### Dependencias entre fases

- **Fase 1 (Preparación)**: sin dependencias.
- **Fase 2 (Fundamentos)**: depende de la Fase 1; BLOQUEA todos los bloques.
- **[US1] Modelo de datos**: depende de la Fase 2.
- **[US2] Autenticación**: backend (T030, T032–T036) depende de [US1] (T020, T028, T029);
  frontend (T031, T037–T043) solo de la Fase 2.
- **[US3] Datos de ejemplo**: depende de [US1] (esquema V1). Para probar el login con los
  usuarios de ejemplo (Q3) hace falta [US2].
- **[US4] Contratos**: depende de [US1] (entidades). Independiente de [US2] y [US3].
- **Fase 7 (Cierre)**: depende de todos los bloques.

### Dentro de cada bloque

- Las pruebas se escriben primero y deben fallar antes de implementar.
- Entidades → migración → repositorios; servicios → seguridad → controladores; API del
  frontend → contexto → páginas → rutas.

### Oportunidades de paralelismo

- Fase 1: T002, T004 y T005 en paralelo con T001/T003.
- Fase 2: T007, T008 (Francisco) en paralelo con T006, T009, T011–T014 (Izan); T016 en
  paralelo con T015.
- [US1]: T020, T021, T022 y T024 en paralelo; luego T023 → T025/T026 → T027 → T028; T029 en
  paralelo con T028.
- Mientras Izan hace [US1], Francisco hace el frontend de [US2] (T031, T037–T043).
- Tras [US1]: Izan → [US4] (T051–T056 todos en paralelo); Francisco → backend de [US2] y
  después [US3].

## Ejemplo de trabajo en paralelo

```text
# Fase 2, a la vez:
Izan:      T006 backend/Dockerfile · T009 docker-compose.yml · T011 application.yml · T013/T014 comun
Francisco: T007 nginx.conf · T008 frontend/Dockerfile · T016 Vitest · T017 cliente.js · T018 main.jsx

# Tras la Fase 2, a la vez:
Izan:      [US1] T019–T029 (entidades + V1)
Francisco: [US2] frontend T031, T037–T043

# Tras [US1], a la vez:
Izan:      [US4] T050–T056
Francisco: [US2] backend T030, T032–T036 → [US3] T044–T049
```

## Estrategia de implementación

### MVP primero

1. Fases 1 y 2 → la aplicación arranca vacía con `docker compose up --build` y las pruebas
   corren en contenedores.
2. [US1] → el esquema completo existe y Hibernate lo valida. **Parar y validar** (Q13 parcial).
3. [US2] → se puede entrar con cada rol (con usuarios creados en las pruebas).
4. [US3] → datos de ejemplo: la aplicación es demostrable con los usuarios de prueba.
5. [US4] → contratos y arquitectura: las specs pueden empezar en paralelo.
6. Fase 7 → README, validación en ambas máquinas, subida a `main`.

### Reparto

| Integrante | Tareas |
|---|---|
| Izan Ruzafa | T001–T003, T005, T006, T009, T011–T014, [US1] T019–T029, [US4] T050–T056, T057, T059, T060, T062 |
| Francisco Torres | T004, T007, T008, T010, T015–T018, [US2] T030–T043, [US3] T044–T049, T058, T061 |

## Notas

- [P] = ficheros distintos y sin dependencias pendientes.
- Los ficheros compartidos por ambos (`docker-compose.yml`, `FE/App.jsx`) se editan en el
  orden indicado (T009 → T010; T018 → T043).
- Commit tras cada tarea o grupo lógico, por su responsable (trazabilidad, principio VII).
- Ninguna tarea de este fichero implementa criterios `HU-0N-CAm`: eso empieza con el
  `/speckit-tasks` de cada spec.

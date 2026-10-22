# Investigación: base común spec-000

**Entrada**: las 8 specs (`specs/001-…` a `specs/008-…`), la constitución v1.2.0 y la pila
fijada por el usuario (React + Vite + Ant Design; Spring Boot modular con JDK 21 y Maven
wrapper; PostgreSQL en Docker).

**Fecha**: 2026-10-22

Cada decisión sigue el formato Decisión / Justificación / Alternativas descartadas. Todas las
incógnitas del contexto técnico del `plan.md` quedan resueltas aquí; no queda ningún
«NEEDS CLARIFICATION».

---

## R1. Versiones de la pila

- **Decisión**: Java 21 (LTS); Spring Boot 4.0.x (última estable de la rama 4 que ofrezca
  Spring Initializr al crear el esqueleto); PostgreSQL 16 (imagen `postgres:16-alpine`);
  React 19 + Vite + Ant Design en su versión estable vigente al crear el esqueleto. Imágenes
  Docker base: `eclipse-temurin:21-jdk` (compilar y probar el backend),
  `eclipse-temurin:21-jre` (ejecutar el backend), `node:24-alpine` (compilar y probar el
  frontend) y `nginx:stable-alpine` (servir el frontend). Las versiones exactas quedan fijadas
  en `pom.xml`, `package-lock.json`, los `Dockerfile` y `docker-compose.yml` y se citan en el
  `README.md`. Ni JDK ni Node ni Maven se usan fuera de los contenedores (R15).
- **Justificación**: es la pila obligatoria (principio II). Fijar la versión exacta al generar
  el esqueleto evita inventar números ahora y garantiza que ambos integrantes usan lo mismo
  (el `mvnw`, el lock de npm y la etiqueta de la imagen lo fijan).
- **Alternativas descartadas**: Spring Boot 3.5 (rama anterior, soporte libre finalizado);
  H2 en memoria para desarrollo (diferencias de SQL con PostgreSQL, y la constitución exige
  PostgreSQL en Docker).

## R2. Arquitectura modular del backend y cómo se hace cumplir

- **Decisión**: un único proyecto Maven (`backend/`) con un paquete raíz
  `es.ua.si12.mantenimiento` y un subpaquete por módulo de dominio: `usuarios`, `activos`,
  `planes`, `ordenes`, `ejecucion`, `averias`, `indicadores`, más `comun` (infraestructura
  transversal: errores, enumerados compartidos, configuración, reloj). Dentro de cada módulo:
  `dominio` (entidades JPA y enumerados), `repositorio`, `servicio`, `web` (controladores y
  DTO). Reglas:
  1. Las **entidades** pueden referenciarse entre módulos mediante relaciones JPA (el modelo
     de datos es común, principio VIII).
  2. Los **repositorios** de un módulo solo se usan desde ese módulo (principio II).
  3. Entre módulos solo se llaman **servicios públicos**, y el grafo de dependencias entre
     servicios es acíclico (ver R9).
  Las reglas 2 y 3 se comprueban con una prueba de arquitectura con **ArchUnit**
  (`ArquitecturaModularTest`) que falla la compilación si se incumplen.
- **Justificación**: cumple «Spring Boot modular» sin la sobrecarga de varios proyectos Maven;
  ArchUnit convierte el principio II en una prueba automática que revisan ambos en cada PR.
- **Alternativas descartadas**: proyecto Maven multimódulo (un `pom` por dominio: más
  configuración y referencias JPA entre módulos complicadas); Spring Modulith (exige que las
  entidades sean tipos internos o se referencien solo por id, lo que complica mucho las
  consultas de HU-07/HU-08 sobre el modelo común y rechaza dependencias bidireccionales entre
  entidades como OrdenTrabajo ↔ Averia).

## R3. Ubicación del histórico (HU-07) y de los indicadores (HU-08)

- **Decisión**: ambas viven en el módulo `indicadores`, en subpaquetes separados
  `indicadores.historico` (spec-007, Izan) e `indicadores.fiabilidad` (spec-008, Francisco).
  `indicadores` es el módulo de **consulta de solo lectura**: depende de los demás y nadie
  depende de él.
- **Justificación**: el histórico lee órdenes, ejecuciones, consumos y averías; ponerlo en
  `ordenes` crearía el ciclo `ordenes → ejecucion → ordenes`. La constitución fija la lista de
  módulos, así que no se crea un módulo `historico` nuevo. Los subpaquetes separados evitan
  conflictos de ficheros entre los dos integrantes.
- **Alternativas descartadas**: módulo `historico` propio (enmienda de la constitución sin
  necesidad); histórico en `ejecucion` (mezcla escritura del técnico y consultas del
  planificador).

## R4. Autenticación y autorización con 4 roles

- **Decisión**: Spring Security con **sesión HTTP** (cookie `JSESSIONID`, `HttpOnly`,
  `SameSite=Strict`). Inicio de sesión por `POST /api/auth/login` con JSON
  `{usuario, contrasena}`; `GET /api/auth/yo` devuelve el usuario y su rol; `POST
  /api/auth/logout` cierra la sesión. Contraseñas con BCrypt. Roles como autoridades
  `ROLE_TECNICO`, `ROLE_PLANIFICADOR`, `ROLE_RESPONSABLE_FIABILIDAD`,
  `ROLE_ADMIN_DATOS_MAESTROS`. Cada método de controlador declara su rol con
  `@PreAuthorize("hasRole('…')")` (`@EnableMethodSecurity`); una regla final
  `anyRequest().authenticated()` garantiza 401 si no hay sesión. Respuestas de error 401/403
  en JSON (punto de entrada y manejador de acceso denegado propios). CSRF desactivado porque el
  frontend se sirve desde el mismo origen (nginx sirve la SPA y reenvía `/api` al backend,
  R15) y la cookie es `SameSite=Strict`.
  Las comprobaciones de **propiedad** (un técnico solo ve y ejecuta sus órdenes, HU-04-CA9,
  HU-05-CA12) se hacen en el servicio y devuelven 403.
- **Justificación**: es la forma más simple de autenticación para una SPA del mismo origen; no
  hay que gestionar tokens en el navegador. Cumple principio VI (401/403 y rol por endpoint).
- **Alternativas descartadas**: JWT (gestión de caducidad, almacenamiento y renovación sin
  beneficio en una práctica); HTTP Basic (credenciales en cada petición y diálogo del
  navegador); OAuth2/Keycloak (servicio adicional, viola «simplicidad»).
- **Usuarios**: no hay historia de gestión de usuarios; se cargan en los datos de ejemplo
  (ver `data-model.md`) con contraseña de prueba documentada como tal. Un usuario dado de baja
  (`activo = false`) no puede iniciar sesión y nunca se borra (HU-07 muestra su nombre).

## R5. Esquema de base de datos y datos de ejemplo

- **Decisión**: **Flyway**. Las migraciones de esquema van en
  `backend/src/main/resources/db/migration` (`V1__esquema_base.sql` crea las 13 entidades de
  golpe en la Fase 0). Los datos de ejemplo van en una ubicación aparte,
  `db/datos-ejemplo` (`V1_1__datos_ejemplo.sql`), que solo se activa con el perfil `dev`
  (el contenedor `backend` lo activa con `SPRING_PROFILES_ACTIVE=dev`; el de pruebas no).
  JPA con `spring.jpa.hibernate.ddl-auto=validate` (Hibernate comprueba que entidades y esquema
  coinciden, pero nunca modifica la base). Las fechas de los datos de ejemplo se expresan
  relativas a `CURRENT_DATE` para que siempre haya órdenes de «hoy», retrasadas y un histórico
  de 12 meses.
  - Cambios de esquema posteriores: solo tras acuerdo (principio VIII), primero en
    `data-model.md` y luego como migración nueva con el siguiente número libre (`V2__…`,
    `V3__…`), nunca editando una migración ya subida a `main`.
- **Justificación**: reproducible al arrancar (restricción técnica de la constitución); las
  pruebas no cargan los datos de ejemplo y crean los suyos, así no dependen de fechas.
- **Alternativas descartadas**: `ddl-auto=update` (no reproducible, cambios silenciosos);
  `schema.sql`/`data.sql` de Spring (sin versionado, conflictos entre los dos integrantes);
  Liquibase (más verboso, sin ventaja aquí).
- **Reiniciar datos**: `docker compose down -v` y volver a arrancar (ver `quickstart.md`).

## R6. Pruebas

- **Decisión**:
  - Backend: JUnit 5 + Spring Boot Test + `spring-security-test` + MockMvc para pruebas de
    controlador/integración contra un **PostgreSQL 16 real en Docker** (servicio `db-test` de
    `docker-compose.yml`, ver R15), Mockito para servicios aislados, ArchUnit para la
    arquitectura (R2). Las pruebas de integración son `@Transactional` (se revierten al
    terminar) y crean sus propios datos; `db-test` no carga los datos de ejemplo.
  - Frontend: **Vitest** + React Testing Library (pruebas de componente, simulando el cliente
    de la API con `vi.mock`). El script `npm test` es `vitest run` (sin modo vigilancia, para
    que el contenedor termine).
  - Todas las pruebas se ejecutan **en contenedores** (comandos en R15 y `quickstart.md`).
  - Convención de nombre (principio V): clase por spec y área, método con el criterio:
    `@DisplayName("HU-01-CA2: rechaza código de activo duplicado")` y método
    `hu01Ca2_rechazaCodigoDuplicado()`. En Vitest: `it('HU-04-CA1: ordena por prioridad', …)`.
  - Cada spec cubre sus criterios; los de permisos (403/401) se prueban en backend.
- **Justificación**: se prueba con el mismo motor y versión que en ejecución (consultas de
  HU-07/HU-08 y el índice parcial de R11). El id del criterio en el nombre alimenta la matriz de
  trazabilidad.
- **Alternativas descartadas**: Testcontainers (desde dentro de un contenedor exigiría montar
  el socket de Docker del anfitrión, frágil en Windows y con permisos excesivos; una base de
  datos de pruebas en el propio compose es más simple); H2 para pruebas (SQL distinto, índices
  parciales); pruebas e2e
  con Playwright para todo (lentas; se reservan, si da tiempo, para los recorridos de la
  verificación integrada 5.4).

## R7. Tiempo y fechas

- **Decisión**: un bean `java.time.Clock` (zona `Europe/Madrid`) inyectado en todos los
  servicios que usan «hoy» o «ahora» (horizonte de generación, retrasadas, fecha futura de
  avería, periodo por defecto de indicadores). En las pruebas se sustituye por un reloj fijo.
  Tipos: `LocalDate` para fechas sin hora (fecha programada, fecha de inicio del plan,
  periodos) y `LocalDateTime` en hora local de Madrid para instantes (detección, inicio, fin).
  En PostgreSQL: `date` y `timestamp`. En JSON: ISO-8601 (`2026-10-22`,
  `2026-10-22T08:30:00`). Semana de lunes a domingo (spec-003).
- **Justificación**: hace deterministas las pruebas de criterios dependientes de la fecha
  (HU-03-CA1, HU-04-CA5, HU-06-CA4, HU-08-CA9). Una única zona horaria basta (una
  organización).
- **Alternativas descartadas**: `LocalDate.now()` directo (pruebas frágiles); `Instant`/UTC
  (conversiones en todas las pantallas sin necesidad).

## R8. Generación diaria de órdenes (HU-03)

- **Decisión**: `@Scheduled(cron = "0 0 6 * * *", zone = "Europe/Madrid")` llama al mismo
  método de servicio que el endpoint manual `POST /api/ordenes/generacion`. La generación es
  idempotente: el índice único parcial de R11 impide dos órdenes abiertas por plan aunque se
  lancen dos generaciones a la vez. El cron se desactiva en pruebas
  (`app.generacion.automatica=false`).
- **Justificación**: cumple FR-001 de spec-003 sin infraestructura extra.
- **Alternativas descartadas**: Quartz (persistencia de trabajos innecesaria); cron del sistema
  operativo (fuera de la aplicación, no reproducible).

## R9. Grafo de dependencias entre módulos

- **Decisión**: los servicios solo dependen «hacia abajo» en este orden (acíclico):

  ```text
  usuarios ← activos ← planes ← ordenes ← averias ← ejecucion ← indicadores
  ```

  (cada módulo puede usar cualquiera de los que están a su izquierda). Dos casos necesitan
  dependencia «hacia arriba» y se resuelven por inversión de dependencia:
  - **Baja lógica de activos (HU-01-CA6)**: `activos` necesita saber si un activo tiene planes,
    órdenes o averías. `activos` define la interfaz `UsoActivoVerificador`
    (`boolean tieneDatosAsociados(Long activoId)`) y `planes`, `ordenes` y `averias` publican
    una implementación cada uno; `ActivosService` recibe la lista de implementaciones.
  - **Retirar un repuesto o un tipo de activo**: igual, con `UsoRepuestoVerificador`
    (implementado por `ejecucion`) y comprobación interna en `activos` para tipos.
- **Justificación**: evita ciclos y que un integrante tenga que tocar el módulo del otro para
  una comprobación. La prueba ArchUnit (R2) verifica que no aparezcan ciclos de servicios.
- **Alternativas descartadas**: borrar y capturar la violación de clave foránea (error opaco,
  no distingue «baja» de «borrado»); consultas SQL nativas sobre tablas de otros módulos
  (salta el principio II).

## R10. Checklist copiado en la orden y resultado de la ejecución

- **Decisión**: el checklist vigente del tipo de activo se **copia** en la orden al generarla
  como colección incrustada (`@ElementCollection`, tabla `orden_checklist`) con `posicion`,
  `texto` y `critico`. El resultado de cada punto (HECHO / NO_APLICA + observación) se guarda en
  el `RegistroEjecucion` como otra colección incrustada (tabla `ejecucion_resultado_punto`)
  enlazada por `posicion`.
- **Justificación**: HU-02-CA8 y SC-003 exigen que una orden no cambie si cambia el checklist
  del tipo. Separar copia (módulo `ordenes`, Izan) y resultado (módulo `ejecucion`, Francisco)
  evita que dos personas editen la misma clase. Las colecciones incrustadas no son entidades
  nuevas, así que se respeta la lista cerrada de 13 entidades (principio VIII).
- **Alternativas descartadas**: referenciar `ChecklistItem` directamente (la orden cambiaría
  al editar el checklist); entidad `PuntoChecklistOrden` (entidad 14, no prevista en la
  constitución).

## R11. Integridad y concurrencia

- **Decisión**:
  - Índice único **parcial** `ux_orden_plan_abierta ON orden_trabajo(plan_id) WHERE estado IN
    ('PENDIENTE','EN_CURSO')` → como máximo una orden abierta por plan (HU-03-CA3).
  - Unicidad de códigos sin distinguir mayúsculas: el servicio normaliza (`trim` +
    mayúsculas) antes de guardar y hay `UNIQUE` sobre la columna normalizada (casos límite de
    spec-001).
  - Bloqueo optimista (`@Version`) en `OrdenTrabajo`, `Averia` y `Aviso`: dos usuarios que
    modifican a la vez reciben 409 en lugar de pisarse.
  - Claves foráneas sin `ON DELETE CASCADE`: nunca se borra en cascada datos con historial.
- **Justificación**: la base de datos garantiza las reglas críticas aunque haya un error en un
  servicio; 409 ya está en las convenciones de la constitución.

## R12. Lecturas del contador de horas (HU-02)

- **Decisión**: la lectura se modela como colección incrustada del `Activo`
  (`@ElementCollection`, tabla `activo_lectura_contador`: fecha y hora, valor en horas,
  usuario). `Activo.horasUso` guarda la última lectura. La implementa spec-002 (Izan) dentro
  del módulo `activos` mediante el servicio `LecturasContadorService`; spec-005 (Francisco) la
  invoca al cerrar una preventiva por horas (HU-05-CA10).
- **Justificación**: spec-002 indica que la lectura «se modela dentro del modelo común
  acordado»; como colección del activo no añade entidad nueva y queda junto al dato que
  actualiza.
- **Alternativas descartadas**: entidad `LecturaContador` independiente (entidad 14);
  sobrescribir solo `horasUso` sin historial (no se podría auditar quién la registró).

## R13. Frontend

- **Decisión**: proyecto Vite en `frontend/`, React con JavaScript (JSX), **React Router**
  para la navegación, **Ant Design** para todos los componentes (Tree, Table, Form,
  Calendar/DatePicker con `dayjs`, Badge para avisos), `fetch` envuelto en un cliente propio
  (`src/api/cliente.js`) que añade `credentials: 'include'`, convierte errores JSON en
  excepciones y redirige al login ante 401. Las llamadas usan rutas relativas `/api/…`: en el
  contenedor `frontend`, nginx sirve el build de Vite y reenvía `/api` al backend (mismo
  origen, sin CORS, R15). No se usa el servidor de desarrollo de Vite. Contexto `AuthContext` con el usuario y su rol; el menú y las rutas se
  filtran por rol (solo comodidad, principio VI). Una carpeta por módulo en `src/modulos/`.
  Textos de interfaz en español y `ConfigProvider` de Ant Design con `locale` `es_ES`.
- **Justificación**: mínima configuración y cero lógica de negocio en el cliente
  (principio III).
- **Alternativas descartadas**: TypeScript (añade curva sin exigirlo nadie; se puede adoptar si
  ambos lo acuerdan antes de crear el esqueleto); Redux/React Query (estado global
  innecesario); axios (fetch basta).

## R14. Formato de errores y validación

- **Decisión**: Bean Validation (`jakarta.validation`) en los DTO de entrada para formato y
  obligatoriedad; reglas de negocio en servicios lanzando excepciones propias
  (`EntradaInvalidaException` → 400, `NoEncontradoException` → 404,
  `ConflictoEstadoException` → 409, `AccesoDenegadoException` → 403). Un
  `@RestControllerAdvice` en `comun` las traduce al cuerpo de error común definido en
  `contracts/00-convenciones-api.md`.
- **Justificación**: mensajes de error comprensibles en español (FR-010 de spec-001) y un
  formato único que el frontend sabe mostrar.

## R15. Ejecución exclusivamente con Docker

- **Decisión** (requisito del equipo, 2026-10-22): la aplicación se ejecuta SOLO con Docker,
  con un único comando `docker compose up --build` desde la raíz del repositorio. **No hay
  modo de ejecución local** (no se usa `mvnw spring-boot:run`, ni `npm run dev`, ni un
  PostgreSQL instalado). Un único `docker-compose.yml` con:

  | Servicio | Imagen / build | Detalles |
  |---|---|---|
  | `db` | `postgres:16-alpine` | Volumen con nombre `datos-postgres` (persistente); healthcheck `pg_isready -U $POSTGRES_USER -d $POSTGRES_DB` cada 5 s; sin puerto publicado al anfitrión |
  | `backend` | `backend/Dockerfile` multi-etapa: etapa `compilacion` sobre `eclipse-temurin:21-jdk` (`sh ./mvnw -B dependency:go-offline` y `sh ./mvnw -B package -DskipTests`), etapa final sobre `eclipse-temurin:21-jre` (solo el `.jar`, usuario sin privilegios) | `depends_on: db: condition: service_healthy`; toda la configuración por variables de entorno (`SPRING_DATASOURCE_URL/USERNAME/PASSWORD`, `SPRING_PROFILES_ACTIVE`, `APP_GENERACION_AUTOMATICA`, `TZ`); sin puerto publicado |
  | `frontend` | `frontend/Dockerfile` multi-etapa: `node:24-alpine` (`npm ci` y `npm run build`) → `nginx:stable-alpine` con `frontend/nginx.conf` | Sirve la SPA (con `try_files … /index.html` para las rutas de React Router) y reenvía `location /api/` a `http://backend:8080`; único puerto publicado: `${FRONTEND_PUERTO}` (8080 por defecto) → 80 |
  | `db-test` | `postgres:16-alpine` | Perfil `test`; datos en `tmpfs` (siempre vacía al recrearse); mismo healthcheck |
  | `backend-test` | `eclipse-temurin:21-jdk`, código de `./backend` montado en `/app` y caché Maven en el volumen `cache-maven` | Perfil `test`; `depends_on: db-test` sana; ejecuta `sh ./mvnw -B test` contra `db-test`; los informes quedan en `backend/target/surefire-reports` (evidencias para `memoria/`) |
  | `frontend-test` | `node:24-alpine`, código de `./frontend` montado en `/app` (con `node_modules` en volumen anónimo) | Perfil `test`; ejecuta `npm ci && npm test` |

  Los servicios de perfil `test` no arrancan con `docker compose up --build`; solo con
  `--profile test` (comandos exactos en `quickstart.md`):

  ```text
  docker compose --profile test run --rm backend-test
  docker compose --profile test run --rm frontend-test
  docker compose --profile test down
  ```

- **Configuración**: `application.yml` lee la conexión de variables de entorno sin valores por
  defecto para las credenciales (si faltan, el arranque falla con un error claro).
  `.env.example` (en el repositorio) lleva solo valores de prueba:
  `POSTGRES_DB=si12`, `POSTGRES_USER=si12`, `POSTGRES_PASSWORD=cambiar_solo_pruebas`,
  `SPRING_PROFILES_ACTIVE=dev`, `APP_GENERACION_AUTOMATICA=true`, `FRONTEND_PUERTO=8080`,
  `TZ=Europe/Madrid`. `docker-compose.yml` usa esos mismos valores como valores por defecto
  (`${POSTGRES_PASSWORD:-cambiar_solo_pruebas}`…), de modo que un clon limpio arranca con el
  único comando `docker compose up --build`, sin copiar nada (constitución v1.2.0,
  «Restricciones técnicas»). Son valores de prueba, no credenciales reales. Un `.env` local es
  opcional (solo para cambiarlos) y está en `.gitignore`. Decisión tomada tras el análisis de
  la base común (hallazgo C2, opción A; ver `memoria/01-analyze-base-comun.md`).
- **Detalles para Windows**: un `.gitattributes` fuerza `eol=lf` en `mvnw`, `*.sh` y
  `nginx.conf` (con CRLF fallarían dentro de Linux) y los scripts se lanzan con `sh ./mvnw`
  para no depender del bit de ejecución. Sendos `.dockerignore` excluyen `target/` y
  `node_modules/`.
- **Las pruebas no corren en el `docker build`**: el `Dockerfile` del backend compila con
  `-DskipTests` porque las pruebas necesitan una base de datos, que no existe durante la
  construcción de la imagen; se ejecutan en `backend-test`.
- **Justificación**: un solo comando y un solo requisito (Docker) en la máquina de cada
  integrante y del profesor: entorno idéntico para ambos, sin «en mi máquina funciona», y
  arranque solo con el `README.md` (restricción de la constitución). Sin credenciales reales
  en el repositorio (principio VI). Probar en contenedores garantiza que las pruebas usan
  JDK 21 y PostgreSQL 16, las mismas versiones que la ejecución.
- **Consecuencias aceptadas**: ver un cambio exige reconstruir la imagen
  (`docker compose up --build backend` o `frontend`), más lento que la recarga en caliente; el
  primer `build` descarga dependencias (la caché de capas de Docker y el volumen
  `cache-maven` lo aceleran después). El backend y la base de datos solo son accesibles a
  través de nginx y de `docker compose exec`.
- **Alternativas descartadas**: modo mixto local + Docker (dos formas de arrancar que pueden
  divergir; descartado por el equipo); Testcontainers (ver R6); ejecutar las pruebas dentro
  del `docker build` (no hay base de datos disponible en esa fase y cada fallo rompería la
  imagen); publicar los puertos de `db` y `backend` (innecesario y amplía la superficie
  expuesta).

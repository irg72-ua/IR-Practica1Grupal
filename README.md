# SI-12 — Mantenimiento Preventivo de Activos Industriales

Práctica Grupal I de **Ingeniería de Requisitos**: aplicación web para planificar y registrar el
mantenimiento preventivo y correctivo de activos industriales, desarrollada mediante
**Spec-Driven Development** con GitHub Spec Kit.

- **Pila**: React + Vite + Ant Design · Spring Boot modular (Java 21) · PostgreSQL 16 · Docker.
- **Equipo y reparto** (ver [`docs/reparto.md`](docs/reparto.md)):
  - Izan Ruzafa: HU-01, HU-02, HU-03, HU-07 (spec-001, 002, 003, 007).
  - Francisco Torres: HU-04, HU-05, HU-06, HU-08 (spec-004, 005, 006, 008).

## Requisito único: Docker

La aplicación y sus pruebas se ejecutan **exclusivamente con Docker** (constitución v1.2.0).
Solo hace falta **Docker Desktop** (con Docker Compose v2) y Git. No hace falta JDK, Maven, Node
ni PostgreSQL en la máquina.

## Arrancar

Desde la raíz del repositorio, un único comando:

```powershell
docker compose up --build
```

- Abre **http://localhost:8080**. La API está en la misma dirección bajo `/api` (nginx la
  reenvía al backend).
- El backend está listo cuando su log muestra `Started MantenimientoApplication`.
- La primera construcción tarda varios minutos (descarga imágenes y dependencias).
- Opcional: `docker compose up --build -d` lo arranca en segundo plano.

No hay que crear ningún fichero antes: `docker-compose.yml` trae como valores por defecto los
valores de **prueba** de [`.env.example`](.env.example) (no son credenciales reales). Solo si
quieres cambiar alguno (por ejemplo el puerto), copia la plantilla a `.env` y edítala; `.env`
está en `.gitignore` y nunca se sube.

## Parar

```powershell
docker compose down          # para y elimina los contenedores; CONSERVA los datos
```

## Reiniciar la base de datos desde cero

```powershell
docker compose down -v       # borra contenedores y volúmenes: se pierden todos los datos
docker compose up --build    # vuelve a crear el esquema y los datos de ejemplo
```

Los datos de ejemplo usan fechas relativas al día en que se cargan; conviene recargarlos si han
pasado varios días (por ejemplo, antes de una demo).

## Ejecutar las pruebas (en contenedores)

```powershell
# Backend: mvnw test con JDK 21 contra un PostgreSQL 16 de pruebas (db-test)
docker compose --profile test run --rm backend-test

# Una sola clase de prueba
docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest=AutenticacionTest

# Frontend: npm test (Vitest) con Node 24
docker compose --profile test run --rm frontend-test

# Al terminar, parar la base de datos de pruebas
docker compose --profile test down
```

Los informes del backend quedan en `backend/target/surefire-reports/`. Las pruebas no usan los
datos de ejemplo: cada una crea los suyos y se revierte al terminar.

## Usuarios de prueba

Todos con la contraseña **`demo1234`**, que es **solo de prueba** (no es una credencial real).
Los nombres son ficticios.

| Usuario | Rol |
|---|---|
| `admin` | Administrador de datos maestros |
| `planificador`, `planificador2` | Planificador |
| `fiabilidad` | Responsable de fiabilidad |
| `tecnico1`, `tecnico2`, `tecnico3` | Técnico de mantenimiento |
| `tecnico4` | Técnico dado de baja (no puede iniciar sesión) |

## Estructura

```text
docker-compose.yml     db, backend, frontend + perfil test (db-test, backend-test, frontend-test)
backend/               Spring Boot: un paquete por módulo (usuarios, activos, planes, ordenes,
                       ejecucion, averias, indicadores) + comun; Flyway en src/main/resources/db
frontend/              React + Vite + Ant Design, servido por nginx; src/modulos/ por historia
specs/                 Especificaciones SDD: 000-base-comun (plan, modelo de datos, contratos,
                       tareas comunes) y 001…008 (una por historia)
memoria/               Evidencias del refinamiento (analyze, clarify, converge, validaciones)
docs/                  Historias de usuario y reparto
```

Documentación técnica de referencia:

- Plan y decisiones: [`specs/000-base-comun/plan.md`](specs/000-base-comun/plan.md),
  [`research.md`](specs/000-base-comun/research.md).
- Modelo de datos y datos de ejemplo: [`data-model.md`](specs/000-base-comun/data-model.md).
- API: [`specs/000-base-comun/contracts/`](specs/000-base-comun/contracts/).
- Validación de la base común: [`quickstart.md`](specs/000-base-comun/quickstart.md).

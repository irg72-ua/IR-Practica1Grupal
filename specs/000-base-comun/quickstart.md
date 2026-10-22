# Guía rápida de validación: base común (spec-000)

Cómo arrancar, parar, reiniciar y probar la aplicación, y cómo comprobar que la Fase 0 está
lista para que los dos integrantes empiecen sus specs en paralelo. La aplicación se ejecuta
**exclusivamente con Docker**; no hay modo de ejecución local (decisión R15 de
`research.md`). No contiene código: los detalles están en `plan.md`, `data-model.md` y
`contracts/`. Cada spec tendrá su propio `quickstart.md` con sus recorridos.

Todos los comandos se ejecutan desde la **raíz del repositorio** (donde está
`docker-compose.yml`), en PowerShell o en cualquier terminal.

## Requisitos previos

- Docker Desktop en marcha (`docker info`) con Docker Compose v2 (`docker compose version`).
- Git. No hace falta JDK, Maven, Node ni PostgreSQL en la máquina: todo va en contenedores.
- No hace falta ningún paso previo: `docker-compose.yml` trae como valores por defecto los
  valores de PRUEBA de `.env.example` (no son credenciales reales).
- Opcional: para cambiar algún valor (por ejemplo el puerto), copiar la plantilla y editarla.
  El `.env` está en `.gitignore`:

```powershell
Copy-Item .env.example .env    # opcional
```

## 1. Arrancar

```powershell
docker compose up --build
```

- Construye las imágenes de `backend` y `frontend` y arranca `db` → `backend` (cuando `db`
  está sana) → `frontend`.
- El backend aplica Flyway: `V1__esquema_base.sql` y, por el perfil `dev`, los datos de
  ejemplo `V1_1__datos_ejemplo.sql`. Está listo cuando el log de `backend` muestra
  `Started MantenimientoApplication`.
- La aplicación queda en **http://localhost:8080** (puerto `FRONTEND_PUERTO`, 8080 por defecto).
  La API está en la misma dirección bajo `/api` (nginx la reenvía al backend). Ni el backend
  ni la base de datos publican puertos propios.
- La primera construcción tarda varios minutos (descarga de dependencias); las siguientes
  aprovechan la caché.

Variantes útiles:

```powershell
docker compose up --build -d             # en segundo plano
docker compose ps                        # db debe aparecer "healthy"
docker compose logs -f backend           # seguir el log del backend
docker compose up --build -d backend     # reconstruir solo el backend tras un cambio
docker compose up --build -d frontend    # reconstruir solo el frontend tras un cambio
docker compose exec db psql -U si12 -d si12   # consola SQL (usuario y base por defecto)
```

## 2. Parar

```powershell
docker compose down          # para y elimina los contenedores; CONSERVA los datos (volumen datos-postgres)
```

(Si se arrancó en primer plano, `Ctrl+C` detiene los contenedores sin eliminarlos.)

## 3. Reiniciar la base de datos desde cero

```powershell
docker compose down -v       # elimina contenedores Y volúmenes: se pierden todos los datos
docker compose up --build    # vuelve a crear el esquema y los datos de ejemplo
```

Úsalo para volver a los datos de ejemplo originales (por ejemplo antes de una demo) o tras
añadir una migración nueva. Los datos de ejemplo usan fechas relativas al día en que se
cargan, así que conviene reiniciar si han pasado varios días. `down -v` también borra la
caché de Maven de las pruebas (volumen `cache-maven`): la siguiente ejecución de pruebas
tardará más.

## 4. Ejecutar las pruebas (en contenedores)

Los servicios de pruebas pertenecen al perfil `test` y no arrancan con `docker compose up`.

```powershell
# Backend: mvnw test con JDK 21 contra el PostgreSQL 16 de pruebas (db-test, vacío, en memoria)
docker compose --profile test run --rm backend-test

# Una sola clase o un criterio concreto (útil en converge):
docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest=Hu01ActivosTest

# Frontend: npm test (vitest run) dentro de una imagen de Node 24
docker compose --profile test run --rm frontend-test

# Al terminar, parar la base de datos de pruebas
docker compose --profile test down
```

- `run --rm` arranca antes `db-test` (espera a que esté sana) y borra el contenedor de
  pruebas al terminar. El código de `backend/` y `frontend/` se monta en el contenedor, así
  que no hace falta reconstruir ninguna imagen para probar un cambio.
- El código de salida es distinto de 0 si alguna prueba falla.
- Los informes del backend quedan en `backend/target/surefire-reports/` (evidencias para
  `memoria/`).
- Las pruebas no usan los datos de ejemplo: cada prueba crea los suyos y se revierte
  (`@Transactional`).

## 5. Comprobaciones de la Fase 0

Usuarios de `data-model.md` §4.1, contraseña de PRUEBA `demo1234`. Con la aplicación
arrancada (§1):

| # | Comprobación | Esperado |
|---|---|---|
| Q1 | `docker compose ps` | `db` healthy; `backend` y `frontend` en marcha |
| Q2 | `GET http://localhost:8080/api/auth/yo` sin sesión | 401 con el cuerpo de error común |
| Q3 | `POST /api/auth/login` `{usuario:"admin", contrasena:"demo1234"}` | 200 con `rol: "ADMIN_DATOS_MAESTROS"` y cookie de sesión |
| Q4 | Login con contraseña errónea, o con `tecnico4` (inactivo) | 401 |
| Q5 | Con sesión de `tecnico1`: `GET /api/usuarios/tecnicos` (solo PLANIFICADOR) | 403 `ACCESO_DENEGADO`; con `planificador`, 200 con los 3 técnicos activos |
| Q6 | `docker compose exec db psql -U si12 -d si12 -c "select count(*) from activo"` | 8 (y 8 repuestos, 8 usuarios, 6 órdenes abiertas) |
| Q7 | Abrir http://localhost:8080 sin sesión | Pantalla de inicio de sesión en español |
| Q8 | Entrar como `planificador` | Menú solo con opciones de planificador (cada opción abre una página «Pendiente de spec-00N»; el contador de avisos llega con spec-006) |
| Q9 | Entrar como `tecnico1` | Menú «Mis órdenes», «Reportar avería», «Mis averías» |
| Q10 | Recargar una ruta interna (p. ej. `/mis-ordenes`) en el navegador | La SPA carga (nginx devuelve `index.html`), no un 404 |
| Q11 | `docker compose down` y `docker compose up -d` | Los datos creados siguen ahí (volumen persistente) |
| Q12 | `docker compose down -v` y `docker compose up --build -d` | Vuelven exactamente los datos de ejemplo |
| Q13 | `docker compose --profile test run --rm backend-test` | Pasan `ArquitecturaModularTest`, la prueba de contexto (esquema validado) y las de autenticación (401, 403, login correcto e incorrecto) |
| Q14 | `docker compose --profile test run --rm frontend-test` | Pasan las pruebas de login y de menú por rol |

Ejemplo de Q2–Q3 en PowerShell:

```powershell
$s = New-Object Microsoft.PowerShell.Commands.WebRequestSession
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -WebSession $s `
  -ContentType 'application/json' -Body '{"usuario":"admin","contrasena":"demo1234"}'
Invoke-RestMethod -Uri http://localhost:8080/api/auth/yo -WebSession $s
```

## 6. Lista de comprobación para dar la base común por terminada

- [ ] Q1–Q14 correctos en la máquina de ambos integrantes, partiendo de un clon limpio y solo
      sin `.env` y solo con `docker compose up --build`.
- [ ] Las 13 entidades, sus repositorios y la migración `V1__esquema_base.sql` existen y
      coinciden con `data-model.md`.
- [ ] Las firmas de `contracts/servicios-entre-modulos.md` existen como métodos de servicio.
- [ ] Los datos de ejemplo cubren los casos de `data-model.md` §4.
- [ ] Ninguna credencial real en el repositorio; `.env` ignorado por Git (`git status` no lo
      muestra).
- [ ] `README.md` explica arrancar, parar, reiniciar la base de datos y ejecutar las pruebas
      con estos mismos comandos.

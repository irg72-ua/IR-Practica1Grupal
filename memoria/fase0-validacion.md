# Validación de la base común (Fase 0): quickstart Q1–Q14

Comprobaciones de `specs/000-base-comun/quickstart.md` §5, partiendo de un estado limpio: sin
`.env`, `docker compose down -v` y después solo `docker compose up --build` (tareas T060 y T061).

**Versiones comprobadas**: Docker 29.8.0 · Docker Compose v5.5.1 · Spring Boot 4.0.8 · Hibernate
7.2.24 · PostgreSQL 16.15 · Java 21.0.12 (Temurin) · Node 24 · React 19.3 · Vite 8.3 · Ant Design
6.6 · Vitest 5.0.5.

| # | Comprobación | Esperado | Izan (2026-10-22, Windows 11) | Francisco |
|---|---|---|---|---|
| Q1 | `docker compose ps` | `db` healthy; `backend` y `frontend` en marcha | OK: `db` healthy, `backend` y `frontend` Up | OK (2026-11-19, Windows 11): `db` running healthy, `backend` y `frontend` running |
| Q2 | `GET /api/auth/yo` sin sesión | 401 con cuerpo de error común | OK: 401 `{"estado":401,"codigo":"NO_AUTENTICADO","mensaje":"Debe iniciar sesión."}` | OK: 401 `{"estado":401,"codigo":"NO_AUTENTICADO","mensaje":"Debe iniciar sesión."}` |
| Q3 | Login `admin` / `demo1234` | 200, rol `ADMIN_DATOS_MAESTROS`, cookie de sesión | OK: rol `ADMIN_DATOS_MAESTROS`, «Elena Sanz», cookie `JSESSIONID`; `/yo` con la sesión devuelve `admin` | OK: 200, «Elena Sanz», rol `ADMIN_DATOS_MAESTROS`, cookie `JSESSIONID` |
| Q4 | Contraseña errónea; `tecnico4` inactivo | 401 | OK: 401 en ambos casos | OK: 401 con contraseña errónea y 401 con `tecnico4` |
| Q5 | `tecnico1` → `GET /api/usuarios/tecnicos`; `planificador` → mismo | 403; 200 con 3 técnicos activos | OK: 403; 200 con Ana López, Bruno Martín y Carla Ruiz (sin `tecnico4`) | OK: `tecnico1` 403 `ACCESO_DENEGADO`; `planificador` 200 con Ana López, Bruno Martín y Carla Ruiz |
| Q6 | Recuentos en la base de datos | 8 activos, 8 repuestos, 8 usuarios, 6 órdenes abiertas | OK: 8, 8, 8 y 6. Además, casos de `data-model.md` §4: PL-2 y PL-4 a 40 h, PL-5 a 30 h, PL-1 vence en D+3, PL-3 en D+20, OT-b retrasada, OT-e sin técnico, MTTR de PRN-01 = 4,0 h (2, 4 y 6 h), 1 aviso sin leer | OK: 8 activos, 8 repuestos, 8 usuarios y 6 órdenes abiertas |
| Q7 | Abrir http://localhost:8080 sin sesión | Inicio de sesión en español | OK: `GET /` 200, `<html lang="es">`, título «SI-12 Mantenimiento preventivo»; formulario en español verificado con `LoginPage.test.jsx`. **Revisión visual en navegador pendiente** | OK en navegador: `/` lleva a `/login`, «Inicie sesión para continuar.», `<html lang="es">` |
| Q8 | Entrar como `planificador` | Solo opciones de planificador (páginas «Pendiente de spec-00N») | OK con `Layout.test.jsx` (menú exacto de los 4 roles). **Revisión visual en navegador pendiente** | OK en navegador: aterriza en `/planes`; menú Activos, Planes, Checklists, Órdenes y carga, Reportar avería, Avisos, Histórico, Indicadores (ya implementadas, no «Pendiente») |
| Q9 | Entrar como `tecnico1` | «Mis órdenes», «Reportar avería», «Mis averías» (+ «Activos», común a todos) | OK con `Layout.test.jsx`. **Revisión visual en navegador pendiente** | OK en navegador: aterriza en `/mis-ordenes`; menú Activos, Mis órdenes, Reportar avería, Mis averías |
| Q10 | Recargar una ruta interna (`/mis-ordenes`) | La SPA carga (nginx devuelve `index.html`) | OK: 200 con `index.html` | OK: `GET /mis-ordenes` 200 con el `index.html` de la SPA |
| Q11 | Crear un dato, `docker compose down` y `up -d` | El dato sigue | OK: «Planta Q11» insertada sigue tras `down` + `up` | OK: avería de prueba creada por API sigue tras `down` + `up -d` |
| Q12 | `docker compose down -v` y `up --build -d` | Vuelven exactamente los datos de ejemplo | OK: solo «Planta Alicante» y «Planta Elche»; 8 usuarios | OK: tras `down -v` + `up --build -d` la avería de prueba ya no está y los recuentos vuelven a 8/8/8/6 |
| Q13 | `docker compose --profile test run --rm backend-test` | Arquitectura, contexto, esquema y autenticación en verde | OK: 21 pruebas, 0 fallos (`ArranqueContextoTest` 1, `EsquemaBaseTest` 3, `AutenticacionTest` 13, `ArquitecturaModularTest` 4). Informes en `backend/target/surefire-reports/` | OK: `backend-test` 232/232 (incluye `ArquitecturaModularTest`, contexto, esquema y autenticación), rama `cierre-francisco` |
| Q14 | `docker compose --profile test run --rm frontend-test` | Login y menú por rol en verde | OK: 6 pruebas, 0 fallos (`LoginPage.test.jsx` 2, `Layout.test.jsx` 4) | OK: `frontend-test` 123/123 (incluye login y menú por rol) |

## Observaciones

- **Acentos en la consola**: PowerShell 5.1 muestra «Ana LÃ³pez» al usar `Invoke-RestMethod`,
  porque la respuesta JSON no declara `charset` y PowerShell la lee como Latin-1. El JSON es
  UTF-8 correcto: el navegador y las pruebas lo leen bien. No requiere cambios.
- **Reloj de la máquina virtual de Docker**: en una ejecución, `ArranqueContextoTest` informó
  de 411 s de arranque, pero la JVM solo llevaba 37,6 s en marcha. Fue un salto del reloj de
  la máquina virtual de Docker Desktop, no un retraso real; en la siguiente ejecución tardó
  38,8 s.
- **Imágenes**: la primera descarga de `postgres:16-alpine` se cortó por un error de red
  («timeout awaiting response headers»); un `docker pull` posterior la completó.
- **Q7–Q9 (Izan)**: no se ha abierto la aplicación en un navegador; esas comprobaciones están cubiertas
  por pruebas de componente y por el HTML servido. Queda la revisión visual para la validación
  de Francisco o para la siguiente sesión.
- **Validación de Francisco (2026-11-19, T061)**: hecha con Claude Code en su máquina (Windows 11,
  Docker 29.8.0, Compose 5.5.1), desde un estado limpio sin `.env`, sobre la rama
  `cierre-francisco` (= `main` `00737ca` + cierres de spec-004/006/008). Q7–Q9 se comprobaron en
  el navegador. Con las 8 specs ya en `main`, el menú de Q8 ya no muestra páginas «Pendiente».

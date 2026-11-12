# Quickstart de validación: spec-004 (Mis órdenes)

Guía de validación de la historia HU-04. El arranque general y los usuarios de prueba están en
[`specs/000-base-comun/quickstart.md`](../000-base-comun/quickstart.md) y en el `README.md`;
aquí solo lo que toca a esta spec.

## 1. Arranque

```powershell
docker compose up --build
```

Backend listo cuando el log muestra `Started MantenimientoApplication`; la aplicación está en
<http://localhost:8080>. Los datos de ejemplo de la base común ya incluyen órdenes abiertas de
los técnicos (OT-a…OT-f de `data-model.md` §4.4), que son las que usa esta validación.

## 2. Pruebas automatizadas (en contenedores)

```powershell
# Backend: pruebas de MisOrdenesTest (HU-04-CA1…CA10)
docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest=MisOrdenesTest

# Backend completo
docker compose --profile test run --rm backend-test

# Frontend: pruebas de las páginas de mis-ordenes
docker compose --profile test run --rm frontend-test

# Al terminar
docker compose --profile test down
```

## 3. Recorrido manual de los criterios

Con sesión de `tecnico1` / `demo1234`:

| # | Acción | Esperado | CA |
|---|---|---|---|
| V1 | Entrar como `tecnico1` (cae en `/mis-ordenes` por ser su primera opción) | Lista de sus órdenes abiertas ordenada por prioridad (crítica > alta > media > baja) y, a igual prioridad, fecha más antigua primero | CA1, CA2 |
| V2 | Mirar cada fila | Tipo, descripción, prioridad, estado, fecha, duración estimada y ubicación completa (planta › línea › activo + ubicación) | CA3 |
| V3 | Buscar una orden con fecha pasada sin cerrar (p. ej. OT-b de los datos) | Aparece marcada como «Retrasada» | CA5 |
| V4 | Cambiar el filtro a «Hoy» | Solo órdenes de hoy y las retrasadas de cualquier semana | CA6 |
| V5 | Cambiar el filtro a «Esta semana» | Solo las programadas de lunes a domingo; una retrasada de la semana anterior NO aparece aquí (sí en «Todas» y «Hoy») | CA6 |
| V6 | Abrir el detalle de una orden preventiva | Checklist de la orden, repuestos del activo y (si PENDIENTE) botón «Iniciar» que navega al flujo de ejecución | CA7 |
| V7 | Abrir el detalle de una orden correctiva | Mensaje «Esta orden correctiva no tiene checklist» y, debajo, descripción/gravedad de la avería | CA7 |
| V8 | Entrar con `tecnico2` y abrir por URL `/mis-ordenes/{id}` de una orden de `tecnico1` | 403 «acceso denegado» | CA9 |
| V9 | Con `planificador`, abrir `/mis-ordenes` | 403 (la ruta está reservada a técnico; el backend también devuelve 403) | CA10 |
| V10 | Abrir por URL el detalle de una orden COMPLETADA/CANCELADA propia | 404 y aviso «orden cerrada» | CA4 |
| V11 | Un técnico sin órdenes abiertas (o filtrando un estado vacío) | Mensaje de que no tiene trabajo asignado | CA8 |

### Resultado del recorrido (2026-10-23, validación por API sobre la pila `docker compose up`)

- **V1–V5, V8–V10**: verificados por API con sesión de `tecnico1`/`tecnico2`/`planificador`
  (§4): orden ALTA→MEDIA→BAJA con retrasada correcta (id 2, 2026-10-21), HOY = {2,1},
  SEMANA = {3,2,1}, detalle preventiva con planId y checklist, 403 de orden ajena, 403 de
  planificador y 404 «La orden ya está cerrada» en la orden 7 (COMPLETADA).
- **V6/V7 — desviación D4**: el bloque «repuestos del activo» del detalle llega **vacío** mientras
  spec-001 no implemente `ActivosService.repuestosDe` (el servicio lanza «Pendiente de spec-001»;
  `MisOrdenesService` lo tolera y sirve el detalle con `repuestosActivo: []`, prueba HU-04-D4).
  Al entrar spec-001 en `main` se rellena sin tocar esta spec.
- **V7 — datos de ejemplo**: el seed actual no incluye ninguna correctiva abierta de
  `tecnico1`; el caso se valida con `hu04_ca7_detalleCorrectivaConAveria` (pruebas) o creando
  una avería con `tecnico1` y su orden asociada.
- **V11 — datos de ejemplo**: ningún técnico del seed está sin órdenes abiertas (`tecnico2`
  tiene 2); el estado vacío se valida con la prueba HU-04-CA8 del frontend.
- **Visual en navegador**: hecho el 2026-11-12 (ver el apartado siguiente).

### Resultado del recorrido en navegador (2026-11-12, `main` fusionado en la rama)

Pila recién cargada (`docker compose down -v` + `docker compose up --build -d`), con spec-001 y
spec-002 ya en la rama. Hoy = jueves 2026-11-12 (semana del 9 al 15 de noviembre).

| # | Resultado | Estado |
|---|---|---|
| V1 | `tecnico1` cae en `/mis-ordenes`: ALTA (14/11) › MEDIA (10/11) › BAJA (12/11) | OK |
| V2 | Columnas tipo, descripción, prioridad, estado, fecha, duración y ubicación completa («Planta Alicante › Estampación · PRN-01 Prensa hidráulica 250 t · Nave 1, puesto 3, lado norte») | OK |
| V3 | La orden del 10/11 lleva la insignia «Retrasada» | OK |
| V4 | «Hoy»: la de hoy y la retrasada (2 órdenes) | OK |
| V5 | «Esta semana»: las 3 (todas caen entre el 9 y el 15). No hay en los datos ninguna retrasada de la semana anterior; ese caso lo cubre `hu04_ca6` | OK (parcial por datos) |
| V6 | Orden #3: checklist de 4 puntos (2 críticos) y **4 repuestos del activo** (D4 resuelta al entrar spec-001). «Iniciar» lleva a `/ejecucion/ordenes/3`, que da 404 hasta que exista spec-005 | OK |
| V7 | `tecnico2`, orden #6 (correctiva): «Esta orden correctiva no tiene checklist» y bloque de la avería AV-6 | OK |
| V8 | `tecnico2` abre `/mis-ordenes/3` (de `tecnico1`): el backend da 403, pero la alerta salía **vacía**. Corregido (T037): ahora muestra «La orden no está asignada al técnico actual.» | OK tras T037 |
| V9 | `planificador` en `/mis-ordenes`: pantalla «403 No tiene permiso para ver esta página»; `GET /api/mis-ordenes` → 403 | OK |
| V10 | `tecnico1` abre `/mis-ordenes/7` (COMPLETADA) y `/mis-ordenes/14` (CANCELADA): «La orden ya está cerrada.» | OK |
| V11 | `tecnico3` (sin órdenes): «No tiene trabajo asignado» | OK |

## 4. Comprobaciones API directas (opcional)

```powershell
# Login (guarda la cookie JSESSIONID)
curl.exe -c cookies.txt -X POST http://localhost:8080/api/auth/login `
  -H "Content-Type: application/json" -d '{"usuario":"tecnico1","contrasena":"demo1234"}'

# Lista (TODAS por defecto)
curl.exe -b cookies.txt "http://localhost:8080/api/mis-ordenes?filtro=TODAS&pagina=0&tamano=20"

# Filtro hoy / semana
curl.exe -b cookies.txt "http://localhost:8080/api/mis-ordenes?filtro=HOY"
curl.exe -b cookies.txt "http://localhost:8080/api/mis-ordenes?filtro=SEMANA"

# Detalle; con la id de una orden de otro técnico debe dar 403, y una cerrada 404
curl.exe -b cookies.txt "http://localhost:8080/api/mis-ordenes/1"

# Sin sesión → 401; filtro inválido → 400
curl.exe -i "http://localhost:8080/api/mis-ordenes"
curl.exe -b cookies.txt "http://localhost:8080/api/mis-ordenes?filtro=INV"
```

## 5. Criterios de terminación

- Todas las pruebas de `MisOrdenesTest` y de `modulos/mis-ordenes/*.test.jsx` en verde en
  contenedores.
- Recorrido V1–V11 sin errores en consola del navegador.
- `tasks.md` con todas las tareas en estado real.

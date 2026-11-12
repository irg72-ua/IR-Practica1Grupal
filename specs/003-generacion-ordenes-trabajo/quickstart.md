# Quickstart de validación: spec-003 (Generación automática y reajuste de órdenes de trabajo)

Guía para validar la historia HU-03. El arranque general y los usuarios de prueba están en
[`specs/000-base-comun/quickstart.md`](../000-base-comun/quickstart.md) y en el `README.md`;
aquí solo está lo propio de esta spec. Los contratos están en
[`contracts/03-ordenes.md`](../000-base-comun/contracts/03-ordenes.md) y las reglas en
[`data-model.md`](../000-base-comun/data-model.md) §«Módulo ordenes» y §4.3–4.4. Las
diferencias provisionales B1–B6 (pendientes de acuerdo con Francisco) se describen en
[`plan.md`](plan.md) §«Cambios de base común pendientes de acuerdo con Francisco».

## 1. Arranque

```powershell
docker compose up --build
```

El backend está listo cuando el log muestra `Started MantenimientoApplication`; la aplicación
está en <http://localhost:8080>. La generación automática está activa
(`APP_GENERACION_AUTOMATICA=true`), pero solo corre a las 06:00: al arrancar **no** se generan
órdenes, así que la primera generación del recorrido es la manual.

Datos de ejemplo que usa esta validación (**D** = día de carga):

- **Planes**:
  - PL-1 (PRN-01, vence D+3, ALTA, 2 h, sin orden): genera.
  - PL-2 (PRN-01, faltan 40 h, con OT-c): no duplica.
  - PL-3 (PRN-02, D+20): no genera.
  - PL-4 (CMP-01, faltan 40 h, ALTA, 1,5 h, sin orden): genera.
  - PL-5 (CMP-02, con OT-b retrasada): no duplica.
  - PL-6 (CNV-01, con **OT-a** pendiente): no duplica.
  - PL-7 (CNV-02, con OT-d en curso): no duplica.
  - PL-8 y PL-9: inactivos.
- **Órdenes abiertas**:
  - OT-a, OT-b y OT-c: tecnico1.
  - OT-d (en curso) y **OT-f** (correctiva, D+1): tecnico2.
  - OT-e: correctiva crítica sin técnico.
- **Técnicos**: tecnico1 (Ana López), tecnico2 (Bruno Martín) y tecnico3 (Carla Ruiz, sin
  órdenes), todos con 40 h. tecnico4 está inactivo.

Para volver a los datos iniciales: `docker compose down -v` y `docker compose up --build`.

## 2. Pruebas automatizadas (en contenedores)

Las pruebas de `ordenes` usan un reloj fijo (**hoy = miércoles 2026-11-11**) y no cargan los
datos de ejemplo: cada una crea los suyos.

```powershell
# Pruebas del módulo ordenes (HU-03-CA1…CA25, concurrencia, programador y servicios públicos)
docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest='es.ua.si12.mantenimiento.ordenes.*Test'

# Regresión de spec-001 y spec-002 (interfaces de ordenes ahora reales)
docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest='es.ua.si12.mantenimiento.activos.*Test,es.ua.si12.mantenimiento.planes.*Test'

# Backend completo (incluye ArquitecturaModularTest: ordenes solo usa planes, activos y usuarios)
docker compose --profile test run --rm backend-test

# Frontend
docker compose --profile test run --rm frontend-test

# Al terminar
docker compose --profile test down
```

## 3. Recorrido manual de los criterios

Con sesión de `planificador` / `demo1234` (contraseña solo de prueba), en «Órdenes y carga»:

| # | Acción | Esperado | CA |
|---|---|---|---|
| V1 | Abrir la página en la semana actual | Tarjetas de carga de tecnico1, tecnico2 (OT-d + **OT-f** cuentan) y tecnico3 (0 %) con barras verdes; tarjeta «Sin asignar» con 1 (OT-e); lista con OT-a…OT-f, OT-e con `Tag` «Sin asignar» y OT-b con «Retrasada» | CA6, casos límite |
| V2 | Pulsar «Generar órdenes» y confirmar | Resumen: **2 creadas** (PL-1 con fecha D+3 y prioridad ALTA; PL-4 con fecha D), 4 ya con orden abierta (PL-2, PL-5, **PL-6/OT-a**, PL-7). La de PL-4 va a **tecnico3** (0 % en la semana de D). La de PL-1 va al de menor ocupación de la semana de D+3: tecnico3 si cae en la misma semana. Si cae en la siguiente y hay empate a 0 h, va al de menos órdenes y, si persiste, por orden alfabético | CA1, CA2, CA3, CA5, CA17 |
| V3 | Pulsar otra vez «Generar órdenes» | 0 creadas; 6 ya con orden abierta. No aparece ninguna orden duplicada | CA3, SC-001 |
| V4 | Abrir el detalle de la orden de PL-1 | Checklist de Prensa (4 puntos vigentes, sin el retirado) y prioridad ALTA | CA1 |
| V5 | En «Planes», cambiar la prioridad de PL-1 a MEDIA y volver | La orden de PL-1 sigue en ALTA | CA14 |
| V6 | Reajustar la orden de PL-4: técnico → tecnico1 | La barra de tecnico3 baja 1,5 h y la de tecnico1 sube 1,5 h | CA7 |
| V7 | Reajustar OT-a a una fecha de la semana siguiente y navegar a esa semana | La carga de tecnico1 baja 1 h en esta semana y sube en la siguiente; en la vista «Semana» aparece en su día | CA8 |
| V8 | Reajustar OT-c: duración → 38 h | Se guarda con aviso de sobrecarga; la barra de tecnico1 pasa a **rojo** (> 100 %) | CA9 |
| V9 | En el modal de reajuste, intentar elegir ayer o dentro de 400 días; poner 0 h, 41 h o 1,555 h | Las fechas aparecen deshabilitadas; la duración se marca en el campo. Por API (§4), → 400 con `campos` | CA10, CA18 |
| V10 | Cancelar la orden de PL-4 con motivo «Parada de línea» | Pasa a «Cancelada», sale de la carga; con «Generar órdenes» se crea otra orden para PL-4 | CA12 |
| V11 | Intentar cancelar sin motivo | El botón no envía; por API → 400 | CA12 |
| V12 | Filtrar por estado «Cancelada» e intentar reajustar | La acción está deshabilitada («la orden ya está cerrada»); por API → 409 | CA11 |
| V13 | Intentar reajustar OT-d (en curso) | Acción deshabilitada; por API → 409 | casos límite |

Con sesión de `admin` y luego de `planificador`:

| # | Acción | Esperado | CA |
|---|---|---|---|
| V14 | (admin) Retirar CNV-01 (tiene OT-a pendiente: aviso «1 orden abierta», ahora real); (planificador) volver a «Órdenes y carga» | OT-a aparece con el `Tag` «Activo de baja», ya no cuenta en la carga de tecnico1 y solo ofrece «Cancelar»; por API, `PATCH` → 409 | CA22, HU-01-CA6 |
| V15 | (planificador) «Generar órdenes» | PL-6 (en suspenso) no genera nada | CA21 |
| V16 | (admin) Reactivar CNV-01; (planificador) recargar | OT-a vuelve a contar en la carga y se puede reajustar; generar de nuevo no duplica PL-6 | CA23 |
| V17 | (planificador) En la ficha de CMP-02 registrar una lectura que deje PL-5 con 0 h restantes | No se crea nada al registrar; al generar, PL-5 sigue con OT-b sin cambiar ni fecha ni prioridad | CA24, CA25 |

Con sesión de `tecnico1`, `fiabilidad` y `admin`:

| # | Acción | Esperado | CA |
|---|---|---|---|
| V18 | Por API, `GET /api/ordenes/carga?semana=…`, `PATCH /api/ordenes/{id}`, `POST /api/ordenes/generacion`, `POST /api/ordenes/{id}/cancelacion` | 403 `ACCESO_DENEGADO` y nada cambia; en el menú no aparece «Órdenes y carga» | CA13 |

Los criterios que dependen de fechas exactas o de situaciones difíciles de montar a mano se
validan con su prueba automatizada (reloj fijo): fronteras de 7 días y 50 h (CA19), vencidos →
hoy (CA20), ocupación con capacidades distintas (CA15), todos sobrecargados (CA16), «sin
ningún técnico activo», empates y concurrencia de dos generaciones.

## 4. Comprobaciones API directas (opcional)

```powershell
# Login como planificador (guarda la cookie JSESSIONID)
curl.exe -c cookies.txt -X POST http://localhost:8080/api/auth/login `
  -H "Content-Type: application/json" -d '{"usuario":"planificador","contrasena":"demo1234"}'

# Generación manual y carga de una semana
curl.exe -b cookies.txt -X POST http://localhost:8080/api/ordenes/generacion
curl.exe -b cookies.txt "http://localhost:8080/api/ordenes/carga?semana=2026-11-12"
curl.exe -b cookies.txt "http://localhost:8080/api/ordenes?semana=2026-11-12&sinTecnico=true"

# Errores del PATCH: técnico inexistente o inactivo (tecnico4) → 400; duración 41 → 400;
# sin cambios → 400; orden inexistente → 404; orden cerrada o de activo de baja → 409
curl.exe -b cookies.txt -X PATCH http://localhost:8080/api/ordenes/{id} -H "Content-Type: application/json" -d '{"tecnicoId":999999}'
curl.exe -b cookies.txt -X PATCH http://localhost:8080/api/ordenes/{id} -H "Content-Type: application/json" -d '{"duracionEstimadaHoras":41}'
curl.exe -b cookies.txt -X PATCH http://localhost:8080/api/ordenes/{id} -H "Content-Type: application/json" -d '{}'
curl.exe -b cookies.txt -X PATCH http://localhost:8080/api/ordenes/999999 -H "Content-Type: application/json" -d '{"duracionEstimadaHoras":2}'

# Cancelación
curl.exe -b cookies.txt -X POST http://localhost:8080/api/ordenes/{id}/cancelacion -H "Content-Type: application/json" -d '{"motivo":"Parada de línea"}'

# Concurrencia: dos generaciones a la vez (en dos terminales, o con Start-Job) → ningún 500 y
# una sola orden abierta por plan (comprobar con la lista o por SQL)
Start-Job { curl.exe -b cookies.txt -X POST http://localhost:8080/api/ordenes/generacion }; curl.exe -b cookies.txt -X POST http://localhost:8080/api/ordenes/generacion
```

Comprobación por SQL de que no hay duplicados:

```powershell
docker compose exec db psql -U si12 -d si12 -c "SELECT plan_id, count(*) FROM orden_trabajo WHERE estado IN ('PENDIENTE','EN_CURSO') AND plan_id IS NOT NULL GROUP BY plan_id HAVING count(*) > 1;"
```

(Debe devolver 0 filas. `si12` es el usuario y la base por defecto de `.env.example`.)

## 5. Criterios de terminación

- Todas las pruebas de `ordenes/*Test`, `activos/*Test`, `planes/*Test` y
  `modulos/ordenes/*.test.jsx` en verde en contenedores, y `ArquitecturaModularTest` sin
  violaciones.
- Recorrido V1–V18 sin errores en la consola del navegador.
- `tasks.md` con todas las tareas en su estado real, incluida la Fase 7 (base común B1–B6).

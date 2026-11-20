# Quickstart de validación: spec-002 (Planes de mantenimiento preventivo)

Guía para validar la historia HU-02. El arranque general y los usuarios de prueba están en
[`specs/000-base-comun/quickstart.md`](../000-base-comun/quickstart.md) y en el `README.md`;
aquí solo está lo propio de esta spec. Los contratos están en
[`contracts/02-planes.md`](../000-base-comun/contracts/02-planes.md) y
[`contracts/01-activos.md`](../000-base-comun/contracts/01-activos.md) §«Lecturas de
contador», y las reglas en [`data-model.md`](../000-base-comun/data-model.md) §«Módulo planes»
y §4.3.

## 1. Arranque

```powershell
docker compose up --build
```

El backend está listo cuando el log muestra `Started MantenimientoApplication`; la aplicación
está en <http://localhost:8080>. Esta validación usa estos datos de ejemplo (§4.2 y §4.3 de
`data-model.md`; **D** = día de carga):

- **PRN-01** (1.960 h, Prensa): PL-1, cada 30 días, última ejecución D−27 → próxima D+3; PL-2,
  cada 2.000 h, referencia 0 → faltan 40 h.
- **PRN-02** (3.400 h): PL-3, cada 90 días, última ejecución D−70.
- **CMP-01** (5.260 h): PL-4, cada 500 h, referencia 4.800 → faltan 40 h.
- **CNV-03**: PL-8 inactivo.
- **PRN-03**: de baja, con PL-9 inactivo.
- Checklists de Prensa (4 puntos vigentes y 1 retirado), Compresor (3) y Cinta (3).

Para volver a los datos iniciales: `docker compose down -v` y `docker compose up --build`.

## 2. Pruebas automatizadas (en contenedores)

```powershell
# Pruebas del módulo planes (HU-02-CA1…CA22 y servicios públicos)
docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest='es.ua.si12.mantenimiento.planes.*Test'

# Regresión de spec-001 (usa las interfaces que ahora son reales)
docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest='es.ua.si12.mantenimiento.activos.*Test'

# Backend completo (incluye ArquitecturaModularTest: planes solo usa activos y usuarios)
docker compose --profile test run --rm backend-test

# Frontend
docker compose --profile test run --rm frontend-test

# Al terminar
docker compose --profile test down
```

## 3. Recorrido manual de los criterios

Con sesión de `planificador` / `demo1234` (contraseña solo de prueba):

| # | Acción | Esperado | CA |
|---|---|---|---|
| V1 | En «Planes», elegir PRN-01 | Dos tarjetas: PL-1 (tiempo, 30 días, Activo, próxima en D+3) y PL-2 (horas, 2.000 h, Activo, faltan 40 h) | CA11 |
| V2 | Crear en CNV-01 un plan por tiempo «Revisión prueba», cada 30 días, inicio mañana, 1,5 h, prioridad media | Queda Activo con próxima intervención mañana | CA1 |
| V3 | Crear en CMP-01 un plan por horas cada 500 h | Referencia 5.260 h; próxima a las 5.760 h; faltan 500 h | CA4 |
| V4 | Intentar crear un plan con intervalo 0, con 1,5, con 4.000 días o con duración 45 h, y otro sin descripción | No se guarda; el formulario marca el campo y el límite | CA2, CA17 |
| V5 | Elegir PRN-03 (de baja) | Se ve PL-9 inactivo; no hay botón «Nuevo plan» y, por API, `POST /api/planes` → 409 | CA3 |
| V6 | Cambiar el intervalo de PL-3 de 90 a 60 días | Próxima intervención = D−70 + 60 = D−10 (vencida) | CA9 |
| V7 | Cambiar el plan de V2 a periodicidad por horas cada 300 h; luego otra vez a tiempo sin fecha | Por horas: referencia = horas de CNV-01 (0) → próxima a 300 h. A tiempo sin fecha: se rechaza por fecha de inicio obligatoria | CA19 |
| V8 | Cambiar la prioridad de PL-2 a BAJA | El plan cambia; la orden abierta OT-c de PL-2 sigue con prioridad ALTA (se ve en spec-003/004 o por SQL) | CA20 |
| V9 | Desactivar PL-6 | Pasa a Inactivo; su orden OT-a se mantiene | CA10 |
| V10 | En «Checklists», tipo Cinta: añadir «Revisar rodillos» (crítico), subirlo al primer puesto y abrir el plan PL-6 | Orden 1 Revisar rodillos (crítico), 2 Revisar tensión…; el detalle del plan muestra ese orden | CA7 |
| V11 | Modificar el texto de un punto de Prensa y retirar otro | Los cambios se ven en el checklist; las órdenes ya existentes de PRN-01 conservan sus puntos (incluido «Revisar manómetro analógico») | CA8 |
| V12 | En la ficha de CMP-01 («Activos» → CMP-01 → «Horas de uso»), registrar 5.300 h | Horas del activo 5.300; en «Planes», PL-4 «faltan 0 h» y el plan de V3 «faltan 460 h» | CA5, CA15 |
| V13 | Registrar 5.100 h, después 5.300 h otra vez y después 10.000.000 h | 5.100 → «el contador no puede disminuir»; 5.300 → se acepta; 10.000.000 → rechazo por máximo | CA6, CA18 |

Con sesión de `admin` y luego de `planificador`:

| # | Acción | Esperado | CA |
|---|---|---|---|
| V14 | (admin) Retirar PRN-02; (planificador) abrir sus planes | PL-3 sigue Activo pero con la etiqueta «Suspendido: activo de baja»; solo se ofrece «Desactivar»; por API, `PUT` y `…/activacion` → 409 | CA13 |
| V15 | (admin) Reactivar PRN-02; (planificador) abrir sus planes | PL-3 vuelve a Activo sin etiqueta y con su próxima intervención (vencida tras V6) | CA14 |
| V16 | (admin) Cambiar el tipo de PRN-01 | Aviso «el activo tiene 2 planes activos…» (conteo real) | HU-01-CA4 |
| V17 | (admin) Crear un activo nuevo sin planes ni lecturas y retirarlo | Con el verificador real de planes, esta spec ya no fuerza la baja. Hoy sigue quedando de baja por el verificador provisional de spec-003 (`ordenes`), como prevé la base común | HU-01-CA7 |

Con sesión de `tecnico1`, `fiabilidad` y `admin`:

| # | Acción | Esperado | CA |
|---|---|---|---|
| V18 | (tecnico1) Ficha de CNV-01 → «Horas de uso»: registrar 10 h | Se acepta; queda en la tabla con su nombre | CA5 |
| V19 | (tecnico1, fiabilidad, admin) Por API, `GET /api/planes?activoId=…`, `POST /api/planes`, `PUT /api/checklists/{tipo}/orden` | 403 `ACCESO_DENEGADO` y nada cambia; en el menú no aparecen «Planes» ni «Checklists» | CA12, CA21 |
| V20 | (fiabilidad, admin) Por API, `POST /api/activos/{id}/lecturas` | 403 y las horas no cambian; en la ficha no aparece la sección «Horas de uso» | CA22 |

CA16 (nueva referencia al cerrar una orden) se valida con su prueba automatizada y, de punta
a punta, cuando spec-005 se fusione (cierre de OT-c con lectura).

## 4. Comprobaciones API directas (opcional)

```powershell
# Login como planificador (guarda la cookie JSESSIONID)
curl.exe -c cookies.txt -X POST http://localhost:8080/api/auth/login `
  -H "Content-Type: application/json" -d '{"usuario":"planificador","contrasena":"demo1234"}'

# Planes de un activo y detalle con checklist
curl.exe -b cookies.txt "http://localhost:8080/api/planes?activoId={id}"
curl.exe -b cookies.txt http://localhost:8080/api/planes/{id}

# Alta por horas y alta con intervalo decimal (→ 400 con campos.intervalo)
curl.exe -b cookies.txt -X POST http://localhost:8080/api/planes -H "Content-Type: application/json" `
  -d '{"activoId":{id},"descripcion":"Prueba","tipoPeriodicidad":"HORAS","intervalo":500,"duracionEstimadaHoras":2,"prioridad":"MEDIA"}'
curl.exe -b cookies.txt -X POST http://localhost:8080/api/planes -H "Content-Type: application/json" `
  -d '{"activoId":{id},"descripcion":"Prueba","tipoPeriodicidad":"TIEMPO","intervalo":1.5,"fechaInicio":"2026-12-01","duracionEstimadaHoras":2,"prioridad":"MEDIA"}'

# Lectura de contador
curl.exe -b cookies.txt -X POST http://localhost:8080/api/activos/{id}/lecturas `
  -H "Content-Type: application/json" -d '{"valorHoras":5300}'
```

## 5. Criterios de terminación

- Todas las pruebas de `planes/*Test`, `activos/*Test`, `modulos/planes/*.test.jsx` y
  `LecturasActivo.test.jsx` en verde en contenedores, y `ArquitecturaModularTest` sin
  violaciones.
- Recorrido V1–V20 sin errores en la consola del navegador (V17 con el resultado provisional
  descrito mientras spec-003 y spec-006 no implementen sus verificadores).
- `tasks.md` con todas las tareas en su estado real.

**Resultado (T057)**: V1–V20 por API, 20/20 (`memoria/04-converge-spec-002.md` §3.1, con
SC-002). En el navegador, N1–N12 el 2026-11-19: 11/12 OK; N10 (desbordamiento horizontal en
móvil, del `Layout` común) pasa a OK tras la PR #13. SC-001: altas de 0,8 s y 0,7 s
(automatizado). Sin errores en la consola. Detalle en `memoria/04-converge-spec-002.md` §3.2.

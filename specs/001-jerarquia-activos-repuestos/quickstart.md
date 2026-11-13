# Quickstart de validación: spec-001 (Jerarquía de activos y catálogo de repuestos)

Guía de validación de la historia HU-01. El arranque general y los usuarios de prueba están en
[`specs/000-base-comun/quickstart.md`](../000-base-comun/quickstart.md) y en el `README.md`;
aquí solo lo que toca a esta spec. Contratos en
[`contracts/01-activos.md`](../000-base-comun/contracts/01-activos.md) y reglas en
[`data-model.md`](../000-base-comun/data-model.md) §«Módulo activos».

## 1. Arranque

```powershell
docker compose up --build
```

Backend listo cuando el log muestra `Started MantenimientoApplication`; la aplicación está en
<http://localhost:8080>. Los datos de ejemplo (§4.2 de `data-model.md`) incluyen 2 plantas,
4 líneas (Embalaje sin activos), 3 tipos, 8 repuestos y 8 activos, entre ellos **PRN-01**
(con historial y repuestos), **CMP-02** (EN_AVERIA) y **PRN-03** (DE_BAJA, con historial),
que son los que usa esta validación. Para volver a los datos iniciales:
`docker compose down -v` y `docker compose up --build`.

## 2. Pruebas automatizadas (en contenedores)

```powershell
# Pruebas del módulo activos (HU-01-CA1…CA18 y servicios públicos)
docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest='es.ua.si12.mantenimiento.activos.*Test'

# Backend completo (incluye ArquitecturaModularTest: activos no usa módulos de su derecha)
docker compose --profile test run --rm backend-test

# Frontend
docker compose --profile test run --rm frontend-test

# Al terminar
docker compose --profile test down
```

## 3. Recorrido manual de los criterios

Con sesión de `admin` / `demo1234` (contraseña solo de prueba):

| # | Acción | Esperado | CA |
|---|---|---|---|
| V1 | En «Activos», crear la planta «Planta Prueba», la línea «Línea 1» y el activo `tst-01 ` (nombre, tipo Compresor, ubicación) | Aparece en el árbol bajo su planta y línea, con código `TST-01`, tipo y ubicación | CA1 |
| V2 | Crear otro activo con código `prn-01` | Rechazo «el código ya existe» en el campo código | CA2 |
| V3 | Crear un activo dejando vacíos nombre y ubicación | No se guarda; el formulario marca los dos campos | CA3 |
| V4 | Editar TST-01: cambiar ubicación y moverlo a otra línea; después cambiar el tipo de PRN-01 | Cambios visibles en árbol y ficha; al cambiar el tipo de PRN-01 aparece el aviso de planes activos (cuando spec-002 implemente su conteo; hoy 0 → sin aviso) | CA4 |
| V5 | Intentar borrar la línea Estampación y la Planta Alicante | Rechazo «tiene activos» / «tiene líneas» | CA5 |
| V6 | Retirar PRN-02 | Queda «De baja» (verificadores provisionales = siempre baja) y desaparece del árbol con el interruptor apagado | CA6 |
| V7 | Retirar TST-01 (recién creado) | Con los verificadores reales de 002/003/006 se borra; hoy queda de baja (previsto en la base común) | CA7 |
| V8 | Con «Mostrar dados de baja», abrir PRN-03 e intentar editarlo o vincularle un repuesto | Solo se ofrece «Reactivar»; por API, 409 «el activo está dado de baja» | CA15 |
| V9 | Reactivar PRN-03 | Pasa a «Operativo», sin fecha de baja y con su historial | CA16 |
| V10 | En «Tipos de activo», crear «Bomba» y luego `bomba ` | El primero se crea; el segundo, rechazo «ya existe» | CA8 |
| V11 | Borrar el tipo «Compresor» | Rechazo «lo usan 3 activo(s)» (CMP-01, CMP-02 y TST-01 de V1) | CA9 |
| V12 | En la ficha de CNV-01, vincular FLT-AIR dos veces y desvincular GRS-EP2 | FLT-AIR aparece una sola vez; GRS-EP2 deja de aparecer | CA10, CA12 |
| V13 | En «Repuestos», crear `rd-6204` | Rechazo «el código ya existe» | CA11 |
| V14 | Borrar el repuesto RD-6204 | Hoy, rechazo «tiene consumos» (verificador provisional de spec-005); con el real, solo si tiene consumos | CA17 |
| V15 | Crear el repuesto TST-R, vincularlo a CNV-02 (TST-01 ya está de baja tras V7) y borrarlo | Con el verificador real de spec-005: se borra y avisa «Se ha quitado el repuesto de 1 activo(s).»; hoy, rechazo «tiene consumos» (verificador provisional) | CA18 |

Con sesión de `planificador` / `demo1234`:

| # | Acción | Esperado | CA |
|---|---|---|---|
| V16 | Abrir «Activos» y la ficha de PRN-01 | Se ve el árbol y la ficha, sin botones de edición; no aparecen «Tipos de activo» ni «Repuestos» en el menú | CA14 |
| V17 | Por API, `POST /api/activos` y `DELETE /api/tipos-activo/{id}` | 403 `ACCESO_DENEGADO` y nada cambia | CA13 |

## 4. Comprobaciones API directas (opcional)

```powershell
# Login como administrador (guarda la cookie JSESSIONID)
curl.exe -c cookies.txt -X POST http://localhost:8080/api/auth/login `
  -H "Content-Type: application/json" -d '{"usuario":"admin","contrasena":"demo1234"}'

# Árbol y búsqueda (incluye los de baja si se pide)
curl.exe -b cookies.txt http://localhost:8080/api/activos/arbol
curl.exe -b cookies.txt "http://localhost:8080/api/activos?texto=prn&incluirBaja=true"

# Alta con código duplicado → 409; sin campos → 400 con «campos»
curl.exe -b cookies.txt -X POST http://localhost:8080/api/activos `
  -H "Content-Type: application/json" `
  -d '{"codigo":" prn-01","nombre":"X","tipoId":1,"lineaId":1,"ubicacion":"Y"}'
curl.exe -b cookies.txt -X POST http://localhost:8080/api/activos `
  -H "Content-Type: application/json" -d '{"codigo":"TST-02"}'

# Retirar, reactivar y borrar un repuesto
curl.exe -b cookies.txt -X DELETE http://localhost:8080/api/activos/{id}
curl.exe -b cookies.txt -X POST http://localhost:8080/api/activos/{id}/reactivacion
curl.exe -b cookies.txt -X DELETE http://localhost:8080/api/repuestos/{id}
```

## 5. Criterios de terminación

- Todas las pruebas de `activos/*Test` y de `modulos/activos/*.test.jsx` en verde en
  contenedores, y `ArquitecturaModularTest` sin violaciones.
- Recorrido V1–V17 sin errores en la consola del navegador (V7, V14 y V15 con el resultado
  provisional descrito mientras 002/003/005/006 no implementen sus verificadores).
- `tasks.md` con todas las tareas en estado real.

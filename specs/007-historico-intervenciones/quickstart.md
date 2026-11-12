# Quickstart de validación: spec-007 (Histórico de intervenciones de un activo)

Guía para validar la historia HU-07. El arranque general y los usuarios de prueba están en
[`specs/000-base-comun/quickstart.md`](../000-base-comun/quickstart.md) y en el `README.md`;
aquí solo está lo propio de esta spec.
- Contrato: [`contracts/07-historico.md`](../000-base-comun/contracts/07-historico.md).
- Reglas: [`data-model.md`](../000-base-comun/data-model.md) §OrdenTrabajo, §RegistroEjecucion,
  §Averia y §4.4.
- Diferencias provisionales B1–B5 (pendientes de acuerdo con Francisco):
  [`plan.md`](plan.md) §«Cambios de base común pendientes de acuerdo con Francisco».

## 1. Arranque

```powershell
docker compose up --build
```

La aplicación queda en <http://localhost:8080>. Datos de ejemplo que usa esta validación
(**D** = día de carga):

- **PRN-01**: 6 intervenciones cerradas. Por la fecha de la intervención, de la más reciente a
  la más antigua:
  1. correctiva AV-3 (crítica), fin D−20 13:00, Ana López, 300 min, 5 l de ACE-HLP46;
  2. preventiva PL-1, fin D−27 09:45, Ana López, 95 min, un punto «No aplica», 1 FLT-ACE;
  3. preventiva PL-1 **cancelada** el D−30 10:00, «Duplicada por error», asignada a Ana López;
  4. correctiva AV-2 (alta), fin D−40 12:00, Bruno Martín, 180 min, 2 RD-6204;
  5. preventiva PL-1, fin D−57 11:00, **David Pérez** (tecnico4, hoy inactivo), 110 min, 2 l de
     ACE-HLP46 y 1 FLT-ACE;
  6. correctiva AV-1 (media), fin D−60 12:00, Ana López, 80 min, 1 JNT-PRN.
  Tiene además la preventiva **pendiente** OT-c, que no debe salir.
- **PRN-03** (de baja desde D−90): correctiva AV-7 (D−200) y preventiva de PL-9 (D−120).
- **CMP-02**: avería abierta AV-5 (crítica) con su correctiva pendiente OT-e; sin
  intervenciones cerradas.
- **CNV-02**: solo la orden en curso OT-d, sin intervenciones cerradas.
- **CMP-01**: preventiva D−100. **CNV-01**: correctiva AV-4 (D−150).

Resumen esperado de PRN-01 sin filtros:
- 2 preventivas y 3 correctivas;
- averías BAJA 0, MEDIA 1, ALTA 1 y CRITICA 1;
- top 3: ACE-HLP46 7, FLT-ACE 2 y RD-6204 2 (empate a 2, desempatado por código).

Para volver a los datos iniciales: `docker compose down -v` y `docker compose up --build`.

## 2. Pruebas automatizadas (en contenedores)

```powershell
# Pruebas del histórico (HU-07-CA1…CA21)
docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest='es.ua.si12.mantenimiento.indicadores.historico.*Test'

# Regresión de ordenes (cerradasDeActivo ahora ordena por la fecha de la intervención)
docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest='es.ua.si12.mantenimiento.ordenes.*Test'

# Backend completo (incluye ArquitecturaModularTest: historico no usa repositorios ajenos)
docker compose --profile test run --rm backend-test

# Frontend
docker compose --profile test run --rm frontend-test

# Al terminar
docker compose --profile test down
```

## 3. Recorrido manual de los criterios

Con sesión de `planificador` / `demo1234` (contraseña solo de prueba), en «Histórico»:

| # | Acción | Esperado | CA |
|---|---|---|---|
| V1 | Escribir «PRN» en el buscador | Aparecen PRN-01, PRN-02 y **PRN-03 con «De baja»** | CA17, SC-001 |
| V2 | Elegir PRN-01 | Cabecera con tipo, Planta Alicante › Estampación, ubicación y «Operativo»; sin averías abiertas; 6 intervenciones en el orden de §1 (la cancelada en 3.ª posición, con su motivo y sin tiempo); OT-c no aparece | CA1, CA2, CA3 |
| V3 | Ver el resumen | 2 preventivas, 3 correctivas; MEDIA 1, ALTA 1, CRÍTICA 1; ACE-HLP46 7 l, FLT-ACE 2 ud, RD-6204 2 ud | CA11, CA14 |
| V4 | Cambiar entre «Línea de tiempo» y «Tabla» | Mismas 6 intervenciones y mismo orden | CA1 |
| V5 | Abrir la preventiva del D−27 | Checklist con 4 puntos (3 «Hecho» y 1 «No aplica» con su observación), 1 FLT-ACE, observaciones «Presión de trabajo correcta.», inicio 08:00 y fin 09:45 | CA6 |
| V6 | Abrir la preventiva del D−57 | Técnico «David Pérez» aunque esté inactivo; 5 puntos «Hecho» | CA6, casos límite |
| V7 | Abrir la correctiva AV-3 | Avería de origen: crítica, descripción, detección D−20 07:00, resolución D−20 13:00 | CA7 |
| V8 | Abrir la cancelada | Cabecera, fecha y motivo de la cancelación; sin checklist ni consumos | CA21 |
| V9 | Filtrar «Correctivas» | Solo AV-3, AV-2 y AV-1; resumen 0 preventivas y 3 correctivas | CA8, CA11 |
| V10 | Filtrar «Preventivas» | 3 (2 completadas + la cancelada); resumen con averías todas 0 | CA8, CA14 |
| V11 | Rango «desde» = D−40 y «hasta» = D−27 | AV-2, la cancelada (D−30) y la preventiva del D−27 (ambos días incluidos) | CA9 |
| V12 | Solo «desde» = D−30 (sin fin) | AV-3, la preventiva del D−27 y la cancelada | CA15 |
| V13 | Rango solo de un día: D−20 a D−20 | Solo AV-3 | CA15 |
| V14 | Rango en fechas futuras | «No hay intervenciones en ese periodo» y resumen a 0 | casos límite |
| V15 | Elegir CNV-02 | «No hay intervenciones» (su única orden está en curso) | CA3, CA4 |
| V16 | Elegir CMP-02 | Avería abierta AV-5 (crítica) con su orden pendiente; ninguna intervención | CA20, FR-002 |
| V17 | Elegir PRN-03 | Cabecera «De baja» con la fecha de baja (D−90); AV-7 y la preventiva de PL-9; detalle y resumen como en un activo operativo | CA5 |
| V18 | En «Activos», abrir la ficha de PRN-01 y pulsar «Ver histórico» | Se abre el histórico de PRN-01 | CA19 |

Con sesión de `fiabilidad`:

| # | Acción | Esperado | CA |
|---|---|---|---|
| V19 | Abrir «Histórico» y PRN-01 | Igual que V2, en solo lectura; la ficha del activo muestra «Ver histórico» | CA12, CA19 |

Con sesión de `tecnico1` y de `admin`:

| # | Acción | Esperado | CA |
|---|---|---|---|
| V20 | Menú y ficha de PRN-01 | Sin opción «Histórico» ni enlace «Ver histórico» | CA19 |
| V21 | Por API, los 3 endpoints del histórico | 403 `ACCESO_DENEGADO`; sin sesión, 401 | CA13 |

Los criterios con valores frontera o datos difíciles de montar a mano se validan con su prueba
automatizada:
- empate en el top 3 con cantidades idénticas (CA14);
- correctiva cancelada con avería abierta (CA20);
- tamaño de página 0 o 101 (CA16);
- más de una página.

## 4. Comprobaciones API directas (opcional)

```powershell
# Login como planificador (guarda la cookie JSESSIONID)
curl.exe -c cookies.txt -X POST http://localhost:8080/api/auth/login `
  -H "Content-Type: application/json" -d '{"usuario":"planificador","contrasena":"demo1234"}'

# Buscar el activo (incluidos los de baja) y pedir su histórico, el resumen y un detalle
curl.exe -b cookies.txt "http://localhost:8080/api/activos?texto=PRN&incluirBaja=true"
curl.exe -b cookies.txt "http://localhost:8080/api/historico/activos/{id}?tipo=CORRECTIVA&pagina=0&tamano=20"
curl.exe -b cookies.txt "http://localhost:8080/api/historico/activos/{id}/resumen?desde=2026-01-01"
curl.exe -b cookies.txt "http://localhost:8080/api/historico/intervenciones/{ordenId}"

# Errores: rango invertido, tipo desconocido, fecha mal escrita, tamaño 101 → 400 con campos;
# activo u orden inexistentes → 404; detalle de una orden pendiente (OT-c) → 409
curl.exe -b cookies.txt "http://localhost:8080/api/historico/activos/{id}?desde=2026-12-01&hasta=2026-01-01"
curl.exe -b cookies.txt "http://localhost:8080/api/historico/activos/{id}?tipo=OTRA"
curl.exe -b cookies.txt "http://localhost:8080/api/historico/activos/{id}?desde=01/02/2026"
curl.exe -b cookies.txt "http://localhost:8080/api/historico/activos/{id}?tamano=101"
curl.exe -b cookies.txt "http://localhost:8080/api/historico/activos/999999"
curl.exe -b cookies.txt "http://localhost:8080/api/historico/intervenciones/{idOTc}"
```

El recorrido completo por API está automatizado en `memoria/recorridos/recorrido_spec007.py`
(converge).

## 5. Criterios de terminación

- Todas las pruebas de `indicadores/historico/*Test`, `ordenes/*Test` y
  `modulos/historico/*.test.jsx` en verde en contenedores, y `ArquitecturaModularTest` sin
  violaciones.
- Recorrido V1–V21 sin errores en la consola del navegador.
- SC-003: una página del histórico de un activo con 500 intervenciones en < 2 s (medido en el
  converge).
- `tasks.md` con todas las tareas en su estado real, incluida la Fase final (base común B1–B5).

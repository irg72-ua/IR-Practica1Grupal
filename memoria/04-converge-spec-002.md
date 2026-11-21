# Converge de spec-002 (`/speckit-converge`)

**Fecha**: 2026-11-05 · **Ámbito**: `specs/002-planes-preventivos/` (`spec.md`, `plan.md`,
`tasks.md`, `quickstart.md`) frente al código de la rama `spec-002` (sin commit) ·
**Responsable**: Izan Ruzafa (con Claude Code) · **Revisor**: Francisco Torres.

## Comando utilizado

```text
/speckit-converge spec-002: recorrer el quickstart por API, pruebas reproducibles del antes
(HEAD) y el después, memoria en memoria/04-converge-spec-002.md. Sin commits.
```

## 1. Procedimiento

1. **Antes**:
   - se creó un `git worktree` temporal de `HEAD` (`3b85658`, `main` con spec-001 y sin
     spec-002) y se copiaron en él las 30 pruebas nuevas de `BT/planes/`;
   - se ejecutaron con `docker compose -p antes --profile test run --rm backend-test`;
   - se levantó la aplicación de `HEAD` como proyecto Docker aparte (`-p antes`,
     `FRONTEND_PUERTO=8081`) y se lanzó el mismo recorrido por API;
   - por último se eliminó todo (`docker compose -p antes down -v` y `git worktree remove`).
2. **Después**: `docker compose down -v` y `docker compose up --build -d` en la rama `spec-002`
   (datos de ejemplo recién cargados) y recorrido V1–V20 del quickstart **por API** con
   [`memoria/recorridos/recorrido_spec002.py`](recorridos/recorrido_spec002.py). Es Python
   con la biblioteca estándar: inicia sesión con `planificador`, `admin`, `tecnico1` y
   `fiabilidad` y comprueba el código HTTP y el cuerpo de cada paso.
3. Comprobaciones por SQL (`docker compose exec db psql`) de lo que no expone la API de esta
   spec: V8 (prioridad de la orden OT-c) y V11 (copia del checklist en las órdenes de PRN-01).
4. Tiempos de servidor para SC-001 (20 altas de plan y 5 listados).
5. Baterías completas de pruebas en contenedores (`backend-test` y `frontend-test`, con
   `vite build` y `oxlint`).
6. Evaluación de convergencia (código frente a FR, CA, decisiones del plan y tareas) y tareas
   añadidas al final de `tasks.md` (Fase 9).
7. Al terminar se recargaron los datos de ejemplo (`down -v` + `up -d`) para que la revisión en
   navegador empiece desde un estado limpio.

## 2. Pruebas reproducibles: antes / después

| Comprobación | Cómo reproducirla | Antes (`HEAD` 3b85658) | Después (`spec-002`) |
|---|---|---|---|
| Pruebas nuevas de spec-002 (`BT/planes/*Test`, 30) | `docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest='es.ua.si12.mantenimiento.planes.*Test'` | **0 / 30**: 24 fallos y 6 errores. Los endpoints dan 404 y los servicios lanzan `UnsupportedOperationException`. Para compilar se quitó una línea (`esSuspendido`, método nuevo) | **30 / 30** |
| Backend completo | `docker compose --profile test run --rm backend-test` | 53 / 53 (sin las nuevas) | **83 / 83** (+30), con `ArquitecturaModularTest` en verde |
| Frontend | `docker compose --profile test run --rm frontend-test` | 20 / 20 | **33 / 33** (+13); `vite build` correcto; `oxlint` sin avisos en spec-002 |
| Recorrido V1–V20 por API | `python memoria/recorridos/recorrido_spec002.py http://localhost:8080` (8081 para el «antes») | **0 / 20**. `/api/planes`, `/api/checklists` y `/api/activos/{id}/lecturas` → 404. En V16 el cambio de tipo no avisa porque el contador provisional da 0 | **20 / 20** (§3) |
| Interfaces de spec-001 | `ServiciosPublicosPlanesTest.interfacesDeSpec001` | Falla: `contar` = 0 y verificador = `true` siempre | Pasa: cuenta 2 planes ACTIVO; el verificador da `false` sin planes |
| Pantallas `/planes` y `/checklists` | Navegador con `planificador` | «Pendiente de implementar en spec-002» (`PaginaPendiente`) | Páginas nuevas (§3.2, las comprueba el usuario) |
| SC-001 (lado servidor) | 20 × `POST /api/planes` y 5 × `GET /api/planes?activoId=` (21 planes) | — | alta: media **19 ms**, máx. 28 ms; listado: 14–18 ms |

## 3. Recorrido del quickstart (T057)

### 3.1 Resultado por API (hecho)

D = 2026-11-05.

| # | Comprobación por API | Resultado | CA |
|---|---|---|---|
| V1 | Planes de PRN-01 | PL-1 próxima 2026-11-08 (D+3); PL-2 faltan 40 h | CA11 |
| V2 | Alta por tiempo en CNV-01 (30 días, inicio mañana, 1,5 h) | 201 ACTIVO, próxima 2026-11-06; sin avisos (Cinta tiene checklist) | CA1 |
| V3 | Alta por horas en CMP-01 (500 h) | 201, referencia 5.260 → próxima 5.760, faltan 500 | CA4 |
| V4 | Intervalo 0, 1,5 y 4.000 días; duración 45 h; sin descripción | 400 × 5: «Debe ser mayor que 0», «Debe ser un número entero», «El máximo es 3.650 días», «El máximo es 40 horas», «Es obligatoria» | CA2, CA17 |
| V5 | PRN-03 (de baja) | PL-9 INACTIVO; `POST` → 409 «El activo PRN-03 está dado de baja.» | CA3 |
| V6 | PL-3 de 90 a 60 días | 200, próxima 2026-10-26 (D−10, vencida) | CA9 |
| V7 | Plan de V2 a horas cada 300 h; después a tiempo sin fecha | Referencia 0 → 300; 400 «Es obligatoria en los planes por tiempo» | CA19 |
| V8 | Prioridad de PL-2 a BAJA | 200 BAJA. Por SQL, la orden abierta OT-c sigue en **ALTA** | CA20 |
| V9 | Desactivar PL-6 | 200 INACTIVO («Engrase semanal de la cinta») | CA10 |
| V10 | Cinta: añadir «Revisar rodillos» (crítico) y subirlo al primer puesto | 201 y 200; el detalle de PL-6 muestra: Revisar rodillos › Revisar tensión de la correa › Engrasar rodamientos › Comprobar paradas de emergencia | CA7 |
| V11 | Prensa: editar el punto 1 y retirar «Limpiar zona de trabajo» | 200 y 204; quedan 3 vigentes. Por SQL, las 4 órdenes preventivas de PRN-01 conservan sus puntos originales (incluidos «Limpiar zona de trabajo» y «Revisar manómetro analógico») y el texto anterior del punto 1 | CA8 |
| V12 | Lectura 5.300 h en CMP-01 | 201; PL-4 faltan 0 h y el plan de V3 faltan 460 h | CA5, CA15 |
| V13 | Lecturas 5.100, 5.300 (igual) y 10.000.000 | 400 «El contador no puede disminuir.»; 201; 400 «El máximo es 9.999.999 horas» | CA6, CA18 |
| V14 | (admin) Retirar PRN-02; (planificador) sus planes | `DADO_DE_BAJA`; PL-3 ACTIVO con `suspendido=true`; `PUT` → 409; activación → 409 | CA13 |
| V15 | (admin) Reactivar PRN-02 | 200; PL-3 con `suspendido=false` y próxima 2026-10-26 (vencida) | CA14 |
| V16 | (admin) Cambiar el tipo de PRN-01 | 200 con aviso «El activo tiene 2 plan(es) preventivo(s) activo(s)…» (después se restauró el tipo) | HU-01-CA4 |
| V17 | (admin) Alta de TST-02 sin datos y retirada | 201; `DADO_DE_BAJA`. Los verificadores de `ordenes` y `averias` siguen siendo provisionales, como prevé el quickstart | HU-01-CA7 |
| V18 | (tecnico1) Lectura de 10 h en CNV-01 | 201; última lectura 10 h, `usuario: {id: 5}` (U1 pendiente) | CA5 |
| V19 | (tecnico1, fiabilidad, admin) `GET` y `POST /api/planes` y `PUT …/orden` | 403 × 9 | CA12, CA21 |
| V20 | (fiabilidad, admin) `POST …/lecturas` | 403 y 403; CNV-01 sigue en 10 h | CA22 |

**API: 20 / 20 OK.** SC-002: las próximas intervenciones coinciden con la §4.3 de
`data-model.md` en PL-1 (D+3), PL-2 (40 h), PL-4 (40 h, comprobado por diferencia en V12),
PL-5 (30 h) y PL-3 (última ejecución D−70, comprobado por V6). CA16 está cubierto por
`LecturasContadorTest` y `ServiciosPublicosPlanesTest`; de punta a punta se verá al fusionar
spec-005.

### 3.2 Comprobaciones en navegador — estado: **hecho (2026-11-19)**

Recorrido N1–N12 hecho con Playwright (Chromium sin interfaz, 1440×900; N10 a 390×844) contra
`main` `35f228e`, levantado aparte (`docker compose -p recorrido002`, :8083) con los datos de
ejemplo recién cargados. Orden de ejecución: N1, N3, N2, N4, N5, N6, N8, N7, N9, N10, N11 (algunos
pasos cambian datos). El script, las capturas y los vídeos por paso se guardaron fuera del
repositorio (`demo/recorrido_spec002/` de la carpeta de la asignatura, con
`resultados_T057.md`).

| # | Usuario | Qué comprobar | Esperado | Resultado |
|---|---|---|---|---|
| N1 (V1) | planificador | «Planes» → elegir PRN-01 | Cabecera con estado, tipo, horas (1.960 h), «Planes activos 2»; dos tarjetas con icono de calendario o de contador, etiqueta verde «Activo», «En 3 días» y «Faltan 40 h» con barra naranja | OK. 1.960 h, «Planes activos 2», «En 3 días» y «Faltan 40 h» con barra naranja (98 %). Detalle visual: el título largo de la 2.ª tarjeta se corta («…cada 2») |
| N2 (V2, V4) | planificador | «Nuevo plan» en CNV-01: probar intervalo 0 y duración 45, y después guardar uno válido | El formulario no deja pasar los valores fuera de rango (o marca el campo); el válido aparece como tarjeta | OK. Intervalo 0 → el campo lo corrige a 1 al salir; duración 45 → 40,00. El válido (15 días, 1,5 h) aparece con «Plan creado.» |
| N3 (V3) | planificador | «Nuevo plan» en CMP-01, «Por horas de uso» | Desaparece la fecha de inicio y aparece «Se tomarán 5260 h del activo como referencia.» | OK |
| N4 (V5) | planificador | Elegir PRN-03 (de baja) | Aviso amarillo «El activo está dado de baja», sin «Nuevo plan»; PL-9 gris «Inactivo» sin «Activar» | OK |
| N5 (V6, V9) | planificador | Editar PL-3 (PRN-02) a 60 días; desactivar PL-6 (CNV-01) | PL-3 en rojo «Vencido hace 10 días» y «Vencidos 1» en la cabecera; PL-6 gris tras confirmar | OK |
| N6 (V10, V11) | planificador | «Checklists» → Cinta transportadora: añadir un punto crítico, subirlo, editarlo y retirarlo | Números de posición, etiqueta roja «Crítico», flechas, confirmación al retirar y contadores «Puntos» y «Críticos» actualizados | OK (3/2 → 4/3 → 3/2). Detalle de accesibilidad: los formularios de añadir y editar comparten `id="texto"`, así que la etiqueta «Comprobación» del modal apunta al campo de la otra tarjeta |
| N7 (V12, V18) | tecnico1 | «Activos» → ficha de CMP-01 → «Horas de uso»: registrar 5.300 y después 5.100 | Primero «Lectura registrada: 5300 h.» y la fila en la tabla; después el error «El contador no puede disminuir.» | OK |
| N8 (V14, V15) | admin y planificador | (admin) retirar PRN-02; (planificador) «Planes» → PRN-02; (admin) reactivarlo y volver | Etiqueta naranja «Suspendido: activo de baja» y solo «Checklist» y «Desactivar»; tras reactivar, vuelve a «Activo» | OK |
| N9 (V19, V20) | fiabilidad y admin | Menú y ficha de un activo | No aparecen «Planes» ni «Checklists» ni la sección «Horas de uso» | OK |
| N10 | planificador | Ventana estrecha (o F12 → modo móvil) en «Planes» y «Checklists» | Las tarjetas pasan a una columna y no hay desplazamiento horizontal | **Fallo el 2026-11-19; OK tras la PR #13.** A 390 px las tarjetas quedaban en una columna, pero había desplazamiento horizontal (`scrollWidth` 532 en «Planes» y 512 en «Checklists»): el `Sider` del `Layout` común no se plegaba. Lo arregló la PR #13 (`breakpoint="md"`, `collapsedWidth={0}`; fusionada en `main` `ac605cd`); comprobado con Playwright: a 390 px `scrollWidth` = `clientWidth` en Planes, Checklists, Activos y Órdenes |
| N11 (SC-001) | planificador | Cronometrar el alta de un plan por tiempo y otro por horas | < 2 min cada uno | OK (automatizado): 0,8 s por tiempo y 0,7 s por horas con el script. No es un cronometraje humano: SC-001 queda razonablemente cubierto, pero no medido a mano |
| N12 | todos | Consola del navegador (F12) durante N1–N11 | Sin errores en rojo | OK. Solo los 401 esperados (comprobación de sesión antes de entrar) y el 400 esperado de N7 (lectura 5100) |

**Navegador: 11 / 12 OK en el recorrido del 2026-11-19**; el único fallo (N10) era del `Layout`
común, no de spec-002, y pasa a **OK tras la PR #13**. SC-002 no está en la tabla N: queda
cubierto por el recorrido por API de §3.1. Los dos detalles anotados (título cortado en N1 y
`id="texto"` repetido en N6) son menores y no generan tarea. Con esto se cierra **T057**.

## 4. Evaluación de convergencia

Evaluación hecha el 2026-11-05; la columna «Trabajo pendiente» y el último párrafo están
actualizados a 2026-11-20.

Se comprobaron:
- 9 FR, 3 SC y 22 CA;
- las 13 decisiones técnicas del plan;
- los 8 principios de la constitución;
- las 59 tareas.

| Id | Tipo | Gravedad | Origen | Evidencia | Trabajo pendiente |
|---|---|---|---|---|---|
| F1 | partial | MEDIA | contracts/01 §Lecturas, plan §4 | `GET /api/activos/{id}/lecturas` devuelve `usuario: {id}` y la ficha muestra «Usuario n.º id», porque `UsuariosService` no tiene una lectura por id (analyze U1, cambio de base común que entonces estaba pendiente de Francisco) | T060: **hecha el 2026-11-19** (U1 aceptado por Francisco; merge `369d782`) |
| F2 | partial | BAJA | plan §5 | El plan dice que `horasUltimaEjecucion` se conserva al modificar un plan, pero `GestionPlanesService.modificar` la descarta al cambiar la periodicidad (necesario para HU-02-CA19; desviación anotada en `tasks.md`) | T061: **hecha el 2026-11-19** (plan §5 corregido; merge `369d782`) |

No hay hallazgos `missing`, `contradicts`, `unrequested` ni de constitución:
- `planes` solo usa `ActivosService`, `CatalogoService` y `UsuariosService`, y
  `ArquitecturaModularTest` está en verde;
- todos los endpoints llevan `@PreAuthorize`;
- cada CA tiene su prueba con el id en el nombre.

Las demás desviaciones anotadas en `tasks.md` no generan tarea: `ReglasPlan` estática,
`ActivoResumen` repetido, `registrar` que sigue siendo `void` y el orden del listado. T057
(navegador) y T059 (PR) no eran tareas nuevas: T059 se cerró con la PR #1 (`d292cbe`, 2026-11-05)
y T057 con el recorrido de §3.2 (anotado el 2026-11-20).

## 5. Tareas añadidas (Fase 9 de `tasks.md`)

| Tarea | Origen | Responsable | Revisor | Estado |
|---|---|---|---|---|
| T060 Nombre del usuario en las lecturas | F1 · contrato 01 / U1 | Izan Ruzafa (tras acordarlo con Francisco) | Francisco Torres | Hecha el 2026-11-19 (`369d782`) |
| T061 Alinear plan §5 con el descarte de `horasUltimaEjecucion` | F2 · plan | Izan Ruzafa | Francisco Torres | Hecha el 2026-11-19 (`369d782`) |

## 6. Estado de las tareas

**61 / 61 hechas (2026-11-20).** Cómo se cerraron las que estaban abiertas el 2026-11-05:
- T059 (PR a `main`): PR #1, fusionada el 2026-11-05 (`d292cbe`);
- T060 y T061 (convergencia): el 2026-11-19, fusionadas directamente en `main` (`369d782`),
  tras aceptar Francisco U1;
- T057 (navegador N1–N12): recorrido del 2026-11-19, 11/12, con N10 OK tras la PR #13 (§3.2).

Pruebas en el momento del converge (2026-11-05): backend 83 / 83 y frontend 33 / 33. Hoy, con
las 8 specs en `main` (2026-11-20): backend 232 / 232 y frontend 124 / 124. El único fichero
común del frontend que cambió spec-002 es `PaginaDeOpcion.jsx` (dos líneas), anotado para
Francisco en `memoria/cambios-base-comun-izan.md`; el `Layout` y el tema global los cambió
después la PR #13, que no es de spec-002.

## Siguiente paso

Ninguno: spec-002 está cerrada. Lo que había aquí (comprobaciones N1–N12, acordar U1 e
implementar T060 y T061, y la PR de `spec-002`) está hecho; ver §6.


## 2.ª iteración de converge (2026-11-21)

**Responsable de la historia**: Izan Ruzafa · **Ejecutado por**: Francisco Torres (con Claude
Code, `.claude/skills/speckit-converge`, Spec Kit 1.0.7), como revisión final de la entrega
cuando Izan ya había cerrado su parte · **Código**: `main` (`e06e058`).

### Comando utilizado

```text
/speckit-converge spec-002 (planes preventivos), segunda iteración tras implementar las tareas de
convergencia (T060–T061): contrastar de nuevo el código con spec.md, plan.md y tasks.md, sin dar
por buenas las tareas marcadas, y comprobar que cada corrección tiene su prueba.
```

### Correcciones de la primera iteración: comprobación actual

| Hallazgo | Tarea | Antes (primera iteración) | Después (comprobado hoy) |
|---|---|---|---|
| F1 (partial): lecturas con `usuario: {id}` sin nombre | T060 | El nombre no llegaba a la ficha | `UsuariosService.obtener` y `LecturasActivo.test.jsx` (4 pruebas) en verde; `usuario.nombre` en `LecturasContadorTest` |
| F2 (partial): `horasUltimaEjecucion` se conservaba al cambiar la periodicidad | T061 | HORAS → TIEMPO → HORAS seguía contando desde la ejecución antigua | `GestionPlanesService` la pone a `null` al cambiar de periodicidad; `PlanesTiempoHorasTest.hu02_ca19_cambiarPeriodicidad` en verde |

Las pruebas «antes/después» de cada corrección están en el §2 de este informe; hoy se repite la
comprobación sobre el código final.

### Evaluación

- **Comprobado**: los 22 criterios `HU-02-CAm` (todos con tarea y prueba automática;
  backend 232/232 y frontend 125/125 sobre el código final; desde `7cc92b1` solo cambian
  documentos, un comentario y la etiqueta «referencia» de la tarjeta de un plan por horas, con su prueba), las FR y SC de la spec, las decisiones del plan y los
  principios I–VIII. La spec no ha cambiado desde la primera iteración (`827f649`), salvo la nota del analyze final.
- **Código sin justificación en los documentos**: ninguno.
- **Documentación**: el analyze final del mismo día (`memoria/03-analyze-spec-002-v2.md`)
  corrige el texto desfasado de spec y plan; no afecta al código.

**Resultado**: `converged`, sin hallazgos nuevos. `tasks.md` queda sin cambios, como pide la
skill.

## Nota posterior (2026-11-21): etiqueta «referencia» de los planes por horas

Al grabar el escenario HU-02-CA16 de la demo se vio que, tras cerrar una orden con una lectura, la
tarjeta del plan seguía diciendo «(referencia 4800 h)» aunque la próxima intervención ya era la
correcta (`A las 5900 h`, es decir, 5400 + 500): la etiqueta mostraba la referencia original y
no la nueva, que es la que dice HU-02-CA16. Es un fallo de presentación, no de cálculo.

- **Corrección** (Francisco Torres, fichero de la spec de Izan, cambio de una línea):
  `frontend/src/modulos/planes/PlanesPagina.jsx` muestra `proximasHoras - intervalo`, que es la
  última lectura de ejecución, o la referencia inicial si el plan nunca se ha ejecutado.
- **Prueba**: `PlanesPagina.test.jsx`, «HU-02-CA16: tras ejecutar la orden con una lectura, la
  referencia mostrada es la lectura». Frontend 125/125.
- **Antes / después**: con el código anterior la misma tarjeta mostraba `referencia 4800 h`
  (fotograma del ensayo del 2026-11-21); ahora `referencia 5400 h`.

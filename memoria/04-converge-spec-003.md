# Converge de spec-003 (`/speckit-converge`)

**Fecha**: 2026-11-12 · **Ámbito**: `specs/003-generacion-ordenes-trabajo/` (`spec.md`, `plan.md`,
`tasks.md`, `quickstart.md`) frente al código de la rama `spec-003` (sin commit) ·
**Responsable**: Izan Ruzafa (con Claude Code) · **Revisor**: Francisco Torres.

## Comando utilizado

```text
/speckit-implement Spec-003, fases 1 a 5 [...] Después ejecuta /speckit-converge, como en
spec-002: el antes y el después con un worktree de HEAD en el puerto 8081, el recorrido V1–V18
del quickstart por API con un script en memoria/recorridos/recorrido_spec003.py, y el registro
en memoria/04-converge-spec-003.md. Deja en su §3.2 un recorrido en el navegador (N1–Nn) [...]
Si el converge añade tareas, impleméntalas también. Al terminar, reinicia la BD con los datos
de ejemplo (down -v y up --build).
```

## 1. Procedimiento

1. **Antes**:
   - `git worktree` temporal de `HEAD` (`d292cbe`, `main` con spec-001 y spec-002, sin
     spec-003), con las 48 pruebas nuevas de `BT/ordenes/` copiadas y ejecutadas con
     `docker compose -p antes --profile test run --rm backend-test`;
   - la aplicación de `HEAD` como proyecto Docker aparte (`-p antes`, `FRONTEND_PUERTO=8081`)
     y el mismo recorrido por API;
   - después se eliminó todo (`docker compose -p antes --profile test down -v` y
     `git worktree remove`).
2. **Después**: `docker compose down -v` y `up --build -d` en la rama `spec-003` (datos de
   ejemplo recién cargados) y recorrido V1–V18 del quickstart **por API** con
   [`memoria/recorridos/recorrido_spec003.py`](recorridos/recorrido_spec003.py). Es Python
   con la biblioteca estándar: entra como `planificador`, `admin`, `tecnico1` y `fiabilidad`
   y comprueba el código HTTP y el cuerpo de cada paso (19 pasos, porque V9 se divide en V9 y
   V9b).
3. Comprobaciones aparte:
   - por SQL: que no hay planes con dos órdenes abiertas, y el id de `tecnico4` (inactivo)
     para probar su `PATCH`;
   - tiempos de SC-003 (10 reasignaciones seguidas de `GET …/carga`).
4. Baterías completas en contenedores (`backend-test` y `frontend-test`, más `vite build` y
   `oxlint`).
5. Evaluación de convergencia (código frente a FR, CA, decisiones del plan y tareas), la
   tarea añadida (Fase 8, T053) y su implementación.
6. Al terminar: otra vez `down -v` + `up --build -d` y el recorrido completo (19/19 sobre la
   versión final), y un último `down -v` + `up --build -d` para dejar los datos de ejemplo
   limpios para la revisión en el navegador.

**D** = día de carga de los datos = jueves 2026-11-12 (semana del lunes 09 al domingo 15).

## 2. Pruebas reproducibles: antes / después

| Comprobación | Cómo reproducirla | Antes (`HEAD` d292cbe) | Después (`spec-003`) |
|---|---|---|---|
| Pruebas nuevas de spec-003 (`BT/ordenes/*Test`, 48) | `docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest='es.ua.si12.mantenimiento.ordenes.*Test'` | **No compilan**: 66 errores `cannot find symbol` (no existen `GeneracionOrdenesService`, `GestionOrdenesRepository`, `ResultadoGeneracion`…) → 0 / 48 | **48 / 48** |
| Backend completo | `docker compose --profile test run --rm backend-test` | 83 / 83 (sin las nuevas) | **131 / 131** (+48), con `ArquitecturaModularTest` en verde |
| Frontend | `docker compose --profile test run --rm frontend-test` | 33 / 33 (con `--maxWorkers=2`; con el comando por defecto daba 28 / 33 por timeouts en este equipo, ver §4 F2) | **53 / 53** (+20), tres pasadas seguidas en verde; `vite build` correcto; `oxlint` 0 errores y 1 aviso (el mismo patrón `cargar()` en `useEffect` que ya tiene `PlanesPagina`) |
| Recorrido V1–V18 por API | `python memoria/recorridos/recorrido_spec003.py http://localhost:8080` (8081 para el «antes») | **0 / 19**: `/api/ordenes/**` → 404. En V14 el aviso de órdenes abiertas al retirar sale **vacío** porque el contador provisional devolvía 0 | **19 / 19** (§3.1) |
| Interfaces de spec-001 | `ServiciosPublicosOrdenesTest` (`HU-01-CA6`, `HU-01-CA7`) | `contar` = 0 y verificador = `true` siempre | Conteo real (1 abierta) y verificador `false` sin órdenes |
| Servicios para 005/006/007 | `ServiciosPublicosOrdenesTest` | `UnsupportedOperationException` | `crearCorrectiva`, `obtener`, `marcarEnCurso` (con B4), `marcarCompletada`, `cerradasDeActivo` reales |
| Concurrencia | `ConcurrenciaGeneracionTest` (dos generaciones y dos `POST` a la vez) | — | 1 orden por plan, sin excepciones y 200/200; SQL de duplicados en la app: 0 filas |
| Pantalla `/ordenes` | Navegador con `planificador` | «Pendiente de implementar en spec-003» (`PaginaPendiente`) | Página nueva (§3.2, la comprueba el usuario) |
| SC-003 (lado servidor) | 10 × (`PATCH` técnico + `GET /api/ordenes/carga`) | — | media **23 ms**, máx. 27 ms (objetivo < 30 s) |

## 3. Recorrido del quickstart (T045)

### 3.1 Resultado por API (hecho)

| # | Comprobación por API | Resultado | CA |
|---|---|---|---|
| V1 | Carga de la semana y lista | Ana 6 h (15 %), Bruno 3 h (OT-d en curso + la correctiva OT-f), Carla 0 h; sin asignar: OT-5 (correctiva crítica, OT-e); OT-2 (OT-b) retrasada | CA6, casos límite |
| V2 | Generación manual | 2 creadas: OT-18 (PL-1, 2026-11-15, ALTA) y OT-17 (PL-4, hoy), **las dos a Carla Ruiz**; revisados 7; ya con orden 4 (PL-2, PL-5, **PL-6/OT-a**, PL-7) | CA1, CA2, CA3, CA5, CA17 |
| V3 | Segunda generación | 0 creadas; 6 ya con orden | CA3, SC-001 |
| V4 | Detalle de la orden de PL-1 | Checklist de Prensa con 4 puntos vigentes (2 críticos), sin el retirado; ALTA | CA1 |
| V5 | PL-1 pasa a prioridad MEDIA | Su orden sigue en ALTA | CA14 |
| V6 | Orden de PL-4 → tecnico1 | Carla −1,5 h y Ana +1,5 h | CA7 |
| V7 | OT-a a la semana siguiente | Ana −1 h esta semana y +1 h la siguiente | CA8 |
| V8 | OT-c a 38 h | 200 con aviso «Ana López queda al 104 % de su capacidad en la semana del 09/11/2026.» | CA9 |
| V9 | Ayer, +400 días, 0 h, 41 h, 1,555 h, `{}`; orden inexistente | 400 × 6; 404 | CA10, CA18 |
| V9b | Técnico inexistente y planificador como técnico | 400 «No es un técnico activo.» × 2 | CA18 |
| — | `tecnico4` (inactivo, id 8 por SQL) como técnico | 400 «No es un técnico activo.» | CA18 |
| V10 | Cancelar la orden de PL-4 y generar | Cancelada; se crea OT-19 para PL-4 | CA12 |
| V11 | Cancelar sin motivo o con espacios | 400 × 2 | CA12 |
| V12 | Reajustar una cancelada | 409 «La orden ya está cerrada.» | CA11 |
| V13 | Reajustar OT-d (en curso) | 409 «La orden está en curso y no se puede reajustar.» | casos límite |
| V14 | (admin) Retirar CNV-01 | DADO_DE_BAJA con aviso «…1 orden(es) abierta(s)…» (conteo real); OT-a con `activoDeBaja`, fuera de la carga; `PATCH` → 409 | CA22, HU-01-CA6 |
| V15 | Generar | Revisados 6 (PL-6 en suspenso no entra) | CA21 |
| V16 | (admin) Reactivar CNV-01 | OT-a vuelve a contar (1 h); `PATCH` 200; generar no duplica PL-6 | CA23 |
| V17 | Lectura de CMP-02 a 2.250 h (PL-5 a −50 h) | Nada al registrar ni al generar; OT-b conserva su fecha y su prioridad | CA24, CA25 |
| V18 | tecnico1, fiabilidad y admin en 6 endpoints | 403 × 18; nada cambia | CA13 |
| — | SQL de duplicados | 0 planes con dos órdenes abiertas | SC-001 |

### 3.2 Comprobaciones en navegador — estado: **hecho, 17/17 OK** (usuario, 2026-11-12)

La aplicación está levantada en <http://localhost:8080> con los datos de ejemplo recién
cargados (2026-11-12). Contraseña de prueba: `demo1234`.
**Resultado**: el usuario hizo el recorrido el 2026-11-12 y los 17 pasos salieron como se
esperaba (17/17 OK). Con esto se cierra T045.

 Hay que hacerlas **en orden**, porque
cada paso parte del anterior. Para volver a empezar: `docker compose down -v` y
`docker compose up --build`.

| # | Usuario | Qué hacer | Resultado esperado | Resultado del usuario |
|---|---|---|---|---|
| N1 (V1) | planificador | Menú «Órdenes y carga» | Título «Órdenes y carga»; selector «Semana del 09/11 al 15/11/2026». Tarjetas de carga: Ana López 15 % (6 h / 40 h · 3 órdenes), Bruno Martín 8 % (3 h · 2 órdenes) y Carla Ruiz 0 %, las tres con barra **verde**; tarjeta discontinua «Sin asignar» con un **1** naranja. En la lista, 6 órdenes: etiqueta roja «Crítica» y «Sin asignar» en la correctiva de CMP-02 (OT-e); «Retrasada» roja en la de CMP-02 del martes (OT-b); «En curso» en CNV-02 | OK |
| N2 (V2) | planificador | «Generar órdenes» → confirmar | Ventana «Resultado de la generación» con Creadas **2**, Planes revisados **7** y Ya con orden abierta **4**; las dos nuevas (PRN-01 el 15/11 con «Alta» y CMP-01 hoy) con Carla Ruiz. Al cerrar, la barra de Carla sube (3,5 h) | OK |
| N3 (V3) | planificador | «Generar órdenes» otra vez | Creadas **0** y Ya con orden abierta **6**; la lista no cambia | OK |
| N4 (V4, T053) | planificador | Pulsar el número OT de la orden de PRN-01 recién creada | Panel lateral con prioridad «Alta», ubicación, «Checklist» con 4 puntos numerados (2 con etiqueta roja «Crítico») y los repuestos de PRN-01; botones «Reajustar» y «Cancelar» | OK |
| N5 (V6, CA9) | planificador | Icono de lápiz de la orden de CMP-01 → en «Técnico» se ve la ocupación de cada uno con su color → elegir Ana López → «Guardar» | Mensaje verde «OT-… reajustada»; la barra de Carla baja y la de Ana sube a 7,5 h | OK |
| N6 (V9) | planificador | Lápiz de cualquier pendiente: abrir el calendario e intentar elegir ayer; escribir 50 en la duración | Los días anteriores a hoy salen deshabilitados; la duración se queda en 40 como máximo | OK |
| N7 (V8) | planificador | Lápiz de la orden de PRN-01 del 14/11 (OT-c, Ana) → duración 38 → «Guardar» | Notificación amarilla «Sobrecarga: Ana López queda al … % de su capacidad…»; la tarjeta de Ana se pone **roja** con un icono de aviso y «Técnicos sobrecargados 1» en la cabecera | OK |
| N8 (V7) | planificador | Vista «Semana» (selector Lista/Semana) y luego «›» (semana siguiente) y «Esta semana» | 7 columnas lunes–domingo con las órdenes en su día, borde del color de la prioridad y el jueves resaltado; al pasar de semana cambian la carga y las órdenes | OK |
| N9 (V10, V11) | planificador | Icono rojo de cancelar en la orden de CMP-01 → «Cancelar la orden» sin motivo; después escribir «Parada de línea» y confirmar | Sin motivo: «Indique el motivo de la cancelación» y no se envía; con motivo: desaparece de la lista de abiertas y baja la carga de Ana | OK |
| N10 (V12) | planificador | Filtro de estado «Canceladas» | Aparece la cancelada, sin botones de acción | OK |
| N11 (V13) | planificador | Volver a «Abiertas»: en la orden «En curso» de CNV-02, pasar el ratón por el lápiz | Lápiz deshabilitado con el texto «La orden está en curso y no se puede reajustar.»; no hay botón de cancelar | OK |
| N12 (V14, V16) | admin y planificador | (admin) «Activos» → CNV-01 → retirar; (planificador) «Órdenes y carga»; (admin) reactivar CNV-01; (planificador) recargar | Al retirar, el aviso dice que tiene 1 orden abierta. Su orden (OT-a) muestra la etiqueta gris «Activo de baja», el lápiz deshabilitado («…solo se puede cancelar») y deja de contar en la carga de Ana; en su detalle hay un aviso amarillo. Tras reactivar, vuelve a la normalidad | OK |
| N13 | planificador | Pulsar la tarjeta «Sin asignar» y luego el interruptor «Solo sin asignar» | Solo queda la correctiva crítica sin técnico; volver a pulsar quita el filtro | OK |
| N14 (V18) | tecnico1, fiabilidad, admin | Mirar el menú | No aparece «Órdenes y carga» | OK |
| N15 | planificador | Ventana estrecha (o F12 → modo móvil) | Las tarjetas de carga pasan a una columna, la tabla se desplaza dentro de su tarjeta y la vista «Semana» se apila por días | OK |
| N16 (SC-003) | planificador | Cronometrar una reasignación hasta ver la carga actualizada | < 30 s | OK |
| N17 | todos | Consola del navegador (F12) durante N1–N16 | Sin errores en rojo | OK |

## 4. Evaluación de convergencia

Se comprobaron:
- 10 FR, 3 SC y 25 CA, más los casos límite;
- las 16 decisiones técnicas del plan;
- los 8 principios de la constitución;
- las 52 tareas.

| Id | Tipo | Gravedad | Origen | Evidencia | Trabajo pendiente |
|---|---|---|---|---|---|
| F1 | partial | MEDIA | plan §10, quickstart V4 | `GET /api/ordenes/{id}` devolvía el detalle (checklist copiado, repuestos, avería), pero la página no tenía forma de verlo: V4 solo se podía comprobar por API | T053 (**hecha**): `DetalleOrden.jsx` (panel lateral) abierto desde el OT-id de la lista y desde la vista «Semana», con su prueba (3 casos) |
| F2 | unrequested | BAJA | plan, tabla de ficheros comunes | Para que la suite completa del frontend pasara con el comando por defecto hubo que tocar `frontend/vite.config.js` (`testTimeout: 20000`), que el plan no listaba. También `modulos/activos/entornoPruebas.js` (`asyncUtilTimeout: 5000`) y una prueba con carrera de `FormularioActivo.test.jsx` (spec-001). Con 12 workers en paralelo en Docker sobre Windows, 5 de las 33 pruebas anteriores fallaban por tiempo incluso **sin** spec-003 | Ninguno: justificado y anotado en `tasks.md` (T022) y aquí. Avisar a Francisco (T047) |

No hay hallazgos `missing`, `contradicts` ni de constitución:
- `ordenes` solo usa `PlanesService`, `ChecklistService`, `ActivosService` y `UsuariosService`,
  y `ArquitecturaModularTest` está en verde;
- los 6 endpoints llevan `@PreAuthorize("hasRole('PLANIFICADOR')")`;
- cada CA tiene su prueba con el id en el nombre;
- `specs/000-base-comun/` no se ha tocado (B1–B6 siguen en la Fase 7).

Desviaciones del plan anotadas en `tasks.md`, que no generan tarea:
- el `INSERT … RETURNING` nativo funcionó, así que no hizo falta `JdbcTemplate`;
- «no hay cambios» se devuelve sin `campos`;
- los planes se recorren por id para no interbloquear;
- `avisos` va al mismo nivel que el `OrdenResumen` en el `PATCH`.

## 5. Tareas añadidas (Fase 8 de `tasks.md`)

| Tarea | Origen | Responsable | Revisor | Estado |
|---|---|---|---|---|
| T053 Detalle de la orden en la interfaz | F1 · plan §10 / quickstart V4 | Izan Ruzafa | Francisco Torres | **Hecha** (frontend 53/53) |

## 6. Estado de las tareas

44 / 53 hechas (T001–T043 y T053). Abiertas:
- Fase 6 (cierre), que el usuario dejó para más adelante:
  - T044 batería final: ya en verde, falta marcarla al cerrar;
  - T045 navegador N1–N17 (§3.2, el usuario);
  - T046 revisión de ficheros comunes y fusión de prueba con `origin/spec-004`;
  - T047 avisos a Francisco;
  - T048 commit de spec-003.
- Fase 7 (T049–T052): base común B1–B6 (+BC1) tras el acuerdo con Francisco, commit aparte y PR.

Pruebas: backend **131 / 131** (48 nuevas) y frontend **53 / 53** (20 nuevas). No se han
tocado `Layout` ni el tema global.

**Ficheros comunes o de otras specs tocados**:
- `frontend/src/componentes/PaginaDeOpcion.jsx`: 2 líneas, previsto en el plan;
- `frontend/vite.config.js`: 1 opción, `testTimeout` (F2);
- `frontend/src/modulos/activos/entornoPruebas.js` y `FormularioActivo.test.jsx`: son de
  spec-001 (Izan); solo cambia la configuración y la robustez de las pruebas.

No se han tocado `App.jsx`, `test/setup.js`, `menu.js`, `OrdenTrabajoRepository.java`,
`BE/comun/**`, `application.yml` ni `docker-compose.yml`.

## Siguiente paso

1. Recorrido en el navegador N1–N17 (usuario) y pasar los resultados para anotarlos (T045).
2. Fase 6 restante (T044, T046–T048) y Fase 7 con Francisco (B1–B6 + BC1), commit de base común
   después del de spec-003, y PR.


## 2.ª iteración de converge (2026-11-21)

**Responsable de la historia**: Izan Ruzafa · **Ejecutado por**: Francisco Torres (con Claude
Code, `.claude/skills/speckit-converge`, Spec Kit 1.0.7), como revisión final de la entrega
cuando Izan ya había cerrado su parte · **Código**: `main` (`e06e058`).

### Comando utilizado

```text
/speckit-converge spec-003 (generación de órdenes de trabajo), segunda iteración tras implementar las tareas de
convergencia (T053): contrastar de nuevo el código con spec.md, plan.md y tasks.md, sin dar
por buenas las tareas marcadas, y comprobar que cada corrección tiene su prueba.
```

### Correcciones de la primera iteración: comprobación actual

| Hallazgo | Tarea | Antes (primera iteración) | Después (comprobado hoy) |
|---|---|---|---|
| F1 (partial): el detalle de la orden no se veía en la interfaz | T053 | Sin panel de detalle | `DetalleOrden.test.jsx` (3 pruebas) en verde; N4 del navegador OK |
| F2 (unrequested): `testTimeout` en `vite.config.js` | — (aceptada) | Cambio en un fichero común sin tarea | Sigue en `vite.config.js` (`testTimeout: 20000`), avisado a Francisco y aceptado: se mantiene |

Las pruebas «antes/después» de cada corrección están en el §2 de este informe; hoy se repite la
comprobación sobre el código final.

### Evaluación

- **Comprobado**: los 25 criterios `HU-03-CAm` (todos con tarea y prueba automática;
  backend 232/232 y frontend 125/125 sobre el código final; desde `7cc92b1` solo cambian
  documentos, un comentario y la etiqueta «referencia» de la tarjeta de un plan por horas, con su prueba), las FR y SC de la spec, las decisiones del plan y los
  principios I–VIII. Desde la primera iteración (`98b359c`) solo cambiaron en la spec las tareas de acuerdo de base común (T047–T052, cerradas el 2026-11-12), que según su registro no exigían tocar el código; se ha comprobado que el código sigue B1–B6 (por ejemplo, `marcarEnCurso` con el 409 de B4).
- **Código sin justificación en los documentos**: ninguno.
- **Documentación**: el analyze final del mismo día (`memoria/03-analyze-spec-003-v2.md`)
  corrige el texto desfasado de spec y plan; no afecta al código.

**Resultado**: `converged`, sin hallazgos nuevos. `tasks.md` queda sin cambios, como pide la
skill.

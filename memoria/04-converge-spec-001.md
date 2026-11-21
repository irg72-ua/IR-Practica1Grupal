# Converge de spec-001 (`/speckit-converge`)

**Fecha**: 2026-10-29 · **Ámbito**: `specs/001-jerarquia-activos-repuestos/` (`spec.md`,
`plan.md`, `tasks.md`, `quickstart.md`) frente al código de la rama `spec-001` (sin commit) ·
**Responsable**: Izan Ruzafa (con Claude Code) · **Revisor**: Francisco Torres.

## Comando utilizado

```text
/speckit-converge spec-001: recorrer quickstart V1–V17 con la app en Docker (lo de navegador
lo comprueba el usuario), medir G1 (T045), registrar antes/después y tareas añadidas en
memoria/04-converge-spec-001.md, aviso de App.jsx/setup.js en memoria/cambios-base-comun-izan.md
(T046) y estado real de tasks.md (T047). Sin commits ni push.
```

## 1. Procedimiento

1. Aplicación levantada con `docker compose up --build -d` sobre datos de ejemplo recién
   cargados (8 activos, PRN-03 de baja).
2. Recorrido V1–V17 del quickstart **por API** con un script de Python (solo biblioteca
   estándar) que inicia sesión como `admin` y `planificador` y comprueba código HTTP y cuerpo de
   cada paso. Lo que solo se ve en pantalla queda para el usuario (§3).
3. Medición de G1: alta por API de 200 activos en una planta nueva («Planta Carga») y 5 lecturas
   de `GET /api/activos/arbol`.
4. «Antes»: el mismo `HEAD` (`b749dea`, sin spec-001) en un `git worktree` temporal levantado
   como proyecto Docker aparte (`-p antes`), con las mismas peticiones; después se eliminó
   (`docker compose -p antes down -v` y `git worktree remove`).
5. Baterías de pruebas en contenedores (`backend-test`, `frontend-test`).
6. Evaluación de convergencia (código frente a FR, CA, decisiones del plan y tareas) y tareas
   añadidas al final de `tasks.md` (Fase 9).

## 2. Pruebas reproducibles: antes / después

| Comprobación | Cómo reproducirla | Antes (`HEAD` b749dea) | Después (`spec-001`) |
|---|---|---|---|
| Endpoints del módulo activos | `curl` con sesión de `admin` a `GET /api/activos/arbol`, `GET /api/activos/1`, `GET /api/tipos-activo`, `GET /api/repuestos`, `POST /api/activos`, `DELETE /api/repuestos/1`, `POST /api/activos/8/reactivacion` | **404** en los 7 (no había controladores; `ActivosService` lanzaba `UnsupportedOperationException`) | 200/201/409 según el caso (§3) |
| Pantallas `/activos`, `/tipos-activo`, `/repuestos` | Navegador con `admin` | «Pendiente de implementar en spec-001» (`PaginaPendiente`) | Árbol, tipos y repuestos (§3, comprobación del usuario) |
| Pruebas backend | `docker compose --profile test run --rm backend-test` | 21 / 21 | **53 / 53** (+32 de spec-001) |
| Pruebas frontend | `docker compose --profile test run --rm frontend-test` | 6 / 6 | **18 / 18** (+12 de spec-001) |
| Recorrido V1–V17 por API | Script de §1.2 contra `http://localhost:8080` | 0 / 17 (404) | **17 / 17** |
| SC-003 (árbol < 2 s) | 5 × `GET /api/activos/arbol` con 209 activos (200 en una planta) | — | 23, 16, 15, 13, 13 ms (máx. **23 ms**) |
| SC-001 (alta < 2 min) | 200 × `POST /api/activos` | — | media **14 ms**, máx. 29 ms (parte de servidor; el tiempo de usuario, en §3) |

## 3. Recorrido del quickstart (T045)

### 3.1 Resultado por API (hecho)

| # | Comprobación por API | Resultado | CA |
|---|---|---|---|
| V1 | Alta de «Planta Prueba», «Línea 1» y `tst-01 ` (Compresor) | 201/201/201; en el árbol como `TST-01 · Compresor · Nave 3, puesto 1` | CA1 |
| V2 | Alta con código `prn-01` | 409 «Ya existe un activo con el código «PRN-01».» | CA2 |
| V3 | Alta sin nombre ni ubicación | 400 con `campos` = nombre, ubicacion | CA3 |
| V4 | TST-01 a la línea Pintura con otra ubicación; cambio de tipo de PRN-01 | 200 (línea Pintura); cambio de tipo 200 sin `avisos` (contador provisional = 0 planes) | CA4 |
| V5 | Borrar línea Estampación y Planta Alicante | 409 «La línea tiene activos…» / 409 «La planta tiene líneas…» | CA5 |
| V6 | Retirar PRN-02 | 200 `DADO_DE_BAJA`, `fechaBaja` informada | CA6 |
| V7 | Retirar TST-01 | 200 `DADO_DE_BAJA` (verificadores provisionales; con los reales sería `BORRADO`) | CA7 |
| V8 | Editar PRN-03 (de baja) y vincularle RD-6204 | 409 «El activo está dado de baja: reactívelo antes de modificarlo.» / 409 | CA15 |
| V9 | Reactivar PRN-03 | 200 OPERATIVO, `fechaBaja` nula, conserva JNT-PRN | CA16 |
| V10 | Tipo «Bomba» y después `bomba ` | 201 / 409 | CA8 |
| V11 | Borrar el tipo Compresor | 409 «…lo usan **3** activo(s).» (el quickstart decía 2: ver T050) | CA9 |
| V12 | CNV-01: vincular FLT-AIR dos veces y desvincular GRS-EP2 | 204/204; repuestos = CRR-CNV, FLT-AIR, RD-6204 (FLT-AIR una vez) | CA10, CA12 |
| V13 | Repuesto `rd-6204` | 409 «Ya existe un repuesto con el código «RD-6204».» | CA11 |
| V14 | Borrar RD-6204 | 409 «…tiene consumos registrados en órdenes.» (verificador provisional) | CA17 |
| V15 | Crear TST-R, vincularlo a **CNV-02** y borrarlo | 201/204/409 (verificador provisional; con el real, 200 y aviso de 1 activo). Se usó CNV-02 porque TST-01 ya está de baja tras V7: ver T050 | CA18 |
| V16 | `planificador`: `GET` árbol y ficha de PRN-01 | 200 / 200 | CA14 |
| V17 | `planificador`: `POST /api/activos` y `DELETE /api/tipos-activo/{id}` | 403 `ACCESO_DENEGADO` / 403 | CA13 |

**API: 17 / 17 OK.**

### 3.2 Comprobaciones en navegador (hechas por el usuario: 10 / 10 OK)

La aplicación está levantada en <http://localhost:8080> con los datos que dejó el recorrido
(incluida «Planta Carga» con 200 activos). Contraseña de prueba: `demo1234`.

| # | Usuario | Qué comprobar | Esperado | Resultado del usuario |
|---|---|---|---|---|
| N1 (V1, V3) | admin | «Activos» → «Nueva planta», «Nueva línea» (en la planta) y «Nuevo activo»; intentar guardar el activo vacío | Aparecen en el árbol plegable; el formulario vacío marca los 5 campos «Es obligatorio» | **OK** (usuario, 2026-10-29) |
| N2 (V2, V5) | admin | Nuevo activo con código `prn-01`; «Eliminar» en la línea Estampación | Error en el campo Código; mensaje «La línea tiene activos…» | **OK** (usuario, 2026-10-29) |
| N3 (V6–V9) | admin | Activar «Mostrar dados de baja»; abrir PRN-02 y TST-01; abrir PRN-03 y pulsar «Reactivar» | Aparecen con etiqueta «De baja» y solo ofrecen «Reactivar»; PRN-03 pasa a «Operativo» | **OK** (usuario, 2026-10-29) |
| N4 (V12) | admin | Ficha de CNV-02: vincular un repuesto con el selector y quitarlo | Aparece y desaparece de «Repuestos admitidos» | **OK** (usuario, 2026-10-29) |
| N5 (V10, V11) | admin | «Tipos de activo»: crear `bomba` y borrar «Compresor» | Error «ya existe»; «lo usan N activo(s)» | **OK** (usuario, 2026-10-29) |
| N6 (V13–V15) | admin | «Repuestos»: crear `rd-6204`; eliminar RD-6204 | Error en el campo Código; «tiene consumos registrados» | **OK** (usuario, 2026-10-29) |
| N7 (V16) | planificador | Menú y árbol; abrir la ficha de PRN-01 | Menú sin «Tipos de activo» ni «Repuestos»; ningún botón de edición en árbol ni ficha | **OK** (usuario, 2026-10-29) |
| N8 (SC-003) | admin | F12 → pestaña Red; recargar «Activos» y desplegar «Planta Carga» (200 activos) | `arbol` y despliegue < 2 s | **OK** (usuario, 2026-10-29) |
| N9 (SC-001) | admin | Cronometrar: «Nuevo activo» (código, nombre, tipo, línea, ubicación) + vincular un repuesto en su ficha | < 2 min | **OK** (usuario, 2026-10-29) |
| N10 | todos | Consola del navegador (F12) durante N1–N9 | Sin errores en rojo | **OK** (usuario, 2026-10-29) |

## 4. Evaluación de convergencia

Comprobados: 10 FR, 4 SC, 18 CA, 14 decisiones del plan y 8 principios de la constitución.

| Id | Tipo | Gravedad | Origen | Evidencia | Trabajo pendiente |
|---|---|---|---|---|---|
| F1 | partial | MEDIA | FR-001 | El backend permite renombrar plantas y líneas (`PUT /api/plantas/{id}`, `PUT /api/lineas/{id}`, `PlantasController`), pero `ArbolActivosPagina.jsx` solo ofrece crear y eliminar | T048 |
| F2 | partial | MEDIA | plan: Estructura (`App.jsx` común) | spec-001 y spec-004 cambian `App.jsx` y `test/setup.js` de formas distintas (`PAGINAS` frente a `RUTAS_IMPLEMENTADAS`; `ResizeObserver` duplicado) | T049 (aviso en `memoria/cambios-base-comun-izan.md`) |
| F3 | partial | BAJA | plan: Validación | `quickstart.md` V11 espera «lo usan 2» y son 3 tras V1; V15 vincula a TST-01, ya de baja tras V7 | T050 |

Sin hallazgos `missing`, `contradicts` ni de constitución. Las desviaciones ya anotadas en
`tasks.md` (ficheros auxiliares, búsqueda en memoria, borrado directo de tipos) se consideran
justificadas y no generan tarea.

## 5. Tareas añadidas (Fase 9 de `tasks.md`)

| Tarea | Origen | Responsable | Revisor | Estado |
|---|---|---|---|---|
| T048 Renombrar planta y línea en el árbol (+ prueba Vitest) | F1 · FR-001 | Izan Ruzafa | Francisco Torres | Hecha (frontend 20/20) |
| T049 Evitar el conflicto de `App.jsx` y `setup.js` con spec-004 | F2 · plan | Izan Ruzafa | Francisco Torres | Hecha: `spec-001` adaptada; `git merge-file` con `origin/spec-004` sin conflictos |
| T050 Corregir V11 y V15 del quickstart | F3 · plan | Izan Ruzafa | Francisco Torres | Hecha |

## 6. Estado de las tareas (T047)

50 / 50 hechas. T045 cerrada con las comprobaciones de navegador de §3.2 (10 / 10 OK, según el
usuario) y T047 con el commit, el push y la fusión en `main` (2026-10-29). Pruebas: backend
53 / 53 y frontend 20 / 20. La `List` obsoleta de Ant Design de la ficha se sustituyó por una
`Table` antes de subir. T046 hecha como aviso escrito en
`memoria/cambios-base-comun-izan.md`.

## Siguiente paso

1. ~~Comprobaciones N1–N10~~ hechas por el usuario: todo correcto.
2. ~~`/speckit-implement` para T048–T050~~ hecho el 2026-10-29.
3. ~~Commit, push y fusión~~ hechos el 2026-10-29 (base común en commit propio).

## 7. Nota posterior: errores no controlados de las pruebas del frontend (2026-11-12, T051)

Tras fusionar spec-003, `frontend-test` daba 53/53 pero salía a veces con exit 1 por
`ReferenceError: window is not defined`, que se atribuía a `FormularioActivo.test.jsx` y
`LecturasActivo.test.jsx`. Causa: los avisos `message` de Ant Design viven en una raíz de React
que no desmonta `cleanup()` y se cierran con un temporizador de 3 s que se dispara con jsdom ya
desmontado. Corrección en las pruebas de `modulos/activos`: `cerrarMensajes()` en `afterEach`
(definido en `entornoPruebas.js`) y esperas al estado final de cada prueba. Rama
`spec-001-pruebas-intermitentes` (tarea T051).

| Medición (Docker, `docker compose --profile test run --rm frontend-test`) | Pasadas con exit 1 |
|---|---|
| Antes | 2 de 8 (en la sesión de la fusión de spec-003, 3 de 4) |
| Después | 0 de 10 (53/53 en todas; backend 131/131) |


## 2.ª iteración de converge (2026-11-21)

**Responsable de la historia**: Izan Ruzafa · **Ejecutado por**: Francisco Torres (con Claude
Code, `.claude/skills/speckit-converge`, Spec Kit 1.0.7), como revisión final de la entrega
cuando Izan ya había cerrado su parte · **Código**: `main` (`e06e058`).

### Comando utilizado

```text
/speckit-converge spec-001 (jerarquía de activos y repuestos), segunda iteración tras implementar las tareas de
convergencia (T048–T050 y T051): contrastar de nuevo el código con spec.md, plan.md y tasks.md, sin dar
por buenas las tareas marcadas, y comprobar que cada corrección tiene su prueba.
```

### Correcciones de la primera iteración: comprobación actual

| Hallazgo | Tarea | Antes (primera iteración) | Después (comprobado hoy) |
|---|---|---|---|
| F1 (partial): renombrar planta y línea sin interfaz | T048 | No había acción en el árbol | `ArbolActivosPagina.test.jsx` «FR-001: el administrador renombra una planta y una línea desde el árbol» en verde |
| F2: conflicto de `App.jsx` y `setup.js` con spec-004 | T049 | Riesgo de conflicto al fusionar | Ambas specs en `main` sin conflicto; batería completa en verde |
| F3: V11 y V15 del quickstart mal escritos | T050 | Pasos incorrectos | `quickstart.md` corregido; recorrido V1–V17 17/17 |
| Nota posterior: `window is not defined` intermitente | T051 | 2 de 8 pasadas con exit 1 | 0 de 10 (PR #3); las baterías finales no lo muestran |

Las pruebas «antes/después» de cada corrección están en el §2 de este informe; hoy se repite la
comprobación sobre el código final.

### Evaluación

- **Comprobado**: los 18 criterios `HU-01-CAm` (todos con tarea y prueba automática;
  backend 232/232 y frontend 125/125 sobre el código final; desde `7cc92b1` solo cambian
  documentos, un comentario y la etiqueta «referencia» de la tarjeta de un plan por horas, con su prueba), las FR y SC de la spec, las decisiones del plan y los
  principios I–VIII. La spec no ha cambiado desde la primera iteración (`8fe16bf`), salvo la nota del analyze final.
- **Código sin justificación en los documentos**: ninguno.
- **Documentación**: el analyze final del mismo día (`memoria/03-analyze-spec-001-v2.md`)
  corrige el texto desfasado de spec y plan; no afecta al código.

**Resultado**: `converged`, sin hallazgos nuevos. `tasks.md` queda sin cambios, como pide la
skill.

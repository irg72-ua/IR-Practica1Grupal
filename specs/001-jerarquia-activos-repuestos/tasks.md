---
description: "Tareas de spec-001 — Jerarquía de activos y catálogo de repuestos (HU-01)"
---

# Tareas: spec-001 — Jerarquía de activos y catálogo de repuestos (HU-01)

**Entrada**: `specs/001-jerarquia-activos-repuestos/` (`spec.md` clarificado, `plan.md`,
`quickstart.md`) + base común (`contracts/01-activos.md`, `contracts/00-convenciones-api.md`,
`data-model.md` §«Módulo activos», `servicios-entre-modulos.md`).

**Requisitos previos**: `plan.md` y `spec.md`. No hay `data-model.md` ni `contracts/` propios:
las entidades existen desde la Fase 0 (V1) y los cambios de contrato que pidió el clarify ya
están en la base común (principio VIII).

**Responsable**: Izan Ruzafa. **Revisión**: Francisco Torres (PR a `main`, principio VII).

**Pruebas**: sí, obligatorias (constitución, principio V): cada criterio `HU-01-CAm` tiene al
menos una prueba con su id en el nombre, ejecutadas en contenedores (R15). Las pruebas de
integración extienden `PruebaIntegracion`, NO usan los datos de ejemplo (R6): cada una crea sus
datos y se revierte.

**Dependencias con otras specs**: spec-001 no llama a ninguna otra spec. Necesita las
implementaciones de `UsoActivoVerificador` (002, 003, 006), `UsoRepuestoVerificador` (005),
`OrdenesAbiertasDeActivo` (003) y `PlanesActivosDeActivo` (002), que hoy son provisionales; en
las pruebas se sustituyen con `@MockitoBean` para cubrir los dos caminos. Sus consumidores
(004, 005, 006 y 008 de Francisco) dejan de necesitar mocks de `ActivosService` cuando esta
spec entre en `main`.

## Formato: `[ID] [P?] [USn] Descripción`

- **[P]**: se puede hacer en paralelo (ficheros distintos, sin dependencias pendientes).
- **[USn]**: escenario n de `spec.md` (US1 jerarquía, US2 baja, US3 tipos, US4 repuestos,
  US5 control de acceso).
- Rutas: `backend/src/main/java/es/ua/si12/mantenimiento/` se abrevia **`BE/`**;
  `backend/src/test/java/es/ua/si12/mantenimiento/` se abrevia **`BT/`**; `frontend/src/` se
  abrevia **`FE/`**.

## Reglas para quien ejecute las tareas

- Todo comando de compilación o prueba en contenedores (constitución, R15), p. ej.
  `docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest=JerarquiaTest`.
- Orden: pruebas del escenario (deben fallar) → backend → frontend → punto de control.
- Id del criterio (`HU-01-CAm`) en el nombre de cada prueba (R6).
- Mensajes de error y textos en español (principio I); errores con las excepciones de
  `BE/comun/error/` (`EntradaInvalidaException` 400, `NoEncontradoException` 404,
  `ConflictoEstadoException` 409).

---

## Fase 1: Preparación

- [X] T001 Confirmar en la rama `spec-001` la existencia de `BE/activos/` (entidades,
  repositorios vacíos, `ActivosService` con firmas de Fase 0, `UsoActivoVerificador`,
  `UsoRepuestoVerificador`), las tablas de `backend/src/main/resources/db/migration/V1__esquema_base.sql`
  y las rutas `/activos`, `/tipos-activo` y `/repuestos` de `FE/componentes/menu.js`

## Fase 2: Fundamentos del módulo `activos`

**Prueba independiente**: la compilación y `ArquitecturaModularTest` siguen en verde tras
añadir utilidades, DTO, consultas e interfaces.

- [X] T002 [P] Crear `BE/activos/servicio/Normalizacion.java`: `codigo(s)` = `trim` +
  mayúsculas («Obl., único; normalizado (`trim` + mayúsculas) antes de guardar») y `nombre(s)`
  = solo `trim` (clarify Q5); `null` o vacío tras `trim` → `null` para que la validación lo
  marque como obligatorio
- [X] T003 [P] Crear `BE/activos/web/ActivosDtos.java` con los records de `contracts/01`:
  `ActivoResumen {id, codigo, nombre, tipo:{id,nombre}, estado, ubicacion}`, `ActivoDetalle`
  (resumen + `planta`, `linea`, `horasUso`, `fechaAlta`, `fechaBaja`, `repuestos`),
  `RepuestoDto {id, codigo, nombre, unidadMedida}`, nodos del árbol, `RetiradaDto {resultado,
  avisos}`, `BorradoRepuestoDto {activosAfectados, avisos}` y entradas con Bean Validation
  (`@NotBlank` y longitudes: código ≤ 30, nombre de activo ≤ 120, ubicación ≤ 255, nombre de
  planta/línea/tipo ≤ 100, nombre de repuesto ≤ 120, unidad ≤ 20)
- [X] T004 [P] Crear `BE/activos/servicio/OrdenesAbiertasDeActivo.java` y
  `BE/activos/servicio/PlanesActivosDeActivo.java` (`long contar(Long activoId)`) y sus
  implementaciones provisionales que devuelven 0:
  `BE/ordenes/servicio/OrdenesAbiertasActivoOrdenes.java` (hasta spec-003) y
  `BE/planes/servicio/PlanesActivosActivoPlanes.java` (hasta spec-002), con el mismo estilo
  que `VerificadorUsoActivoOrdenes`
- [X] T005 Añadir consultas en `BE/activos/repositorio/` : `ActivoRepository` (árbol con
  `JOIN FETCH` de tipo, línea y planta; búsqueda por texto en código o nombre sin distinguir
  mayúsculas, línea e `incluirBaja`; `existsByCodigo`; cuentas por tipo y por línea; activos
  que tienen un repuesto), `PlantaRepository`/`TipoActivoRepository`
  (`existsByNombreIgnoreCase`, excluyendo un id), `LineaRepository` (por planta, nombre en
  planta sin distinguir mayúsculas, cuenta por planta), `RepuestoRepository` (`existsByCodigo`)
- [X] T006 [P] Pruebas de los métodos públicos en `BT/activos/ActivosServiceTest.java`:
  `obtener` (404), `exigirNoDeBaja` (409 con activo DE_BAJA), `cambiarEstado` (OPERATIVO ↔
  EN_AVERIA; **no modifica un activo DE_BAJA**, plan §5), `repuestoVinculado`, `repuestosDe`
  y `activosConUbicacion` (filtros opcionales; incluye los de baja)
- [X] T007 Implementar esos métodos en `BE/activos/servicio/ActivosService.java` (mismas
  firmas que la Fase 0, `@Transactional` donde escriben)

**Punto de control**: `ActivosServiceTest` en verde; los mocks de `ActivosService` de 004,
005, 006 y 008 podrían retirarse.

---

## Fase 3: Escenario 1 — Mantener la jerarquía planta › línea › activo (P1) 🎯 MVP

**Objetivo**: alta, consulta como árbol y edición de plantas, líneas y activos.

**Prueba independiente**: crear una planta, una línea y dos activos y comprobar que aparecen
anidados en el árbol con su tipo y ubicación.

### Pruebas del Escenario 1 (escribir primero; deben FALLAR)

- [X] T008 [P] [US1] Prueba **HU-01-CA1** en `BT/activos/JerarquiaTest.java`: `POST` planta,
  línea y activo → 201 (estado OPERATIVO, `fechaAlta` = Clock) y el activo aparece en
  `GET /api/activos/arbol` bajo su planta y línea con tipo y ubicación
- [X] T009 [P] [US1] Prueba **HU-01-CA2** en `BT/activos/JerarquiaTest.java`: activo con
  código ` prn-01` cuando existe `PRN-01` → 409 «el código ya existe»
- [X] T010 [P] [US1] Prueba **HU-01-CA3** en `BT/activos/JerarquiaTest.java`: activo sin
  código, nombre, tipo, línea o ubicación (o solo espacios) → 400 `VALIDACION` con cada campo
  en `campos`; nada se guarda
- [X] T011 [P] [US1] Prueba **HU-01-CA4** en `BT/activos/JerarquiaTest.java`: `PUT` cambia
  nombre, tipo, línea y ubicación; con `PlanesActivosDeActivo` mockeado a 2 y cambio de tipo
  → 200 con `avisos`; sin cambio de tipo → sin `avisos`
- [X] T012 [P] [US1] Prueba de casos límite (Q5) en `BT/activos/JerarquiaTest.java`: planta,
  línea en la misma planta y tipo con nombre `" compresor "` frente a `Compresor` → 409; el
  nombre se guarda recortado y con sus mayúsculas originales; la misma línea en otra planta → 201

### Implementación del Escenario 1

- [X] T013 [US1] Crear `BE/activos/servicio/JerarquiaService.java` con plantas y líneas
  (crear, renombrar, listar) y activos (crear, editar con aviso de cambio de tipo, detalle,
  árbol en una consulta y búsqueda), usando `Normalizacion` y `Clock`
- [X] T014 [US1] Crear `BE/activos/web/PlantasController.java` (`/api/plantas`,
  `/api/lineas?plantaId=`) y `BE/activos/web/ActivosController.java` (`GET /arbol`,
  `GET ?texto=&incluirBaja=false&lineaId=`, `GET /{id}`, `POST`, `PUT /{id}`) según
  `contracts/01`, con `@PreAuthorize` en cada método (lectura `isAuthenticated()`, escritura
  `hasRole('ADMIN_DATOS_MAESTROS')`)
- [X] T015 [P] [US1] Crear `FE/api/activos.js` con todas las llamadas de `contracts/01`
  sobre `FE/api/cliente.js`
- [X] T016 [US1] Crear `FE/modulos/activos/ArbolActivosPagina.jsx` (`Tree` plegable por
  planta y línea, etiqueta de estado, interruptor «Mostrar dados de baja» apagado por defecto,
  buscador) y `FE/modulos/activos/FichaActivo.jsx` (`Drawer` con el detalle)
- [X] T017 [US1] Crear `FE/modulos/activos/FormularioActivo.jsx` (`Modal` de alta/edición;
  muestra `campos` del 400, el 409 de código y los `avisos`) y los formularios de planta y línea
- [X] T018 [US1] En `FE/App.jsx`, usar un mapa `ruta → página` para que `/activos` muestre
  `ArbolActivosPagina` (el resto de rutas sigue con `PaginaPendiente`; cambio mínimo para no
  pisar a spec-004)
- [X] T019 [P] [US1] Crear `FE/modulos/activos/ArbolActivosPagina.test.jsx` y
  `FE/modulos/activos/FormularioActivo.test.jsx` (Vitest, mock del cliente): árbol anidado,
  activos de baja ocultos por defecto y errores por campo visibles

**Punto de control**: V1–V4 del quickstart en navegador; pruebas de US1 en verde.

---

## Fase 4: Escenario 2 — Baja de elementos sin dejar datos huérfanos (P1)

**Objetivo**: borrar plantas y líneas vacías, retirar activos (borrar o dar de baja),
activos de baja en solo lectura y reactivación.

**Prueba independiente**: intentar eliminar una línea con activos y dar de baja un activo con
órdenes registradas, comprobando los rechazos y el estado resultante.

### Pruebas del Escenario 2 (escribir primero; deben FALLAR)

- [X] T020 [P] [US2] Prueba **HU-01-CA5** en `BT/activos/JerarquiaTest.java`: `DELETE`
  planta con líneas → 409 «tiene líneas»; línea con un activo (también de baja) → 409 «tiene
  activos»; planta y línea vacías → 204
- [X] T021 [P] [US2] Prueba **HU-01-CA6** en `BT/activos/JerarquiaTest.java`: con
  `UsoActivoVerificador` mockeado a `true` y `OrdenesAbiertasDeActivo` a 2 → 200
  `DADO_DE_BAJA` con `avisos`, estado DE_BAJA y `fechaBaja` = Clock; un activo EN_AVERIA
  también se da de baja; retirarlo de nuevo → 409
- [X] T022 [P] [US2] Prueba **HU-01-CA7** en `BT/activos/JerarquiaTest.java`: verificadores a
  `false` y sin lecturas → 200 `BORRADO` (con sus vínculos de repuestos) y fuera del árbol;
  con lecturas de contador → `DADO_DE_BAJA`
- [X] T023 [P] [US2] Prueba **HU-01-CA15** en `BT/activos/JerarquiaTest.java`: activo
  DE_BAJA → `PUT` del activo, `PUT` y `DELETE` de vínculo de repuesto → 409 «el activo está
  dado de baja»
- [X] T024 [P] [US2] Prueba **HU-01-CA16** en `BT/activos/JerarquiaTest.java`:
  `POST .../reactivacion` de un DE_BAJA → 200, OPERATIVO, `fechaBaja` nula, conserva
  repuestos y lecturas; sobre un OPERATIVO → 409

### Implementación del Escenario 2

- [X] T025 [US2] Añadir en `BE/activos/servicio/JerarquiaService.java` el borrado de planta y
  línea con sus 409, `retirar` (verificadores + lecturas → baja con `avisos` o borrado),
  `reactivar` y la comprobación de solo lectura de los activos DE_BAJA (plan §3–§4)
- [X] T026 [US2] Añadir a los controladores `DELETE /api/plantas/{id}`,
  `DELETE /api/lineas/{id}`, `DELETE /api/activos/{id}` y
  `POST /api/activos/{id}/reactivacion` (ADMIN)
- [X] T027 [US2] En `FE/modulos/activos/ArbolActivosPagina.jsx` y `FichaActivo.jsx`: borrar
  planta/línea, «Retirar» con confirmación (muestra BORRADO/DADO_DE_BAJA y los `avisos`) y,
  para activos de baja, solo «Reactivar»
- [X] T028 [P] [US2] Ampliar `FE/modulos/activos/ArbolActivosPagina.test.jsx`: activo de baja
  solo ofrece «Reactivar»; los `avisos` de la retirada se muestran

**Punto de control**: V5–V9 del quickstart; pruebas de US2 en verde.

---

## Fase 5: Escenario 5 — Control de acceso (P1)

**Objetivo**: solo el administrador modifica; todos los roles consultan.

**Prueba independiente**: iniciar sesión como planificador e intentar crear un activo.

- [X] T029 [P] [US5] Prueba **HU-01-CA13** en `BT/activos/PermisosActivosTest.java`: con
  TECNICO, PLANIFICADOR y RESPONSABLE_FIABILIDAD, cada `POST`/`PUT`/`DELETE` de planta, línea,
  activo, reactivación, tipo, repuesto y vínculo → 403 `ACCESO_DENEGADO` y la BD no cambia;
  sin sesión → 401
- [X] T030 [P] [US5] Prueba **HU-01-CA14** en `BT/activos/PermisosActivosTest.java`: los
  cuatro roles obtienen 200 en `GET /api/activos/arbol`, `GET /api/activos/{id}`,
  `GET /api/tipos-activo` y `GET /api/repuestos`
- [X] T031 [US5] Revisar que todos los métodos de los cuatro controladores de
  `BE/activos/web/` llevan `@PreAuthorize` y que el frontend oculta los botones de edición
  si el rol no es `ADMIN_DATOS_MAESTROS` (prueba en `FE/modulos/activos/ArbolActivosPagina.test.jsx`)

**Punto de control**: V16–V17 del quickstart; `PermisosActivosTest` en verde.

---

## Fase 6: Escenario 3 — Tipos de activo (P2)

**Objetivo**: catálogo de tipos con nombre único y protegido si está en uso.

**Prueba independiente**: crear un tipo, asignarlo a un activo e intentar borrarlo.

- [X] T032 [P] [US3] Prueba **HU-01-CA8** en `BT/activos/CatalogoTest.java`: `POST` tipo →
  201 y aparece en `GET /api/tipos-activo` con `numActivos`; nombre repetido (sin distinguir
  mayúsculas ni espacios) → 409
- [X] T033 [P] [US3] Prueba **HU-01-CA9** en `BT/activos/CatalogoTest.java`: `DELETE` de un
  tipo usado por 2 activos → 409 «lo usan 2 activos»; tipo sin activos pero con checklist →
  409 «tiene un checklist asociado»; tipo libre → 204
- [X] T034 [US3] Crear `BE/activos/servicio/CatalogoService.java` (tipos: crear, renombrar,
  listar con `numActivos`, borrar con `flush` y traducción de la violación de integridad) y
  `BE/activos/web/TiposActivoController.java` (`/api/tipos-activo`)
- [X] T035 [US3] Crear `FE/modulos/activos/TiposActivoPagina.jsx` (`Table` con alta,
  edición y borrado) y conectarla a `/tipos-activo` en el mapa de `FE/App.jsx`

**Punto de control**: V10–V11 del quickstart; pruebas de US3 en verde.

---

## Fase 7: Escenario 4 — Catálogo de repuestos vinculado a cada activo (P2)

**Objetivo**: catálogo de repuestos, vínculos con activos y eliminación protegida.

**Prueba independiente**: crear dos repuestos, vincular uno a un activo y consultar la ficha.

- [X] T036 [P] [US4] Prueba **HU-01-CA10** en `BT/activos/CatalogoTest.java`:
  `PUT /api/activos/{id}/repuestos/{repuestoId}` dos veces → 204 y una sola entrada en
  `GET /api/activos/{id}/repuestos` y en la ficha
- [X] T037 [P] [US4] Prueba **HU-01-CA11** en `BT/activos/CatalogoTest.java`: repuesto con
  código `rd-6204 ` cuando existe `RD-6204` → 409; sin nombre o unidad → 400 con `campos`
- [X] T038 [P] [US4] Prueba **HU-01-CA12** en `BT/activos/CatalogoTest.java`: desvincular →
  204 y deja de figurar; el repuesto sigue en el catálogo
- [X] T039 [P] [US4] Prueba **HU-01-CA17** en `BT/activos/CatalogoTest.java`: con
  `UsoRepuestoVerificador` mockeado a `true` → `DELETE /api/repuestos/{id}` 409 «tiene
  consumos» y nada cambia
- [X] T040 [P] [US4] Prueba **HU-01-CA18** en `BT/activos/CatalogoTest.java`: verificador a
  `false` y repuesto vinculado a 2 activos → 200 `{activosAfectados: 2, avisos}`, el repuesto
  y sus vínculos desaparecen
- [X] T041 [US4] Añadir a `BE/activos/servicio/CatalogoService.java` repuestos (crear,
  editar, listar, eliminar) y vínculos (idempotente; 409 si el activo está de baja), y crear
  `BE/activos/web/RepuestosController.java` (`/api/repuestos`); las rutas
  `/api/activos/{id}/repuestos…` van en `ActivosController`
- [X] T042 [US4] Crear `FE/modulos/activos/RepuestosPagina.jsx` (`Table` con alta, edición y
  borrado, mostrando `avisos`), conectarla a `/repuestos` en `FE/App.jsx` y añadir en
  `FichaActivo.jsx` vincular (selector del catálogo) y desvincular
- [X] T043 [P] [US4] Crear `FE/modulos/activos/RepuestosPagina.test.jsx`: código duplicado
  visible, borrado con 409 y con aviso

**Punto de control**: V12–V15 del quickstart; pruebas de US4 en verde.

---

## Fase 8: Cierre y validación

- [X] T044 Ejecutar en contenedores el backend completo (incluido `ArquitecturaModularTest`:
  `activos` no depende de módulos de su derecha) y el frontend; todo en verde
- [X] T045 Recorrer `specs/001-jerarquia-activos-repuestos/quickstart.md` §3 (V1–V17) en el
  navegador y anotar las desviaciones en la guía o en la spec. Medir además los criterios de
  éxito: **SC-003** (cargar una planta con 200 activos de prueba y comprobar que
  `GET /api/activos/arbol` y el despliegue del árbol tardan < 2 s, con el tiempo de la pestaña
  Red del navegador) y **SC-001** (cronometrar el alta completa de un activo con tipo,
  ubicación y un repuesto vinculado: < 2 min); anotar los tiempos en el quickstart
- [X] T046 Recordar a Francisco en la PR lo que afecta a sus specs: los cambios de base común
  ya acordados el 2026-10-29 (reactivación, `DELETE /api/repuestos/{id}`, `cambiarEstado` no
  modifica activos DE_BAJA), que reactivar un activo con avería abierta lo deja operativo
  (caso límite de la spec), que `exigirNoDeBaja` da 409 (su `plan.md` de spec-006 dice 400) y
  que puede retirar los mocks de `ActivosService`
- [X] T047 Marcar el estado real de todas las tareas de este fichero, cambiar el `Estado` de
  `spec.md` a «Implementado» y abrir PR de `spec-001` → `main` con la trazabilidad
  criterio → tarea → prueba; espera la revisión de Francisco (principio VII)

---

## Estado de la implementación (2026-10-29)

- **Hechas**: T001–T044 (44/47). Pruebas en contenedores: backend 53/53 (32 nuevas de spec-001:
  `ActivosServiceTest` 5, `JerarquiaTest` 11, `CatalogoTest` 8, `PermisosActivosTest` 8) y
  frontend 18/18 (12 nuevas en `modulos/activos/`); `ArquitecturaModularTest` en verde; `vite
  build` y `oxlint` sin avisos en el código de spec-001.
- **Pendientes**: T045 (recorrido del quickstart en navegador y medición de SC-001/SC-003, con
  `docker compose up --build`), T046 y T047 (PR a `main`; sin commits por decisión del usuario).
- **Actualización tras `/speckit-converge` (2026-10-29)**: 45/50 hechas.
  - T045: parte de API hecha (V1–V17 17/17 por API; SC-003 árbol con 209 activos en ≤ 23 ms;
    alta por API ≈ 14 ms). **Abierta** hasta que el usuario anote las comprobaciones en navegador
    (`memoria/04-converge-spec-001.md` §3).
  - T046: hecha como aviso escrito en `memoria/cambios-base-comun-izan.md` (ficheros comunes,
    base común aceptada, E1 y retirada de mocks); se repetirá en la descripción de la PR.
  - T047: estado real marcado; **abierta** la PR (sin commits ni push por decisión del usuario)
    y el cambio de `Estado` de `spec.md`, que converge no puede tocar.
  - Convergencia: T048–T050 añadidas (Fase 9).
- **Cierre (2026-10-29)**: 50/50 hechas. T045: el usuario recorrió V1–V17 y N1–N10 en navegador
  con todo correcto (registro en `memoria/04-converge-spec-001.md`). T047: por decisión del
  usuario, fusión local `--no-ff` de `spec-001` en `main` (como las de 005/006/008) en lugar de
  PR; la base común va en un commit propio. Antes de subir, la `List` obsoleta de Ant Design de
  `FichaActivo.jsx` se cambió por una `Table`.
- **Actualización tras `/speckit-implement` de la Fase 9 (2026-10-29)**: 48/50 hechas (abiertas
  T045 y T047). Frontend 20/20 en Docker (+2 de T048).
  - T048: «Renombrar» de planta y línea en el árbol; la prueba destapó y se corrigió que
    `DialogoNombre` conservaba el valor anterior al reabrirse.
  - T049: resuelta **sin conflicto en lugar de unificar**: `spec-001` deja `FE/test/setup.js`
    como en `main` (el sustituto de `ResizeObserver` pasa a `FE/modulos/activos/entornoPruebas.js`,
    que importan sus pruebas) y en `FE/App.jsx` solo cambia dos líneas que spec-004 no toca (el
    import y la línea de `PaginaPendiente`); el mapa ruta → página está en el nuevo
    `FE/componentes/PaginaDeOpcion.jsx`. Fusión simulada con `git merge-file` contra
    `origin/spec-004`: 0 conflictos en ambos ficheros y `App.jsx` resultante válido.
  - T050: V11 (3 activos) y V15 (CNV-02 y mensaje real) corregidos en el quickstart.
- **Desviaciones respecto al plan** (sin efecto en contratos ni base común):
  - Ficheros añadidos no previstos: `BE/activos/servicio/ConAvisos.java` (resultado con
    `avisos`), `BT/activos/PruebaActivos.java` (base de las pruebas con usuarios y sustitutos de
    los verificadores), `FE/modulos/activos/comun.jsx` y `utilidades.js` (piezas compartidas).
  - La búsqueda de activos filtra en memoria sobre la consulta única con `JOIN FETCH` (escala de
    cientos de activos) en lugar de una consulta con filtros.
  - El borrado de tipos usa un `delete` directo en BD (`TipoActivoRepository.borrar`) para que la
    clave ajena del checklist dé 409 de forma fiable (T033).
  - `FE/test/setup.js` (fichero común, también lo toca spec-004) recibe un sustituto de
    `ResizeObserver`, que jsdom no implementa y usan `Tree` y `Popconfirm` de Ant Design.

## Dependencias y orden de ejecución

### Dependencias de fase

- **Fase 1**: sin dependencias.
- **Fase 2**: depende de la 1; bloquea las siguientes.
- **Fase 3 (US1)**: depende de la 2. Es el MVP.
- **Fase 4 (US2)**: depende de la 3 (necesita activos y controladores).
- **Fase 5 (US5)**: depende de que existan los endpoints que prueba (3, 4, 6 y 7); sus
  pruebas se pueden escribir antes y ampliarse.
- **Fase 6 (US3)**: depende de la 2; independiente de la 3 salvo `FE/App.jsx`.
- **Fase 7 (US4)**: depende de la 3 (vínculos con activos) y de la 6 (`CatalogoService`).
- **Fase 8**: depende de las fases 3–7.

### Dentro de cada fase

1. Pruebas del escenario (deben fallar).
2. Backend: repositorio → servicio → controlador.
3. Frontend: api → página → rutas → pruebas de componente.
4. Punto de control en verde antes de pasar.

### Oportunidades de paralelismo

- T002–T004 y T006 en paralelo; T008–T012, T020–T024, T029–T030, T032–T033 y T036–T040 en
  paralelo dentro de su fase.
- Backend y frontend de un mismo escenario en paralelo una vez fijados los DTO (T003, T015).
- US3 (fase 6) en paralelo con US1/US2 si se reparte el trabajo.

### Ejemplo de paralelismo (Escenario 1)

```text
T008 HU-01-CA1 · T009 HU-01-CA2 · T010 HU-01-CA3 · T011 HU-01-CA4 · T012 casos límite
→ T013 JerarquiaService → T014 controladores ‖ T015 FE/api/activos.js → T016–T018 → T019
```

## Estrategia de implementación

### MVP (Escenario 1 + servicios públicos)

1. Fases 1–2: fundamentos y métodos públicos de `ActivosService` (desbloquea a Francisco).
2. Fase 3: jerarquía y árbol.
3. **PARAR Y VALIDAR**: V1–V4 con `admin` en navegador + `JerarquiaTest` en verde.
4. Fases 4–7 por prioridad (P1: baja y permisos; P2: tipos y repuestos).
5. Fase 8: batería completa, quickstart y PR.

## Notas

- Ningún otro módulo usa los repositorios de `activos`: todo pasa por `ActivosService`
  (principio II).
- Mientras los verificadores sean provisionales (siempre `true`), retirar un activo siempre
  lo da de baja y ningún repuesto se puede borrar; es el comportamiento conservador previsto
  en la base común, y las pruebas cubren los dos caminos con `@MockitoBean`.
- Las lecturas de contador (`/api/activos/{id}/lecturas`) son de spec-002 y no forman parte de
  estas tareas.

---

## Fase 9: Convergencia

Añadida por `/speckit-converge` el 2026-10-29 (registro en `memoria/04-converge-spec-001.md`).
Responsable de las tres: **Izan Ruzafa**; revisión: **Francisco Torres** (T049, conjunta).

- [X] T048 Añadir en `FE/modulos/activos/ArbolActivosPagina.jsx` la acción «Renombrar» de
  planta y de línea (solo administrador, `DialogoNombre` con el nombre actual) y
  `renombrarPlanta`/`renombrarLinea` en `FE/api/activos.js`; el backend
  (`PUT /api/plantas/{id}`, `PUT /api/lineas/{id}`) ya existe; prueba Vitest en
  `ArbolActivosPagina.test.jsx` según FR-001 (partial)
- [X] T049 Unificar con spec-004 los ficheros comunes `FE/App.jsx` (mapa `PAGINAS` de spec-001
  + ruta `/mis-ordenes/:id` aparte; quitar `RUTAS_IMPLEMENTADAS`) y `FE/test/setup.js` (un solo
  sustituto de `ResizeObserver`) al fusionar en `main`, según la propuesta de
  `memoria/cambios-base-comun-izan.md`; responsables Izan y Francisco, según plan: Estructura
  (`App.jsx` común) (partial)
- [X] T050 Corregir `specs/001-jerarquia-activos-repuestos/quickstart.md`: en V11 el tipo
  Compresor lo usan 3 activos (TST-01 de V1 también es Compresor), y en V15 vincular TST-R a un
  activo operativo (p. ej. CNV-02), porque TST-01 queda de baja en V7, según plan: Validación
  (partial)

---

## Fase 10: Pruebas del frontend sin errores no controlados (2026-11-12)

Añadida tras fusionar spec-003 en `main`: las 53 pruebas del frontend pasaban, pero Vitest
capturaba de forma intermitente `ReferenceError: window is not defined` (desde
`performWorkOnRootViaSchedulerTask` de React) atribuido a `FE/modulos/activos/FormularioActivo.test.jsx`
y `LecturasActivo.test.jsx`, y `docker compose --profile test run --rm frontend-test` salía con
código 1. Rama `spec-001-pruebas-intermitentes`. Responsable: **Izan Ruzafa**; revisor:
**Francisco Torres**.

- [X] T051 Eliminar los errores no controlados intermitentes de las pruebas de `FE/modulos/activos/`
  - **Causa**: `message.*` de Ant Design (avisos de éxito, error y `avisos` del servidor) se pinta
    en una raíz de React propia que `cleanup()` de Testing Library no desmonta, y cada aviso se
    cierra solo con un temporizador de 3 s. Si el fichero de pruebas termina antes de esos 3 s, el
    cierre programa un render que se ejecuta con jsdom ya desmontado. Por eso es intermitente:
    depende de lo que tarde cada fichero con todos los workers en paralelo.
  - **Corrección** (solo en ficheros del módulo `activos`; componentes sin cambios):
    - `entornoPruebas.js`: nuevo `cerrarMensajes()`, que si hay avisos los cierra con
      `message.destroy()` dentro de `act` y espera a que la lista `.ant-message` desaparezca del
      DOM. Como jsdom aplica las clases de animación pero nunca emite `transitionend`, se emite a
      mano sobre los avisos en su animación de salida (lo que haría el navegador).
    - `afterEach(cerrarMensajes)` en `FormularioActivo`, `LecturasActivo`, `ArbolActivosPagina` y
      `RepuestosPagina.test.jsx` (las cuatro muestran avisos).
    - Esperas al estado final de cada prueba: recargas simuladas (`lecturas`, `detalleActivo`,
      `repuestos`) y avisos de éxito no comprobados («Activo dado de baja.», «Repuesto RD-6204
      eliminado.»), y la carga inicial de lecturas en CA6 y en la prueba del activo de baja.
    - Sin `dangerouslyIgnoreUnhandledErrors`, `onUnhandledError`, consola silenciada ni tiempos de
      espera mayores. No se tocan `test/setup.js`, `App.jsx`, `vite.config.js`, `Layout` ni el tema.
  - **Cifras (Docker)**:
    - antes: 2 de 8 pasadas con exit 1 (1 error cada una, de `FormularioActivo.test.jsx`); en la
      sesión de la fusión de spec-003 fueron 3 de 4;
    - después: 0 de 10 pasadas con exit 1 (53/53 en todas), sin avisos `act` nuevos (4, los de
      `Layout.test.jsx`, como antes); backend 131/131; `oxlint` sin avisos en `modulos/activos`.
  - **Aviso**: los módulos `planes` y `ordenes` también usan `message` en sus pruebas; no han dado
    errores en las 10 pasadas, pero el mismo `cerrarMensajes()` les serviría si aparecieran.

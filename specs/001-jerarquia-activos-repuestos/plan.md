# Plan técnico: Jerarquía de activos y catálogo de repuestos

**Identificador**: spec-001 · **Rama**: `spec-001` · **Fecha**: 2026-10-29 ·
**Responsable**: Izan Ruzafa

**Entrada**: `specs/001-jerarquia-activos-repuestos/spec.md` (clarificado el 2026-10-29) ·
constitución v1.2.0 · base común `specs/000-base-comun/` (plan, `research.md` R1–R15,
`data-model.md` §«activos», `contracts/00`, `contracts/01-activos.md`,
`servicios-entre-modulos.md`, actualizados el 2026-10-29 con la reactivación, la eliminación de
repuestos y las interfaces de conteo).

**Nota**: este plan solo concreta la base común y no la contradice (principio VIII). No hay
`research.md`, `data-model.md` ni `contracts/` propios: no queda ningún «NEEDS CLARIFICATION»
y todo lo técnico está resuelto en `specs/000-base-comun/` (R1–R15); las decisiones de
implementación propias del módulo están en §«Decisiones técnicas».

> **Actualización 2026-11-21 (analyze final, `memoria/03-analyze-spec-001-v2.md`)**: las
> implementaciones provisionales que cita este plan (`OrdenesAbiertasDeActivo` y
> `PlanesActivosDeActivo` a 0, y los verificadores de uso a `true`) ya son las reales de
> spec-002, 003, 005 y 006, y las pruebas no dependen de ellas. El texto se conserva como la
> decisión que se tomó en su momento.

## Resumen

Datos maestros de la planta: árbol planta › línea › activo con alta, edición, traslado, baja,
borrado y reactivación de activos; catálogos de tipos de activo y de repuestos, y vínculo
repuesto–activo. Además, implementar los métodos públicos de `ActivosService` de los que ya
dependen spec-002…008 (sobre todo 004, 005, 006 y 008 de Francisco, que hoy usan mocks).

Enfoque: el módulo `activos` ya tiene entidades, repositorios vacíos y la firma de
`ActivosService` (Fase 0). Se añaden servicios de dominio (`JerarquiaService`,
`CatalogoService`), se implementa `ActivosService`, cuatro controladores bajo los prefijos del
contrato 01, dos interfaces de conteo nuevas (`OrdenesAbiertasDeActivo`,
`PlanesActivosDeActivo`) con su implementación provisional en `ordenes` y `planes`, y en el
frontend las páginas `/activos`, `/tipos-activo` y `/repuestos` en `modulos/activos/`.

## Contexto técnico

Heredado de la base común; nada nuevo:

- **Lenguaje/versión**: Java 21; JavaScript con JSX / Node 24.
- **Dependencias principales**: Spring Boot 4.0.x (Web, Data JPA, Security, Validation);
  React 19, Vite, Ant Design (`Tree`, `Table`, `Form`, `Modal`, `Drawer`), React Router.
- **Almacenamiento**: PostgreSQL 16; **sin migraciones nuevas**: `planta`, `linea`,
  `tipo_activo`, `activo`, `activo_repuesto` y `repuesto` ya existen en `V1__esquema_base.sql`.
  La unicidad sin distinguir mayúsculas de los nombres (clarify Q5) la comprueba el servicio;
  las restricciones `UNIQUE` exactas de V1 se mantienen como red de seguridad.
- **Pruebas**: JUnit 5 + Spring Boot Test + MockMvc contra `db-test` (`PruebaIntegracion`);
  Vitest + React Testing Library. Id del criterio `HU-01-CAm` en el nombre (R6). Solo en
  contenedores (R15).
- **Plataforma objetivo**: `docker compose up --build`; navegador en `http://localhost:8080`.
- **Objetivos de rendimiento**: árbol de una planta con 200 activos en < 2 s (SC-003): una sola
  consulta con `JOIN FETCH` de tipo, línea y planta y montaje del árbol en memoria; sin N+1.
- **Restricciones**: una zona horaria (`Europe/Madrid`, bean `Clock`) para `fechaAlta` y
  `fechaBaja`; sin stock ni compras.
- **Escala/alcance**: 1–2 plantas, decenas de líneas, cientos de activos; 26 endpoints REST,
  3 páginas; ~15 ficheros backend y ~8 frontend.

## Comprobación de la constitución

*Puerta obligatoria (flujo de trabajo, punto 3). Referencia: constitución v1.2.0.*

| Principio | Cómo lo cumple spec-001 | Antes | Después |
|---|---|---|---|
| I. Idioma español | DTOs, mensajes («el código ya existe», «el activo está de baja», «lo usan N activos»), textos de UI y comentarios en español; rutas del contrato 01 | ✅ | ✅ |
| II. Pila obligatoria | Spring Boot dentro del módulo `activos`; React + Ant Design; sin dependencias nuevas. `activos` no usa ningún otro módulo salvo `usuarios`: lo que necesita de `planes`, `ordenes`, `averias` y `ejecucion` llega por interfaces definidas en `activos` (inversión de dependencia, R9) | ✅ | ✅ |
| III. Capas | Controladores solo validan entrada (`@Valid`), aplican `@PreAuthorize` y delegan; reglas (unicidad normalizada, baja/borrado, solo lectura de baja, avisos) en los servicios; repositorios solo consultan | ✅ | ✅ |
| IV. SDD | Spec clarificada → plan → tareas → código; criterios `HU-01-CA1…CA18` trazados a endpoints y pruebas | ✅ | ✅ |
| V. Pruebas por criterio | Cada CA con al menos una prueba JUnit o Vitest con el id en el nombre; ejecutadas en contenedores | ✅ | ✅ |
| VI. Seguridad por roles | `@PreAuthorize("hasRole('ADMIN_DATOS_MAESTROS')")` en las escrituras e `isAuthenticated()` en las lecturas; 403/401 del manejador común; el frontend oculta los botones de edición a los demás roles | ✅ | ✅ |
| VII. Trabajo trazable | Todo el trabajo en la rama `spec-001`; PR revisada por Francisco antes de `main` | ✅ | ✅ |
| VIII. Base común | Sin entidades ni migraciones nuevas. Los cambios de base común que pide el clarify (reactivación, `DELETE /api/repuestos/{id}`, interfaces de conteo) ya están en `specs/000-base-comun/` y **Francisco los aceptó** el 2026-10-29 (junto con la regla de `cambiarEstado`, §5) | ✅ | ✅ |

**Resultado**: puerta superada sin incumplimientos; no hay tabla de complejidad que justificar.

### Coherencia con la base común

| Punto | Base común | spec-001 |
|---|---|---|
| Endpoints y roles | `contracts/01-activos.md` §Plantas y líneas, Activos, Tipos, Repuestos | Se implementan todos, con los errores 400/404/409 del contrato. Las lecturas de contador (§«Lecturas») son de spec-002 y no se tocan |
| DTOs | `ActivoResumen`, `ActivoDetalle`, `RepuestoDto` | Mapeo exacto (records); `avisos` solo donde el contrato lo indica |
| Entidades | `data-model.md` §«Módulo activos» (ya en V1) | Se usan tal cual; códigos normalizados `trim` + mayúsculas; nombres solo con `trim` |
| Transiciones | (nuevo)→OPERATIVO, →DE_BAJA, (borrado), DE_BAJA→OPERATIVO (001) | `crear`, `retirar`, `reactivar` en `JerarquiaService`; `fechaBaja` coherente con el `CHECK` de V1 |
| Servicios públicos | `obtener`, `exigirNoDeBaja`, `cambiarEstado`, `repuestoVinculado`, `repuestosDe`, `activosConUbicacion` | Implementación real; mismas firmas que la Fase 0 |
| Inversión de dependencia | `UsoActivoVerificador`, `UsoRepuestoVerificador`, `OrdenesAbiertasDeActivo`, `PlanesActivosDeActivo` | Se consumen como `List<…>` inyectadas; las dos de conteo se crean aquí con implementación provisional (0) en `ordenes` y `planes` |
| Avisos | `contracts/00` §4: `avisos: [...]` en la respuesta correcta | Baja con órdenes abiertas (CA6), cambio de tipo con planes activos (CA4), eliminación de repuesto vinculado (CA18) |
| Frontend | Rutas `/activos`, `/tipos-activo`, `/repuestos` ya en `menu.js` | Sustituyen a `PaginaPendiente` en esas tres rutas |

## Estructura del proyecto

### Documentación (esta spec)

```text
specs/001-jerarquia-activos-repuestos/
├── spec.md                       # ya existente (clarificado)
├── checklists/requirements.md    # ya existente
├── plan.md                       # ESTE fichero
├── quickstart.md                 # validación de la historia
└── tasks.md                      # /speckit-tasks (siguiente fase)
```

### Código fuente (a crear o modificar)

```text
backend/src/main/java/es/ua/si12/mantenimiento/activos/
├── dominio/…                             # ya existen (Fase 0); sin cambios
├── repositorio/ActivoRepository.java     # MODIFICA: consultas (árbol con JOIN FETCH, búsqueda, existe código, cuenta por tipo/línea)
├── repositorio/PlantaRepository.java     # MODIFICA: existsByNombreIgnoreCase…
├── repositorio/LineaRepository.java      # MODIFICA: por planta, existe nombre en planta, cuenta
├── repositorio/TipoActivoRepository.java # MODIFICA: existe nombre, listado con numActivos
├── repositorio/RepuestoRepository.java   # MODIFICA: existe código
├── servicio/ActivosService.java          # MODIFICA: implementa los métodos ya firmados
├── servicio/JerarquiaService.java        # NUEVO: plantas, líneas, activos (alta, edición, retirada, reactivación, árbol, búsqueda)
├── servicio/CatalogoService.java         # NUEVO: tipos, repuestos y vínculos
├── servicio/Normalizacion.java           # NUEVO: códigos (trim + mayúsculas) y nombres (trim)
├── servicio/OrdenesAbiertasDeActivo.java # NUEVO: interfaz de conteo (la implementa ordenes)
├── servicio/PlanesActivosDeActivo.java   # NUEVO: interfaz de conteo (la implementa planes)
└── web/
    ├── PlantasController.java            # NUEVO: /api/plantas y /api/lineas
    ├── ActivosController.java            # NUEVO: /api/activos (árbol, búsqueda, CRUD, reactivación, vínculos)
    ├── TiposActivoController.java        # NUEVO: /api/tipos-activo
    ├── RepuestosController.java          # NUEVO: /api/repuestos
    └── ActivosDtos.java                  # NUEVO: records de entrada y salida

backend/src/main/java/es/ua/si12/mantenimiento/ordenes/servicio/OrdenesAbiertasActivoOrdenes.java  # NUEVO: provisional (0) hasta spec-003
backend/src/main/java/es/ua/si12/mantenimiento/planes/servicio/PlanesActivosActivoPlanes.java      # NUEVO: provisional (0) hasta spec-002

backend/src/test/java/es/ua/si12/mantenimiento/activos/
├── JerarquiaTest.java                    # NUEVO: HU-01-CA1…CA7, CA15, CA16
├── CatalogoTest.java                     # NUEVO: HU-01-CA8…CA12, CA17, CA18
├── PermisosActivosTest.java              # NUEVO: HU-01-CA13, CA14
└── ActivosServiceTest.java               # NUEVO: métodos públicos que usan 002–008

frontend/src/api/activos.js               # NUEVO: llamadas del contrato 01
frontend/src/modulos/activos/
├── ArbolActivosPagina.jsx                # NUEVO: árbol + acciones del administrador
├── FichaActivo.jsx                       # NUEVO: Drawer con detalle y repuestos vinculados
├── FormularioActivo.jsx                  # NUEVO: Modal de alta/edición con errores por campo
├── TiposActivoPagina.jsx                 # NUEVO
├── RepuestosPagina.jsx                   # NUEVO
├── ArbolActivosPagina.test.jsx           # NUEVO: Vitest
├── FormularioActivo.test.jsx             # NUEVO: Vitest
└── RepuestosPagina.test.jsx              # NUEVO: Vitest
frontend/src/App.jsx                      # MODIFICA: las 3 rutas de spec-001 usan sus páginas
```

**Decisión de estructura**: se respetan los paquetes del plan común (`activos.servicio`,
`activos.web`, `modulos/activos`). `ActivosService` se mantiene como fachada pública para los
demás módulos y delega en `JerarquiaService`/`CatalogoService`, que solo usa el propio módulo.
`App.jsx` es común y también lo toca spec-004 (Francisco): el cambio se limita a un mapa
`ruta → página` para no pisar sus líneas.

## Decisiones técnicas

1. **Normalización** (HU-01-CA2, CA11; casos límite; clarify Q5): `Normalizacion.codigo(s)` =
   `trim` + mayúsculas, antes de buscar y de guardar (activos y repuestos).
   `Normalizacion.nombre(s)` = solo `trim`; la unicidad de nombres de planta, tipo y línea (esta
   dentro de su planta) se comprueba con `existsBy…IgnoreCase` sobre el valor recortado,
   excluyendo el propio id al editar → 409 `CONFLICTO` «ya existe…». Campos vacíos tras el
   `trim` → 400 `VALIDACION` con `campos` (CA3).
2. **Alta y edición de activo** (CA1, CA3, CA4): alta con estado OPERATIVO y `fechaAlta =
   ahora` (`Clock`). La edición permite cambiar nombre, tipo, línea (traslado, conserva
   historial) y ubicación; 409 si el activo está DE_BAJA (CA15). Si cambia el tipo y
   `PlanesActivosDeActivo` cuenta > 0, la respuesta lleva `avisos` («El activo tiene N planes
   activos: las próximas órdenes usarán el checklist del tipo nuevo») (clarify Q3).
3. **Retirada** (`DELETE /api/activos/{id}`; CA6, CA7; clarify Q1): 409 si ya está DE_BAJA. Si
   algún `UsoActivoVerificador` devuelve `true` **o el activo tiene lecturas de contador**
   (son historial del propio módulo), pasa a DE_BAJA con `fechaBaja = ahora` y la respuesta
   lleva `avisos` con las órdenes abiertas que cuenta `OrdenesAbiertasDeActivo` (si > 0). Si no,
   se borra (con sus vínculos de `activo_repuesto`) → `BORRADO`. Un activo EN_AVERIA también se
   puede dar de baja (transición de `data-model.md`).
4. **Activo de baja: solo lectura y reactivación** (CA15, CA16; clarify Q2): `PUT` del activo y
   `PUT`/`DELETE` de vínculos → 409 «El activo está dado de baja». `POST .../reactivacion` →
   OPERATIVO, `fechaBaja = null`; 409 si no está de baja.
5. **`cambiarEstado` y activos de baja** (acordada con Francisco el 2026-10-29 y anotada en
   `servicios-entre-modulos.md`; sin cambio de firma): `cambiarEstado` **no modifica** un activo DE_BAJA (lo deja igual y no lanza
   error). Motivo: con clarify Q1, una orden correctiva abierta de un activo de baja se puede
   cerrar, y spec-005/006 llamarían a `cambiarEstado(OPERATIVO)`, lo que lo reactivaría sin
   querer. Solo la reactivación del administrador saca un activo de la baja. Afecta a lo que
   esperan las pruebas de 005/006.
6. **Plantas y líneas** (CA5): `DELETE` de planta con líneas → 409 «tiene líneas»; de línea con
   activos (de cualquier estado, también de baja) → 409 «tiene activos: retírelos o muévalos».
7. **Tipos de activo** (CA8, CA9): listado con `numActivos` (cuenta agrupada en una consulta).
   `DELETE` con activos → 409 «lo usan N activos». Si el tipo no tiene activos pero sí checklist
   (FK de `checklist_item`, spec-002), la violación de integridad se traduce a 409 «el tipo
   tiene un checklist asociado» (se fuerza `flush` dentro del servicio para capturarla).
8. **Repuestos** (CA10–CA12, CA17, CA18; clarify Q4): vincular es idempotente (el `Set` y la PK
   compuesta evitan duplicados). `DELETE /api/repuestos/{id}`: si algún
   `UsoRepuestoVerificador` devuelve `true` → 409 «tiene consumos»; si no, se quitan sus
   vínculos, se borra y se responde `{activosAfectados, avisos}`. Con el verificador
   provisional de la Fase 0 (siempre `true`), hasta que spec-005 implemente el suyo **ningún
   repuesto se puede borrar**: comportamiento conservador previsto en la base común.
9. **Árbol y búsqueda** (CA1, CA14; SC-003): `GET /api/activos/arbol` devuelve todas las
   plantas y líneas (también las vacías) y todos los activos con su `estado`; una consulta con
   `JOIN FETCH` y agrupación en memoria, ordenado por nombre/código. `GET /api/activos` filtra
   por texto (código o nombre, sin distinguir mayúsculas), línea e `incluirBaja` (por defecto
   `false`), para spec-006 y 007.
10. **Métodos públicos** (servicios-entre-modulos): `obtener` (404 `NoEncontradoException`),
    `exigirNoDeBaja` (409 `ConflictoEstadoException`, como dice el contrato; spec-006 lo
    documenta como 400: se avisará a Francisco), `repuestoVinculado`, `repuestosDe` y
    `activosConUbicacion(plantaId, lineaId)` (filtros opcionales; incluye los de baja, porque
    el MTBF de spec-008 también los cuenta).
11. **Interfaces de conteo** (nuevas en la base común): `OrdenesAbiertasDeActivo.contar` y
    `PlanesActivosDeActivo.contar`, inyectadas como `List<…>` (suma de los resultados; lista
    vacía = 0). spec-001 crea una implementación provisional que devuelve 0 en `ordenes` y en
    `planes` (mismo patrón que `VerificadorUsoActivoOrdenes`); las reales llegan con spec-003 y
    spec-002 (Izan).
12. **Seguridad** (CA13, CA14): `@PreAuthorize` en cada método: `isAuthenticated()` en `GET`,
    `hasRole('ADMIN_DATOS_MAESTROS')` en el resto. Las pruebas de CA13 comprueban 403 y que no
    cambia nada en BD para técnico, planificador y responsable de fiabilidad.
13. **Frontend**:
    - `/activos`: `Tree` de Ant Design plegable por planta y línea (casos límite), etiqueta de
      estado en cada activo («En avería», «De baja»), interruptor «Mostrar dados de baja»
      (apagado por defecto; filtra en el cliente), buscador por código o nombre y `Drawer` con
      la ficha (planta, línea, tipo, ubicación, horas, fechas y repuestos vinculados).
    - Solo el administrador ve los botones: nueva planta/línea/activo, editar, retirar
      (confirmación; muestra el resultado BORRADO/DADO_DE_BAJA y los `avisos`), reactivar,
      vincular/desvincular repuestos. Con un activo de baja solo se ofrece «Reactivar».
    - `/tipos-activo` y `/repuestos`: `Table` con alta/edición en `Modal` y borrado con
      confirmación; errores con `message.error` y `campos` en el `Form`.
14. **Dependencias entre specs**: spec-001 no depende de otras specs, salvo de los verificadores,
    que hoy son provisionales. En las pruebas se usan `@MockitoBean` de `UsoActivoVerificador`,
    `UsoRepuestoVerificador` y las interfaces de conteo para cubrir los dos caminos (borrar /
    dar de baja, con y sin aviso).

## Trazabilidad (resumen; el detalle va en tasks.md)

| Criterio | Backend | Frontend |
|---|---|---|
| HU-01-CA1 | `POST` planta, línea y activo + `GET /arbol` | formularios y árbol |
| HU-01-CA2, CA11 | 409 código existente (normalizado) | error en el campo código |
| HU-01-CA3 | 400 `VALIDACION` con `campos` | errores por campo en `FormularioActivo` |
| HU-01-CA4 | `PUT /api/activos/{id}` + `avisos` si cambia el tipo | edición y aviso |
| HU-01-CA5 | 409 «tiene líneas» / «tiene activos» | mensaje al borrar |
| HU-01-CA6, CA7 | `DELETE` → DE_BAJA (+ `avisos`) o BORRADO | confirmación y resultado |
| HU-01-CA8, CA9 | tipos CRUD + 409 «lo usan N activos» | `TiposActivoPagina` |
| HU-01-CA10, CA12 | `PUT`/`DELETE .../repuestos/{repuestoId}` | ficha del activo |
| HU-01-CA13, CA14 | `@PreAuthorize`, 403 sin cambios | botones ocultos a no administradores |
| HU-01-CA15, CA16 | 409 si de baja; `POST .../reactivacion` | solo «Reactivar» en activos de baja |
| HU-01-CA17, CA18 | `DELETE /api/repuestos/{id}` (409 / `activosAfectados`) | `RepuestosPagina` |

## Validación

`quickstart.md` recoge los escenarios ejecutables (arranque, pruebas en contenedores,
recorrido con `admin` y con `planificador` sobre los datos de ejemplo, incluido PRN-03 «de
baja», y comprobaciones API con curl). Ningún «NEEDS CLARIFICATION» queda pendiente.

## Seguimiento de complejidad

No hay incumplimientos de la constitución que justificar.

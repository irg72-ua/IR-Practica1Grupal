# Cambios de base común y ficheros comunes tocados por Izan

Registro para Francisco Torres de los cambios que hace Izan Ruzafa fuera de sus módulos
(principio VIII y revisión cruzada del principio VII). Más reciente arriba.

## 2026-11-05 · spec-002 · Implementación: lo que afecta a Francisco (T058)

Rama `spec-002`, sin commit todavía.

- **Servicios reales para spec-005**: `PlanesService.registrarEjecucion` y
  `LecturasContadorService.registrar` ya están implementados (mismas firmas que la Fase 0;
  `registrar` sigue devolviendo `void`). Cuando spec-002 entre en `main` se pueden retirar sus
  `@MockitoBean`. Comportamiento que verán sus pruebas:
  - `registrar` rechaza con **400** una lectura menor que la última (mensaje «El contador no
    puede disminuir.», `campos.valorHoras`), con más de 2 decimales o de más de 9.999.999 h, y
    con **409** si el activo está de baja. Una lectura igual a la última se acepta.
  - `registrarEjecucion(planId, fecha, horas)`: fija `fechaUltimaEjecucion`; en planes por
    horas, `horasUltimaEjecucion = horas` o, si llega `null`, las horas actuales del activo.
    Funciona aunque el activo esté de baja.
- **Planes de un activo de baja**: siguen ACTIVO pero en suspenso (`suspendido=true`), no salen
  en `planesActivos()` y vuelven solos al reactivar el activo (ya aceptado en el clarify).
- **Ficheros comunes del frontend**:
  - `FE/componentes/PaginaDeOpcion.jsx`: dos líneas nuevas en `PAGINAS` (`/planes` y
    `/checklists`) y sus dos `import`.
  - **No** se ha tocado `Layout.jsx`, el tema global, `App.jsx`, `menu.js` ni `test/setup.js`.
- **Pendiente U1** (analyze de spec-002): sigue sin acordar el método de lectura por id en
  `UsuariosService`. Mientras tanto, `GET /api/activos/{id}/lecturas` devuelve `usuario: {id}`
  y la ficha muestra «Usuario n.º id».

## 2026-11-05 · spec-002 · Clarify (ACEPTADO por Francisco y aplicado)

Origen: `memoria/02-clarify-spec-002.md` (Q1 y Q3). Aplicado sin commit todavía.

- `data-model.md`: los planes ACTIVO de un activo `DE_BAJA` quedan en suspenso (no generan
  órdenes, no se modifican ni activan, sí se desactivan; se reanudan al reactivar); valor
  calculado `suspendido`; límites de `intervalo` (1–3.650 días o 1–100.000 h),
  `duracionEstimadaHoras` (≤ 40, 2 decimales) y `LecturaContador.valorHoras` (≤ 9.999.999,
  2 decimales, igual a la última se acepta).
- `contracts/02-planes.md`: 409 «activo de baja» en `PUT /api/planes/{id}` y campo
  `suspendido` en `PlanDto`.
- `contracts/servicios-entre-modulos.md`: `PlanesService.planesActivos()` excluye los planes de
  activos `DE_BAJA`.
- **Efecto en spec-005 (Francisco)**: una `lecturaHoras` del cierre fuera de esos límites se
  rechaza igual que una lectura suelta; `registrarEjecucion` sigue funcionando aunque el activo
  esté de baja (la orden abierta se puede cerrar).

## 2026-10-29 · spec-001 · Ficheros comunes del frontend (T046/T049) — RESUELTO SIN CONFLICTO

**Actualización (T049)**: en lugar de pedir a spec-004 que cambie, `spec-001` se ha adaptado
para que la fusión sea automática:

- `frontend/src/test/setup.js`: `spec-001` ya **no lo modifica** (queda como en `main`); su
  sustituto de `ResizeObserver` está en `frontend/src/modulos/activos/entornoPruebas.js`, que
  importan solo sus pruebas y que no hace nada si el global ya existe. Al fusionar se queda el
  bloque que añade spec-004.
- `frontend/src/App.jsx`: `spec-001` solo cambia dos líneas que spec-004 no toca (el import de
  `PaginaPendiente` → `PaginaDeOpcion` y la línea que la pinta dentro del `map`). El mapa
  ruta → página vive en el nuevo `frontend/src/componentes/PaginaDeOpcion.jsx`.
- Comprobado con `git merge-file` (base `main`, `spec-001` y `origin/spec-004`): **0
  conflictos** en los dos ficheros; el `App.jsx` resultante conserva las rutas de spec-004
  (`/mis-ordenes`, `/mis-ordenes/:id`, `RUTAS_IMPLEMENTADAS`) y usa `PaginaDeOpcion` para el
  resto.
- Opcional para más adelante (no bloquea): spec-004 podría añadir `'/mis-ordenes'` a `PAGINAS`
  de `PaginaDeOpcion.jsx` y quitar `RUTAS_IMPLEMENTADAS`; dejaría una línea por ruta en un solo
  sitio.

### Situación original (registro)

**Aviso**: spec-001 (rama `spec-001`, sin commit todavía) y spec-004 (rama `origin/spec-004`)
modifican **los mismos dos ficheros comunes de formas distintas**. Al fusionar la segunda rama
en `main` habrá conflicto.

| Fichero | spec-001 (Izan) | spec-004 (Francisco) |
|---|---|---|
| `frontend/src/App.jsx` | Mapa `PAGINAS = { ruta → componente }`; el `map` de `OPCIONES_MENU` pinta la página del mapa o `PaginaPendiente` | `RUTAS_IMPLEMENTADAS = new Set(['/mis-ordenes'])`, dos `<Route>` explícitas (`/mis-ordenes` y `/mis-ordenes/:id`) y filtra esas rutas del `map` |
| `frontend/src/test/setup.js` | Sustituto de `ResizeObserver` (lo usan `Tree` y `Popconfirm`) | El mismo sustituto (`rc-table`), con otro comentario |

**Propuesta** (para que cada spec añada una línea y no haya más conflictos):

1. `App.jsx`: quedarse con el mapa `PAGINAS` de spec-001 para todas las rutas del menú y
   añadir aparte solo las rutas que **no** están en el menú (hoy `/mis-ordenes/:id`; mañana
   `/ejecucion/ordenes/:id` de spec-005):

   ```jsx
   const PAGINAS = {
     '/activos': ArbolActivosPagina,
     '/tipos-activo': TiposActivoPagina,
     '/repuestos': RepuestosPagina,
     '/mis-ordenes': MisOrdenesPagina,
   }
   // …dentro del <Route> con Layout, después del map de OPCIONES_MENU:
   <Route
     path="/mis-ordenes/:id"
     element={
       <RutaProtegida roles={['TECNICO']}>
         <MisOrdenDetalle />
       </RutaProtegida>
     }
   />
   ```

   Con esto sobra `RUTAS_IMPLEMENTADAS` y la ruta explícita de `/mis-ordenes` (los roles salen
   de `OPCIONES_MENU`, igual que ahora).
2. `setup.js`: dejar **un solo** bloque `if (!window.ResizeObserver) { … }`, con el comentario
   «jsdom tampoco implementa ResizeObserver y Ant Design lo usa (Tree, Popconfirm, tablas…)»,
   y quitar el duplicado.
3. Quien fusione en segundo lugar resuelve el conflicto así; el otro lo revisa en la PR.
   Comprobación: `docker compose --profile test run --rm frontend-test` en verde (hoy 18/18 en
   `spec-001`).

Tarea de seguimiento: T049 de `specs/001-jerarquia-activos-repuestos/tasks.md` (hecha: ver la
actualización de arriba).

## 2026-10-29 · spec-001 · Base común (ACEPTADO por Francisco el 2026-10-29)

- `specs/000-base-comun/data-model.md`: transición DE_BAJA → OPERATIVO (reactivación,
  HU-01-CA16), `fechaBaja` vuelve a nulo; un activo de baja es de solo lectura (HU-01-CA15) y
  su baja no cancela órdenes abiertas (HU-01-CA6); un repuesto solo se elimina sin consumos y
  arrastra sus vínculos (HU-01-CA17/CA18).
- `specs/000-base-comun/contracts/01-activos.md`: `POST /api/activos/{id}/reactivacion`,
  `DELETE /api/repuestos/{id}`, `avisos` en `PUT`/`DELETE` de activos y 409 en vínculos de
  activos de baja.
- `specs/000-base-comun/contracts/servicios-entre-modulos.md`: interfaces
  `OrdenesAbiertasDeActivo` (la implementará spec-003) y `PlanesActivosDeActivo` (spec-002),
  y regla de `ActivosService.cambiarEstado`: **no modifica un activo DE_BAJA** (afecta a
  spec-005 y spec-006).
- Avisado el 2026-10-29 (E1 de `memoria/03-analyze-spec-001.md`, cerrado): su
  `specs/006-reporte-averias/plan.md` dice que `exigirNoDeBaja` da 400; la base común y la
  implementación de spec-001 dan **409**.
- Para Francisco: `ActivosService` ya está implementado en `spec-001`; cuando entre en `main`
  puede retirar los `@MockitoBean` de `ActivosService` de 004/005/006/008.

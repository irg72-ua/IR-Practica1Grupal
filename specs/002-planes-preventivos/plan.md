# Plan técnico: Planes de mantenimiento preventivo

**Identificador**: spec-002 · **Rama**: `spec-002` · **Fecha**: 2026-11-05 ·
**Responsable**: Izan Ruzafa

**Entrada**: `specs/002-planes-preventivos/spec.md` (clarificado el 2026-11-05) ·
constitución v1.2.0 · base común `specs/000-base-comun/` (plan, `research.md` R1–R15,
`data-model.md` §«activos» y §«planes», `contracts/00`, `contracts/01-activos.md` §«Lecturas
de contador», `contracts/02-planes.md` y `servicios-entre-modulos.md`, actualizados el
2026-11-05 con los cambios del clarify que aceptó Francisco).

**Nota**: este plan solo concreta la base común y no la contradice (principio VIII). Igual que
spec-001, no tiene `research.md`, `data-model.md` ni `contracts/` propios: no queda ningún
«NEEDS CLARIFICATION» y todo lo técnico está resuelto en `specs/000-base-comun/`. Las
decisiones de implementación propias del módulo están en §«Decisiones técnicas». Los puntos
que podrían tocar la base común están en §«Cambios de base común».

> **Actualización 2026-11-21 (analyze final, `memoria/03-analyze-spec-002-v2.md`)**: los
> verificadores que este plan llama provisionales (de spec-001, 003 y 006) ya son los reales, y
> los `@MockitoBean` que cita para spec-005 se retiraron al integrar (`memoria/integracion-main.md`
> §7, R1). El texto se conserva como la decisión que se tomó en su momento.

## Resumen

Planes de mantenimiento preventivo por activo, con periodicidad por tiempo (días) o por horas
de uso; lecturas del contador de horas de cada activo; y checklist ordenado por tipo de activo.
Además, se implementan los métodos públicos de los que dependen otras specs:
`PlanesService.planesActivos`, `proximaIntervencion` y `registrarEjecucion` (spec-003 y
spec-005), `ChecklistService.checklistVigente` (spec-003) y `LecturasContadorService.registrar`
(spec-005). También las implementaciones reales de **`PlanesActivosDeActivo`** y de
**`UsoActivoVerificador`** del módulo `planes`, que hoy son provisionales (de spec-001).

Enfoque: el módulo `planes` ya tiene las entidades (`PlanPreventivo`, `ChecklistItem`), los
repositorios vacíos y las firmas de `PlanesService`/`ChecklistService` (Fase 0). Las tablas
existen en `V1__esquema_base.sql` y los datos de ejemplo PL-1…PL-9 y los checklists de los 3
tipos ya están en `V1_1__datos_ejemplo.sql`. Se añaden consultas, servicios, dos controladores
(`/api/planes`, `/api/checklists`) y uno de lecturas dentro de `activos`
(`/api/activos/{id}/lecturas`). En el frontend, las páginas `/planes` y `/checklists` y una
sección «Horas de uso» en la ficha de activo de spec-001.

## Contexto técnico

Heredado de la base común; nada nuevo:

- **Lenguaje/versión**: Java 21; JavaScript con JSX / Node 24.
- **Dependencias principales**: Spring Boot 4.0.x (Web, Data JPA, Security, Validation);
  React 19, Vite, Ant Design 6 (`Card`, `Table`, `Tag`, `Statistic`, `Form`, `Modal`,
  `Segmented`, `InputNumber`, `DatePicker`, `Select`, `Switch`, iconos de `@ant-design/icons`),
  React Router. **Sin dependencias nuevas** (el reordenado del checklist se hace con botones
  subir/bajar, sin librería de arrastrar y soltar).
- **Almacenamiento**: PostgreSQL 16; **sin migraciones nuevas**. `plan_preventivo`,
  `checklist_item` y `activo_lectura_contador` ya existen en V1, con sus `CHECK` (intervalo
  > 0, duración > 0, coherencia TIEMPO/HORAS, lectura ≥ 0). Los máximos del clarify Q3 los
  comprueba el servicio; `numeric(10,2)` admite 9.999.999,99 y basta.
- **Pruebas**: JUnit 5 + Spring Boot Test + MockMvc contra `db-test` (`PruebaIntegracion`:
  cada prueba crea sus datos y se revierte); Vitest + React Testing Library. Id del criterio
  `HU-02-CAm` en el nombre de cada prueba (R6). Solo en contenedores (R15).
- **Plataforma objetivo**: `docker compose up --build`; navegador en `http://localhost:8080`.
- **Objetivos de rendimiento**: crear un plan en < 2 min (SC-001: un formulario y cero pasos
  extra). `GET /api/planes?activoId=` y `planesActivos()` hacen una consulta con
  `JOIN FETCH` del activo (y del tipo para spec-003), sin N+1.
- **Restricciones**: fechas con el `Clock` común (`Europe/Madrid`); días naturales (Supuestos
  de la spec).
- **Escala/alcance**: decenas de planes y de puntos de checklist; 13 endpoints REST (6 de
  planes, 5 de checklist y 2 de lecturas); 2 páginas nuevas y una sección en la ficha de activo;
  unos 12 ficheros de backend y 8 de frontend.

## Comprobación de la constitución

*Puerta obligatoria (flujo de trabajo, punto 3). Referencia: constitución v1.2.0.*

| Principio | Cómo lo cumple spec-002 | Antes | Después |
|---|---|---|---|
| I. Idioma español | DTOs, mensajes («el activo está dado de baja», «el contador no puede disminuir», «el intervalo máximo es 3.650 días»), textos de UI y comentarios en español; rutas de los contratos 01 y 02 | ✅ | ✅ |
| II. Pila obligatoria | Spring Boot en los módulos `planes` y `activos` (lecturas); React + Ant Design; sin dependencias nuevas. `planes` usa `activos` solo a través de `ActivosService` (grafo R9: `activos ← planes`). `activos` no conoce `planes`: el conteo y el verificador llegan por las interfaces de `activos` | ✅ | ✅ |
| III. Capas | Los controladores validan (`@Valid`), aplican `@PreAuthorize` y delegan. Las reglas (límites, suspensión, referencia de horas, reordenado) están en los servicios. Los repositorios solo hacen consultas | ✅ | ✅ |
| IV. SDD | Spec clarificada → plan → tareas → código. Criterios `HU-02-CA1…CA22` trazados a endpoints y pruebas | ✅ | ✅ |
| V. Pruebas por criterio | Cada CA tiene al menos una prueba JUnit o Vitest con su id en el nombre; se ejecutan en contenedores | ✅ | ✅ |
| VI. Seguridad por roles | `hasRole('PLANIFICADOR')` en todos los endpoints de planes y checklists, incluidas las consultas (clarify Q5). `hasAnyRole('PLANIFICADOR','TECNICO')` en las lecturas. 403/401 los da el manejador común. El menú ya limita `/planes` y `/checklists` al planificador | ✅ | ✅ |
| VII. Trabajo trazable | Todo en la rama `spec-002`; PR revisada por Francisco antes de entrar en `main` | ✅ | ✅ |
| VIII. Base común | Sin entidades ni migraciones nuevas. Los cambios del clarify (suspensión, 409 en `PUT`, `suspendido`, límites, filtro de `planesActivos`) ya están en `specs/000-base-comun/`, **aceptados por Francisco** el 2026-11-05. No se cambia ninguna firma pública. Queda **pendiente de acordar** un método de lectura nuevo en `UsuariosService` (analyze U1), que no se aplica hasta que Francisco lo acepte | ✅ | ✅ (con U1 pendiente) |

**Resultado**: puerta superada sin incumplimientos; no hay tabla de complejidad que justificar.

### Coherencia con la base común

| Punto | Base común | spec-002 |
|---|---|---|
| Endpoints y roles | `contracts/02-planes.md` (planes y checklist) y `contracts/01-activos.md` §«Lecturas» | Se implementan todos, con sus errores 400/404/409 y `avisos` |
| DTOs | `PlanEntrada`, `PlanDto` (con `suspendido`), `PuntoDto`, lectura `{fechaHora, valorHoras, usuario}` | Mapeo exacto con records |
| Entidades | `data-model.md` §«Módulo planes» y `LecturaContador` (ya en V1) | Se usan tal cual. Valores calculados (`proximaFecha`, `proximasHoras`, `horasRestantes`, `suspendido`) sin guardar |
| Estados | Plan `ACTIVO`/`INACTIVO`; suspendido = ACTIVO con activo `DE_BAJA` | Desactivación y activación. La suspensión no se guarda: cambia sola al dar de baja o reactivar el activo |
| Servicios públicos | `planesActivos()` (excluye activos `DE_BAJA`), `proximaIntervencion`, `registrarEjecucion`, `checklistVigente`, `LecturasContadorService.registrar` | Implementación real con las mismas firmas que la Fase 0 |
| Inversión de dependencia | `PlanesActivosDeActivo.contar`, `UsoActivoVerificador.tieneDatosAsociados` | Sustituyen a las provisionales de spec-001 (0 y `true`) |
| Avisos | `contracts/00` §4 | `POST /api/planes` si el tipo del activo no tiene checklist (casos límite) |
| Frontend | Rutas `/planes` y `/checklists` ya en `menu.js` (solo PLANIFICADOR) | Una línea por ruta en `PaginaDeOpcion.jsx`; `App.jsx` no cambia |

## Estructura del proyecto

### Documentación (esta spec)

```text
specs/002-planes-preventivos/
├── spec.md                       # ya existente (clarificado)
├── checklists/requirements.md    # ya existente
├── plan.md                       # ESTE fichero
├── quickstart.md                 # validación de la historia
└── tasks.md                      # /speckit-tasks (siguiente fase)
```

### Código fuente (a crear o modificar)

```text
backend/src/main/java/es/ua/si12/mantenimiento/planes/
├── dominio/…                                 # ya existen (Fase 0); sin cambios
├── repositorio/PlanPreventivoRepository.java # MODIFICA: por activo (JOIN FETCH), activos no de baja, contar ACTIVO, existe por activo
├── repositorio/ChecklistItemRepository.java  # MODIFICA: vigentes por tipo ordenados, máxima posición
├── servicio/PlanesService.java               # MODIFICA: implementa los métodos públicos ya firmados
├── servicio/GestionPlanesService.java        # NUEVO: crear, modificar, desactivar, activar, listar por activo, detalle
├── servicio/ChecklistService.java            # MODIFICA: checklistVigente + añadir, modificar, retirar, reordenar
├── servicio/ReglasPlan.java                  # NUEVO: límites del clarify Q3 y validación de PlanEntrada
├── servicio/PlanesActivosActivoPlanes.java   # MODIFICA: implementación real (cuenta planes ACTIVO)
├── servicio/VerificadorUsoActivoPlanes.java  # MODIFICA: implementación real (¿tiene algún plan?)
└── web/
    ├── PlanesController.java                 # NUEVO: /api/planes
    ├── ChecklistsController.java             # NUEVO: /api/checklists
    └── PlanesDtos.java                       # NUEVO: PlanEntrada, PlanDto, PuntoDto, PuntoEntrada

backend/src/main/java/es/ua/si12/mantenimiento/activos/
├── repositorio/ActivoRepository.java         # MODIFICA: lectura con bloqueo (findByIdParaActualizar)
├── servicio/LecturasContadorService.java     # MODIFICA: implementación real + listar lecturas
└── web/LecturasController.java               # NUEVO: /api/activos/{id}/lecturas

backend/src/test/java/es/ua/si12/mantenimiento/planes/
├── PruebaPlanes.java                         # NUEVO: utilidades (activo, tipo, plan) como PruebaActivos
├── PlanesTiempoHorasTest.java                # NUEVO: HU-02-CA1…CA4, CA9, CA11, CA17, CA19, CA20
├── LecturasContadorTest.java                 # NUEVO: HU-02-CA5, CA6, CA15, CA16, CA18
├── ChecklistTest.java                        # NUEVO: HU-02-CA7, CA8
├── EstadoPlanesTest.java                     # NUEVO: HU-02-CA10, CA13, CA14
├── PermisosPlanesTest.java                   # NUEVO: HU-02-CA12, CA21, CA22
└── ServiciosPublicosPlanesTest.java          # NUEVO: planesActivos, registrarEjecucion, contar, verificador, checklistVigente

frontend/src/api/planes.js                    # NUEVO: llamadas de los contratos 02 y 01 §Lecturas
frontend/src/modulos/planes/
├── PlanesPagina.jsx                          # NUEVO: selector de activo + tarjetas/tabla de planes
├── FormularioPlan.jsx                        # NUEVO: Modal de alta y edición (tiempo/horas)
├── ChecklistsPagina.jsx                      # NUEVO: selector de tipo + lista ordenada editable
├── utilidades.js                             # NUEVO: textos de próxima intervención y etiquetas de estado
├── PlanesPagina.test.jsx                     # NUEVO: Vitest
├── FormularioPlan.test.jsx                   # NUEVO: Vitest
└── ChecklistsPagina.test.jsx                 # NUEVO: Vitest
frontend/src/modulos/activos/LecturasActivo.jsx       # NUEVO: sección «Horas de uso» de la ficha (PLAN y TEC)
frontend/src/modulos/activos/LecturasActivo.test.jsx  # NUEVO: Vitest
frontend/src/modulos/activos/FichaActivo.jsx          # MODIFICA: incluye LecturasActivo para PLAN y TEC
frontend/src/componentes/PaginaDeOpcion.jsx           # MODIFICA: dos líneas (/planes y /checklists)
```

**Decisión de estructura**: se respetan los paquetes del plan común (`planes.servicio`,
`planes.web`, `modulos/planes`). Las lecturas viven en `activos` porque son una colección de
`Activo` (`data-model.md`, R12). `PlanesService` y `ChecklistService` siguen siendo la fachada
pública que usan 003 y 005; la gestión que solo usa el controlador va en
`GestionPlanesService`. `PaginaDeOpcion.jsx` es el punto de enganche común que acordó spec-001
con spec-004: se añade una línea por ruta y no se toca `App.jsx`.

## Decisiones técnicas

1. **Alta de plan** (HU-02-CA1, CA3, CA4; casos límite): `ActivosService.exigirNoDeBaja`
   (409). Un activo `EN_AVERIA` sí admite planes. TIEMPO exige `fechaInicio` (puede estar en el
   pasado) y deja `horasReferencia` nula. HORAS ignora la `fechaInicio` y toma
   `horasReferencia = activo.horasUso`. Estado ACTIVO. Si `checklistVigente(tipo)` está vacío,
   la respuesta 201 lleva `avisos` («El tipo X no tiene checklist: las órdenes no tendrán
   comprobaciones»).
2. **Validación y límites** (CA2, CA17; clarify Q3), en `ReglasPlan` → 400 `VALIDACION` con
   `campos`:
   - `descripcion` no vacía (≤ 255); `tipoPeriodicidad` y `prioridad` obligatorios.
   - `intervalo` se recibe como `BigDecimal` para detectar decimales. Si llegara como `int`,
     Jackson convertiría 1,5 en 1 en silencio. Debe ser entero, de 1 a 3.650 si TIEMPO y de 1
     a 100.000 si HORAS.
   - `duracionEstimadaHoras` > 0, ≤ 40 y con 2 decimales como máximo.
   - Un valor no numérico rompe el JSON → 400 «formato no válido» del manejador común (el
     formulario usa `InputNumber` y no lo permite).
3. **Próxima intervención** (FR-002, FR-003, SC-002): `PlanesService.proximaIntervencion`
   aplica las fórmulas de `data-model.md`. `horasRestantes` puede ser negativa: el plan está
   vencido y la UI muestra «vencido hace N h». Se calcula al leer, así que una lectura nueva o
   un cambio de intervalo se reflejan al momento (CA9, CA15).
4. **Lecturas de contador** (CA5, CA6, CA18; FR-004; clarify Q2), en
   `LecturasContadorService.registrar(activoId, horas, usuario)`:
   - Bloquea la fila del activo (`SELECT … FOR UPDATE`) para que dos lecturas simultáneas no se
     salten la regla «≥ última».
   - 409 si el activo está de baja.
   - 400 si la lectura es menor que `horasUso` («el contador no puede disminuir»), si pasa de
     9.999.999 o si tiene más de 2 decimales.
   - Una lectura igual se acepta.
   - Añade la `LecturaContador` (`fechaHora = ahora`, usuario) y pone `horasUso = valor`.

   El controlador la usa con `usuarioActual()`, y spec-005 la llama al cerrar. `GET` devuelve
   las lecturas más recientes primero, con `usuario: {id, nombre}`; el nombre sale de
   `UsuariosService.obtener(id)` (U1, aplicado el 2026-11-19; ver §«Cambios de base común»). La
   validación numérica de la lectura vive en `activos`, no en `ReglasPlan` (grafo R9).
5. **Modificación de plan** (CA9, CA19, CA20; FR-007; clarify Q4):
   - `PUT` con `PlanEntrada` sin `activoId`; 409 si el activo del plan está de baja (CA13).
   - Paso a HORAS: `horasReferencia = activo.horasUso` y `fechaInicio = null`.
   - Paso a TIEMPO: `fechaInicio` obligatoria y `horasReferencia = null`. Así se cumple el
     `CHECK` de V1.
   - Si sigue en HORAS, `horasReferencia` y `horasUltimaEjecucion` no cambian.
   - Al **cambiar la periodicidad** (a TIEMPO o a HORAS) se descarta `horasUltimaEjecucion`
     (`null`), como hace `GestionPlanesService.modificar`: si se conservara, un plan
     HORAS → TIEMPO → HORAS seguiría contando desde la ejecución antigua y no desde las horas
     actuales del activo, como pide HU-02-CA19. `fechaUltimaEjecucion` se conserva siempre
     (T061, 2026-11-19).
   - No se toca ninguna orden: `planes` no conoce `ordenes`, y la orden guarda su copia de
     prioridad, duración y descripción.
6. **Estados y suspensión** (CA10, CA13, CA14; FR-009; clarify Q1):
   - `POST …/desactivacion` → INACTIVO, siempre permitido (también con el activo de baja);
     idempotente.
   - `POST …/activacion` → ACTIVO; 409 si el activo está de baja.
   - `suspendido = estado == ACTIVO && activo.estado == DE_BAJA` se calcula en el `PlanDto`.
   - `planesActivos()` filtra en la consulta `estado = ACTIVO AND activo.estado <> DE_BAJA`.
     Así, al reactivar el activo sus planes vuelven a entrar solos y, si su fecha ya pasó,
     spec-003 los trata como vencidos.
7. **Ejecución** (`registrarEjecucion(planId, fecha, horasActivo)`; CA16; clarify Q2):
   `fechaUltimaEjecucion = fecha`. Si el plan es HORAS, `horasUltimaEjecucion = horasActivo` y,
   si es nula, las `horasUso` actuales del activo. Funciona aunque el activo esté de baja (una
   orden abierta se puede cerrar, HU-01-CA6). No registra la lectura: eso lo hace spec-005 con
   `LecturasContadorService.registrar` en la misma transacción
   (`servicios-entre-modulos.md` §Transacciones).
8. **Checklist** (CA7, CA8; FR-005, FR-006):
   - Añadir: `posicion = máx(vigentes) + 1`.
   - Modificar: cambia texto y crítico en el sitio. Las órdenes ya tienen su copia
     (`orden_checklist`), así que no les afecta (SC-003).
   - Retirar (`DELETE`): `vigente = false` y las posiciones de los vigentes se renumeran
     1…n.
   - Reordenar (`PUT …/orden`): la lista debe contener exactamente los ids vigentes del tipo
     (si no, 400 «faltan o sobran puntos»); se reasigna `posicion` = 1…n.
   - Un punto de otro tipo → 404. Un tipo sin puntos → `[]`.
   - `checklistVigente(tipoId)` devuelve los vigentes por posición (spec-003).
9. **Implementación real de las interfaces de spec-001** (pedido expreso):
   - `PlanesActivosActivoPlanes.contar(activoId)` = número de planes ACTIVO del activo (estén
     o no suspendidos). Lo usa el aviso de HU-01-CA4 al cambiar el tipo.
   - `VerificadorUsoActivoPlanes.tieneDatosAsociados(activoId)` = ¿existe algún plan del
     activo, ACTIVO o INACTIVO? Un plan es historial, así que retirar el activo lo da de baja y
     no lo borra (HU-01-CA6/CA7). Antes devolvía siempre `true`; ahora un activo sin planes,
     órdenes, averías ni lecturas sí se puede borrar, mientras 003 y 006 no impongan lo
     contrario con sus verificadores, que aún son provisionales.
   - Se adapta lo necesario en las pruebas de spec-001 que dependían del `true` provisional
     (usan `@MockitoBean` y no deberían cambiar; se comprobará al ejecutarlas).
10. **Consultas** (CA11): `GET /api/planes?activoId=` (obligatorio, 404 si el activo no
    existe; incluye activos de baja para ver sus planes suspendidos) ordena ACTIVO antes que
    INACTIVO y luego por próxima intervención. `GET /api/planes/{id}` añade el checklist
    vigente del tipo del activo (CA7).
11. **Seguridad** (CA12, CA21, CA22; clarify Q5): `@PreAuthorize("hasRole('PLANIFICADOR')")`
    en **todos** los métodos de `PlanesController` y `ChecklistsController`, incluidos los
    `GET`. `hasAnyRole('PLANIFICADOR','TECNICO')` en `LecturasController`. Las pruebas
    comprueban el 403 y que la BD no cambia.
12. **Frontend** (interfaz más cuidada, como pidió el usuario tras spec-001):
    - `/planes`:
      - `Select` con búsqueda de activos (`GET /api/activos?incluirBaja=true`) y cabecera
        `Card` del activo (estado, horas de uso con `Statistic`, tipo).
      - Cada plan en una `Card` con `Tag` de color: verde Activo, gris Inactivo, naranja
        «Suspendido: activo de baja».
      - Icono de calendario o reloj según la periodicidad, y la próxima intervención («en 3
        días», «vencido hace 2 días», «faltan 250 h» con una barra `Progress`).
      - Acciones: editar, desactivar, activar. Si el activo está de baja, solo «desactivar».
    - `FormularioPlan`: `Segmented` Tiempo/Horas que muestra la fecha de inicio o el aviso «se
      tomarán N h como referencia»; `InputNumber` enteros para el intervalo con el máximo según
      el tipo, y duración con 2 decimales y máximo 40; errores por campo con `campos`.
    - `/checklists`: `Select` de tipo; lista numerada con icono de punto crítico (`Tag` rojo),
      botones subir/bajar, edición en línea y retirada con confirmación.
    - Ficha de activo (spec-001): sección «Horas de uso» para PLAN y TEC, con las horas
      actuales, un formulario de lectura (sin él si el activo está de baja) y la tabla de
      últimas lecturas. Diseño responsive (`Row`/`Col` con `xs`/`md`).
13. **Dependencias entre specs**: spec-002 depende de spec-001 (ya en `main`). spec-003 y
    spec-005 consumen sus servicios. Al quedar implementados, Francisco puede quitar en spec-005
    el `@MockitoBean` de `PlanesService` y `LecturasContadorService` cuando lo fusione (se le
    avisará; no le obliga a nada).

## Cambios de base común

**U1 (analyze), aceptado por Francisco el 2026-11-19 y aplicado**: `UsuariosService` tiene un
método de lectura `obtener(Long id): Usuario` (404 si no existe) para el campo `usuario` de
`GET /api/activos/{id}/lecturas`, porque `LecturaContador` solo guarda el `usuarioId`. Está en
`servicios-entre-modulos.md` (fila nueva de `usuarios`, base común) y registrado en
`memoria/cambios-base-comun-izan.md`. No cambia ninguna firma existente ni afecta a las specs de
Francisco. El endpoint devuelve `usuario: {id, nombre}` (T060).

Para comprobar que existe el tipo de activo en el checklist (§8), `planes` usa el método
público ya existente `CatalogoService.tipos()` de `activos`: no es un cambio de base común.

Del clarify no queda nada pendiente: todos los cambios que pedía (409 en `PUT /api/planes/{id}`, `suspendido`
en `PlanDto`, filtro de `planesActivos()`, suspensión de los planes de un activo de baja y
límites numéricos) se aplicaron el 2026-11-05 tras el acuerdo con Francisco. Recibir el
`intervalo` como número decimal para detectar decimales (§2) es un detalle interno: el JSON
del contrato no cambia. Si al implementar surge algo más, se apuntará aquí como **pendiente de
acordar con Francisco** antes de aplicarlo.

## Trazabilidad (resumen; el detalle va en tasks.md)

| Criterio | Backend | Frontend |
|---|---|---|
| HU-02-CA1, CA4 | `POST /api/planes` (TIEMPO con fecha de inicio; HORAS con referencia = `horasUso`) | `FormularioPlan` y próxima intervención en `PlanesPagina` |
| HU-02-CA2, CA17 | 400 `VALIDACION` con `campos` (`ReglasPlan`) | errores por campo y límites en los `InputNumber` |
| HU-02-CA3 | 409 `exigirNoDeBaja` | mensaje de error; sin botón «Nuevo plan» en activos de baja |
| HU-02-CA5, CA6, CA18 | `POST /api/activos/{id}/lecturas` (≥ última, máximos) | `LecturasActivo` |
| HU-02-CA15, CA16 | cálculo al leer; `registrarEjecucion` con lectura o `horasUso` | horas restantes en las tarjetas |
| HU-02-CA7, CA8 | `/api/checklists/...` (añadir, modificar, retirar, reordenar); `checklistVigente` | `ChecklistsPagina` |
| HU-02-CA9, CA19, CA20 | `PUT /api/planes/{id}` (cambio de tipo y referencia; órdenes intactas) | edición |
| HU-02-CA10 | `POST …/desactivacion`, `…/activacion` | botones y etiqueta de estado |
| HU-02-CA11 | `GET /api/planes?activoId=` | tarjetas de planes |
| HU-02-CA13, CA14 | `suspendido`, 409 en `PUT`/activación, filtro en `planesActivos()` | etiqueta «Suspendido» y acciones limitadas |
| HU-02-CA12, CA21, CA22 | `@PreAuthorize` PLANIFICADOR / PLANIFICADOR+TECNICO; 403 sin cambios | menú y sección de lecturas por rol |
| HU-01-CA4, CA6/CA7 (de spec-001) | `PlanesActivosActivoPlanes`, `VerificadorUsoActivoPlanes` reales | aviso al cambiar el tipo (ya existe) |

## Validación

`quickstart.md` recoge los escenarios ejecutables: arranque, pruebas en contenedores,
recorrido con `planificador` y `tecnico1` sobre los datos de ejemplo (PL-1…PL-9, CMP-01 con
el plan por horas a 40 h y PRN-03 de baja con PL-9) y comprobaciones de API con curl. No queda
ningún «NEEDS CLARIFICATION».

## Seguimiento de complejidad

No hay incumplimientos de la constitución que justificar.

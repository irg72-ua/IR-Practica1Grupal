# Plan técnico: Generación automática y reajuste de órdenes de trabajo

**Identificador**: spec-003 · **Rama**: `spec-003` · **Fecha**: 2026-11-12 ·
**Responsable**: Izan Ruzafa · **Revisor**: Francisco Torres

**Entrada**: `specs/003-generacion-ordenes-trabajo/spec.md` (clarificado el 2026-11-12) ·
constitución v1.2.0 · base común `specs/000-base-comun/` (plan, `research.md` R7, R8, R9, R11,
`data-model.md` §«Módulo ordenes», §PlanPreventivo y §4.3–4.4 de datos de ejemplo,
`contracts/00`, `contracts/03-ordenes.md` y `servicios-entre-modulos.md`) · servicios reales de
spec-002 ya en `main` (`PlanesService.planesActivos()`, `proximaIntervencion()`,
`ChecklistService.checklistVigente()`).

**Nota**: este plan solo concreta la base común y no la contradice (principio VIII), salvo en
los cambios **B1–B6** del clarify, que se dan por aceptados de forma **provisional**: el plan se
diseña como si estuvieran aplicados, pero `specs/000-base-comun/` no se toca hasta el acuerdo
con Francisco (§«Cambios de base común pendientes de acuerdo con Francisco» y Fase 7 de
`tasks.md`). Igual que spec-001 y spec-002, no tiene `research.md`, `data-model.md` ni
`contracts/` propios: no queda ningún «NEEDS CLARIFICATION»; las decisiones de implementación
están en §«Decisiones técnicas».

> **Actualización 2026-11-21 (analyze final, `memoria/03-analyze-spec-003-v2.md`)**: B1–B6 y
> BC1 ya no son provisionales: Francisco los aceptó el 2026-11-12 y están aplicados en la base
> común (Fase 7, T050). Las implementaciones provisionales que cita el resumen (0 y `true`) son
> hoy las reales. El texto se conserva como la decisión que se tomó en su momento.

## Resumen

Generación diaria (y manual) de órdenes preventivas a partir de los planes activos, con
asignación automática al técnico de menor ocupación; consulta semanal de órdenes y de la carga
de cada técnico; reajuste de fecha, técnico y duración de las órdenes pendientes; y
cancelación con motivo. Además se implementan los métodos públicos de `OrdenesService` que
usan otras specs (`crearCorrectiva` para 006, `obtener`, `marcarEnCurso` y `marcarCompletada`
para 005, `cerradasDeActivo` para 007) y las implementaciones reales de
**`OrdenesAbiertasDeActivo`** y del **`UsoActivoVerificador`** del módulo `ordenes`, que hoy
son provisionales (0 y `true`).

Enfoque: la entidad `OrdenTrabajo` (con su checklist incrustado), `EstadoOrden`, `TipoOrden`,
la tabla `orden_trabajo`, el índice `ux_orden_plan_abierta` y los datos de ejemplo OT-a…OT-f ya
existen (Fase 0). Se añaden un repositorio propio de gestión, los servicios de generación,
carga y reajuste, un programador `@Scheduled`, el controlador `/api/ordenes` y, en el
frontend, la página `/ordenes` («Órdenes y carga»).

## Contexto técnico

Heredado de la base común; nada nuevo:

- **Lenguaje/versión**: Java 21; JavaScript con JSX / Node 24.
- **Dependencias principales**: Spring Boot 4.0.x (Web, Data JPA, Security, Validation,
  `@Scheduled` de Spring Context); React 19, Vite, Ant Design 6 (`Card`, `Table`, `Tag`,
  `Progress`, `Statistic`, `DatePicker` semanal, `Segmented`, `Modal`, `Select`, `InputNumber`,
  `Alert`, `Popconfirm`, `Badge`, `Tooltip`, iconos de `@ant-design/icons`), React Router, dayjs
  (ya lo trae Ant Design). **Sin dependencias nuevas.**
- **Almacenamiento**: PostgreSQL 16; **sin migraciones nuevas**. `orden_trabajo`,
  `orden_checklist` y `ux_orden_plan_abierta` existen en V1. El máximo de 40 h de la duración
  (B6) lo comprueba el servicio; no hace falta `CHECK` nuevo.
- **Pruebas**: JUnit 5 + Spring Boot Test + MockMvc contra `db-test` (`PruebaIntegracion`:
  cada prueba crea sus datos y se revierte; **sin datos de ejemplo**, R6); una prueba de
  concurrencia sin transacción de prueba, que limpia lo que crea. Vitest + React Testing
  Library. Id del criterio `HU-03-CAn` en el nombre de cada prueba. **Solo en contenedores**
  (R15).
- **Reloj**: el `Clock` común (`comun/ClockConfig`, `Europe/Madrid`, R7). Las pruebas de
  `ordenes` lo sustituyen por un reloj fijo: **hoy = miércoles 2026-11-11** (semana lunes
  2026-11-09 – domingo 2026-11-15; hoy + 7 = 2026-11-18).
- **Plataforma objetivo**: `docker compose up --build`; navegador en `http://localhost:8080`.
  El contenedor `backend` tiene `APP_GENERACION_AUTOMATICA=true`; `backend-test`, `false`.
- **Objetivos de rendimiento**: reasignar y ver la carga actualizada en < 30 s (SC-003: una
  petición `PATCH` y una `GET …/carga`). La carga semanal se calcula con **una** consulta
  agregada (`GROUP BY tecnico`); la generación hace una consulta de carga por semana
  afectada, no por orden.
- **Restricciones**: semana de lunes a domingo; días naturales; fechas con el `Clock` común.
- **Escala/alcance**: decenas de planes y de órdenes abiertas por semana, 3–10 técnicos;
  6 endpoints REST; 1 página nueva con 4 componentes; unos 12 ficheros de backend y 10 de
  frontend.

## Comprobación de la constitución

*Puerta obligatoria (flujo de trabajo, punto 3). Referencia: constitución v1.2.0.*

| Principio | Cómo lo cumple spec-003 | Antes | Después |
|---|---|---|---|
| I. Idioma español | DTOs, mensajes («la orden ya está cerrada», «el activo está dado de baja», «no es un técnico activo», «la fecha debe estar entre hoy y dentro de 365 días»), avisos de sobrecarga, textos de UI y comentarios en español | ✅ | ✅ |
| II. Pila obligatoria | Spring Boot en el módulo `ordenes`; React + Ant Design; sin dependencias nuevas. `ordenes` usa solo `planes` (`PlanesService`, `ChecklistService`), `activos` (`ActivosService`) y `usuarios` (`UsuariosService`), hacia la izquierda del grafo R9. `activos` sigue sin conocer `ordenes`: el conteo y el verificador llegan por sus interfaces | ✅ | ✅ |
| III. Capas | Controlador: `@Valid`, `@PreAuthorize`, delega. Reglas (horizonte, prioridad, ocupación, desempates, sobrecarga, límites, estados, activo de baja) en servicios. Repositorio: solo consultas (incluida la inserción con `ON CONFLICT`) | ✅ | ✅ |
| IV. SDD | Spec clarificada → plan → tareas → código. Criterios `HU-03-CA1…CA25` trazados a endpoints y pruebas | ✅ | ✅ |
| V. Pruebas por criterio | Cada CA tiene al menos una prueba JUnit o Vitest con su id en el nombre; fronteras (7 días, 50 h) con reloj fijo; concurrencia y «sin técnico activo» con pruebas propias; todo en contenedores | ✅ | ✅ |
| VI. Seguridad por roles | `hasRole('PLANIFICADOR')` en todos los métodos de `OrdenesController` (también los `GET`); 403 a TEC, RESPONSABLE_FIABILIDAD y ADMIN_DATOS_MAESTROS (CA13). La ejecución programada no pasa por la capa web | ✅ | ✅ |
| VII. Trabajo trazable | Rama `spec-003`; PR revisada por Francisco; el commit de base común (B1–B6) va aparte y **después** del de spec-003, como en spec-002 | ✅ | ✅ |
| VIII. Base común | Sin entidades ni migraciones nuevas; no cambia ninguna firma pública existente. B1–B6 se diseñan como aceptados **provisionalmente** y quedan **pendientes de acuerdo con Francisco**; no se aplican en `specs/000-base-comun/` hasta entonces (Fase 7) | ✅ | ✅ (con B1–B6 pendientes) |

**Resultado**: puerta superada sin incumplimientos; no hay tabla de complejidad que justificar.

### Coherencia con la base común

| Punto | Base común | spec-003 |
|---|---|---|
| Endpoints y roles | `contracts/03-ordenes.md` §«Gestión de órdenes y carga» | Se implementan los 6, con 400/404/409 y `avisos` (más B2, B5, B6) |
| DTOs | `OrdenResumen`, `OrdenDetalle` (compartidos con 004–007) | Mismo JSON más `activoDeBaja` (B3). Ver decisión 13 sobre el fichero Java |
| Entidad | `OrdenTrabajo` + `PuntoChecklistOrden` (V1) | Se usa tal cual (ya tiene todos los setters). `activoDeBaja` se calcula, no se guarda |
| Prioridad | preventiva → plan; correctiva → gravedad | Igual (clarify Q1); nunca se edita |
| Carga | suma de PENDIENTE/EN_CURSO de la semana ÷ capacidad | Igual, **sin** las PENDIENTE de activos `DE_BAJA` (B1) |
| Generación | R8: `@Scheduled` 06:00 + endpoint manual, idempotente por R11 | Igual; `app.generacion.automatica` ya existe en `application.yml` |
| Reloj | R7: `Clock` común | Inyectado en todos los servicios de `ordenes`; fijo en pruebas |
| Servicios consumidos | `planesActivos()`, `proximaIntervencion(plan)`, `checklistVigente(tipoId)`, `tecnicosActivos()`, `ActivosService.obtener` | Se usan tal cual; ninguna firma nueva |
| Servicios publicados | `crearCorrectiva`, `obtener`, `marcarEnCurso`, `marcarCompletada`, `cerradasDeActivo` | Implementación real con las firmas de la Fase 0 (`marcarEnCurso` con el 409 de B4) |
| Inversión de dependencia | `OrdenesAbiertasDeActivo.contar`, `UsoActivoVerificador` | Sustituyen a los provisionales (0 y `true`) |
| Frontend | Ruta `/ordenes` («Órdenes y carga», solo PLANIFICADOR) ya en `menu.js` | Una entrada en `PaginaDeOpcion.jsx` |

## Estructura del proyecto

### Documentación (esta spec)

```text
specs/003-generacion-ordenes-trabajo/
├── spec.md                       # ya existente (clarificado)
├── checklists/requirements.md    # ya existente
├── plan.md                       # ESTE fichero
├── quickstart.md                 # validación de la historia
└── tasks.md                      # /speckit-tasks
```

### Código fuente (a crear o modificar)

```text
backend/src/main/java/es/ua/si12/mantenimiento/ordenes/
├── dominio/…                                   # ya existen (Fase 0); sin cambios
├── repositorio/OrdenTrabajoRepository.java     # SIN CAMBIOS (lo modifica spec-004; ver decisión 13)
├── repositorio/GestionOrdenesRepository.java   # NUEVO: Repository<OrdenTrabajo, Long> con las consultas de 003
├── servicio/OrdenesService.java                # MODIFICA: implementa los métodos públicos ya firmados
├── servicio/GeneracionOrdenesService.java      # NUEVO: generar() (manual y programada)
├── servicio/AsignacionTecnicos.java            # NUEVO: ocupación, desempates y acumulado de la ejecución
├── servicio/CargaService.java                  # NUEVO: carga semanal por técnico
├── servicio/GestionOrdenesService.java         # NUEVO: listar, detalle, reajustar, cancelar
├── servicio/ReglasOrden.java                   # NUEVO: límites de Q3 (fecha, duración, petición vacía)
├── servicio/GeneracionProgramada.java          # NUEVO: @Scheduled 06:00 + @EnableScheduling, condicional
├── servicio/OrdenesAbiertasActivoOrdenes.java  # MODIFICA: implementación real
├── servicio/VerificadorUsoActivoOrdenes.java   # MODIFICA: implementación real
└── web/
    ├── OrdenesController.java                  # NUEVO: /api/ordenes
    └── OrdenesDtos.java                        # NUEVO: entradas y salidas de 003 (ver decisión 13)

backend/src/test/java/es/ua/si12/mantenimiento/ordenes/
├── RelojFijoPruebas.java                       # NUEVO: @TestConfiguration con el Clock fijo (2026-11-11)
├── PruebaOrdenes.java                          # NUEVO: @Import(RelojFijoPruebas) y utilidades
├── GeneracionOrdenesTest.java                  # NUEVO: CA1–CA4, CA14, CA19–CA21, CA24, CA25, checklist copiado
├── AsignacionCargaTest.java                    # NUEVO: CA5, CA15–CA17, empates, «sin técnico activo», correctivas
├── ConcurrenciaGeneracionTest.java             # NUEVO: dos generaciones a la vez → una orden, sin 500
├── CargaReajusteTest.java                      # NUEVO: CA6–CA10, CA18, CA23
├── EstadoOrdenesTest.java                      # NUEVO: CA11, CA12, CA22
├── PermisosOrdenesTest.java                    # NUEVO: CA13
├── GeneracionProgramadaTest.java               # NUEVO: el programador existe solo con la propiedad a true
└── ServiciosPublicosOrdenesTest.java           # NUEVO: crearCorrectiva, obtener, marcarEnCurso/Completada, cerradasDeActivo, contar, verificador

frontend/src/api/ordenes.js                     # NUEVO: llamadas de contracts/03 §Gestión
frontend/src/modulos/ordenes/
├── OrdenesPagina.jsx                           # NUEVO: semana, generar, carga, lista/semana
├── CargaTecnicos.jsx                           # NUEVO: tarjetas con barra de ocupación por técnico
├── VistaSemana.jsx                             # NUEVO: columnas lunes–domingo con las órdenes
├── ReajusteOrden.jsx                           # NUEVO: Modal de fecha, técnico y duración
├── CancelarOrden.jsx                           # NUEVO: Modal con motivo
├── utilidades.js                               # NUEVO: colores de prioridad y de ocupación, semana
├── entornoPruebas.js                           # NUEVO: ResizeObserver local (no toca test/setup.js)
├── OrdenesPagina.test.jsx                      # NUEVO
├── CargaTecnicos.test.jsx                      # NUEVO
├── ReajusteOrden.test.jsx                      # NUEVO
└── CancelarOrden.test.jsx                      # NUEVO
frontend/src/componentes/PaginaDeOpcion.jsx     # MODIFICA: 2 líneas (import y '/ordenes')
```

### Ficheros comunes y riesgo de conflicto con spec-004 (Francisco)

| Fichero | ¿Lo toca spec-003? | ¿Lo toca spec-004 (rama `origin/spec-004`)? | Medida |
|---|---|---|---|
| `frontend/src/componentes/PaginaDeOpcion.jsx` | Sí: 1 import + 1 entrada `'/ordenes'` | No (su rama es anterior; al fusionar añadirá su línea `'/mis-ordenes'`) | Líneas distintas: fusión sin conflicto (como spec-001/002) |
| `frontend/src/App.jsx` | **No** | Sí | Ninguna |
| `frontend/src/test/setup.js` | **No** (sustituto de `ResizeObserver` en `modulos/ordenes/entornoPruebas.js`) | Sí (añade `ResizeObserver`) | Ninguna |
| `frontend/src/componentes/menu.js`, `Layout.jsx`, tema global | **No** (`/ordenes` ya está en el menú) | No | Ninguna |
| `BE/ordenes/repositorio/OrdenTrabajoRepository.java` | **No** | Sí (consultas de «mis órdenes») | spec-003 usa su propio `GestionOrdenesRepository` |
| `BE/ordenes/web/OrdenResumen.java`, `OrdenDetalle.java` | **No** (no crea esos ficheros) | Sí (los crea) | spec-003 usa `OrdenesDtos` con el mismo JSON; unificar al fusionar 004 (decisión 13) |
| `BE/ordenes/servicio/OrdenesService.java` | Sí (implementa los métodos) | No | Ninguna |
| `BE/comun/ClockConfig.java`, `application.yml`, `docker-compose.yml` | **No** | No | Ninguna |

## Decisiones técnicas

1. **Generación** (`GeneracionOrdenesService.generar()`; HU-03-CA1–CA4, CA19–CA21, CA24, CA25;
   FR-001, FR-002, FR-010; clarify Q3–Q5). Un único método `@Transactional`, que usan el
   endpoint manual y el programador:
   - `hoy = LocalDate.now(clock)`. Recorre `planesService.planesActivos()` (ya excluye
     INACTIVO y los **en suspenso**, CA4/CA21) y calcula `proximaIntervencion(plan)`.
   - TIEMPO: entra si `fecha ≤ hoy + 7` (frontera incluida, CA19). `fechaProgramada =
     max(fecha, hoy)` (vencido → hoy, CA20).
   - HORAS: entra si `horasRestantes ≤ 50` (frontera incluida, CA19).
     `fechaProgramada = hoy` (CA2, CA20, CA24).
   - Para cada plan, **antes** de mirar el horizonte, comprueba si ya tiene orden PENDIENTE o
     EN_CURSO (una sola consulta de los `plan_id` abiertos para toda la ejecución). Si la
     tiene, lo salta y lo cuenta en `planesConOrdenAbierta`, esté o no en el horizonte (CA3,
     CA25). La orden existente no se toca (Q5). `planesRevisados` = número de planes que
     devolvió `planesActivos()`.
   - Copia del plan: activo, descripción, **prioridad** (fija, Q1), duración. Copia del
     checklist: `checklistVigente(activo.tipo.id)` → `PuntoChecklistOrden(posicion, texto,
     critico)`. `fechaCreacion = LocalDateTime.now(clock)`.
   - Registrar una lectura **no** llama a la generación (Q5): `activos` no conoce `ordenes`.
   - Respuesta: `{ordenesCreadas:[OrdenResumen], planesRevisados, planesConOrdenAbierta,
     avisos}` (B5).
2. **Concurrencia** (generación manual y diaria a la vez; R8, R11). Además de la consulta
   previa, la inserción se hace con una sentencia nativa en `GestionOrdenesRepository`:
   `INSERT INTO orden_trabajo (…) VALUES (…) ON CONFLICT (plan_id) WHERE estado IN
   ('PENDIENTE','EN_CURSO') DO NOTHING RETURNING id`. Si la otra transacción ya creó la orden
   del plan, PostgreSQL espera a que termine y no devuelve fila: el servicio lo **captura** y lo
   cuenta como «ya tenía orden» (`planesConOrdenAbierta`), nunca como 500. El checklist se
   inserta en `orden_checklist` solo si hubo `id`. Se descartó capturar
   `DataIntegrityViolationException` tras un `persist`, porque en PostgreSQL el error aborta la
   transacción entera y la generación de los demás planes se perdería (o exigiría una
   transacción nueva por plan, que las pruebas con `@Transactional` no pueden ver). Por
   seguridad, `OrdenesController` no tiene ningún camino que convierta ese caso en 500; lo
   comprueba `ConcurrenciaGeneracionTest`. Si Hibernate no admitiera el `INSERT … RETURNING`
   como `@Query` nativa, la misma sentencia se ejecuta con `JdbcTemplate` desde un fragmento
   de implementación del repositorio (`GestionOrdenesRepositoryImpl`), sin cambiar el diseño
   (analyze L2).
3. **Asignación por ocupación** (`AsignacionTecnicos`; CA5, CA15–CA17; FR-004; clarify Q2):
   - Candidatos: `usuariosService.tecnicosActivos()` (rol TECNICO y activo; ya ordenados por
     nombre).
   - Para cada semana (lunes de `fechaProgramada`) se carga una vez la carga actual por técnico
     (decisión 4) y se guarda en un acumulado en memoria de la ejecución: cada orden asignada
     suma sus horas y una orden al técnico elegido (CA17).
   - Elegido = mínimo de `(carga + 0) / capacidad`, desempate por número de órdenes de la
     semana y luego por `nombreCompleto` (casos límite). Se compara con `BigDecimal`
     (escala 4, `HALF_UP`).
   - Si `(carga + duración) / capacidad > 1`, se asigna igual y se añade un aviso: «OT-{id}
     asignada a {nombre}: {p} % de ocupación en la semana del {lunes}» (CA16).
   - **Sin técnicos activos**: la orden se crea con `tecnico = null` y se avisa «OT-{id} sin
     técnico: no hay técnicos activos». En la UI aparece con la etiqueta «Sin asignar» y en el
     filtro `sinTecnico=true` (caso límite; prueba propia en `AsignacionCargaTest`).
4. **Carga semanal** (`CargaService`; CA6–CA9, CA22, CA23; FR-005; B1). Consulta agregada:
   suma de `duracionEstimadaHoras` y número de órdenes por técnico, con `estado = EN_CURSO` o
   (`estado = PENDIENTE` y `activo.estado <> DE_BAJA`), `fechaProgramada` entre lunes y
   domingo. Incluye preventivas y correctivas (OT-f en los datos de ejemplo). La respuesta de
   `GET /api/ordenes/carga?semana=` lista **todos** los técnicos activos, también los que están
   a 0: `{tecnico:{id,nombreCompleto}, horasProgramadas, capacidad, porcentaje, numOrdenes}`,
   con `porcentaje` entero redondeado (`HALF_UP`). La sobrecarga se decide con el cociente
   exacto (> 1), no con el porcentaje redondeado. `semana` es cualquier fecha de la semana;
   sin ella, 400 (el contrato la exige). Las órdenes pendientes de un técnico que se ha
   desactivado conservan su técnico y siguen en la lista, pero no salen en la carga y la
   generación no le asigna más (caso límite; analyze U3).
5. **Reajuste** (`PATCH /api/ordenes/{id}`; CA7–CA11, CA18, CA22, CA23; FR-006; clarify Q3).
   Entrada `{fechaProgramada?, tecnicoId?, duracionEstimadaHoras?}`. Orden de comprobación y
   errores:
   1. Orden inexistente → **404** (único 404 del endpoint).
   2. Estado ≠ PENDIENTE → **409** («la orden ya está cerrada» si COMPLETADA/CANCELADA, CA11;
      «la orden está en curso y no se puede reajustar» si EN_CURSO).
   3. Activo de la orden `DE_BAJA` → **409** «el activo está dado de baja: la orden solo se
      puede cancelar» (CA22; B2).
   4. Validación → **400 `VALIDACION`** con `campos` (`ReglasOrden`):
      - ningún campo informado, o todos iguales a los actuales → «no hay cambios» (CA18);
      - `fechaProgramada` fuera de [hoy, hoy + 365] (CA10);
      - `tecnicoId` que no está en `tecnicosActivos()` → «no es un técnico activo»: cubre
        inexistente, inactivo y sin rol TÉCNICO con **400**, no 404 (CA18). Así no hace falta
        un método nuevo en `UsuariosService` (el U1 de spec-002 sigue pendiente);
      - `duracionEstimadaHoras` ≤ 0, > 40 o con más de 2 decimales (CA18; B6).
   - `tecnicoId: null` se trata como «no cambiar»; desasignar no está en la spec.
   - Con cambios válidos: se aplican y se recalcula la ocupación del técnico resultante en la
     semana resultante; si supera el 100 %, respuesta 200 con `avisos` (CA9). El `@Version` de
     la entidad solo protege frente a dos transacciones simultáneas (el manejador común da
     409); el `PATCH` no recibe la versión, así que no detecta una pantalla desactualizada
     (analyze I2; se acepta: un solo planificador).
6. **Cancelación** (`POST /api/ordenes/{id}/cancelacion`; CA12, CA22; FR-007). `{motivo}`
   obligatorio, sin espacios solo, ≤ 255 → si no, 400. 404 si no existe. 409 si no está
   PENDIENTE. **Se permite aunque el activo esté de baja** (CA22). Pone `CANCELADA`,
   `motivoCancelacion` y `fechaCancelacion = now(clock)`; deja de contar en la carga y libera
   el índice, así que el plan genera la siguiente en la próxima ejecución.
7. **Activo de baja** (CA21–CA23; FR-010; clarify Q4; B1–B3). `activoDeBaja =
   activo.estado == DE_BAJA` se calcula al montar el DTO (no se guarda). Al reactivar el
   activo (spec-001), sus pendientes vuelven solas a la carga y al reajuste, y su plan deja de
   estar en suspenso; el índice evita la segunda orden (CA23).
8. **Programación diaria** (`GeneracionProgramada`; FR-001; R8). `@Component` con
   `@ConditionalOnProperty(name = "app.generacion.automatica", havingValue = "true")` y
   `@EnableScheduling` en la misma clase del módulo `ordenes` (no se toca la clase principal ni
   `application.yml`). Método `@Scheduled(cron = "0 0 6 * * *", zone = "Europe/Madrid")` que
   llama a `generar()` y escribe en el log cuántas órdenes creó. Usa el `Clock` común. En
   `backend-test` la propiedad es `false`, así que no se ejecuta durante las pruebas;
   `GeneracionProgramadaTest` comprueba con `ApplicationContextRunner` que el bean solo existe
   con la propiedad a `true` y que su método delega en `generar()`.
9. **Reloj fijo en pruebas** (petición del usuario, R7). Una clase de primer nivel
   `BT/ordenes/RelojFijoPruebas` (`@TestConfiguration`) con `@Bean @Primary Clock relojFijo()` =
   `Clock.fixed(2026-11-11T08:00 Europe/Madrid)`, importada con `@Import` en `PruebaOrdenes` y
   en `ConcurrenciaGeneracionTest`. No se anida en la clase base abstracta, porque Spring solo
   detecta las configuraciones anidadas de la propia clase de prueba (analyze I3). Otro nombre
   de bean y `@Primary` evitan sobrescribir el `reloj` común. No se toca `ClockConfig`. Las fronteras se
   prueban con fechas absolutas: plan TIEMPO con próxima = 2026-11-18 (entra) y 2026-11-19 (no
   entra); plan HORAS con restantes = 50 (entra) y 50,01 (no entra); vencido 2026-11-01 →
   2026-11-11.
10. **Consultas** (CA6). `GET /api/ordenes?semana=&estado=&tecnicoId=&sinTecnico=&pagina=&tamano=`:
    por defecto PENDIENTE y EN_CURSO; `semana` opcional (sin ella, todas las no cerradas);
    `estado` admite uno de los cuatro (400 si no es válido); orden por `fechaProgramada` asc,
    prioridad desc e id. Fetch de activo → línea → planta en la misma consulta (sin N+1).
    `GET /api/ordenes/{id}` → `OrdenDetalle` con checklist copiado, repuestos del activo
    (`ActivosService.repuestosDe`) y, si es correctiva, la avería.
11. **Servicios públicos** (`servicios-entre-modulos.md`):
    - `crearCorrectiva(averia)` (spec-006): CORRECTIVA, activo y descripción de la avería
      (recortada a 255), prioridad = gravedad, `fechaProgramada = hoy`, duración 2 h, **sin
      técnico** (lo asigna el planificador con el `PATCH`), PENDIENTE, sin checklist.
    - `obtener(id)`: 404 si no existe.
    - `marcarEnCurso(id)` (spec-005): 409 si no está PENDIENTE; **409 si el activo está de baja
      (propuesta B4, provisional)**.
    - `marcarCompletada(id)` (spec-005): 409 si no está EN_CURSO.
    - `cerradasDeActivo(activoId, tipo, desde, hasta, pageable)` (spec-007): COMPLETADA y
      CANCELADA del activo, filtradas por `fechaProgramada` y tipo opcional, de más reciente a
      más antigua. spec-007 (Izan) podrá afinar el criterio de fecha.
    - `OrdenesAbiertasActivoOrdenes.contar(activoId)` = PENDIENTE + EN_CURSO del activo
      (aviso de HU-01-CA6).
    - `VerificadorUsoActivoOrdenes.tieneDatosAsociados(activoId)` = ¿existe alguna orden del
      activo? Mientras el verificador de `averias` (spec-006) siga provisional (`true`),
      retirar un activo sigue dándolo de baja; se comprueba que las pruebas de spec-001 siguen
      en verde.
12. **Seguridad** (CA13; FR-009). `@PreAuthorize("hasRole('PLANIFICADOR')")` en cada método de
    `OrdenesController`, incluidos los `GET`. `PermisosOrdenesTest` prueba los 6 endpoints con
    `tecnico`, `fiabilidad` y `admin` (403) y sin sesión (401), y que la BD no cambia.
13. **DTO compartidos y conflicto con spec-004**. `OrdenResumen` y `OrdenDetalle` los crea en
    Java la rama `spec-004` (no fusionada). Para no generar un conflicto «añadido por ambos»,
    spec-003 **no** crea esos ficheros: define en `OrdenesDtos.java` los records
    `OrdenResumenDto` y `OrdenDetalleDto` con **exactamente el JSON del contrato** más
    `activoDeBaja` (B3), y los demás records de 003 (`ReajusteEntrada`, `CancelacionEntrada`,
    `CargaTecnicoDto`, `ResultadoGeneracionDto`). Al fusionar spec-004 se unifican en un solo
    tipo (tarea de la Fase 7 y hallazgo para Francisco). `OrdenTrabajoRepository` tampoco se
    toca: las consultas de 003 van en `GestionOrdenesRepository` (otro repositorio de la misma
    entidad, que Spring Data admite).
14. **Frontend** (interfaz cuidada con Ant Design; **sin tocar `Layout` ni el tema global**):
    - **Cabecera** de `/ordenes`: título «Órdenes y carga», selector de semana (`DatePicker`
      `picker="week"` y botones ‹ › y «Esta semana») y botón primario «Generar órdenes» con
      `Popconfirm`. El resultado se muestra en un `Modal` con `Statistic` (creadas, planes
      revisados, ya con orden abierta) y los `avisos` en `Alert` de tipo `warning`.
    - **Carga** (`CargaTecnicos`): una `Card` por técnico en `Row`/`Col` responsive (`xs=24
      sm=12 lg=6`) con avatar e iniciales, nombre, `Progress` con el % y color según
      ocupación: **verde < 80 %**, **naranja 80–100 %**, **rojo > 100 %** (con icono de
      advertencia y `Tooltip` «sobrecargado»), y el texto «36 / 40 h · 5 órdenes». Una tarjeta
      más «Sin asignar» con el número de órdenes sin técnico (clic → filtro `sinTecnico`).
    - **Órdenes**: `Segmented` «Lista | Semana».
      - Lista: `Table` con OT-id, tipo (icono de calendario para preventiva y de rayo para
        correctiva), activo con ubicación, `Tag` de prioridad (**CRÍTICA rojo, ALTA
        naranja, MEDIA azul, BAJA verde**), fecha con `Tag` «Retrasada», técnico o `Tag`
        «Sin asignar», duración, `Tag` de estado y `Tag` gris «Activo de baja».
      - Semana (`VistaSemana`): 7 columnas lunes–domingo con tarjetas compactas de cada
        orden (prioridad por color del borde), el día de hoy resaltado; en móvil se apila
        por días.
      - Acciones «Reajustar» y «Cancelar»: deshabilitadas con `Tooltip` explicativo si la
        orden no está pendiente; si el activo está de baja, solo «Cancelar».
    - **Reajuste** (`ReajusteOrden`, `Modal` + `Form`): `DatePicker` con `disabledDate` fuera de
      [hoy, hoy + 365]; `Select` de técnicos que muestra al lado de cada nombre su ocupación en
      la semana elegida (con el mismo color); `InputNumber` de duración (mín. 0,01, máx. 40,
      2 decimales). Muestra los errores de `campos` por campo y, tras guardar, los `avisos` de
      sobrecarga en una notificación de aviso; recarga la carga y la lista.
    - **Cancelar** (`CancelarOrden`): `Modal` con `TextArea` obligatoria (máx. 255,
      contador).
    - Pruebas con Vitest: colores de ocupación y de prioridad, etiqueta «Activo de baja» y
      acciones limitadas, resumen y avisos de la generación, fechas inválidas deshabilitadas,
      errores 400 por campo y aviso de sobrecarga del `PATCH`, motivo obligatorio.
15. **Datos de ejemplo** (solo para el quickstart; las pruebas no los cargan, R6):
    - Generación manual sobre los datos de ejemplo:
      - PL-1 (vence D+3) y PL-4 (faltan 40 h) **generan**.
      - PL-2/OT-c, PL-5/OT-b y **PL-6/OT-a** no duplican (CA3).
      - PL-7/OT-d (en curso) no duplica.
      - PL-3 (D+20) y PL-8/PL-9 (inactivos) no generan.
    - En la carga, **OT-f** (correctiva de tecnico2) cuenta (caso límite «correctivas»).
    - OT-e (correctiva sin técnico) aparece en «Sin asignar».
16. **Dependencias entre specs**. Depende de spec-001 y spec-002 (ya en `main`). spec-004 lee
    las mismas órdenes. spec-005 usa `marcarEnCurso`, `marcarCompletada` y `obtener`, y
    spec-006 usa `crearCorrectiva`: al implementarlos, Francisco puede quitar sus
    `@MockitoBean` de `OrdenesService` (se le avisará; no le obliga a nada).

## Cambios de base común pendientes de acuerdo con Francisco

> **Actualización 2026-11-12**: Francisco aceptó B1–B6 y BC1 tal como están abajo. Aplicados en
> la base común (Fase 7, T050) sin cambios en el código de spec-003, que ya los seguía.

Vienen del clarify (`memoria/02-clarify-spec-003.md`, tabla B1–B6). El usuario los da por
**aceptados de forma provisional**: el diseño de este plan ya los asume, pero **no** se aplican
en `specs/000-base-comun/` hasta que Francisco los confirme. Ese trabajo está en la **Fase 7**
de `tasks.md` (responsable Izan, revisor Francisco): confirmar el acuerdo, aplicarlos en
`data-model.md`, `contracts/03-ordenes.md` y `servicios-entre-modulos.md`, registrarlos en
`memoria/cambios-base-comun-izan.md` y hacer un **commit aparte de base común, después del de
spec-003** (como en spec-002).

| # | Fichero de base común | Cambio | Dónde lo usa este plan |
|---|---|---|---|
| B1 | `data-model.md` §OrdenTrabajo «Carga» | Excluir de la carga las PENDIENTE de activos `DE_BAJA` (las EN_CURSO siguen); la asignación automática elige al técnico activo de menor ocupación con los desempates de HU-03 | Decisiones 3 y 4 |
| B2 | `contracts/03-ordenes.md` | 409 «activo de baja» en `PATCH /api/ordenes/{id}` (la cancelación sigue permitida) | Decisión 5.3 |
| B3 | `contracts/03-ordenes.md` §DTO compartidos | Campo calculado `activoDeBaja: boolean` en `OrdenResumen` (y por tanto en `OrdenDetalle`) | Decisiones 7 y 13 |
| B4 | `servicios-entre-modulos.md` (fila `marcarEnCurso`) | 409 si el activo de la orden está de baja (lo decide spec-005) | Decisión 11 |
| B5 | `contracts/03-ordenes.md` | Respuesta de `POST /api/ordenes/generacion` con `avisos` y `planesConOrdenAbierta` | Decisiones 1–3 |
| B6 | `data-model.md` §OrdenTrabajo y `contracts/03-ordenes.md` | `duracionEstimadaHoras` > 0 y ≤ 40 con 2 decimales; 400 del `PATCH`: fecha > hoy + 365, técnico no activo (inexistente, inactivo o sin rol), petición sin cambios | Decisión 5.4 |

Además, el analyze detectó **BC1** (pendiente de acordar, no forma parte de B1–B6): la regla de
`data-model.md` «`tecnico`: si no es nulo, debe tener rol TECNICO y estar activo» no dice qué
pasa con las órdenes pendientes de un técnico que se desactiva. spec-003 las conserva con su
técnico (decisión 4). Se propone redactar la regla como «al asignar» y se lleva al mismo
acuerdo (T049).

Si Francisco rechaza alguno, se ajusta el código y las pruebas afectadas antes de la PR (p. ej.,
sin B4, `marcarEnCurso` pierde el 409 por activo de baja). Si al implementar surge algo más, se
apunta aquí como **pendiente de acordar con Francisco** antes de aplicarlo.

## Trazabilidad (resumen; el detalle va en tasks.md)

| Criterio | Backend | Frontend |
|---|---|---|
| HU-03-CA1, CA2, CA14 | `generar()`: horizonte, copia de prioridad/duración/checklist | botón «Generar órdenes» y resumen |
| HU-03-CA3, CA25 | consulta previa + `ON CONFLICT DO NOTHING`; `planesConOrdenAbierta` | resumen («ya con orden abierta») |
| HU-03-CA4, CA21 | `planesActivos()` (sin inactivos ni suspendidos) | — |
| HU-03-CA5, CA15–CA17 | `AsignacionTecnicos` (ocupación, desempates, acumulado, aviso) | avisos de la generación |
| HU-03-CA6 | `GET /api/ordenes/carga`, `GET /api/ordenes` | `CargaTecnicos`, lista y semana |
| HU-03-CA7, CA8, CA9 | `PATCH` + recálculo + `avisos` | `ReajusteOrden` y recarga de la carga |
| HU-03-CA10, CA18 | `ReglasOrden` → 400 con `campos` | `disabledDate`, límites y errores por campo |
| HU-03-CA11 | 409 si no está PENDIENTE | acciones deshabilitadas |
| HU-03-CA12 | `POST …/cancelacion` | `CancelarOrden` |
| HU-03-CA13 | `@PreAuthorize` PLANIFICADOR; 403/401 | menú ya limitado |
| HU-03-CA19, CA20, CA24 | fronteras y fecha «hoy» con reloj fijo | — |
| HU-03-CA22, CA23 | 409 por activo de baja; carga sin pendientes de baja; reactivación | `Tag` «Activo de baja», solo «Cancelar» |
| Casos límite | sin técnico activo, empate, correctivas en la carga, en curso no reasignable | `Tag` «Sin asignar», tarjeta «Sin asignar» |
| HU-01-CA6/CA7 (spec-001) | `OrdenesAbiertasActivoOrdenes`, `VerificadorUsoActivoOrdenes` reales | aviso al retirar (ya existe) |

## Validación

`quickstart.md` recoge los escenarios ejecutables: arranque, pruebas en contenedores,
recorrido con `planificador` sobre los datos de ejemplo (decisión 15) y comprobaciones de API
con curl, incluidos los errores del `PATCH` y la concurrencia. No queda ningún «NEEDS
CLARIFICATION».

## Seguimiento de complejidad

No hay incumplimientos de la constitución que justificar.

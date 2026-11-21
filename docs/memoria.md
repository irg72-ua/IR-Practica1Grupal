# Memoria del proyecto: SI-12 Mantenimiento Preventivo de Activos Industriales

**Proyecto SDD · Parte I · Ingeniería de Requisitos**

Grupo G09 · Integrantes: Izan Ruzafa (`irg72-ua`) y Francisco Torres (`fte4-ua`) · Fecha de la memoria:
21 de noviembre de 2026 · Estado del código: rama `main` (código de `7cc92b1`, con las PR #14 y #15 y la
demo ya fusionadas; después solo cambian documentos y un comentario de código)

---

## Índice

1. [Portada y resumen](#1-portada-y-resumen)
2. [URL del repositorio en GitHub](#2-url-del-repositorio-en-github)
3. [Introducción](#3-introducción)
4. [Análisis](#4-análisis)
5. [Diseño](#5-diseño)
6. [Implementación](#6-implementación)
7. [Pruebas y validación](#7-pruebas-y-validación)
8. [Despliegue y uso](#8-despliegue-y-uso)
9. [Planificación y seguimiento](#9-planificación-y-seguimiento)
10. [Conclusiones](#10-conclusiones)
11. [Demo](#11-demo)
12. [Anexos](#12-anexos)

---

## 1. Portada y resumen

**SI-12** es una aplicación web para el departamento de mantenimiento de una planta industrial.
Cubre el ciclo completo del mantenimiento de un activo: los datos maestros (plantas, líneas,
equipos y repuestos), los planes preventivos por tiempo o por horas de uso, la generación
automática de órdenes de trabajo y su reparto equilibrado entre técnicos, la consulta y ejecución
de las órdenes por el técnico, el reporte de averías con aviso urgente si son críticas, el
histórico de intervenciones de cada activo y los indicadores de fiabilidad MTBF y MTTR.

**Para quién.** Cuatro roles con permisos distintos:

- **Técnico de mantenimiento**: consulta sus órdenes, las ejecuta siguiendo el checklist y
  reporta averías.
- **Planificador**: define planes, genera y reajusta órdenes, atiende los avisos urgentes y
  consulta el histórico y los indicadores.
- **Responsable de fiabilidad**: consulta el histórico y los indicadores MTBF/MTTR.
- **Administrador de datos maestros**: mantiene la jerarquía de activos y el catálogo de
  repuestos.

**Resultado.** Las ocho historias de usuario (HU-01 a HU-08) y la base común están implementadas
en una aplicación React + Spring Boot + PostgreSQL que se arranca con un solo
`docker compose up --build`. Todos los criterios de aceptación (134 en total) tienen al menos una
prueba automática que lleva su identificador en el nombre. A fecha de esta memoria pasan
**232 pruebas del backend** (JUnit + Spring Boot Test contra PostgreSQL) y
**125 del frontend** (Vitest + Testing Library), siempre ejecutadas en contenedores. Cada
historia se recorrió además siguiendo su `quickstart.md` (en el navegador o por API; spec-007,
solo por API), y una revisión de integración comprobó por API el flujo completo que cruza
historias (19/19 pasos en dos ejecuciones).

El proyecto se ha desarrollado con **GitHub Spec Kit** (desarrollo guiado por especificaciones)
y con asistentes de IA (Claude Code y opencode), como se declara en cada documento de `memoria/`.
Cada historia nace de su `spec.md` y pasa por clarify, plan, tasks, analyze, implement y
converge; los documentos se conservan en `specs/` y las evidencias de cada paso en `memoria/`.

---

## 2. URL del repositorio en GitHub

<https://github.com/irg72-ua/IR-Practica1Grupal>

- Rama principal: `main`. Ramas por historia: `spec-001` a `spec-008` (se conservan).
- Integración: 15 pull requests fusionadas en `main` (detalle en el [§9.5](#95-pull-requests-y-fusiones)).

---

## 3. Introducción

### 3.1 Contexto

La narrativa del sistema (`SI-12-mantenimiento-activos-descripcion-narrativa.pdf`) describe una
planta industrial cuyas máquinas necesitan revisiones periódicas y sufren averías imprevistas.
El departamento de mantenimiento necesita anticiparse a los fallos, registrar lo que se hace en
cada intervención y medir la fiabilidad de los equipos.

### 3.2 Problema que resuelve

- El técnico no sabe qué debe hacer cada día ni dónde está el activo.
- Las intervenciones no se documentan de forma homogénea (tareas, tiempo, repuestos) y se pueden
  saltar pasos críticos.
- Las averías críticas no llegan a tiempo a quien planifica.
- Los planes preventivos y el reparto de órdenes se gestionan a mano, sin ver la carga de cada
  técnico.
- No hay histórico por activo ni indicadores objetivos (MTBF, MTTR) por activo y por línea.

### 3.3 Objetivos

1. Convertir la narrativa en 8 historias de usuario y resolverlas con un proceso SDD completo.
2. Construir antes una **base común** (constitución, plan técnico, modelo de datos y contratos)
   compartida por las 8 especificaciones.
3. Repartir 4 historias por persona y desarrollar cada una en su rama, integrándolas en `main`
   mediante pull request revisada por el otro integrante.
4. Verificar cada criterio de aceptación con pruebas automáticas y recorridos manuales.

### 3.4 Constitución del proyecto

`.specify/memory/constitution.md` (versión 1.2.0, ratificada el 2026-10-22) fija ocho principios:

| Principio | Qué exige |
|---|---|
| I. Idioma español | Código de dominio, interfaz, mensajes, documentación y commits en español |
| II. Pila tecnológica obligatoria | React + Ant Design, Spring Boot modular, PostgreSQL, Docker; cada módulo solo usa sus propios repositorios |
| III. Arquitectura en capas | Controlador → servicio → repositorio; las reglas de negocio solo en los servicios |
| IV. Spec-Driven Development (no negociable) | Nada de código sin spec, plan y tareas; criterios `HU-0N-CAm` en formato Dado/Cuando/Entonces, trazables a tareas y pruebas; los cambios de rumbo se reflejan primero en la spec |
| V. Pruebas por criterio de aceptación | Cada criterio con al menos una prueba automática que lleva su identificador |
| VI. Seguridad por roles | 4 roles; cada endpoint comprueba el rol (401 sin sesión, 403 sin permiso) |
| VII. Trabajo en equipo trazable | Reparto fijo, una rama por spec, integración solo por PR revisada por el compañero |
| VIII. Plan técnico y modelo de datos comunes | Un único plan y modelo de datos en `specs/000-base-comun/`; los cambios se acuerdan entre los dos antes de aplicarse |

---

## 4. Análisis

### 4.1 Actores y roles

| Actor | Rol en el sistema | Historias |
|---|---|---|
| Administrador de datos maestros | `ADMIN_DATOS_MAESTROS` | HU-01 |
| Planificador | `PLANIFICADOR` | HU-02, HU-03, HU-07 (y avisos de HU-06, indicadores de HU-08) |
| Técnico de mantenimiento | `TECNICO` | HU-04, HU-05, HU-06 |
| Responsable de fiabilidad | `RESPONSABLE_FIABILIDAD` | HU-07, HU-08 |
| Sistema | Tarea programada | Generación diaria de órdenes (HU-03) |

### 4.2 Historias de usuario

Redactadas a partir de la narrativa (`docs/historias.md`) con la fórmula «Como…, quiero…, para…»:

| Id | Historia | Spec | Responsable |
|---|---|---|---|
| HU-01 | Gestionar la jerarquía de activos (planta › línea › equipo) y el catálogo de repuestos de cada activo | spec-001 | Izan |
| HU-02 | Definir planes preventivos por activo, por tiempo o por horas de uso, y un checklist por tipo de activo | spec-002 | Izan |
| HU-03 | Generar automáticamente las órdenes desde los planes y reajustar fecha o técnico viendo la carga | spec-003 | Izan |
| HU-04 | Consultar mis órdenes asignadas, por prioridad y con la ubicación exacta del activo | spec-004 | Francisco |
| HU-05 | Registrar la ejecución de una orden: checklist, tiempo empleado y repuestos usados | spec-005 | Francisco |
| HU-06 | Reportar una avería con su gravedad; si es crítica, aviso urgente al planificador y orden correctiva | spec-006 | Francisco |
| HU-07 | Consultar el histórico completo de intervenciones de un activo | spec-007 | Izan |
| HU-08 | Consultar los indicadores MTBF y MTTR por activo y por línea | spec-008 | Francisco |

### 4.3 Requisitos funcionales

Cada `spec.md` contiene sus requisitos funcionales (FR), sus criterios de aceptación
(`HU-0N-CAm`, Dado/Cuando/Entonces), sus criterios de éxito (SC), sus casos límite y su sección
`Clarifications`. Resumen por historia:

| Spec | Criterios de aceptación | Contenido principal |
|---|---:|---|
| 001 | 18 | Árbol planta › línea › activo, tipos de activo, repuestos y vínculos, baja y reactivación de activos, borrado solo sin datos asociados |
| 002 | 22 | Planes por tiempo u horas, próxima intervención calculada, lecturas de contador, checklist ordenado por tipo, planes en suspenso si el activo está de baja |
| 003 | 25 | Generación (manual y diaria) sin duplicar órdenes abiertas por plan, copia del checklist, asignación automática equilibrada, reajuste con carga semanal, cancelación |
| 004 | 10 | Lista del técnico por prioridad y fecha, ubicación completa, retrasadas, filtros Hoy/Esta semana, detalle con checklist, repuestos y avería |
| 005 | 14 | Iniciar, marcar el checklist (críticos solo «hecho»), consumos de repuestos vinculados, cierre atómico con efectos en plan, contador y avería |
| 006 | 12 | Reporte de avería, orden correctiva para toda gravedad, aviso urgente solo si es crítica, bandeja de avisos, «Mis averías» |
| 007 | 21 | Histórico paginado y filtrable de un activo, resumen de completadas, detalle de cada intervención, activos de baja |
| 008 | 12 | MTBF y MTTR por activo y por línea, horas de alta, averías abiertas, periodo validado, filtro por planta |

### 4.4 Requisitos no funcionales

- **Arranque**: un único `docker compose up --build`, sin JDK, Maven, Node ni PostgreSQL en la
  máquina (constitución, R15).
- **Seguridad**: sesión con cookie, contraseñas BCrypt, 401/403 comprobados en el backend.
- **Rendimiento**: por ejemplo, los indicadores de una planta con 200 activos y 2.000 averías se
  calculan en 74 ms y 24 ms (SC-003 de spec-008, límite 3 s).
- **Idioma y usabilidad**: interfaz en español, diseño adaptable (menú plegable en móvil).

### 4.5 Reglas que cruzan historias

| Regla | Historias | Dónde se fija |
|---|---|---|
| Prioridad de la orden correctiva = gravedad de la avería | 006 → 003, 004 | `data-model.md` §«Reglas de prioridad» |
| Un activo dado de baja es de solo lectura: no admite planes, averías ni iniciar órdenes; las órdenes abiertas se pueden cancelar o cerrar | 001 → 002, 003, 005, 006 | `data-model.md`, B4 de spec-003 |
| El checklist del tipo de activo se **copia** en la orden al generarla; la ejecución guarda el resultado por posición | 002 → 003 → 005 → 007 | research R10 |
| Cerrar una correctiva resuelve su avería (`fechaResolucion = fin`) y devuelve el activo a OPERATIVO si no le quedan abiertas | 005 → 006 → 007, 008 | `servicios-entre-modulos.md` |
| Cerrar una preventiva actualiza la última ejecución del plan (y el contador si es por horas) | 005 → 002 | `servicios-entre-modulos.md` |
| «Avería abierta» = `estado = ABIERTA`; fallo = avería detectada en el periodo | 006 → 007, 008 | `data-model.md` §«Módulo indicadores» |

---

## 5. Diseño

### 5.1 Arquitectura

Monolito modular de tres capas, todo en contenedores:

```text
Navegador ── nginx (frontend, :8080) ── /api ──► Spring Boot (backend) ──► PostgreSQL 16
               React 19 + Vite + Ant Design          un paquete por módulo
```

Módulos del backend (un paquete por dominio, cada uno con `dominio`, `repositorio`, `servicio` y
`web`):

| Módulo | Responsable | Contenido |
|---|---|---|
| `usuarios` | base común | autenticación, roles, `UsuariosService` |
| `activos` | Izan (001) | plantas, líneas, activos, tipos, repuestos, lecturas |
| `planes` | Izan (002) | planes preventivos y checklists |
| `ordenes` | Izan (003) y Francisco (004, «mis órdenes») | órdenes de trabajo |
| `ejecucion` | Francisco (005) | registros de ejecución y consumos |
| `averias` | Francisco (006) | averías y avisos urgentes |
| `indicadores.historico` | Izan (007) | consultas de solo lectura del histórico |
| `indicadores.fiabilidad` | Francisco (008) | cálculo de MTBF y MTTR |

Las reglas de la arquitectura se comprueban con **ArchUnit** (`ArquitecturaModularTest`): nadie
usa los repositorios de otro módulo, los controladores no tocan repositorios y el grafo de
servicios no tiene ciclos (`usuarios ← activos ← planes ← ordenes ← averias ← ejecucion ←
indicadores`). Los módulos se comunican solo mediante los servicios públicos listados en
`contracts/servicios-entre-modulos.md` y mediante interfaces de verificación (inversión de
dependencia), por ejemplo `UsoActivoVerificador`.

### 5.2 Modelo de datos

Común a las 8 specs (`specs/000-base-comun/data-model.md`, esquema en
`backend/src/main/resources/db/migration/V1__esquema_base.sql`, Flyway). Entidades: **Usuario**,
**Planta**, **Linea**, **TipoActivo**, **Activo** (con lecturas de contador y repuestos
vinculados), **Repuesto**, **ChecklistItem**, **PlanPreventivo**, **OrdenTrabajo** (con su
checklist copiado), **RegistroEjecucion** (con resultados por punto), **ConsumoRepuesto**,
**Averia** y **Aviso**. Ninguna spec creó entidades nuevas: los cambios se hicieron sobre estas,
acordados y registrados en `memoria/cambios-base-comun-izan.md` y
`memoria/cambios-base-comun-francisco.md`.

Estados principales: activo `OPERATIVO`/`EN_AVERIA`/`DE_BAJA`; orden
`PENDIENTE → EN_CURSO → COMPLETADA` (o `CANCELADA`); avería `ABIERTA → RESUELTA`. Los datos de
ejemplo (`db/datos-ejemplo`) usan fechas relativas al día de carga.

### 5.3 Contrato de la API

Convenciones comunes en `contracts/00-convenciones-api.md` (rutas `/api/...`, errores
`{estado, codigo, mensaje, campos}`, 400/401/403/404/409). Un contrato por módulo:

| Contrato | Rutas | Ejemplos |
|---|---:|---|
| 00 · usuarios | 4 | `POST /api/auth/login`, `GET /api/auth/yo` |
| 01 · activos | 28 | `GET /api/activos/arbol`, `POST /api/activos/{id}/lecturas` |
| 02 · planes | 11 | `POST /api/planes`, `PUT /api/checklists/{tipoActivoId}/orden` |
| 03 · órdenes | 8 | `POST /api/ordenes/generacion`, `PATCH /api/ordenes/{id}`, `GET /api/mis-ordenes` |
| 05 · ejecución | 7 | `POST /api/ejecuciones/{ordenId}/inicio`, `POST /api/ejecuciones/{ordenId}/cierre` |
| 06 · averías | 6 | `POST /api/averias`, `GET /api/avisos/no-leidos/total` |
| 07 · histórico | 3 | `GET /api/historico/activos/{activoId}` |
| 08 · indicadores | 2 | `GET /api/indicadores/activos`, `GET /api/indicadores/lineas` |

### 5.4 Decisiones técnicas y por qué se tomaron

Las decisiones comunes están en `specs/000-base-comun/research.md` (R1–R15). Las más relevantes:

| Decisión | Por qué |
|---|---|
| R1/R15 · Versiones fijadas y ejecución solo con Docker | Que el proyecto funcione igual en los dos ordenadores, sin instalar nada |
| R2/R9 · Monolito modular vigilado con ArchUnit y grafo de servicios acíclico | Dos personas trabajando en paralelo sin pisarse y con límites comprobables |
| R4 · Sesión con cookie y `@PreAuthorize` por rol | Autenticación sencilla y comprobación siempre en el backend |
| R6 · Id del criterio en el nombre de cada prueba, pruebas sin datos de ejemplo | Trazabilidad criterio → prueba y pruebas reproducibles |
| R7 · Un solo `Clock` y zona `Europe/Madrid` | Fechas comprobables en pruebas (relojes fijos) |
| R10 · El checklist se copia en la orden | Cambiar el checklist del tipo no altera órdenes ya generadas |
| R11 · Una orden abierta por plan (índice único parcial) | Evitar duplicados en la generación |
| R3 / B1 de spec-007 · El histórico usa consultas propias de solo lectura | Sus reglas (solo completadas, filtro por tipo) no coinciden con los métodos de spec-005; esos métodos se conservan en `EjecucionService` |

Decisiones de cada spec relevantes: el cierre de una orden es atómico y pide confirmación si el
tiempo supera el triple del estimado (005); toda avería crea orden correctiva y solo las críticas
crean aviso (006); un activo sin horas de alta en el periodo no aparece en los indicadores (008).

---

## 6. Implementación

### 6.1 Pila tecnológica

| Capa | Tecnología |
|---|---|
| Frontend | React 19, Vite, Ant Design 6, React Router, dayjs; servido por nginx |
| Backend | Java 21, Spring Boot 4 (Web, Data JPA, Security, Validation), Flyway |
| Base de datos | PostgreSQL 16 |
| Pruebas | JUnit 5, Spring Boot Test, MockMvc, ArchUnit; Vitest y React Testing Library; `oxlint` |
| Entorno | Docker Compose: `db`, `backend`, `frontend` y perfil `test` (`db-test`, `backend-test`, `frontend-test`) |
| Proceso | GitHub Spec Kit 1.0.7 (`.specify/init-options.json`) con Claude Code y opencode |

### 6.2 Estructura del repositorio

```text
docker-compose.yml     servicios de la aplicación y de pruebas
backend/               Spring Boot: un paquete por módulo + comun; Flyway en src/main/resources/db
frontend/              React + Vite + Ant Design; src/modulos/ por historia
specs/                 000-base-comun (plan, modelo de datos, contratos, tareas) y 001…008
memoria/               evidencias de clarify, analyze, implement y converge, recorridos e integración
docs/                  historias, reparto, agrupamiento y esta memoria
.specify/              constitución y plantillas de Spec Kit
```

### 6.3 Ciclo Spec Kit de cada especificación

| Spec | specify / clarify | plan, tasks, analyze | implement | converge | Commits principales |
|---|---|---|---|---|---|
| 001 | 2026-10-22 / `02-clarify-spec-001.md` | `03-analyze-spec-001.md` y final `-v2` | 2026-10-29 | `04-converge-spec-001.md` (2 iteraciones) | `a0ce6be`, `28d9477` |
| 002 | 2026-10-22 / `02-clarify-spec-002.md` | `03-analyze-spec-002.md` y final `-v2` | 2026-11-05 | `04-converge-spec-002.md` (2 iteraciones) | `93d036f`, `d64a15e`, `ef0e456` |
| 003 | 2026-10-22 / `02-clarify-spec-003.md` | `03-analyze-spec-003.md` y final `-v2` | 2026-11-12 | `04-converge-spec-003.md` (2 iteraciones) | `98b359c`, `9c17dc0` |
| 004 | 2026-10-23 / `02-clarify-spec-004.md` | `03-analyze-spec-004.md` y final `-v2` | 2026-10-23 | `04-converge-spec-004.md` (2 iteraciones) | `1d8533d`, `6316059`, `614035f` |
| 005 | 2026-10-23 / `02-clarify-spec-005.md` | `03-analyze-spec-005.md` y final `-v2` | 2026-11-12 (`04-implement-spec-005.md`) | `04-converge-spec-005.md` (2 iteraciones) | `4400986`, `461c05b`, `b69c0d6` |
| 006 | 2026-10-23 / `02-clarify-spec-006.md` | `03-analyze-spec-006.md` y **segundo analyze** `03-analyze-spec-006-v2.md` | 2026-11-13 (`04-implement-spec-006.md`) | `04-converge-spec-006.md` (2 iteraciones) | `01b4363`, `5d56ffc`, `9ea85e4`, `614035f` |
| 007 | 2026-10-22 / `02-clarify-spec-007.md` | `03-analyze-spec-007.md` y final `-v2` | 2026-11-12 | `04-converge-spec-007.md` (2 iteraciones) | `5e1d2e2`, `7d6dda8`, `6a3555f` |
| 008 | 2026-10-23 / `02-clarify-spec-008.md` | `03-analyze-spec-008.md` y **segundo analyze** `03-analyze-spec-008-v2.md` | 2026-11-13 (`04-implement-spec-008.md`) | `04-converge-spec-008.md` | `76ddb3b`, `c858495`, `a118456` |

La base común tiene su propio análisis (`01-analyze-base-comun.md`) y su validación en las dos
máquinas (`fase0-validacion.md`, Q1–Q14).

### 6.4 Decisiones tomadas sobre la marcha (loop engineering)

La guía insiste en que «una primera implementación no da por terminada la historia». Ejemplos de
vueltas atrás que quedaron en el historial:

- **Segundo analyze antes de implementar (006 y 008).** Al preparar la implementación se vio que
  el plan y las tareas contradecían la spec y la base común: en 006, el plan solo creaba orden
  correctiva para averías críticas cuando la spec la exige para todas, usaba otra firma de
  `crearCorrectiva` y daba 400 en lugar de 409; en 008, la propia spec tenía dos versiones
  distintas de quién ve los indicadores y el MTBF se redondeaba a entero en vez de a un decimal.
  En ambos casos se corrigieron spec, plan y tareas en un commit propio (`5d56ffc`, `c858495`)
  **antes** del código.
- **Converge que encuentra fallos reales.** El recorrido en navegador de 004 descubrió que el
  mensaje de «orden de otro técnico» salía vacío (T037); el de 008, que la tabla por línea
  mezclaba filas de la vista por activo al cambiar de pestaña. Se corrigieron con prueba de
  regresión.
- **Dependencias entre personas.** 005 se implementó primero con `OrdenesService` simulado,
  porque spec-003 aún no estaba en `main`; cuando entró, el converge retiró el simulacro y repitió
  el recorrido (`b69c0d6`).
- **Cambios de base común acordados.** Cada cambio en el modelo o los contratos se propuso, se
  aceptó por escrito y se aplicó primero en `specs/000-base-comun/` (registros en
  `cambios-base-comun-izan.md` y `cambios-base-comun-francisco.md`).

---

## 7. Pruebas y validación

### 7.1 Estrategia

- **Backend**: pruebas de integración con Spring Boot Test + MockMvc contra un PostgreSQL de
  pruebas (`db-test`); cada prueba crea sus datos y se revierte; relojes fijos para las fechas.
- **Frontend**: pruebas de componente con Vitest y Testing Library, con el cliente HTTP simulado.
- **Arquitectura**: ArchUnit vigila los límites entre módulos.
- **Trazabilidad**: el identificador del criterio (`HU-0N-CAm`) aparece en el nombre de cada
  prueba (constitución V).
- **Validación manual**: cada spec tiene un `quickstart.md` con su recorrido (V1…Vn), que se hizo
  en el navegador con los usuarios de prueba o por API con un script (001, 002, 003 y 007; en
  007 el recorrido en el navegador N1–N20 no se hizo y su parte visual se ve en el vídeo
  `07-historico.mp4` de la demo), y una revisión de integración por API
  (`memoria/integracion-main.md` §9).

### 7.2 Resultados de las pruebas automáticas

Ejecutadas en contenedores sobre el estado final de `main`:

| Historia (módulo) | Backend (JUnit) | Frontend (Vitest) |
|---|---:|---:|
| Base común (arranque, esquema, arquitectura, autenticación, menú, login) | 21 | 6 |
| HU-01 Activos y repuestos (incluye lecturas de HU-02 en la ficha) | 32 | 18 |
| HU-02 Planes y checklists | 30 | 10 |
| HU-03 Generación, carga y reajuste de órdenes | 49 | 20 |
| HU-04 Mis órdenes | 14 | 15 |
| HU-05 Ejecución de órdenes | 27 | 15 |
| HU-06 Averías y avisos | 19 | 15 |
| HU-07 Histórico (incluye la pestaña de la ficha del activo) | 25 | 18 |
| HU-08 Indicadores | 15 | 8 |
| **Total** | **232 / 232** | **125 / 125** |

Comandos: `docker compose --profile test run --rm backend-test` y
`docker compose --profile test run --rm frontend-test` (repetidas el 20 de noviembre de 2026
sobre `main` `7cc92b1`, con la demo y los datos `V1_2` ya fusionados). `vite build` correcto y `oxlint` sin errores.

### 7.3 Cobertura de los criterios de aceptación

| Spec | Criterios | Con prueba automática | Recorrido del quickstart |
|---|---:|---:|---|
| 001 | 18 | 18 | `04-converge-spec-001.md` |
| 002 | 22 | 22 | `04-converge-spec-002.md`: V1–V20 por API 20/20 (`recorrido_spec002.py`) y N1–N12 en navegador 11/12 (N10, del `Layout` común, OK tras la PR #13) |
| 003 | 25 | 25 | `04-converge-spec-003.md` (`recorrido_spec003.py`) |
| 004 | 10 | 10 | V1–V11 en navegador |
| 005 | 14 | 14 | V1–V11 en navegador |
| 006 | 12 | 12 | V1–V12 en navegador |
| 007 | 21 | 21 | `04-converge-spec-007.md`: V1–V21 por API 18/18 (`recorrido_spec007.py`); N1–N20 en navegador no realizado (la parte visual queda en el vídeo `07-historico.mp4`) |
| 008 | 12 | 12 | V1–V11 en navegador y comprobación por SQL |
| **Total** | **134** | **134** | |

### 7.4 Verificación integrada

`memoria/integracion-main.md` §9 y `memoria/recorridos/recorrido_integracion.py` recorren por API
el flujo que cruza historias: generación de órdenes (003) → lista del técnico (004) → ejecución
(005) → avería crítica, aviso y correctiva (006) → reajuste (003) → cierre de la correctiva con
la avería resuelta (005 + 006) → histórico (007) → indicadores (008), más los casos de permisos y
de activo dado de baja. Resultado: **19/19** pasos (11 del recorrido A y 8 del B), repetido en dos ejecuciones con datos limpios.

### 7.5 Rendimiento

Prueba de volumen de spec-008: 200 activos y 2.000 averías → `/api/indicadores/activos` en
74 ms y `/api/indicadores/lineas` en 24 ms (límite de SC-003: 3 s).

### 7.6 Limitaciones conocidas

- En varias specs las pruebas se escribieron junto al código y no antes (desviación D1, anotada
  en los `tasks.md` correspondientes).
- Las pruebas del frontend tuvieron errores intermitentes de Ant Design en jsdom; se resolvieron
  con un cierre común de los avisos en `test/setup.js` (PR #11).

### 7.7 Dossier de refinamiento (clarify, analyze, converge y verificación integrada)

Las evidencias de los apartados 5.1–5.4 del enunciado están reunidas en
[`memoria/05-dossier-refinamiento.md`](../memoria/05-dossier-refinamiento.md), que enlaza los
informes completos de cada comando (`memoria/02-clarify-…`, `03-analyze-…`, `04-converge-…`).
Contiene:

- **dónde está cada evidencia** pedida por el enunciado (§1);
- el **balance de la iteración**, por integrante y por especificación (§2);
- el **registro mínimo** completo: una fila por decisión de clarify, hallazgo de analyze o
  brecha de converge (§3);
- la **matriz de trazabilidad** de las ocho historias: criterio → decisión del plan → tareas →
  prueba, para los 134 criterios (§4);
- la **revisión cruzada** entre los dos integrantes (§5), los **recorridos integrados** y la
  **regresión** (§6) y las **notas posteriores** a los informes (§7).

Las **tres situaciones** que el clarify de cada historia tiene en cuenta (caso habitual, entrada
inválida o límite y permisos o estado) están en su `memoria/02-clarify-spec-00N.md`: en 001, 002,
003 y 007, junto a las preguntas que las cubren; en 004, 005, 006 y 008, en una tabla que las
relaciona con la decisión de clarify, los criterios, las pruebas y el vídeo de la demo.

**Balance de la iteración** (versión inicial = esqueleto común `73c8314`; versión final = `main`):

| Indicador | Izan (HU-01, 02, 03, 07) | Francisco (HU-04, 05, 06, 08) | Total |
|---|---:|---:|---:|
| Ambigüedades resueltas por clarify (resueltas / preguntas) | 20/20 | 23/23 | **43/43** |
| Hallazgos de analyze: resueltos / aceptados / abiertos | 38 / 4 / 1 | 38 / 3 / 0 | **76 / 7 / 1** de 84 |
| Hallazgos del analyze final (2026-11-21): corregidos / aceptados / abiertos | 8 / 3 / 0 | 7 / 2 / 0 | **15 / 5 / 0** de 20 |
| Hallazgos críticos o altos sin resolver | 0 | 0 | **0** |
| Brechas de converge cerradas / detectadas | 7/8 (1 aceptada) | 11/11 | **18/19** |
| Criterios con prueba automática | 86/86 | 48/48 | **134/134** |
| Tareas cerradas / totales | 203/203 | 131/131 | **396/396** (con las 62 de la base común) |

El único hallazgo abierto (E2 de 003, unificación de los DTO de órdenes) no bloquea ningún
criterio y queda como deuda técnica (§10.4). E2 de 007 (aviso sobre los datos de spec-005 que lee
el histórico) se cerró en el analyze final con el paso A10 del recorrido integrado.

**Pasada final del 2026-11-21.** Como pide el enunciado (§5.2 y §5.3), las ocho specs tienen
informe de analyze inicial y final (`memoria/03-analyze-spec-00N-v2.md`) y todos los converge
se repitieron después de implementar sus tareas (segunda iteración al final de cada
`memoria/04-converge-spec-00N.md`). El analyze final encontró 20 hallazgos, todos documentales:
texto que la implementación y el converge habían dejado desfasado, como acuerdos que seguían
escritos como provisionales o la marca de activo de baja, que estaba en el código y en las
pruebas pero no en la spec. Se corrigieron 15 en sus documentos y se aceptaron 5 (tiempos de uso
de una persona). Los converge repetidos salieron todos limpios (`converged`). Las pasadas de las
specs de Izan las ejecutó Francisco cuando Izan ya había cerrado su parte, corrigiendo solo
problemas menores de documentación.

**Registro mínimo** (extracto, una fila por historia; la tabla completa está en el §3 del dossier):

| Historia y criterio | Hallazgo o decisión | Comando | Documentos o código afectados | Tarea y commit | Prueba y resultado | Responsable | Revisor | Estado |
|---|---|---|---|---|---|---|---|---|
| HU-01-CA15, CA16 | Q2: un activo de baja es de solo lectura y el administrador puede reactivarlo | clarify | `spec.md` (CA15–16, FR-005); `data-model.md`, `contracts/01-activos.md` | T023, T024 · `28d9477`, `a0ce6be` | `JerarquiaTest.hu01_ca15_bajaSoloLectura`, `hu01_ca16_reactivacion` OK; V8–V9 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| HU-02-CA13, CA14 | Q1: los planes de un activo de baja quedan en suspenso y se reanudan al reactivarlo | clarify | `spec.md` (CA13–14, FR-009); `contracts/02-planes.md`, `data-model.md` | T044–T046 · `93d036f`, `d64a15e` | `EstadoPlanesTest.hu02_ca13_suspension`, `hu02_ca14_reactivacion` OK; V14–V15 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| HU-03-CA5, CA15–CA17 | Q2: asignación al técnico con menor % de ocupación, con desempates y aviso | clarify | `spec.md` (CA5, CA15–17, FR-004); `data-model.md` (B1), `contracts/03-ordenes.md` (B5) | T011, T014 · `98b359c`, `9c17dc0` | `AsignacionCargaTest` (CA5, CA15–17, SC-002) OK; V2 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| HU-04-CA3 | F3: `/api/mis-ordenes` no devolvía `activoDeBaja` (R6) | converge | `OrdenResumen`, `OrdenDetalle`, `mis-ordenes/*` | T038 · `614035f` | `MisOrdenesTest.hu04_ca3_activoDeBaja` OK; frontend 123/123 | Francisco Torres | Izan Ruzafa | Cerrado |
| HU-05-CA13 | F1: sin prueba del activo de baja; el registro se creaba antes de la transición (B4) | converge | `EjecucionService.iniciar`, `EjecucionTest` | T033 · `b69c0d6` | `EjecucionTest.hu05_ca13_activoDeBajaNoSeInicia` OK (27/27) | Francisco Torres | Izan Ruzafa | Cerrado |
| HU-06-CA2 | C1 (crítico): el plan solo creaba orden correctiva para averías críticas | analyze (2.ª pasada) | `plan.md` (decisión 2), `tasks.md` | T005, T010 · `5d56ffc` | `AveriasTest.hu06_ca2_ordenCorrectiva`, `hu06_ca2_prioridadIgualAGravedad` OK | Francisco Torres | Izan Ruzafa | Resuelto |
| HU-07-CA5, CA17, CA18 | Q3: los activos de baja salen en el buscador, marcados, con el histórico completo | clarify | `spec.md` (CA5, CA17–18, FR-007); `contracts/07-historico.md` (B5) | T010, T016 · `5e1d2e2`, `7d6dda8` | `HistoricoListaTest.hu07_ca5_activoDeBaja`, `HistoricoPagina.test` (CA17) OK; V1 y V17 OK | Izan Ruzafa | Francisco Torres | Cerrado |
| HU-08-CA11, CA12 | C1 (crítico): Q5 decía «solo responsable de fiabilidad», en contra de CA11, FR-007, el contrato y el menú | analyze (2.ª pasada) | `spec.md` (Q5), `plan.md` (decisión 7), `tasks.md` | T016, T017 · `c858495` | `IndicadoresTest.hu08_ca11_rolesConAcceso`, `hu08_ca12_rolesSinAcceso` OK | Francisco Torres | Izan Ruzafa | Resuelto |

---

## 8. Despliegue y uso

### 8.1 Requisitos previos

Solo **Docker Desktop** (con Docker Compose v2) y Git.

### 8.2 Instalación y arranque

```powershell
git clone https://github.com/irg72-ua/IR-Practica1Grupal.git
cd IR-Practica1Grupal
docker compose up --build
```

La aplicación queda en <http://localhost:8080>; la API, en la misma dirección bajo `/api`. No hay
que crear ningún fichero: `docker-compose.yml` trae como valores por defecto los de prueba de
`.env.example`.

### 8.3 Comandos útiles

```powershell
docker compose down                                   # parar conservando los datos
docker compose down -v                                # parar y borrar los datos
docker compose --profile test run --rm backend-test   # pruebas del backend
docker compose --profile test run --rm frontend-test  # pruebas del frontend
```

### 8.4 Usuarios de ejemplo

Contraseña de **prueba** `demo1234` para todos: `admin` (administrador), `planificador` y
`planificador2`, `fiabilidad`, `tecnico1`, `tecnico2` y `tecnico3`; `tecnico4` está dado de baja y
no puede entrar.

### 8.5 Manual de usuario breve

- **Técnico**: «Mis órdenes» (filtros Todas/Hoy/Esta semana) → detalle → «Iniciar» → marcar el
  checklist, añadir repuestos y cerrar con el tiempo empleado. «Reportar avería» y «Mis averías».
- **Planificador**: «Planes» y «Checklists»; «Órdenes y carga» para generar, reajustar o cancelar;
  «Avisos» para las averías críticas; «Histórico» e «Indicadores».
- **Responsable de fiabilidad**: «Histórico» e «Indicadores» (por activo y por línea, periodo y
  planta).
- **Administrador**: «Activos» (árbol, alta, baja y reactivación), «Tipos de activo» y
  «Repuestos».

---

## 9. Planificación y seguimiento

### 9.1 Método de trabajo

Siguiendo la guía del proyecto:

1. **Base común en el ordenador de un integrante** (Izan, 2026-10-08 a 2026-10-22): historias,
   constitución, las 8 specs con su reparto, plan y modelo de datos comunes, contratos, esqueleto
   del proyecto y ramas `spec-001` a `spec-008`.
2. **Trabajo individual**: cada integrante en sus 4 ramas, con el ciclo specify → clarify → plan →
   tasks → analyze → implement → converge, repetido cuando hizo falta.
3. **Integración**: cada rama entra en `main` por pull request revisada por el compañero
   (constitución VII); los cambios de base común se acuerdan por escrito.

Reparto (`docs/agrupamiento.md`): Izan, HU-01, 02, 03 y 07 (planificación y datos maestros);
Francisco, HU-04, 05, 06 y 08 (operativa del técnico e indicadores).

### 9.2 Tareas por especificación

| Spec | Tareas hechas | Abiertas | Qué queda abierto |
|---|---:|---:|---|
| 000 base común | 62 | 0 | — (T062 cerrada el 2026-11-20, tras la T061 de Francisco) |
| 001 | 51 | 0 | — |
| 002 | 61 | 0 | — (T057: V1–V20 por API 20/20 y N1–N12 en navegador 11/12; N10 OK tras la PR #13) |
| 003 | 53 | 0 | — |
| 004 | 39 | 0 | — |
| 005 | 36 | 0 | — |
| 006 | 32 | 0 | — |
| 007 | 38 | 0 | — |
| 008 | 24 | 0 | — |
| **Total** | **396** | **0** | Todas las tareas cerradas |

### 9.3 Iteraciones

| Fecha | Iteración | Contenido |
|---|---|---|
| 8 oct | Inicio | README y reparto de historias (`970744c`) |
| 22 oct | Base común | Esqueleto, constitución 1.2.0, 8 specs, plan, modelo de datos y contratos (`73c8314`) |
| 23 oct | Specs de Francisco | 004 implementada; plan, tareas, clarify y analyze de 005, 006 y 008 |
| 29 oct | HU-01 | spec-001 completa y cambios de base común asociados |
| 5 nov | HU-02 | spec-002 completa (PR #1) |
| 12 nov | Integración I | 003, 004, 005 y 007 en `main` (PR #2–#6); converge de 004 y 005 |
| 13 nov | Integración II | segundo analyze e implementación de 006 y 008 (PR #7–#9); revisión de integración y arreglo de pruebas intermitentes (PR #10–#11) |
| 19 nov | Cierre | acuerdos finales, cierre de 007 y 002 (PR #12), tema visual (PR #13), cierre de Francisco: converge de 006 y 008, `activoDeBaja`, `planPorHoras` (R4), cierre de T031 y validación Fase 0 (`cierre-francisco`) |
| 20 nov | Entrega | fusión del cierre de Francisco y de la memoria (PR #14 y #15), cierre de T057 de 002 y T062 de base común, datos de ejemplo ampliados (`V1_2`) y demo en vídeo (`demo/`) |
| 21 nov | Pasada final | dossier de refinamiento (Izan); tres situaciones por historia en los clarify de Francisco; analyze final de las 8 specs y segunda iteración de todos los converge, con 20 hallazgos documentales (15 corregidos, 5 aceptados); demo ampliada (HU-02 y HU-03 vuelven a grabarse con 14 escenarios más) y corrección de la etiqueta «referencia» de los planes por horas |

### 9.4 Historial de commits

- 70 commits en `main` al cerrar la entrega, de los que 28 son de fusión. Sin contar las
  fusiones: **22 de Izan Ruzafa y 20 de Francisco Torres**. Mensajes en español con el prefijo de
  la spec o de la base común.
- Patrón por historia: **«spec-00N: clarify, plan, tareas, analyze…»** → **«base común: …»**
  (cuando la historia cambia el modelo o un contrato, en un commit aparte para que cada commit
  compile) → **«spec-00N: implementación…»** → **«spec-00N: converge…»** → **PR y merge**. Por
  ejemplo, en 006: `01b4363` (specs) → `5d56ffc` (segundo analyze y corrección) → `9ea85e4`
  (implementación) → PR #8 (`7353fbe`) → `614035f` (converge).
- Las ramas `spec-001` a `spec-008` se conservan en GitHub tras su fusión.
- La coautoría de la IA figura en los commits en los que participó.

### 9.5 Pull requests y fusiones

Desde la PR #1 (5 de noviembre) el código de las historias entró en `main` por pull request.
Antes, del 23 al 29 de octubre, las specs de Francisco (solo documentos) y spec-001 se fusionaron
con commits de *merge* directos, y el cierre de spec-002 del 19 de noviembre también entró así.
El 20 de noviembre, tras las PR #14 y #15, el cierre de T057/T062, los datos de ejemplo `V1_2`,
la demo y este ajuste de cifras de la memoria se subieron a `main` como commits directos de
documentación y datos.
La revisión cruzada de las PR #4–#9 se hizo al integrarlas y se completó a posteriori, como
recoge `memoria/integracion-main.md` §1 y §11.

| PR | Rama | Autor de la rama | Contenido | Merge en `main` | Fecha |
|---|---|---|---|---|---|
| — | `spec-005`, `spec-006`, `spec-008` | Francisco | specs, plan, tareas, clarify y analyze | `ebb364f`, `8acd83a`, `b749dea` | 23 oct |
| — | `spec-001` | Izan | HU-01 completa | `3b85658` | 29 oct |
| #1 | `spec-002` | Izan | HU-02 completa | `d292cbe` | 5 nov |
| #2 | `spec-003` | Izan | HU-03 completa y base común | `3e6123c` | 12 nov |
| #3 | `spec-001-pruebas-intermitentes` | Izan | pruebas del frontend de 001 sin errores intermitentes | `842b42a` | 12 nov |
| #4 | `spec-004` | Francisco | HU-04 y su converge | `9dcc48c` | 12 nov |
| #5 | `spec-005` | Francisco | implementación de HU-05 | `64170b4` | 12 nov |
| #6 | `spec-007` | Izan | HU-07 completa y base común | `28e5f0c` | 12 nov |
| #7 | `spec-005` | Francisco | converge de 005 tras integrar 003 | `02d8723` | 13 nov |
| #8 | `spec-006` | Francisco | segundo analyze e implementación de HU-06 | `7353fbe` | 13 nov |
| #9 | `spec-008` | Francisco | segundo analyze e implementación de HU-08 | `ab12630` | 13 nov |
| #10 | `integracion-main` | Izan | revisión de integración con recorridos cruzados | `227787a` | 13 nov |
| #11 | `frontend-pruebas-mensajes` | Izan | cierre común de avisos en las pruebas del frontend | `00737ca` | 13 nov |
| #12 | `spec-007-cierre-base-comun` | Izan | cierre de T034 de 007 y acuerdos del 19-11 | `35f228e` | 19 nov |
| — | `spec-002` | Izan | U1 y T059–T061 de 002 | `369d782` | 19 nov |
| #13 | `frontend-tema-industrial` | Izan | tema visual común y menú plegable en móvil | `ac605cd` | 19 nov |
| #14 | `cierre-francisco` | Francisco | converge de 006 y 008, `activoDeBaja`, `planPorHoras` (R4), cierre de T031 y validación Fase 0 | `f165767` | 20 nov |
| #15 | `memoria` | Francisco | memoria del proyecto (`docs/memoria.md`) y agrupamiento | `79f025b` | 20 nov |

No se usaron issues ni etiquetas: el seguimiento se hizo con `tasks.md` y con los registros de
`memoria/`.

### 9.6 Coordinación entre los dos integrantes

- Cada cambio que afectaba al otro se registró en `memoria/cambios-base-comun-izan.md` y
  `memoria/cambios-base-comun-francisco.md`, con quién lo propone, a quién afecta y cuándo se
  aceptó.
- Las dependencias entre historias (por ejemplo, 005 necesita `OrdenesService` de 003) se
  vigilaron en el plan común y se resolvieron con simulacros temporales retirados en converge.
- Los acuerdos finales (riesgos R3, R4 y R6 y cambios B1–B5 de spec-007) están en
  `memoria/integracion-main.md` §12.

---

## 10. Conclusiones

### 10.1 Qué se consiguió

- Las 8 historias implementadas, integradas en `main` y verificadas: 134 criterios con prueba
  automática, recorridos de verificación de todas las specs y un recorrido integrado de 19/19 pasos.
- Una base común que permitió a dos personas trabajar en paralelo sin conflictos de modelo, con
  los límites entre módulos comprobados automáticamente.
- Un historial que muestra el ciclo SDD, incluidas las vueltas atrás (segundos analyze,
  converges con tareas correctivas).

### 10.2 Qué aportó cada skill de Spec Kit

| Skill | Qué aportó en este proyecto |
|---|---|
| clarify | Resolvió dudas funcionales antes de diseñar (por ejemplo, si el cierre es atómico o qué pasa con un activo de baja) |
| analyze | Detectó incoherencias documentales: en 006 y 008, la segunda pasada encontró 4 hallazgos críticos cada una que habrían acabado en código incorrecto |
| converge | Detectó diferencias de implementación tras integrar: simulacros sobrantes, campos del contrato que faltaban (`activoDeBaja`) o fallos visibles solo en el navegador |

### 10.3 Problemas encontrados

- **Dependencias entre historias de personas distintas**: obligaron a implementar con simulacros
  y a repetir el converge cuando entraba la spec de la que se dependía.
- **Documentos que se desalinean**: el primer analyze de 006 y 008 no detectó numeraciones de
  criterios desplazadas; una segunda pasada con más contexto sí.
- **Validaciones de la IA**: hubo que revisar críticamente lo que generaba el asistente (por
  ejemplo, un cambio que tocaba ficheros comunes y se deshizo para respetar el reparto).

### 10.4 Trabajo futuro y deuda técnica

- **R6** (deuda técnica acordada): unificar los DTO de órdenes de spec-004 (`OrdenResumen`,
  `OrdenDetalle`) con los de spec-003 (`OrdenesDtos`).
- Mostrar el número de avisos sin leer en el menú común al entrar el planificador: HU-06-CA7 se
  aclaró (clarify del 19-11) para que se vea en la bandeja «Avisos», sin tocar el `Layout` común;
  llevarlo al menú sería una mejora de la base común.
- Integración continua con GitHub Actions y etiquetas por hito, que no se usaron en esta parte.

### 10.5 Uso responsable de la IA

Los asistentes (Claude Code y opencode) ejecutaron los comandos de Spec Kit, redactaron
borradores y escribieron código y pruebas. Las decisiones de producto (clarify), los acuerdos de
base común, la aceptación de cada cambio del compañero y la revisión de las PR fueron de los
integrantes, y quedan registrados en `memoria/`. Las desviaciones de método, como escribir las
pruebas a la vez que el código, se han documentado en lugar de ocultarlas.

---

## 11. Demo

La demo está en la carpeta `demo/` del repositorio y sigue el formato de la de referencia de la
asignatura: una página estática `demo/index.html` (con `demo/datos.js`) que reproduce los vídeos
de `demo/video/`. Se abre con doble clic, sin servidor ni conexión. Tiene tres modos:

- **Demo completa** (30:32): todos los vídeos seguidos, con un índice que salta a
  cada historia y a cada escenario;
- **Por historia**: un vídeo por historia, con la lista de escenarios y el criterio
  HU-0N-CAm que cubre cada uno;
- **Vídeo corto** (18 s): cuatro historias seguidas (HU-03, HU-04,
  HU-05 y HU-07), como pide `readme_video.pdf`.

Cada escenario empieza con un rótulo («HU-0N-CAm — título»), así que los vídeos se entienden sin
voz. Hay casos correctos y casos de error, permiso o estado. En total son 9 vídeos y
106 escenarios:

| Vídeo | Historia | Rol | Escenarios | Duración |
|---|---|---|---:|---:|
| `01-activos.mp4` | Jerarquía de activos y catálogo de repuestos | Administrador de datos maestros (consulta: todos los roles) | 10 | 2:56 |
| `02-planes.mp4` | Planes preventivos por tiempo o por horas de uso | Planificador (lecturas: también el técnico) | 18 | 7:02 |
| `03-ordenes.mp4` | Generación automática de OT y reparto de la carga | Planificador | 20 | 7:20 |
| `04-mis-ordenes.mp4` | El técnico consulta sus órdenes | Técnico de mantenimiento | 10 | 1:35 |
| `05-ejecucion.mp4` | El técnico registra la ejecución de una orden | Técnico de mantenimiento | 11 | 2:21 |
| `06-averias.mp4` | Reporte de averías y aviso urgente | Técnico (también el planificador); avisos: planificador | 7 | 1:49 |
| `07-historico.mp4` | Histórico de intervenciones de un activo | Planificador y responsable de fiabilidad | 13 | 2:29 |
| `08-indicadores.mp4` | Indicadores MTBF y MTTR por activo y por línea | Responsable de fiabilidad (también el planificador) | 8 | 1:27 |
| `09-flujo.mp4` | Flujo completo: de la generación al indicador | Planificador, técnico, responsable de fiabilidad y administrador | 9 | 3:30 |
| `corto.mp4` | Generar, consultar, ejecutar y ver en el histórico | Planificador y técnico | 4 | 0:18 |

El vídeo `09-flujo` es la versión en pantalla del recorrido A y del caso B8 de
`memoria/recorridos/recorrido_integracion.py` (§7.4). Sigue un mismo activo, CMP-01:

1. se genera su preventiva y se asigna a la técnica menos ocupada;
2. la técnica la ejecuta y la cierra;
3. reporta una avería crítica;
4. el planificador recibe el aviso y asigna la correctiva;
5. la técnica cierra la correctiva: la avería se resuelve y el activo vuelve a estar operativo;
6. el histórico muestra las dos intervenciones y los indicadores cuentan el fallo con su MTTR.

Termina con un activo dado de baja que tiene una orden pendiente: la orden no se puede iniciar ni
reajustar, pero sí cancelar.

**Cómo se grabó** (reproducible; los scripts están en `demo/grabacion/`):

- `grabar.py` graba cada vídeo con Playwright (Chromium, 1280×720, `locale es-ES`), guiado por
  `historias.py`.
  - Antes de cada vídeo reinicia los datos (`docker compose down -v` + `up -d`), así que todos
    empiezan con los datos de ejemplo (`V1_1` + `V1_2`) recién cargados.
  - Apunta el segundo en que empieza cada escenario.
- `montar.py` convierte la grabación a MP4 H.264 y saca un póster por vídeo. También concatena
  el vídeo completo, recorta el corto y escribe `datos.js`.
- En ninguna grabación hubo errores de JavaScript en la consola.

Grabado el 20 de noviembre de 2026 sobre `main` con los datos de ejemplo ampliados (Planta
Valencia). Las fechas que se ven son relativas al día de la grabación.

**Ampliación del 21 de noviembre.** Los vídeos de HU-02 (de 10 a 18 escenarios) y HU-03 (de 12 a
20) se volvieron a grabar para enseñar los criterios que faltaban: en HU-02, el cambio de
periodicidad (CA19), la lectura igual a las horas actuales (CA18), la reanudación de los planes al
reactivar el activo (CA14), la actualización de varios planes por una lectura (CA15), la orden ya
generada que no cambia (CA20), la nueva referencia al cerrar una orden con lectura (CA16) y los
permisos del técnico (CA12); en HU-03, la prioridad fija (CA14), las fronteras del horizonte
(CA19, CA20), el plan en suspenso (CA21), las lecturas que acercan o agotan las horas (CA24, CA25) y
el activo de baja con su reactivación (CA22, CA23). Con eso, los rótulos de los escenarios citan
**122 de los 134 criterios** (HU-02, HU-04, HU-06 y HU-08 al completo). No salen en pantalla HU-01
CA4, CA7, CA11 y CA18, HU-03 CA15 a CA17 (empates y sobrecarga en la asignación, que dependen de
cargas que los datos de ejemplo no reproducen), HU-05 CA11 y HU-07 CA4, CA10, CA16 y CA18; los
cubren las pruebas automáticas. Tampoco se muestra que el campo de lectura de HU-02-CA18 rechace
más de 2 decimales o más de 9.999.999 h: el campo los recorta antes de enviarlos y el rechazo del
servidor lo comprueba la prueba de backend.

Los scripts se adaptaron para grabarse cualquier día de la semana (la lista de órdenes muestra una
semana y los datos de ejemplo son relativos a hoy; el 21 era sábado) y `montar.py` admite volver a
montar solo algunos vídeos (`python demo/grabacion/montar.py 02-planes 03-ordenes`).

---

## 12. Anexos

### 12.1 Repositorio

La URL está en el [apartado 2](#2-url-del-repositorio-en-github). Rama principal: `main`.

### 12.2 Documentos del proyecto

| Documento | Ubicación |
|---|---|
| Constitución | `.specify/memory/constitution.md` |
| Historias de usuario | `docs/historias.md` |
| Reparto y agrupamiento | `docs/agrupamiento.md`, `docs/reparto.md` |
| Plan, modelo de datos, contratos y tareas comunes | `specs/000-base-comun/` |
| Specs de cada historia | `specs/001-…` a `specs/008-…` (`spec.md`, `plan.md`, `tasks.md`, `quickstart.md`) |
| Evidencias de clarify, analyze, implement y converge | `memoria/0N-…-spec-00N.md` |
| Cambios de base común | `memoria/cambios-base-comun-izan.md`, `memoria/cambios-base-comun-francisco.md` |
| Revisión de integración y acuerdos | `memoria/integracion-main.md` |
| Dossier de refinamiento (balance, registro mínimo, matriz de trazabilidad) | `memoria/05-dossier-refinamiento.md` |
| Validación de la Fase 0 | `memoria/fase0-validacion.md` |
| Scripts de recorrido | `memoria/recorridos/` |
| Registro de commits (`git log` legible, sin necesidad de `.git`) | `memoria/historial-commits.md` |

### 12.3 Prompts más relevantes

Petición orientativa de la guía para specify, usada al crear las 8 specs:

```text
Esta es la narrativa y estas son nuestras 8 historias de usuario. Trabajamos en un grupo de 2
personas y cada una se responsabilizará de 4 historias. Propón un reparto y genera 8 specs, una
por historia, identificadas como spec-001, spec-002, …, spec-008.
```

Cada documento de `memoria/` incluye en su apartado «Comando utilizado» la orden exacta que se
dio al asistente, por ejemplo:

```text
/speckit-analyze spec-006 (reporte de averías), segunda pasada antes de implementar: tras
entrar spec-001, 002, 003, 004, 005 y 007 en main. Cruzar spec.md, plan.md y tasks.md con
contracts/06-averias.md, data-model.md, servicios-entre-modulos.md y los avisos de Izan.
```

### 12.4 Incidencias y cómo se resolvieron

| Incidencia | Resolución |
|---|---|
| Pruebas del frontend con `window is not defined` intermitente | Cierre común de los avisos de Ant Design en `test/setup.js` (PR #11) |
| Ruta de ejecución daba 500 con `OrdenesService` sin implementar | Implementación de 005 con simulacro y converge cuando entró 003 |
| Plan y tareas de 006 y 008 en contradicción con la spec | Segundo analyze y corrección documental antes del código |
| Fecha con nanosegundos en la pantalla de ejecución | Formato común `DD/MM/YYYY HH:mm` (T034 de 005) |
| Aviso de componente obsoleto (`List` de Ant Design 6.6) | Sustitución por tarjetas (T032 de 006) |
| La lectura de horas se pedía en todas las preventivas | `planPorHoras` en el contrato 05 (R4, T036 de 005) |

### 12.5 Glosario

- **MTBF** (tiempo medio entre fallos): horas de alta del activo ÷ número de fallos del periodo.
- **MTTR** (tiempo medio de reparación): media de las horas entre la detección y la resolución de
  las averías resueltas.
- **Orden preventiva / correctiva**: nace de un plan / nace de una avería.
- **Base común**: constitución, plan, modelo de datos y contratos compartidos por las 8 specs.
- **Converge**: comparación del código con la spec, el plan y las tareas que añade tareas
  correctivas.

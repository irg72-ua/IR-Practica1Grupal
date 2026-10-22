<!--
Informe de impacto de la enmienda (temporal: eliminar antes del commit)
- Versión: 1.1.0 → 1.2.0 (MINOR: guía ampliada de forma sustancial; no se elimina ni se
  redefine ningún principio).
- Principios modificados: II. Pila tecnológica obligatoria (JDK 21 y mvnw dentro de las
  imágenes; nueva viñeta «Ejecución» solo con Docker).
- Secciones modificadas: «Restricciones técnicas» (un único comando
  `docker compose up --build`, sin modo local, pruebas en contenedores, configuración por
  variables de entorno, `.env.example` y `.env` en `.gitignore`); «Flujo de trabajo», punto 5
  (pruebas ejecutadas en contenedores).
- Secciones añadidas / eliminadas: ninguna.
- Artefactos dependientes: specs/000-base-comun/plan.md, research.md (R15) y quickstart.md
  ✅ ya coherentes (ajustados el 2026-10-22). Plantillas de .specify/templates ✅ sin cambios
  necesarios. README.md ⚠ pendiente de escribir en la Fase 0 con los comandos Docker.
- TODO aplazados: ninguno.
-->
# Constitución de SI-12 Mantenimiento Preventivo de Activos Industriales

Proyecto de la Práctica Grupal I de Ingeniería de Requisitos, desarrollado en pareja por
Izan Ruzafa y Francisco Torres mediante Spec-Driven Development con GitHub Spec Kit, siguiendo
la guía `guia_proyecto_SDD_parte_I.pdf`.

## Principios fundamentales

### I. Idioma español

Toda la documentación, especificaciones, planes, tareas, comentarios del código, mensajes de
commit, mensajes de error y textos de la interfaz DEBEN estar en español. Los identificadores
de código PUEDEN seguir convenciones técnicas, pero los nombres de dominio (Activo,
OrdenTrabajo, Averia...) se mantienen en español.

**Justificación**: el proyecto se evalúa en una asignatura en español y los usuarios finales
(técnicos, planificadores) trabajan en español.

### II. Pila tecnológica obligatoria

- Frontend: React + Vite + Ant Design.
- Backend: Spring Boot con arquitectura modular, un módulo por dominio: `activos`, `planes`,
  `ordenes`, `ejecucion`, `averias`, `indicadores`, `usuarios`.
- Base de datos: PostgreSQL ejecutado en Docker.
- Compilación: JDK 21 y Maven wrapper (`mvnw`), usados DENTRO de las imágenes Docker; no se
  depende de un JDK, un Maven, un Node ni un PostgreSQL instalados en la máquina.
- Ejecución: la aplicación completa (base de datos, backend y frontend) y sus pruebas se
  ejecutan EXCLUSIVAMENTE con Docker (ver «Restricciones técnicas»).

No se DEBEN introducir frameworks ni bases de datos alternativos sin enmendar esta
constitución. Un módulo NO DEBE acceder directamente a los repositorios de otro módulo; usa
sus servicios públicos.

**Justificación**: es la pila propuesta por el enunciado y facilita repartir el trabajo por
dominio sin interferencias.

### III. Arquitectura en capas

El backend sigue estrictamente controlador REST → servicio → repositorio:

- Los controladores solo validan la entrada, comprueban permisos y delegan en el servicio.
- Toda regla de negocio (generación de OT, cálculo de periodicidades, MTBF/MTTR, prioridad,
  avisos) DEBE residir en la capa de servicio.
- Los repositorios solo acceden a datos.
- El frontend NO DEBE contener lógica de negocio: muestra datos y envía peticiones; las
  validaciones de interfaz son solo de comodidad y se repiten en el backend.

**Justificación**: concentra las reglas en un único lugar comprobable con pruebas unitarias.

### IV. Spec-Driven Development (NO NEGOCIABLE)

- Ningún código de aplicación se escribe sin la spec, el plan y las tareas previos de la
  historia correspondiente.
- Las historias de usuario se identifican `HU-01` a `HU-08`.
- Cada historia tiene exactamente una spec: `spec-001` a `spec-008`, donde `spec-00N`
  corresponde a `HU-0N`. Su carpeta es `specs/00N-<nombre-corto>/` y su rama git `spec-00N`.
- Cada criterio de aceptación se numera `HU-0N-CAm` (por ejemplo `HU-03-CA2`) y se redacta en
  formato Dado/Cuando/Entonces.
- Cada criterio DEBE ser trazable a al menos una tarea y a al menos una prueba; las tareas y
  pruebas citan el identificador del criterio que cubren.
- Los cambios de rumbo se reflejan primero en la spec y después en el código (loop
  engineering visible en el historial).

**Justificación**: es la metodología evaluada; la trazabilidad alimenta la matriz exigida en
el refinamiento.

### V. Pruebas por criterio de aceptación

- Cada criterio `HU-0N-CAm` DEBE tener al menos una prueba automatizada que lo verifique.
- Backend: JUnit (con Spring Boot Test para integración con la base de datos).
- Frontend: pruebas de componente o pruebas e2e.
- El nombre o la descripción de cada prueba DEBE incluir el identificador del criterio.
- Una historia no se considera terminada si alguna de sus pruebas falla.

**Justificación**: hace verificable cada criterio y permite pruebas de regresión
reproducibles en converge y en la verificación integrada.

### VI. Seguridad por roles

- Autenticación simple con cuatro roles: `TECNICO`, `PLANIFICADOR`,
  `RESPONSABLE_FIABILIDAD` y `ADMIN_DATOS_MAESTROS`.
- Cada endpoint del backend DEBE declarar y comprobar el rol o roles autorizados; un acceso
  sin permiso devuelve 403 y sin autenticar devuelve 401.
- El frontend oculta las opciones no permitidas, pero la comprobación válida es la del backend.
- No se suben al repositorio contraseñas ni credenciales reales; los usuarios de ejemplo usan
  contraseñas de prueba documentadas como tales.

**Justificación**: los escenarios de permisos forman parte obligatoria de clarify y de la
verificación integrada.

### VII. Trabajo en equipo trazable

- Reparto: Izan Ruzafa es responsable de spec-001, spec-002, spec-003 y spec-007; Francisco
  Torres de spec-004, spec-005, spec-006 y spec-008.
- La base común (esta constitución, las 8 specs y el plan técnico y modelo de datos comunes)
  se sube directamente a `main`.
- A partir de ahí, cada historia se desarrolla en su rama `spec-00N`, con commits realizados
  por su responsable, y su código entra en `main` solo mediante pull request revisada y
  aprobada por el otro integrante. No se hace push directo a `main` de código de historias.

**Justificación**: el enunciado exige autoría trazable (commits, specs, tareas) y revisión
cruzada entre compañeros; la base común debe estar disponible para ambos antes de empezar.

### VIII. Plan técnico y modelo de datos comunes

- El plan técnico y el modelo de datos son COMUNES a las 8 specs y se guardan en
  `specs/000-base-comun/`.
- El plan de cada spec solo concreta o ajusta la base común y NO DEBE contradecirla.
- Las entidades compartidas son: Planta, Linea, Activo, TipoActivo, ChecklistItem, Repuesto,
  PlanPreventivo, OrdenTrabajo, RegistroEjecucion, ConsumoRepuesto, Averia, Aviso y Usuario.
  Ninguna spec DEBE crear entidades duplicadas o alternativas a estas.
- Cualquier cambio en la base común (nuevas entidades, campos, relaciones o decisiones de
  arquitectura) DEBE acordarse entre los dos integrantes, aplicarse primero en
  `specs/000-base-comun/` y revisarse por ambos.

**Justificación**: las historias de ambos integrantes dependen de las mismas entidades y
decisiones; un cambio unilateral rompería el trabajo del otro.

## Restricciones técnicas

- La aplicación completa (base de datos, backend y frontend) se ejecuta EXCLUSIVAMENTE con
  Docker y DEBE arrancar con un único comando, `docker compose up --build`, desde la raíz del
  repositorio, siguiendo solo las instrucciones del `README.md`. No se exige ni se documenta
  un modo de ejecución local fuera de contenedores.
- Las pruebas automatizadas (backend y frontend) también se ejecutan en contenedores, con
  comandos documentados en el `README.md`; una prueba solo cuenta como superada si pasa así.
- La configuración se pasa por variables de entorno. El repositorio incluye un
  `.env.example` solo con valores de prueba; el `.env` real NO DEBE subirse (está en
  `.gitignore`).
- El esquema y los datos de ejemplo se cargan de forma reproducible al arrancar.
- La API REST usa JSON, rutas en español por dominio (por ejemplo `/api/activos`) y códigos
  HTTP estándar (400 entrada inválida, 401, 403, 404, 409 conflicto de estado).
- Se prioriza la simplicidad: no se añaden capas, servicios o dependencias que ninguna
  historia necesite.

## Flujo de trabajo y puertas de calidad

1. Base común: constitución, las 8 specs y `specs/000-base-comun/` (plan técnico y modelo de
   datos), subidos directamente a `main`.
2. Por spec, en su rama `spec-00N` y repetible en bucle: `/speckit-specify` →
   `/speckit-clarify` → `/speckit-plan` → `/speckit-tasks` → `/speckit-analyze` →
   `/speckit-implement` → `/speckit-converge`. Orden de dependencias recomendado:
   spec-001 → spec-002 → spec-003 → spec-004 → spec-005/spec-006 → spec-007 → spec-008.
3. El plan de cada spec DEBE incluir una comprobación explícita de cumplimiento de esta
   constitución y de coherencia con `specs/000-base-comun/`.
4. Las evidencias de clarify, analyze y converge se guardan en `memoria/`.
5. Antes de abrir una pull request: todas las pruebas pasan (ejecutadas en contenedores) y las tareas de la spec están
   marcadas con su estado real.
6. El revisor comprueba en la pull request la trazabilidad criterio → tarea → prueba y el
   cumplimiento de los principios III, V, VI y VIII.

## Gobernanza

- Esta constitución prevalece sobre cualquier otra práctica o preferencia del proyecto.
- Las enmiendas requieren el acuerdo de los dos integrantes y se registran en
  `estado_proyecto.md`.
- Versionado semántico: MAJOR para eliminar o redefinir principios; MINOR para añadir
  principios o secciones o ampliar sustancialmente una guía; PATCH para aclaraciones y
  correcciones de redacción.
- Cualquier incumplimiento detectado en revisión o en `/speckit-analyze` se registra como
  hallazgo y se corrige antes de integrar en `main`, o se justifica explícitamente en el plan.

**Versión**: 1.2.0 | **Ratificada**: 2026-10-22 | **Última enmienda**: 2026-10-22

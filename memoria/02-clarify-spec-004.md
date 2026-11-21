# Clarify de spec-004 (`/speckit-clarify`)

**Fecha**: 2026-10-23 · **Ámbito**: `specs/004-consulta-ordenes-tecnico/spec.md` ·
**Responsable**: Francisco Torres (con opencode, siguiendo el flujo de `.claude/skills/speckit-clarify`)

## Comando utilizado

```text
/speckit-clarify
```

## Procedimiento

Escaneo de ambigüedad y cobertura de la spec contra la taxonomía del skill (alcance funcional,
modelo de datos, interacción/UX, calidad no funcional, integración, casos límite, terminología),
cruzado con la constitución v1.2.0 y la base común (`contracts/03-ordenes.md`,
`contracts/00-convenciones-api.md`, `data-model.md`). El script `check-prerequisites.ps1` no
funciona fuera de Claude Code porque resuelve el directorio de feature desde
`.specify/feature.json`; se trabajó directamente sobre la ruta de la spec.

Se formularon 4 preguntas (una a la vez, con recomendación justificada); las respuestas quedan
en la sección `Clarifications` del propio spec y se integraron en los FR y CAs afectados.

## Preguntas y decisiones

| # | Pregunta | Opciones | Decisión | Integrada en |
|---|----------|----------|----------|--------------|
| Q1 | ¿Qué incluye el filtro «esta semana»? (HU-04-CA6) | A) lunes–domingo, sin retrasadas previas · B) semana + retrasadas previas · C) ventana móvil 7 días | **A**: semana natural lunes–domingo; retrasadas de semanas anteriores solo en «Todas» y «Hoy» | `Clarifications`, FR-005, HU-04-CA6 |
| Q2 | Detalle de una orden propia ya COMPLETADA/CANCELADA por URL directa | A) 404 · B) 200 solo lectura | **A**: 404 «No encontrada»; la UI muestra «orden cerrada» | `Clarifications`, HU-04-CA4, FR-006 |
| Q3 | Cómo se muestra el detalle de una orden correctiva (sin checklist) | A) ocultar sección · B) mensaje + avería | **B**: «Esta orden correctiva no tiene checklist» y, debajo, los datos de la avería | `Clarifications`, HU-04-CA7 |
| Q4 | Dónde vive la acción «Iniciar» (004 es solo lectura, 005 modifica) | A) botón que navega a HU-05 · B) botón en 004 que llama a la API de 005 · C) página aparte de HU-005 | **A**: botón «Iniciar» en el detalle de una orden PENDIENTE que navega al módulo `ejecucion` (HU-05); spec-004 no modifica la orden | `Clarifications`, Escenario 2, FR-008 |

## Hallazgos sin pregunta (ya resueltos por la base común)

- Retrasada: `estado ∈ {PENDIENTE, EN_CURSO} ∧ fechaProgramada < hoy` (`data-model.md`).
- Paginación por defecto `?pagina=0&tamano=20`, máximo 100 (`contracts/00` §3).
- 403 vs 404 en detalle: 403 para orden de otro técnico, 404 para inexistente/cerrada
  (`contracts/03-ordenes.md`).
- Desempate de igual prioridad y fecha: por fecha programada ascendente (FR-002); con datos
  reales no hay dos órdenes idénticas en la misma fecha en los datos de ejemplo.

## Revalidación de la checklist de requisitos

`checklists/requirements.md`: **16/16 → 16/16** ítems en verde. Sin regresiones: las
clarificaciones no introdujeron detalles de implementación prohibidos ni ambigüedades nuevas;
los CAs siguen en formato Dado/Cuando/Entonces y comprobables.

## Tres situaciones de la historia

Añadido el 2026-11-21 al preparar la entrega: las tres situaciones que se tuvieron en cuenta al
aclarar la historia (recorrido habitual, entrada inválida y permisos o estado), con las
decisiones de clarify que las fijan, los criterios que las recogen, las pruebas automáticas que
las comprueban y el vídeo de la demo donde se ven. No cambia ninguna decisión: solo las agrupa.

| Situación | Qué debe pasar | Decisión de clarify | Criterios | Pruebas (backend) | Demo |
|---|---|---|---|---|---|
| Recorrido habitual | El técnico ve sus órdenes sin cerrar ordenadas por prioridad y fecha, filtra por hoy o esta semana y abre el detalle con la ubicación y la checklist (o la avería si es correctiva); sin órdenes, un mensaje de que no tiene trabajo asignado | Q1 (semana lunes–domingo), Q3 (correctiva con datos de la avería), Q4 («Iniciar» lleva a HU-05) | HU-04-CA1, CA2, CA3, CA5, CA6, CA7, CA8 | `hu04_ca1_listaOrdenadaPorPrioridad`, `hu04_ca8_listaVacia`, `hu04_ca3_ubicacionCompletaDelActivo`, `hu04_ca6_filtrosHoyYSemana`, `hu04_ca7_detallePreventiva`, `hu04_ca7_detalleCorrectivaConAveria` | `04-mis-ordenes.mp4` |
| Entrada inválida | Pedir por URL el detalle de una orden propia ya cerrada devuelve «no encontrada»; un filtro fuera de la lista cerrada (`TODAS`, `HOY`, `SEMANA`) devuelve 400 con el campo | Q2 (orden cerrada → 404); contrato 03 (filtro) | HU-04-CA4 | `hu04_ca4_detalleDeOrdenCerradaDevuelve404`, `hu04_ca4_lasCerradasNoAparecenEnLaLista`, `filtroInvalidoDevuelve400` (T013) | `04-mis-ordenes.mp4` |
| Permisos o estado | Un técnico no ve órdenes de otro; otros roles no entran en «Mis órdenes»; una orden de un activo dado de baja se marca y no se puede iniciar | Q4 (004 es solo lectura); acuerdo R6 (`activoDeBaja`) | HU-04-CA9, CA10, CA3 | `hu04_ca9_noVeOrdenesDeOtroTecnico`, `hu04_ca10_rolesSinAcceso`, `hu04_ca3_activoDeBaja` | `04-mis-ordenes.mp4` |

## Diff de `spec.md` (antes → después)

Generado con `git diff 73c8314 1d8533d -- specs/004-consulta-ordenes-tecnico/spec.md` (añadido el 2026-11-21 al preparar la entrega).

`73c8314` es el borrador de la spec creado en el esqueleto inicial; `1d8533d` es el commit que integra el clarify (sección `Clarifications`).

```diff
diff --git a/specs/004-consulta-ordenes-tecnico/spec.md b/specs/004-consulta-ordenes-tecnico/spec.md
index 22801dc..011becc 100644
--- a/specs/004-consulta-ordenes-tecnico/spec.md
+++ b/specs/004-consulta-ordenes-tecnico/spec.md
@@ -2,11 +2,13 @@
 
 **Identificador**: spec-004 · **Historia**: HU-04 · **Responsable**: Francisco Torres
 
-**Rama prevista**: `spec-004` (no creada todavía)
+**Rama**: `spec-004` (creada el 2026-10-23 desde `main`)
 
 **Creada**: 2026-10-22
 
-**Estado**: Borrador
+**Estado**: Implementado (2026-10-23; clarify/plan/tareas/analyze 2026-10-23; backend 34/34 y
+frontend 17/17 en verde en contenedores; pendiente recorrer quickstart V1–V11 en navegador y
+revisión del PR por Izan)
 
 **Entrada**: narrativa SI-12 (primer párrafo, «saber qué se espera de él ese día») e historia
 HU-04 de `docs/historias.md`.
@@ -16,6 +18,26 @@ HU-04 de `docs/historias.md`.
 Como técnico de mantenimiento, quiero consultar mis órdenes de trabajo asignadas, ordenadas por
 prioridad y con la ubicación exacta del activo, para saber qué hacer primero y dónde.
 
+## Clarifications
+
+### Session 2026-10-23
+
+- Q: Cuando el técnico filtra por «esta semana» en «mis órdenes», ¿qué órdenes debe incluir
+  exactamente ese filtro? (HU-04-CA6) → A: Lunes–domingo de la semana en curso; las retrasadas
+  de semanas anteriores NO aparecen en «esta semana» (solo en «Todas» y «Hoy»).
+- Q: Si el técnico abre por URL directa (o recarga tras cerrarla en HU-05) el detalle de una
+  orden suya que ya está COMPLETADA o CANCELADA, ¿qué debe devolver el sistema?
+  (HU-04-CA4/CA9) → A: 404 «No encontrada»: el detalle solo existe para órdenes
+  PENDIENTE/EN_CURSO del propio técnico. La UI muestra un aviso «orden cerrada».
+- Q: El detalle de una orden correctiva no lleva checklist (base común: solo las preventivas
+  copian checklist). ¿Cómo se muestra en el detalle de «mis órdenes»? (HU-04-CA7) → A: Se
+  muestra la sección con el mensaje «Esta orden correctiva no tiene checklist» y, debajo, los
+  datos de la avería.
+- Q: «Mis órdenes» es de solo lectura, pero el técnico necesita un camino para iniciar la
+  ejecución. ¿Dónde vive la acción «Iniciar»? (integración 004 ↔ 005) → A: Botón «Iniciar» en
+  el detalle de una orden PENDIENTE que **navega** al flujo de ejecución de HU-05 (módulo
+  `ejecucion`); spec-004 no modifica la orden.
+
 ## Escenarios de usuario y pruebas *(obligatorio)*
 
 ### Escenario 1 - Ver mis órdenes ordenadas por prioridad (Prioridad: P1)
@@ -41,7 +63,8 @@ técnico, comprobar el orden exacto en que aparecen.
   **entonces** se muestra la ubicación completa: planta › línea › activo (código y nombre) y la
   descripción de la ubicación del activo.
 - **HU-04-CA4**: **Dado** un técnico con órdenes completadas o canceladas, **cuando** consulta
-  sus órdenes, **entonces** esas órdenes no aparecen en la lista de trabajo.
+  sus órdenes, **entonces** esas órdenes no aparecen en la lista de trabajo **ni son
+  consultables por el detalle** (devuelven «no encontrada»).
 - **HU-04-CA5**: **Dado** una orden con fecha programada anterior a hoy y sin cerrar,
   **cuando** el técnico consulta sus órdenes, **entonces** aparece marcada como «retrasada».
 
@@ -50,17 +73,24 @@ técnico, comprobar el orden exacto en que aparecen.
 ### Escenario 2 - Filtrar y ver el detalle (Prioridad: P2)
 
 El técnico puede limitar la lista a las órdenes de hoy o de la semana actual y abrir el detalle
-de una orden para ver su checklist y los repuestos vinculados al activo antes de ir.
+de una orden para ver su checklist y los repuestos vinculados al activo antes de ir. El detalle
+de una orden PENDIENTE incluye un botón «Iniciar» que navega al flujo de ejecución de HU-05
+(módulo `ejecucion`); esta vista no modifica la orden.
 
 **Prueba independiente**: aplicar el filtro «hoy» y abrir el detalle de una orden.
 
 **Criterios de aceptación**:
 
-- **HU-04-CA6**: **Dado** un técnico con órdenes para hoy y para la semana que viene, **cuando**
-  filtra por «hoy», **entonces** solo ve las órdenes programadas para hoy y las retrasadas.
+- **HU-04-CA6**: **Dado** un técnico con órdenes para hoy, una retrasada de la semana anterior
+  y otra programada para el lunes de la semana en curso, **cuando** filtra por «hoy», **entonces**
+  ve las órdenes de hoy y las retrasadas de cualquier semana; **y cuando** filtra por «esta
+  semana», **entonces** solo ve las programadas entre el lunes y el domingo de la semana en
+  curso (la retrasada de la semana anterior no aparece en este filtro, aunque sí en «Todas»).
 - **HU-04-CA7**: **Dado** una orden de la lista, **cuando** el técnico abre su detalle,
   **entonces** ve el checklist de la orden, los repuestos vinculados al activo y, si es
-  correctiva, la descripción y gravedad de la avería de origen.
+  correctiva, la descripción y gravedad de la avería de origen; si la orden es correctiva (sin
+  checklist), el detalle muestra el mensaje «Esta orden correctiva no tiene checklist» y, debajo,
+  los datos de la avería.
 - **HU-04-CA8**: **Dado** un técnico sin órdenes asignadas sin cerrar, **cuando** consulta sus
   órdenes, **entonces** ve un mensaje claro de que no tiene trabajo asignado.
 
@@ -99,11 +129,17 @@ de una orden para ver su checklist y los repuestos vinculados al activo antes de
   del activo y descripción de la ubicación).
 - **FR-004**: El sistema DEBE marcar como retrasadas las órdenes sin cerrar con fecha
   programada anterior a hoy.
-- **FR-005**: El sistema DEBE permitir filtrar por «hoy» (incluye retrasadas) y «esta semana».
+- **FR-005**: El sistema DEBE permitir filtrar por «hoy» (incluye las retrasadas de cualquier
+  semana) y por «esta semana» (lunes–domingo de la semana en curso; no incluye retrasadas de
+  semanas anteriores, que solo aparecen en «Todas» y «Hoy»).
 - **FR-006**: El sistema DEBE mostrar el detalle de una orden con su checklist, los repuestos
-  vinculados al activo y, si es correctiva, los datos de la avería.
+  vinculados al activo y, si es correctiva, los datos de la avería. El detalle solo existe para
+  órdenes PENDIENTE o EN_CURSO del técnico autenticado; una orden de otro técnico devuelve
+  «acceso denegado» y una orden cerrada (COMPLETADA o CANCELADA), «no encontrada».
 - **FR-007**: El sistema DEBE impedir que un técnico consulte órdenes de otro técnico y que
   otros roles accedan a esta vista.
+- **FR-008**: El detalle de una orden PENDIENTE DEBE mostrar un botón «Iniciar» que navegue al
+  flujo de ejecución (HU-05, módulo `ejecucion`); esta vista no modifica la orden.
 
 ### Entidades clave
 
```

## Siguiente paso

`/speckit-plan` sobre spec-004 (plan técnico de la historia, coherente con
`specs/000-base-comun/`).

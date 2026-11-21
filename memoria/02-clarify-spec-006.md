# Clarify de spec-006 (`/speckit-clarify`)

**Fecha**: 2026-10-23 · **Ámbito**: `specs/006-reporte-averias/spec.md` ·
**Responsable**: Francisco Torres (con opencode, siguiendo el flujo de `.claude/skills/speckit-clarify`)

## Comando utilizado

```text
/speckit-clarify
```

## Procedimiento

Escaneo de ambigüedad de la spec contra la taxonomía del skill, cruzado con la constitución
v1.2.0 y la base común (`contracts/06-averias.md`, `contracts/servicios-entre-modulos.md`,
`data-model.md` §«averia» y §«Reglas de prioridad»). Se formularon 6 preguntas (una a la vez,
con recomendación justificada); las respuestas quedan en la sección `Clarifications` del
propio spec.

## Preguntas y decisiones

| # | Pregunta | Opciones | Decisión | Integrada en |
|---|----------|----------|----------|--------------|
| Q1 | ¿Cómo se entrega el aviso urgente? (HU-06-CA6) | A) solo in-app · B) email · C) in-app + email | **A**: solo in-app (bandeja + polling); sin notificaciones externas | `Clarifications`, FR-007 |
| Q2 | ¿Quién puede reportar averías? (HU-06-CA11) | A) TEC y PLAN · B) solo TEC | **A**: TEC y PLAN (contrato 06); el menú ya reserva el enlace a esos roles | `Clarifications`, FR-001, HU-06-CA11 |
| Q3 | Prioridad de la orden correctiva creada | A) = gravedad · B) siempre ALTA | **A**: igual a la gravedad (data-model §«Reglas de prioridad») | `Clarifications`, FR-004 |
| Q4 | Avería sobre activo ya EN_AVERIA (caso límite) | A) permitir con aviso · B) bloquear | **A**: permitir; la respuesta incluye `avisos` y el activo solo vuelve a OPERATIVO sin averías abiertas | `Clarifications`, HU-06-CA8, FR-003 |
| Q5 | Lectura de avisos (autor y alcance) | A) cualquier planificador, `leido` común · B) leído individual | **A**: `POST /api/avisos/{id}/lectura` idempotente; `leido`/`leidoPor` único por avería (data-model §«Aviso») | `Clarifications`, FR-008 |
| Q6 | Fecha por defecto de `fechaDeteccion` | A) ahora, futura → 400 · B) siempre manual | **A**: ahora (`Clock`); fecha futura → 400 (HU-06-CA4); `fechaRegistro` la pone el backend | `Clarifications`, HU-06-CA4 |

## Hallazgos sin pregunta (ya resueltos por la base común)

- Transiciones del activo (OPERATIVO↔EN_AVERIA) y `exigirNoDeBaja`/`cambiarEstado`
  (`servicios-entre-modulos.md`).
- Cierre de la avería por HU-05 (`AveriasService.resolverPorOrden`); el aviso se lee en la
  bandeja, no se cierra.
- `AveriaDto`/`AvisoDto` y errores exactos (400 con `campos`, 404 activo) según el contrato
  06.
- `ux_averia_abierta_por_activo`: solo una avería abierta por activo en la BD (data-model);
  el caso «ya tiene avería abierta» se detecta comprobando el activo EN_AVERIA y se devuelve
  en `avisos` (no se crean duplicados en BD).

## Revalidación de la checklist de requisitos

`checklists/requirements.md`: ítems en verde; los CAs siguen siendo comprobables.

## Tres situaciones de la historia

Añadido el 2026-11-21 al preparar la entrega: las tres situaciones que se tuvieron en cuenta al
aclarar la historia (recorrido habitual, entrada inválida y permisos o estado), con las
decisiones de clarify que las fijan, los criterios que las recogen, las pruebas automáticas que
las comprueban y el vídeo de la demo donde se ven. No cambia ninguna decisión: solo las agrupa.

| Situación | Qué debe pasar | Decisión de clarify | Criterios | Pruebas (backend) | Demo |
|---|---|---|---|---|---|
| Recorrido habitual | El técnico reporta una avería; el activo pasa a «en avería», se crea la orden correctiva con prioridad igual a la gravedad y, si es crítica, el planificador recibe un aviso en «Avisos» | Q1 (aviso solo en la aplicación), Q3 (prioridad = gravedad), Q5 (lectura común), Q7 (número de no leídos al abrir «Avisos») | HU-06-CA1, CA2, CA6, CA7, CA8, CA9, CA10 | `hu06_ca1_reportarAveriaMedia`, `hu06_ca2_ordenCorrectiva`, `hu06_ca2_prioridadIgualAGravedad`, `hu06_ca6_*`, `hu06_ca7_bandejaYTotal` | `06-averias.mp4` |
| Entrada inválida | Sin activo, descripción o gravedad, o con fecha futura: no se registra nada y se marca el campo | Q6 (fecha por defecto = ahora; futura → 400) | HU-06-CA3, CA4 | `hu06_ca3_camposObligatorios`, `hu06_ca4_fechaDeteccion` | `06-averias.mp4` |
| Permisos o estado | Un activo dado de baja no admite averías; solo técnico y planificador reportan; solo el planificador ve y marca avisos; un activo ya en avería admite otra con aviso | Q2 (reportan TEC y PLAN), Q4 (avería sobre activo en avería) | HU-06-CA5, CA11, CA12 | `hu06_ca5_activoDeBaja`, `hu06_ca11_rolesSinPermisoParaReportar`, `hu06_ca12_avisosSoloPlanificador` | `06-averias.mp4` |

## Diff de `spec.md` (antes → después)

Generado con `git diff 73c8314 01b4363 -- specs/006-reporte-averias/spec.md` (añadido el 2026-11-21 al preparar la entrega).

`73c8314` es el borrador de la spec creado en el esqueleto inicial; `01b4363` es el commit que integra el clarify (sección `Clarifications`).

```diff
diff --git a/specs/006-reporte-averias/spec.md b/specs/006-reporte-averias/spec.md
index ee3cf56..81d5755 100644
--- a/specs/006-reporte-averias/spec.md
+++ b/specs/006-reporte-averias/spec.md
@@ -2,11 +2,11 @@
 
 **Identificador**: spec-006 · **Historia**: HU-06 · **Responsable**: Francisco Torres
 
-**Rama prevista**: `spec-006` (no creada todavía)
+**Rama**: `spec-006` (creada el 2026-10-23 desde `main`)
 
 **Creada**: 2026-10-22
 
-**Estado**: Borrador
+**Estado**: Planificado (clarify 2026-10-23; plan y tareas 2026-10-23; pendiente de implementar)
 
 **Entrada**: narrativa SI-12 (tercer párrafo, «a veces una máquina falla sin previo aviso…») e
 historia HU-06 de `docs/historias.md`.
@@ -14,8 +14,32 @@ historia HU-06 de `docs/historias.md`.
 ## Historia de usuario
 
 Como técnico de mantenimiento, quiero reportar una avería imprevista con su gravedad, de forma
-que si es crítica se avise urgentemente al planificador y se cree una orden correctiva, para que
-las averías graves se atiendan cuanto antes.
+que si es crítica se avise urgentemente al planificador y se cree una orden correctiva, para
+que las averías graves se atiendan cuanto antes.
+
+## Clarifications
+
+### Session 2026-10-23
+
+- Q: ¿Cómo se entrega el aviso urgente a los planificadores (HU-06-CA6)? → A: Solo dentro de
+  la aplicación (bandeja de avisos con contador no leídos y polling de 30 s en el frontend);
+  no se envían correos ni SMS (constitución: sin notificaciones externas).
+- Q: ¿Quién puede reportar una avería? → A: Técnicos y planificadores
+  (`POST /api/averias`, roles TEC y PLAN del contrato 06); el menú ya reserva «Reportar
+  avería» a esos roles. RESPONSABLE_FIABILIDAD y ADMIN_DATOS_MAESTROS reciben 403 (HU-06-CA11).
+- Q: ¿Qué prioridad tiene la orden correctiva creada? → A: Igual a la gravedad de la avería
+  (BAJA→BAJA … CRITICA→CRITICA), según `data-model.md` §«Reglas de prioridad»; la crea
+  `OrdenesService.crearCorrectiva` (spec-003) dentro de la misma transacción.
+- Q: ¿Se puede reportar una avería sobre un activo que ya está «en avería»? → A: Sí (caso
+  límite): se registra igual y la respuesta incluye el campo `avisos` advirtiendo que ya
+  tiene una avería abierta; el activo permanece EN_AVERIA y solo vuelve a OPERATIVO cuando no
+  le quede ninguna abierta (HU-05 cierra la última).
+- Q: ¿Quién marca un aviso como leído y qué ve cada planificador? → A: Cualquier planificador
+  (`POST /api/avisos/{id}/lectura`, idempotente); el aviso es único por avería crítica
+  (1:1) y su estado `leido`/`leidoPor` es común a todos los planificadores
+  (`data-model.md` §«Aviso»).
+- Q: ¿Qué fecha tiene la avería por defecto? → A: `fechaDeteccion` = ahora (`Clock`); si el
+  técnico indica otra, no puede ser futura (HU-06-CA4); `fechaRegistro` la pone el backend.
 
 ## Escenarios de usuario y pruebas *(obligatorio)*
 
```

### Sesión de clarify posterior (2026-11-19)

La spec recibió una segunda sesión de clarify el 2026-11-19 (HU-06-CA7, cierre de la T031 del converge); no está en la tabla de preguntas de este fichero.

Generado con `git diff 614035f 436f1b3 -- specs/006-reporte-averias/spec.md`.

```diff
diff --git a/specs/006-reporte-averias/spec.md b/specs/006-reporte-averias/spec.md
index 777d7b2..4d16288 100644
--- a/specs/006-reporte-averias/spec.md
+++ b/specs/006-reporte-averias/spec.md
@@ -7,8 +7,7 @@
 **Creada**: 2026-10-22
 
 **Estado**: Implementado (2026-11-12; en `main` con la PR #8). Converge del 2026-11-19: T032
-hecha; T031 (aviso visible al entrar, HU-06-CA7) bloqueada hasta decidir si se toca un fichero
-común
+hecha y T031 cerrada por aclaración de HU-06-CA7
 
 **Entrada**: narrativa SI-12 (tercer párrafo, «a veces una máquina falla sin previo aviso…») e
 historia HU-06 de `docs/historias.md`.
@@ -43,6 +42,12 @@ que las averías graves se atiendan cuanto antes.
 - Q: ¿Qué fecha tiene la avería por defecto? → A: `fechaDeteccion` = ahora (`Clock`); si el
   técnico indica otra, no puede ser futura (HU-06-CA4); `fechaRegistro` la pone el backend.
 
+### Session 2026-11-19
+
+- Q: ¿Dónde ve el planificador el número de avisos no leídos (HU-06-CA7)? → A: En la bandeja
+  «Avisos» del menú, destacado en su cabecera junto a la lista. El menú y la estructura comunes
+  (`Layout.jsx`) no se modifican desde esta spec. Cierra la T031 (converge del 2026-11-19).
+
 ## Escenarios de usuario y pruebas *(obligatorio)*
 
 ### Escenario 1 - Reportar una avería (Prioridad: P1)
@@ -91,9 +96,9 @@ el aviso y la orden de prioridad crítica.
 - **HU-06-CA6**: **Dado** un activo operativo, **cuando** el técnico reporta una avería
   crítica, **entonces** se crea un aviso urgente «no leído» para los planificadores con el
   activo, su ubicación, la descripción y la hora, y la orden correctiva tiene prioridad crítica.
-- **HU-06-CA7**: **Dado** un aviso urgente no leído, **cuando** un planificador entra en el
-  sistema, **entonces** ve destacado el número de avisos no leídos y la lista de avisos con los
-  más recientes primero.
+- **HU-06-CA7**: **Dado** un aviso urgente no leído, **cuando** un planificador abre «Avisos»
+  en el menú, **entonces** ve destacado el número de avisos no leídos y la lista de avisos con
+  los más recientes primero.
 - **HU-06-CA8**: **Dado** un aviso urgente, **cuando** el planificador lo abre y lo marca como
   leído, **entonces** deja de contar como no leído y puede ir directamente a la orden
   correctiva asociada.
```

## Siguiente paso

`/speckit-plan` sobre spec-006.

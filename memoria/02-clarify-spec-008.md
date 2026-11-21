# Clarify de spec-008 (`/speckit-clarify`)

**Fecha**: 2026-10-23 · **Ámbito**: `specs/008-indicadores-fiabilidad/spec.md` ·
**Responsable**: Francisco Torres (con opencode, siguiendo el flujo de `.claude/skills/speckit-clarify`)

## Comando utilizado

```text
/speckit-clarify
```

## Procedimiento

Escaneo de ambigüedad de la spec contra la taxonomía del skill, cruzado con la constitución
v1.2.0 y la base común (`contracts/08-indicadores.md`,
`contracts/servicios-entre-modulos.md`, `data-model.md` §«averia» y §«alta»). Se formularon 6
preguntas; las respuestas quedan en la sección `Clarifications` del propio spec.

## Preguntas y decisiones

| # | Pregunta | Opciones | Decisión | Integrada en |
|---|----------|----------|----------|--------------|
| Q1 | ¿La gravedad BAJA cuenta como fallo? | A) todas · B) solo MEDIA+ | **A**: todas las averías del periodo (HU-08-CA1 no filtra) | `Clarifications`, FR-001 |
| Q2 | ¿Qué horas usa el MTBF si el activo se dio de alta en el periodo? | A) hasta 24 h/día desde el alta · B) periodo completo | **A**: horas naturales 24 h, limitadas por el alta del activo (HU-08-CA8) | `Clarifications`, FR-002 |
| Q3 | Periodo por defecto y fechas inválidas | A) últimos 12 meses; futura o desde>hasta → 400 · B) mes natural | **A**: últimos 12 meses (`Clock`); 400 si `hasta` es futura o `desde` > `hasta` (HU-08-CA5) | `Clarifications`, FR-004 |
| Q4 | ¿Averías sin resolver entran al MTTR? | A) solo resueltas · B) todas estimadas | **A**: solo las resueltas (con `fechaResolucion`); las abiertas cuentan como fallo (HU-08-CA2) | `Clarifications`, FR-003 |
| Q5 | ¿Qué rol accede? | A) solo RESPONSABLE_FIABILIDAD · B) también PLAN | **A**: solo RESPONSABLE_FIABILIDAD; resto → 403 (HU-08-CA11) | `Clarifications`, FR-006 |
| Q6 | Ordenación por defecto de la tabla | A) `nombre` asc; usuario reordena · B) MTBF asc | **A**: el backend no ordena (contrato 08); el frontend ordena por defecto por nombre y permite reordenar (HU-08-CA4) | `Clarifications`, FR-005 |

## Hallazgos sin pregunta (ya resueltos por la base común)

- Definiciones de MTBF/MTTR fijadas en la propia spec (Escenario 1) y en el contrato 08.
- `IndicadorActivo`/`IndicadorLinea` y campos exactos (`fallos`, `mtbf`, `mttr` con nulos)
  según `contracts/08-indicadores.md`.
- Datos de `Averia` (detección, resolución, orden correctiva) según `data-model.md`; el
  cálculo usa `AveriasService.deActivoEnPeriodo`/`averiasEnPeriodo` (firmas ya fijadas).
- `Europe/Madrid` única zona horaria (R11); el cálculo en horas se hace con la diferencia
  entre instantes, no con calendario.

## Revalidación de la checklist de requisitos

`checklists/requirements.md`: ítems en verde; los CAs siguen siendo comprobables.

## Tres situaciones de la historia

Añadido el 2026-11-21 al preparar la entrega: las tres situaciones que se tuvieron en cuenta al
aclarar la historia (recorrido habitual, entrada inválida y permisos o estado), con las
decisiones de clarify que las fijan, los criterios que las recogen, las pruebas automáticas que
las comprueban y el vídeo de la demo donde se ven. No cambia ninguna decisión: solo las agrupa.

| Situación | Qué debe pasar | Decisión de clarify | Criterios | Pruebas (backend) | Demo |
|---|---|---|---|---|---|
| Recorrido habitual | El responsable consulta MTBF y MTTR por activo y por línea en el periodo por defecto (últimos 12 meses), ordena la tabla y filtra por planta | Q1 (todas las gravedades cuentan), Q2 (horas desde el alta), Q4 (MTTR solo con resueltas), Q6 (ordenación en la interfaz) | HU-08-CA1, CA2, CA5, CA6, CA7, CA8, CA10 | `hu08_ca1_mtbf`, `hu08_ca2_mttr`, `hu08_ca6_*`, `hu08_ca10_*` | `08-indicadores.mp4` |
| Entrada inválida | Un periodo con inicio posterior al fin o con fin futuro se rechaza; un activo sin fallos o sin datos muestra un texto en lugar de una cifra | Q3 (periodo por defecto y fechas inválidas → 400) | HU-08-CA9, CA3, CA4 | `hu08_ca9_periodoNoValido`, `hu08_ca3_sinAverias`, `hu08_ca4_*` | `08-indicadores.mp4` |
| Permisos o estado | Solo el responsable de fiabilidad y el planificador acceden; técnico y administrador reciben 403 | Q5, corregida en la segunda pasada de analyze (C1): también el planificador | HU-08-CA11, CA12 | `hu08_ca11_rolesConAcceso`, `hu08_ca12_rolesSinAcceso` | `08-indicadores.mp4` |

## Diff de `spec.md` (antes → después)

Generado con `git diff 73c8314 76ddb3b -- specs/008-indicadores-fiabilidad/spec.md` (añadido el 2026-11-21 al preparar la entrega).

`73c8314` es el borrador de la spec creado en el esqueleto inicial; `76ddb3b` es el commit que integra el clarify (sección `Clarifications`).

```diff
diff --git a/specs/008-indicadores-fiabilidad/spec.md b/specs/008-indicadores-fiabilidad/spec.md
index 4d25a77..364d3f3 100644
--- a/specs/008-indicadores-fiabilidad/spec.md
+++ b/specs/008-indicadores-fiabilidad/spec.md
@@ -2,11 +2,11 @@
 
 **Identificador**: spec-008 · **Historia**: HU-08 · **Responsable**: Francisco Torres
 
-**Rama prevista**: `spec-008` (no creada todavía)
+**Rama**: `spec-008` (creada el 2026-10-23 desde `main`)
 
 **Creada**: 2026-10-22
 
-**Estado**: Borrador
+**Estado**: Planificado (clarify 2026-10-23; plan y tareas 2026-10-23; pendiente de implementar)
 
 **Entrada**: narrativa SI-12 (párrafo «quien responde por la fiabilidad de la planta necesita
 indicadores…») e historia HU-08 de `docs/historias.md`.
@@ -16,6 +16,29 @@ indicadores…») e historia HU-08 de `docs/historias.md`.
 Como responsable de fiabilidad, quiero consultar los indicadores MTBF y MTTR por activo y por
 línea de producción, para detectar los equipos y líneas menos fiables.
 
+## Clarifications
+
+### Session 2026-10-23
+
+- Q: ¿Todas las averías cuentan como «fallo», incluida la gravedad BAJA? → A: Sí, todas las
+  averías registradas (HU-06) cuya detección cae en el periodo cuentan como fallo; la
+  gravedad no filtra (HU-08-CA1 usa 3 averías sin distinguir gravedad).
+- Q: ¿Qué ventana temporal usa el MTBF si el activo fue dado de alta a mitad del periodo? → A:
+  Horas naturales (24 h) entre `desde` y `hasta` (o entre el alta del activo y `hasta`, lo
+  que sea menor); nunca se cuenta tiempo antes del alta (HU-08-CA8, FR-002).
+- Q: ¿Qué periodo por defecto se usa si no se indican fechas? → A: Últimos 12 meses desde
+  hoy (`Clock`), como indica el Escenario 1; `hasta` futura → 400 y `desde` > `hasta` → 400
+  (HU-08-CA5).
+- Q: ¿Cómo se calcula el MTTR de un activo con averías sin resolver (en curso)? → A: Solo
+  entran al MTTR las averías **resueltas** del periodo (con `fechaResolucion`); las no
+  resueltas cuentan como fallo pero no como reparación (HU-08-CA2, FR-003).
+- Q: ¿Qué rol accede a los indicadores? → A: Solo RESPONSABLE_FIABILIDAD
+  (`GET /api/indicadores/...` con `@PreAuthorize("hasRole('RESPONSABLE_FIABILIDAD')")`);
+  el resto de roles recibe 403 (HU-08-CA11, FR-006).
+- Q: ¿La ordenación por defecto de la tabla es por activo o por MTBF? → A: El backend no
+  ordena (`contracts/08`); el frontend ordena por defecto por `nombre` ascendente, y el
+  usuario puede reordenar por MTBF/MTTR/fallos como pide el Escenario 1 (HU-08-CA4).
+
 ## Escenarios de usuario y pruebas *(obligatorio)*
 
 ### Escenario 1 - Indicadores por activo (Prioridad: P1)
```

### Corrección tras el segundo analyze (2026-11-13)

El segundo analyze (`memoria/03-analyze-spec-008-v2.md`, C1 y U1) corrigió la respuesta de Q5 y añadió la sesión de clarify del 2026-11-13; la tabla de preguntas de este fichero conserva el texto original de Q5.

Generado con `git diff 76ddb3b c858495 -- specs/008-indicadores-fiabilidad/spec.md`.

```diff
diff --git a/specs/008-indicadores-fiabilidad/spec.md b/specs/008-indicadores-fiabilidad/spec.md
index 364d3f3..11d766a 100644
--- a/specs/008-indicadores-fiabilidad/spec.md
+++ b/specs/008-indicadores-fiabilidad/spec.md
@@ -6,7 +6,8 @@
 
 **Creada**: 2026-10-22
 
-**Estado**: Planificado (clarify 2026-10-23; plan y tareas 2026-10-23; pendiente de implementar)
+**Estado**: Planificado (clarify 2026-10-23; plan y tareas 2026-10-23, corregidos el 2026-11-13
+tras el segundo analyze; pendiente de implementar)
 
 **Entrada**: narrativa SI-12 (párrafo «quien responde por la fiabilidad de la planta necesita
 indicadores…») e historia HU-08 de `docs/historias.md`.
@@ -32,12 +33,19 @@ línea de producción, para detectar los equipos y líneas menos fiables.
 - Q: ¿Cómo se calcula el MTTR de un activo con averías sin resolver (en curso)? → A: Solo
   entran al MTTR las averías **resueltas** del periodo (con `fechaResolucion`); las no
   resueltas cuentan como fallo pero no como reparación (HU-08-CA2, FR-003).
-- Q: ¿Qué rol accede a los indicadores? → A: Solo RESPONSABLE_FIABILIDAD
-  (`GET /api/indicadores/...` con `@PreAuthorize("hasRole('RESPONSABLE_FIABILIDAD')")`);
-  el resto de roles recibe 403 (HU-08-CA11, FR-006).
+- Q: ¿Qué rol accede a los indicadores? → A: RESPONSABLE_FIABILIDAD y PLANIFICADOR, como
+  dicen HU-08-CA11, FR-007, `contracts/08` y el menú común; el resto de roles recibe 403
+  (HU-08-CA12). *Corregido el 2026-11-13 (segundo analyze, C1): la respuesta original decía
+  «solo RESPONSABLE_FIABILIDAD» y contradecía la base común.*
 - Q: ¿La ordenación por defecto de la tabla es por activo o por MTBF? → A: El backend no
   ordena (`contracts/08`); el frontend ordena por defecto por `nombre` ascendente, y el
-  usuario puede reordenar por MTBF/MTTR/fallos como pide el Escenario 1 (HU-08-CA4).
+  usuario puede reordenar por MTBF/MTTR/fallos como pide el Escenario 1 (HU-08-CA5).
+
+### Session 2026-11-13 (segundo analyze)
+
+- Q: ¿Aparece un activo que no estuvo dado de alta en ningún momento del periodo (alta
+  posterior a `hasta` o baja anterior a `desde`)? → A: No: se excluye de la vista por activo y
+  no cuenta en su línea.
 
 ## Escenarios de usuario y pruebas *(obligatorio)*
 
@@ -131,6 +139,7 @@ MTBF de línea = 1.440 / 6 = 240 h.
 - Avería detectada en el periodo pero resuelta después de su fin: cuenta como fallo y, si ya
   está resuelta al consultar, su tiempo de reparación entra en el MTTR.
 - Línea sin activos: no aparece en la vista por línea.
+- Activo sin ninguna hora de alta en el periodo: no aparece (clarify del 2026-11-13).
 - Los valores se muestran en horas con un decimal.
 
 ## Requisitos *(obligatorio)*
@@ -168,8 +177,7 @@ MTBF de línea = 1.440 / 6 = 240 h.
 
 ## Supuestos
 
-- Todas las averías, de cualquier gravedad, cuentan como fallo; en clarify se decidirá si las
-  de gravedad baja deben excluirse.
+- Todas las averías, de cualquier gravedad, cuentan como fallo (confirmado en clarify).
 - El MTBF usa horas naturales de calendario (el activo se considera disponible 24 h), no horas de
   funcionamiento real.
 - No se muestran gráficos de evolución en esta versión; solo tablas.
```

## Siguiente paso

`/speckit-plan` sobre spec-008.

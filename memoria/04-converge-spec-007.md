# Converge de spec-007 (`/speckit-converge`)

**Fecha**: 2026-11-12 · **Ámbito**: `specs/007-historico-intervenciones/` (`spec.md`, `plan.md`,
`tasks.md`, `quickstart.md`) frente al código de la rama `spec-007` (sin commit) ·
**Responsable**: Izan Ruzafa (con Claude Code) · **Revisor**: Francisco Torres.

> Ciclo hecho por Claude en ausencia del usuario (encargo del 2026-11-12). Las respuestas del
> clarify están confirmadas por Izan el 2026-11-12 (`memoria/02-clarify-spec-007.md`).

## Comando utilizado

```text
4. Converge (/speckit-converge) en memoria/04-converge-spec-007.md
   - Antes/después con un worktree de HEAD en el puerto 8081.
   - Script de recorrido por API en memoria/recorridos/recorrido_spec007.py.
   - Tareas añadidas, con responsable y revisor.
   - En la §3.2, una tabla N1–Nn para que yo haga el recorrido en el navegador, con pasos y
     resultado esperado; déjala en «pendiente».
```

## 1. Procedimiento

1. **Antes**:
   - `git worktree` temporal de `HEAD` (`3e6123c`, `main` con spec-001, 002 y 003, sin
     spec-007). Se copiaron las 25 pruebas nuevas de `BT/indicadores/historico/` y la
     `ServiciosPublicosOrdenesTest` modificada, y se ejecutaron con
     `docker compose -p antes --profile test run --rm backend-test`.
   - La aplicación de `HEAD` como proyecto Docker aparte (`-p antes`, `FRONTEND_PUERTO=8081`)
     y el mismo recorrido por API.
   - Al terminar se eliminó todo (`docker compose -p antes --profile test down -v` y
     `git worktree remove`).
2. **Después**:
   - `docker compose down -v` y `up --build -d` en la rama `spec-007` (datos de ejemplo
     recién cargados).
   - Recorrido del quickstart **por API** con
     [`memoria/recorridos/recorrido_spec007.py`](recorridos/recorrido_spec007.py). Es Python
     con la biblioteca estándar: entra como `planificador`, `fiabilidad`, `tecnico1`, `admin` y
     sin sesión, y comprueba el código HTTP y el cuerpo de cada paso. Son 18 pasos: V4, V18 y
     V20 solo se pueden ver en la interfaz y van a §3.2.
3. **SC-003**: se cargaron por SQL 500 preventivas completadas en CNV-02 (cada una con su
   registro y un consumo) y se midieron 10 peticiones de cada tipo.
4. Baterías completas en contenedores (`backend-test` y `frontend-test`, más `vite build` y
   `oxlint`).
5. Evaluación de convergencia (código frente a FR, CA, decisiones del plan y tareas) y la tarea
   añadida (Fase 9, T038), ya implementada.
6. Al terminar: `down -v` + `up --build -d` (la medición de SC-003 había añadido datos), el
   recorrido completo otra vez (18/18 sobre la versión final, solo lectura) y la aplicación queda
   levantada en <http://localhost:8080> con los datos de ejemplo limpios.

**D** = día de carga de los datos = jueves 2026-11-12.

## 2. Pruebas reproducibles: antes / después

| Comprobación | Cómo reproducirla | Antes (`HEAD` 3e6123c) | Después (`spec-007`) |
|---|---|---|---|
| Pruebas nuevas de spec-007 (`BT/indicadores/historico/*Test`, 25) | `docker compose --profile test run --rm backend-test sh ./mvnw -B test -Dtest='es.ua.si12.mantenimiento.indicadores.historico.*Test'` | **1 / 25**: los endpoints `/api/historico/**` dan 404 («Status expected:<200> but was:<404>»). Solo pasa «orden inexistente → 404», que acierta por casualidad | **25 / 25** |
| Orden por fecha de la intervención (`ServiciosPublicosOrdenesTest.hu07_cerradasPorFechaDeIntervencion`) | `… -Dtest=ServiciosPublicosOrdenesTest` | **Falla** (8/9): `cerradasDeActivo` ordenaba y filtraba por `fechaProgramada` | **9 / 9** |
| Backend completo | `docker compose --profile test run --rm backend-test` | 131 / 131 (sin las nuevas) | **157 / 157** (+26), `ArquitecturaModularTest` en verde (ver §5) |
| Frontend | `docker compose --profile test run --rm frontend-test` | 53 / 53 | **71 / 71** (+18, 4 ficheros nuevos; ver §5); `vite build` correcto; `oxlint` sin avisos en el código de spec-007 |
| Recorrido por API | `python memoria/recorridos/recorrido_spec007.py http://localhost:8080` (8081 para el «antes») | **1 / 18**: solo V1 (la búsqueda de activos de spec-001); el resto da 404 | **18 / 18** (§3.1) |
| Pantalla `/historico` | Navegador con `planificador` | «Pendiente de implementar en spec-007» (`PaginaPendiente`) | Página nueva (§3.2, la comprueba el usuario) |
| SC-003 (lado servidor), 500 intervenciones | 10 peticiones de cada tipo con 500 cerradas en CNV-02 | — | página 1 de 20: media **21 ms** (máx. 25); página 13: 20 ms (22); página de 100: 22 ms (28); resumen: 22 ms (29). Objetivo < 2 s |

## 3. Recorrido del quickstart (T030)

### 3.1 Resultado por API (hecho)

| # | Comprobación por API | Resultado | CA |
|---|---|---|---|
| V1 | `GET /api/activos?texto=PRN&incluirBaja=true` | PRN-01, PRN-02 y PRN-03 (DE_BAJA) | CA17, SC-001 |
| V2 | Histórico de PRN-01 | 6 intervenciones en el orden del quickstart (D−20, D−27, D−30, D−40, D−57, D−60); la cancelada es la 3.ª, con motivo, Ana López y sin tiempo; la pendiente OT-c no sale | CA1, CA2, CA3 |
| V3 | Resumen de PRN-01 | 2 preventivas, 3 correctivas; BAJA 0, MEDIA 1, ALTA 1, CRITICA 1; top 3 ACE-HLP46 7, FLT-ACE 2, RD-6204 2 (empate por código) | CA11, CA14 |
| V5 | Detalle de la preventiva del D−27 | 4 puntos (3 HECHO y 1 NO_APLICA con su observación), 1 FLT-ACE, observaciones e inicio/fin 08:00–09:45 | CA6 |
| V6 | Detalle de la preventiva del D−57 | Técnico «David Pérez» (inactivo), 5 puntos HECHO | CA6, casos límite |
| V7 | Detalle de la correctiva AV-3 | Avería crítica, detección D−20 07:00, resolución D−20 13:00 | CA7 |
| V8 | Detalle de la cancelada y de OT-c | Sin puntos ni consumos y sin horas; OT-c (pendiente) → **409** | CA21 |
| V9 | `tipo=CORRECTIVA` (lista y resumen) | AV-3, AV-2 y AV-1; resumen 0 preventivas y 3 correctivas | CA8, CA11 |
| V10 | `tipo=PREVENTIVA` | 3 (2 completadas + la cancelada); averías por gravedad todas 0 | CA8, CA14 |
| V11 | `desde=D−40&hasta=D−27` | 3, con los dos extremos incluidos | CA9 |
| V12–V13 | Solo `desde=D−30`; `desde=hasta=D−20` | 3; 1 | CA15 |
| V14 | `desde` = D+30 | Vacío y resumen a 0 | casos límite |
| V15 | CNV-02 | Página vacía (su única orden, OT-d, está en curso) | CA3, CA4 |
| V16 | CMP-02 | Avería abierta AV-5 (crítica) con su orden pendiente; 0 intervenciones | CA20, FR-002 |
| V17 | PRN-03 | DE_BAJA desde D−90; 2 intervenciones; detalle y resumen como uno operativo | CA5 |
| V19 | `fiabilidad` | 200 en lista y detalle | CA12 |
| V21 | `tecnico1`, `admin` y sin sesión, en los 3 endpoints | 403 `ACCESO_DENEGADO` × 6 y 401 × 3 | CA13 |
| §4 | Rango invertido, `tipo=OTRA`, fecha `01/02/2026`, `tamano=101` y `0`; activo y orden inexistentes | 400 con `campos` × 5; 404 × 3 | CA10, CA16, CA18 |

### 3.2 Comprobaciones en navegador (**no realizado**)

> **Nota**: Por decisión de Izan, el recorrido en el navegador no se realizó. La cobertura queda en el recorrido por API V1–V20 (18/18) y en las pruebas del frontend (71/71). La parte solo visual (V4, V18, V20 y N19–N20) queda sin comprobar manualmente.

Con `docker compose down -v` y `up --build` (datos de ejemplo frescos; ya está así al terminar
este converge), en <http://localhost:8080>. Contraseña de prueba de todos los usuarios:
`demo1234`.

| # | Usuario | Pasos | Resultado esperado | Resultado |
|---|---|---|---|---|
| N1 | planificador | Menú «Histórico» | Página con el buscador y el mensaje «Busque un activo para ver su histórico» | no realizado |
| N2 | planificador | Escribir «PRN» en el buscador | Sugerencias PRN-01 y PRN-02 con «Operativo» y PRN-03 con «De baja» (gris) | no realizado |
| N3 | planificador | Elegir PRN-01 (cronometrar desde el menú: SC-001 < 20 s) | Cabecera con tipo, «Planta Alicante › Estampación», ubicación y «Operativo»; sin aviso de averías abiertas; resumen con 2 preventivas, 3 correctivas, gravedades (Media 1, Alta 1, Crítica 1) y top 3 (ACE-HLP46 7 l, FLT-ACE 2 ud, RD-6204 2 ud) | no realizado |
| N4 | planificador | Ver la línea de tiempo | 6 intervenciones de la más reciente (AV-3, D−20) a la más antigua (AV-1, D−60), con colores por tipo; la cancelada (3.ª) en gris con «Motivo: Duplicada por error» y sin tiempo | no realizado |
| N5 | planificador | Cambiar a «Tabla» | Las mismas 6, con columnas Fecha, Tipo y estado, Técnico, Tiempo y Origen | no realizado |
| N6 | planificador | Pulsar la preventiva del D−27 | Panel con 4 puntos (3 «Hecho» en verde y 1 «No aplica» en dorado con su observación), el icono de punto crítico donde corresponda, 1 FLT-ACE, «Presión de trabajo correcta.», inicio 08:00 y fin 09:45 | no realizado |
| N7 | planificador | Pulsar la preventiva del D−57 | Técnico «David Pérez» (hoy inactivo) y 5 puntos «Hecho» | no realizado |
| N8 | planificador | Pulsar la correctiva AV-3 | Tarjeta «Avería de origen» con «Gravedad Crítica», descripción, detectada D−20 07:00 y resuelta D−20 13:00 | no realizado |
| N9 | planificador | Pulsar la cancelada | Cabecera, «Cancelada el» y motivo; sin checklist ni consumos | no realizado |
| N10 | planificador | Filtro «Correctivas» y luego «Preventivas» | 3 correctivas (resumen 0/3) y 3 preventivas (resumen con todas las gravedades a 0) | no realizado |
| N11 | planificador | Rango D−40 a D−27; luego solo «Desde» D−30; luego un solo día (D−20) | 3 (AV-2, la cancelada y la del D−27); 3 (AV-3, D−27 y la cancelada); 1 (AV-3) | no realizado |
| N12 | planificador | Rango en fechas futuras | «No hay intervenciones en ese periodo» y resumen a 0 | no realizado |
| N13 | planificador | Buscar y elegir CNV-02 | «No hay intervenciones» | no realizado |
| N14 | planificador | Buscar y elegir CMP-02 | Aviso «Averías abiertas (1)» con AV-5 (Crítica) y «Orden pendiente»; sin intervenciones | no realizado |
| N15 | planificador | Buscar y elegir PRN-03 | Cabecera con «De baja» y la fecha de baja (D−90); 2 intervenciones con detalle y resumen | no realizado |
| N16 | planificador | «Activos» → ficha de PRN-01 → «Ver histórico» | Se abre el histórico de PRN-01 | no realizado |
| N17 | fiabilidad | «Histórico» y la ficha de PRN-01 | Igual que N3, y el botón «Ver histórico» en la ficha | no realizado |
| N18 | tecnico1 y admin | Menú y ficha de PRN-01 | Sin opción «Histórico» ni botón «Ver histórico» | no realizado |
| N19 | planificador | Repetir N3–N6 con la ventana estrecha (móvil, F12 → modo dispositivo) | Tarjetas apiladas, el panel de detalle a pantalla completa, sin desbordes | no realizado |
| N20 | todos | Consola del navegador (F12) durante N1–N19 | Sin errores en rojo | no realizado |

## 4. Evaluación de convergencia

Comprobados: 7 FR, 3 SC, 21 CA, 14 decisiones del plan, los 5 cambios provisionales B1–B5 y
los 8 principios de la constitución.

| Id | Tipo | Gravedad | Origen | Evidencia | Trabajo pendiente |
|---|---|---|---|---|---|
| F1 | partial | BAJA | plan: Validación | El script llamaba «V22» a las comprobaciones de errores de entrada, que en el quickstart están en la §4 sin número | T038 (hecha) |

Sin hallazgos `missing`, `contradicts` ni de constitución:
- los 3 endpoints, el filtro, el resumen, el detalle y los 403/404/409/400 coinciden con el
  contrato más B2–B5;
- `indicadores.historico` solo usa `ActivosService`, `OrdenesService` y su propio repositorio;
- no se ha tocado nada de `ejecucion` ni de `averias`.

Las desviaciones ya anotadas en `tasks.md` se consideran justificadas y no generan tarea: DTO en
`servicio/` por `open-in-view`, `Object[]` en los totales, `em.clear()` en las pruebas, `Flex` en
lugar de `List` y estado con clave en el frontend.

## 5. Tareas añadidas (Fase 9 de `tasks.md`)

| Tarea | Origen | Responsable | Revisor | Estado |
|---|---|---|---|---|
| T038 Alinear la numeración del recorrido por API con el quickstart (§4 en lugar de «V22») | F1 · plan | Izan Ruzafa | Francisco Torres | Hecha |

## 6. Estado de las tareas

Al terminar el converge: 29/38 hechas (T001–T028 y T038). Cierre del 2026-11-12: 34/38
(T001–T033 y T038).
- T029–T033 (cierre, hechas): las baterías y la fusión de prueba se anotan en `tasks.md`. T030 se cierra
  sin el recorrido en el navegador (nota de la §3.2). T032: aviso preparado, lo envía Izan.
  T033: commit y push de la rama `spec-007` (2026-11-12), sin PR.
- Batería final antes del commit (2026-11-12, Docker): backend 157/157 y frontend 71/71
  (18 ficheros), exit 0, sin errores `window is not defined`.
- Abiertas: T034–T037 (Fase 8: base común B1–B5), pendientes del acuerdo con Francisco.
- Actualización (2026-11-19): T035–T037 se hicieron el 2026-11-12 y T034 se cerró el 2026-11-19,
  cuando Francisco aceptó B1–B5. Tareas 38/38.

## Siguiente paso

1. Hecho (2026-11-12): Izan confirmó las 5 respuestas del clarify y decidió no hacer el
   recorrido N1–N20 (T030 cerrada con la nota de la §3.2); commit y push de spec-007 (T033).
2. Con Francisco: aviso de B1–B5 y E1–E3 (T032, lo envía Izan) y acuerdo (T034, hecho el 2026-11-19).
3. Después: la Fase 8 (T035–T037) y la PR a `main`.


## 2.ª iteración de converge (2026-11-21)

**Responsable de la historia**: Izan Ruzafa · **Ejecutado por**: Francisco Torres (con Claude
Code, `.claude/skills/speckit-converge`, Spec Kit 1.0.7), como revisión final de la entrega
cuando Izan ya había cerrado su parte · **Código**: `main` (`e06e058`).

### Comando utilizado

```text
/speckit-converge spec-007 (histórico de intervenciones), segunda iteración tras implementar las tareas de
convergencia (T038): contrastar de nuevo el código con spec.md, plan.md y tasks.md, sin dar
por buenas las tareas marcadas, y comprobar que cada corrección tiene su prueba.
```

### Correcciones de la primera iteración: comprobación actual

| Hallazgo | Tarea | Antes (primera iteración) | Después (comprobado hoy) |
|---|---|---|---|
| F1 (partial): el script llamaba «V22» a la §4 del quickstart | T038 | Nombre de paso que no existe en la guía | `recorrido_spec007.py` usa «§4 errores de entrada y 404»; 18/18 |

Las pruebas «antes/después» de cada corrección están en el §2 de este informe; hoy se repite la
comprobación sobre el código final.

### Evaluación

- **Comprobado**: los 21 criterios `HU-07-CAm` (todos con tarea y prueba automática;
  backend 232/232 y frontend 125/125 sobre el código final; desde `7cc92b1` solo cambian
  documentos, un comentario y la etiqueta «referencia» de la tarjeta de un plan por horas, con su prueba), las FR y SC de la spec, las decisiones del plan y los
  principios I–VIII. La spec no ha cambiado desde la primera iteración (`6a3555f`), salvo la nota del analyze final. El recorrido en el navegador N1–N20 sigue sin hacerse, por decisión de Izan (T030); la parte visual queda en el vídeo `07-historico.mp4` de la demo.
- **Código sin justificación en los documentos**: ninguno.
- **Documentación**: el analyze final del mismo día (`memoria/03-analyze-spec-007-v2.md`)
  corrige el texto desfasado de spec y plan; no afecta al código.

**Resultado**: `converged`, sin hallazgos nuevos. `tasks.md` queda sin cambios, como pide la
skill.

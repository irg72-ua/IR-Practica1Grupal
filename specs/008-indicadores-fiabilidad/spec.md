# Especificación: Indicadores de fiabilidad MTBF y MTTR

**Identificador**: spec-008 · **Historia**: HU-08 · **Responsable**: Francisco Torres

**Rama prevista**: `spec-008` (no creada todavía)

**Creada**: 2026-10-22

**Estado**: Borrador

**Entrada**: narrativa SI-12 (párrafo «quien responde por la fiabilidad de la planta necesita
indicadores…») e historia HU-08 de `docs/historias.md`.

## Historia de usuario

Como responsable de fiabilidad, quiero consultar los indicadores MTBF y MTTR por activo y por
línea de producción, para detectar los equipos y líneas menos fiables.

## Escenarios de usuario y pruebas *(obligatorio)*

### Escenario 1 - Indicadores por activo (Prioridad: P1)

El responsable de fiabilidad elige un periodo (por defecto los últimos 12 meses) y ve, para cada
activo, el número de fallos, el MTBF (tiempo medio entre fallos: cada cuánto falla de media) y
el MTTR (tiempo medio de reparación: cuánto se tarda de media en repararlo). La tabla puede
ordenarse para ver primero los activos con menor MTBF o mayor MTTR.

Definiciones:

- **Fallo**: cada avería registrada (HU-06) cuya detección cae dentro del periodo.
- **MTBF** = horas del periodo durante las que el activo ha estado dado de alta ÷ número de
  fallos del periodo.
- **MTTR** = media, sobre las averías resueltas del periodo, de las horas entre la detección de
  la avería y el cierre de su orden correctiva (HU-05).

**Por qué esta prioridad**: es el núcleo de la historia.

**Prueba independiente**: con un activo que tiene 3 averías en 30 días, resueltas en 2, 4 y 6
horas, comprobar MTBF = 240 h y MTTR = 4 h.

**Criterios de aceptación**:

- **HU-08-CA1**: **Dado** un activo con 3 averías en un periodo de 30 días (720 h), **cuando**
  el responsable consulta los indicadores de ese periodo, **entonces** ve 3 fallos y un MTBF de
  240 h.
- **HU-08-CA2**: **Dado** esas 3 averías resueltas en 2, 4 y 6 horas, **cuando** consulta los
  indicadores, **entonces** ve un MTTR de 4 h.
- **HU-08-CA3**: **Dado** un activo sin averías en el periodo, **cuando** consulta los
  indicadores, **entonces** ve 0 fallos, MTBF «sin fallos en el periodo» y MTTR «sin datos»,
  sin errores.
- **HU-08-CA4**: **Dado** un activo con averías aún abiertas, **cuando** consulta los
  indicadores, **entonces** esas averías cuentan como fallo para el MTBF pero no entran en el
  MTTR, y se indica cuántas están abiertas.
- **HU-08-CA5**: **Dado** la tabla de activos, **cuando** el responsable ordena por MTBF
  ascendente, **entonces** el activo que falla más a menudo aparece el primero.

---

### Escenario 2 - Indicadores por línea de producción (Prioridad: P1)

El responsable ve los mismos indicadores agregados por línea: el MTBF de la línea suma las horas
de alta de todos sus activos y las divide entre el total de fallos de la línea; el MTTR de la
línea es la media de los tiempos de reparación de todas sus averías resueltas.

**Prueba independiente**: con una línea de 2 activos (720 h cada uno, 2 y 4 fallos), comprobar
MTBF de línea = 1.440 / 6 = 240 h.

**Criterios de aceptación**:

- **HU-08-CA6**: **Dado** una línea con dos activos dados de alta todo el periodo de 720 h, con
  2 y 4 fallos, **cuando** el responsable consulta los indicadores por línea, **entonces** ve 6
  fallos y un MTBF de 240 h para la línea.
- **HU-08-CA7**: **Dado** la vista por línea, **cuando** el responsable selecciona una línea,
  **entonces** ve el desglose de indicadores de cada uno de sus activos.

---

### Escenario 3 - Periodo y filtros (Prioridad: P2)

**Criterios de aceptación**:

- **HU-08-CA8**: **Dado** la pantalla de indicadores, **cuando** el responsable cambia el
  periodo, **entonces** todos los indicadores se recalculan solo con las averías detectadas en
  ese periodo.
- **HU-08-CA9**: **Dado** un periodo con fecha de inicio posterior a la de fin o con fecha de
  fin futura, **cuando** el responsable lo aplica, **entonces** el sistema indica que el periodo
  no es válido.
- **HU-08-CA10**: **Dado** varias plantas, **cuando** el responsable filtra por una planta,
  **entonces** solo ve las líneas y activos de esa planta.

---

### Escenario 4 - Permisos (Prioridad: P1)

**Criterios de aceptación**:

- **HU-08-CA11**: **Dado** un usuario con rol responsable de fiabilidad o planificador,
  **cuando** consulta los indicadores, **entonces** puede verlos.
- **HU-08-CA12**: **Dado** un usuario con rol técnico o administrador de datos maestros,
  **cuando** intenta consultar los indicadores, **entonces** el sistema deniega el acceso.

---

### Casos límite

- Activo dado de alta a mitad del periodo o dado de baja durante él: solo cuentan las horas en
  que estuvo dado de alta.
- Avería detectada en el periodo pero resuelta después de su fin: cuenta como fallo y, si ya
  está resuelta al consultar, su tiempo de reparación entra en el MTTR.
- Línea sin activos: no aparece en la vista por línea.
- Los valores se muestran en horas con un decimal.

## Requisitos *(obligatorio)*

### Requisitos funcionales

- **FR-001**: El sistema DEBE calcular, para cada activo y periodo, el número de fallos, el MTBF
  y el MTTR según las definiciones de esta spec.
- **FR-002**: El sistema DEBE calcular los mismos indicadores agregados por línea de producción.
- **FR-003**: El sistema DEBE permitir elegir el periodo (por defecto los últimos 12 meses) y
  filtrar por planta, validando el periodo.
- **FR-004**: El sistema DEBE tratar los casos sin fallos o sin reparaciones resueltas mostrando
  un texto explicativo en lugar de un número.
- **FR-005**: El sistema DEBE permitir ordenar las tablas por número de fallos, MTBF y MTTR.
- **FR-006**: El sistema DEBE mostrar el número de averías abiertas que no entran en el MTTR.
- **FR-007**: El sistema DEBE restringir la consulta a responsables de fiabilidad y
  planificadores.

### Entidades clave

- Solo lectura sobre **Averia**, **OrdenTrabajo** (correctiva), **RegistroEjecucion**,
  **Activo**, **Linea** y **Planta**. Los indicadores se calculan al consultar; no se
  almacenan.

## Criterios de éxito *(obligatorio)*

### Resultados medibles

- **SC-001**: Los indicadores calculados coinciden al 100 % con el cálculo manual en los casos
  de prueba definidos en esta spec.
- **SC-002**: El responsable identifica los 3 activos menos fiables de una planta en menos de 30
  segundos.
- **SC-003**: Los indicadores de una planta con 200 activos y 2.000 averías se muestran en menos
  de 3 segundos.

## Supuestos

- Todas las averías, de cualquier gravedad, cuentan como fallo; en clarify se decidirá si las
  de gravedad baja deben excluirse.
- El MTBF usa horas naturales de calendario (el activo se considera disponible 24 h), no horas de
  funcionamiento real.
- No se muestran gráficos de evolución en esta versión; solo tablas.
- Depende de HU-06 (averías) y HU-05 (cierre de correctivas); para desarrollar en paralelo se
  usan los datos de ejemplo de la base común.

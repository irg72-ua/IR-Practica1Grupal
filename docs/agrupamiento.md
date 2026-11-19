# Agrupamiento

Sistema: **SI-12 — Mantenimiento Preventivo de Activos Industriales**. Grupo de 2 integrantes,
4 historias de usuario por integrante. Reparto acordado el 2026-10-08 (detalle en
[`reparto.md`](reparto.md)).

| Integrante | Usuario de GitHub | Bloque | Historias | Specs y ramas |
|---|---|---|---|---|
| Izan Ruzafa | `irg72-ua` | Planificación y datos maestros | HU-01, HU-02, HU-03, HU-07 | `spec-001`, `spec-002`, `spec-003`, `spec-007` |
| Francisco Torres | `fte4-ua` | Operativa del técnico e indicadores | HU-04, HU-05, HU-06, HU-08 | `spec-004`, `spec-005`, `spec-006`, `spec-008` |

Repositorio: <https://github.com/irg72-ua/IR-Practica1Grupal>

## Por qué así

- **Izan**: las historias que crean los datos de los que dependen las demás (activos, planes y
  órdenes) y el histórico, que las consulta todas.
- **Francisco**: la operativa diaria del técnico (consultar, ejecutar y reportar) y los
  indicadores, que se calculan con las averías y sus reparaciones.

## Dependencias entre integrantes

- 004 y 005 necesitan las órdenes de 003; 005 necesita los planes y lecturas de 002 y los
  repuestos de 001.
- 006 necesita `OrdenesService.crearCorrectiva` de 003; 005 cierra las averías de 006.
- 007 lee lo que guardan 005 y 006; 008 lee las averías de 006 y los activos de 001.

Los servicios que cruzan integrantes están en
`specs/000-base-comun/contracts/servicios-entre-modulos.md`, y los cambios acordados, en
`memoria/cambios-base-comun-izan.md` y `memoria/cambios-base-comun-francisco.md`.

## Base común

Se preparó en el ordenador de Izan (guía, apartado 2) y se revisó entre los dos: constitución,
las 8 specs, plan técnico, modelo de datos y contratos en `specs/000-base-comun/`.

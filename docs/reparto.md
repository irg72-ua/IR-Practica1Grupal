# Reparto de historias de usuario

Sistema: **SI-12 — Mantenimiento Preventivo de Activos Industriales**.
Grupo de 2 integrantes, 4 historias por integrante. Reparto acordado el 2026-10-08.

| Integrante | Bloque | Historias | Specs |
|------------|--------|-----------|-------|
| Izan Ruzafa | Planificación y datos maestros | HU-01, HU-02, HU-03, HU-07 | spec-001, spec-002, spec-003, spec-007 |
| Francisco Torres | Operativa del técnico e indicadores | HU-04, HU-05, HU-06, HU-08 | spec-004, spec-005, spec-006, spec-008 |

## Historias

| ID | Spec | Actor | Historia | Responsable |
|----|------|-------|----------|-------------|
| HU-01 | spec-001 | Administrador de datos maestros | Gestionar la jerarquía de activos (planta › línea › equipo) y el catálogo de repuestos vinculado a cada activo. | Izan Ruzafa |
| HU-02 | spec-002 | Planificador | Definir planes de mantenimiento preventivo por activo con periodicidad por tiempo o por horas de uso. | Izan Ruzafa |
| HU-03 | spec-003 | Planificador | Generación automática de órdenes de trabajo a partir de los planes y reajuste de fechas/técnicos con reparto de carga equilibrado. | Izan Ruzafa |
| HU-04 | spec-004 | Técnico | Consultar las órdenes de trabajo asignadas, ordenadas por prioridad y con la ubicación exacta del activo. | Francisco Torres |
| HU-05 | spec-005 | Técnico | Registrar la ejecución de una orden: tareas según la checklist del tipo de activo, tiempo empleado y repuestos utilizados. | Francisco Torres |
| HU-06 | spec-006 | Técnico | Reportar una avería con su gravedad; si es crítica, generar un aviso urgente al planificador. | Francisco Torres |
| HU-07 | spec-007 | Planificador | Consultar el histórico completo de intervenciones (preventivas y correctivas) de un activo. | Izan Ruzafa |
| HU-08 | spec-008 | Responsable de fiabilidad | Consultar indicadores MTBF y MTTR por activo y por línea de producción. | Francisco Torres |

Cada historia `HU-0N` tiene una única especificación `spec-00N`, en la carpeta `specs/00N-<nombre-corto>/` y la rama git `spec-00N`.
Los criterios de aceptación se numeran `HU-0N-CAm`. El plan técnico y el modelo de datos comunes están en `specs/000-base-comun/`.

# Reparto de historias de usuario

Sistema: **SI-12 — Mantenimiento Preventivo de Activos Industriales**.
Grupo de 2 integrantes, 4 historias por integrante. Reparto acordado el 2026-10-08.

| Integrante | Bloque | Historias |
|------------|--------|-----------|
| Izan Ruzafa | Planificación y datos maestros | H1, H2, H3, H7 |
| Francisco Torres | Operativa del técnico e indicadores | H4, H5, H6, H8 |

## Historias

| ID | Actor | Historia | Responsable |
|----|-------|----------|-------------|
| H1 | Administrador de datos maestros | Gestionar la jerarquía de activos (planta › línea › equipo) y el catálogo de repuestos vinculado a cada activo. | Izan Ruzafa |
| H2 | Planificador | Definir planes de mantenimiento preventivo por activo con periodicidad por tiempo o por horas de uso. | Izan Ruzafa |
| H3 | Planificador | Generación automática de órdenes de trabajo a partir de los planes y reajuste de fechas/técnicos con reparto de carga equilibrado. | Izan Ruzafa |
| H4 | Técnico | Consultar las órdenes de trabajo asignadas, ordenadas por prioridad y con la ubicación exacta del activo. | Francisco Torres |
| H5 | Técnico | Registrar la ejecución de una orden: tareas según la checklist del tipo de activo, tiempo empleado y repuestos utilizados. | Francisco Torres |
| H6 | Técnico | Reportar una avería con su gravedad; si es crítica, generar un aviso urgente al planificador. | Francisco Torres |
| H7 | Planificador | Consultar el histórico completo de intervenciones (preventivas y correctivas) de un activo. | Izan Ruzafa |
| H8 | Responsable de fiabilidad | Consultar indicadores MTBF y MTTR por activo y por línea de producción. | Francisco Torres |

Las especificaciones detalladas de cada historia se encuentran en `specs/` (una por historia).

# Cambios de Francisco que afectan a ficheros comunes o a otras specs

Registro para la revisión cruzada (principio VII) de lo que Francisco Torres hace fuera de sus
módulos o que cambia el comportamiento visto por otras specs. Más reciente arriba.

## 2026-11-21 · spec-002 · etiqueta de los planes por horas (cierre de la entrega)

| # | Fichero o comportamiento | Qué cambia | A quién afecta |
|---|---|---|---|
| F12 | `FE/modulos/planes/PlanesPagina.jsx` (spec-002, de Izan) | La tarjeta de un plan por horas muestra la referencia vigente (`proximasHoras - intervalo`) y no la original. Una línea, con prueba HU-02-CA16; detalle en `memoria/04-converge-spec-002.md` | Solo la pantalla de planes; Izan ya había cerrado su parte |

## 2026-11-19 · spec-005 · acuerdo R4 (rama `cierre-francisco`)

| # | Fichero o comportamiento | Qué cambia | A quién afecta |
|---|---|---|---|
| F11 | `contracts/05-ejecucion.md` (`EjecucionDto`) | Campo nuevo `planPorHoras` (boolean, calculado), compatible hacia atrás. Aplica la propuesta P1, aceptada por Izan el 2026-11-19 (R4) | Solo la pantalla de ejecución (spec-005) |

## 2026-11-13 · spec-008 (rama `spec-008`)

| # | Fichero o comportamiento | Qué cambia | A quién afecta |
|---|---|---|---|
| F9 | `FE/componentes/PaginaDeOpcion.jsx` | +1 línea de registro de ruta (`/indicadores`) | Común (solo registro) |

## 2026-11-12 · spec-006 (rama `spec-006`)

| # | Fichero o comportamiento | Qué cambia | Por qué | A quién afecta |
|---|---|---|---|---|
| F2 | `FE/componentes/PaginaDeOpcion.jsx` | +3 líneas de registro de rutas (`/averias/nueva`, `/averias/mias`, `/avisos`) y sus `import` | Mecanismo común para que cada spec registre sus páginas | Común (solo registro) |
| F3 | `VerificadorUsoActivoAverias` (módulo `averias`, interfaz de `activos`) | Antes devolvía siempre `true`; ahora `true` solo si el activo tiene averías | servicios-entre-modulos (lo implementa 006) | spec-001: un activo sin averías (ni otros datos) se puede borrar al retirarlo |
| F5 | `AveriasService.resolverPorOrden`, `abiertasDeActivo`, `deActivoEnPeriodo`, `averiasEnPeriodo` | Implementados con pruebas | servicios-entre-modulos | spec-005 (ya los usa), 008 |

## 2026-11-12 · spec-005

| # | Fichero o comportamiento | Qué cambia | A quién afecta |
|---|---|---|---|
| F6 | `UsoRepuestoVerificador` (`VerificadorUsoRepuestoEjecucion`, módulo `ejecucion`) | Antes `true` siempre; ahora `true` solo si el repuesto tiene consumos | spec-001 (HU-01-CA17): un repuesto sin consumos se puede borrar |
| F7 | `FE/App.jsx` | +1 ruta `/ejecucion/ordenes/:id` (fuera del menú, como `/mis-ordenes/:id`); ya en `main` (PR #5) | Común (solo registro) |
| F8 | `EjecucionService.registroDeOrden` y `consumosDeActivo` | Implementados (solo cuentan órdenes cerradas), según servicios-entre-modulos | Quien los use |

## Propuestas de Francisco

- **P1 (D5 de spec-005)**: `planPorHoras` en la respuesta de la ejecución. **Aplicada el
  2026-11-19** (F11), tras aceptarla Izan (R4).

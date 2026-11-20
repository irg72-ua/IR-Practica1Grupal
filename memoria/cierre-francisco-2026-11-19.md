# Cierre de la parte de Francisco (2026-11-19)

**Responsable**: Francisco Torres (con Claude Code) · **Revisor**: Izan Ruzafa · **Rama**:
`cierre-francisco` (desde `main` `00737ca`).

Respuesta a las peticiones de `memoria/integracion-main.md` §10 que son de Francisco:

| Petición de Izan | Qué se ha hecho | Evidencia |
|---|---|---|
| 1. Cerrar T030 (006) y T024 (008) | Marcadas, y también T035 (004); `Estado` de 004, 006 y 008 actualizado | `tasks.md` y `spec.md` de cada spec |
| 3. R6: `activoDeBaja` en `/api/mis-ordenes` | Añadido a `OrdenResumen`/`OrdenDetalle` de spec-004, con marca en la lista y el detalle | T038 de spec-004; `memoria/04-converge-spec-004.md` (segunda iteración) |
| 4. Converge de 006 y 008; renombrar la memoria de 005 | `/speckit-converge` de 006 (Fase 9: T031 bloqueada, T032 hecha) y de 008 (convergida); `05-converge-spec-005.md` → `04-converge-spec-005.md` | `memoria/04-converge-spec-006.md`, `memoria/04-converge-spec-008.md` |
| 5. `List` obsoleto en `AvisosPagina.jsx` | Sustituido por tarjetas `Card` (T032 de 006) | Sin avisos de obsoleto en el log del frontend |
| T061 de la base común | Q1–Q14 repetidas en la máquina de Francisco (Q7–Q9 en navegador) | `memoria/fase0-validacion.md` |

Además: aviso de `oxlint` en `MisOrdenesPagina.jsx` corregido (T039 de 004).

**Pruebas en Docker**: backend 232/232 y frontend 123/123; `vite build` correcto; `oxlint` con
0 errores (los 2 avisos restantes están en `AuthContext.jsx` y `ordenes/OrdenesPagina.jsx`, fuera
de las specs de Francisco).

**Quedan fuera de este cierre** (decisiones, no código): la confirmación de B1–B5 de spec-007 y R3
(petición 2), U1 de spec-002, la revisión a posteriori de las PR #3 y #6, y T031 de spec-006
(número de avisos al entrar, que requiere un fichero común).

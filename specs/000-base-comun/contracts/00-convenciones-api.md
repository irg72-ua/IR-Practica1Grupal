# Contrato: convenciones de la API REST y autenticación

Aplica a TODOS los endpoints de las 8 specs. Los ficheros `01-…` a `08-…` de esta carpeta
listan los endpoints por módulo; el plan de cada spec puede concretar campos de los DTO, pero
no cambiar estas convenciones (principio VIII).

## 1. Rutas

- Prefijo `/api`. Recursos en español, plural y en minúsculas con guiones:
  `/api/activos`, `/api/tipos-activo`, `/api/planes`, `/api/ordenes`.
- Cada módulo tiene su prefijo propio (evita que los dos integrantes editen el mismo
  controlador):

| Módulo | Prefijos |
|---|---|
| usuarios | `/api/auth`, `/api/usuarios` |
| activos | `/api/plantas`, `/api/lineas`, `/api/activos`, `/api/tipos-activo`, `/api/repuestos` |
| planes | `/api/planes`, `/api/checklists` |
| ordenes | `/api/ordenes` (planificador, spec-003), `/api/mis-ordenes` (técnico, spec-004) |
| ejecucion | `/api/ejecuciones` |
| averias | `/api/averias`, `/api/avisos` |
| indicadores | `/api/historico` (spec-007), `/api/indicadores` (spec-008) |

- Acciones que no son CRUD se modelan como sub-recurso con sustantivo:
  `POST /api/ordenes/{id}/cancelacion`, `POST /api/ejecuciones/{ordenId}/cierre`.
- Verbos: `GET` consulta, `POST` crea o ejecuta acción, `PUT` reemplaza, `PATCH` modifica
  campos sueltos, `DELETE` elimina o retira.

## 2. Formato

- JSON en UTF-8; nombres de campo en `camelCase` español (`fechaProgramada`,
  `duracionEstimadaHoras`).
- Enumerados como texto en MAYÚSCULAS (`"CRITICA"`, `"EN_CURSO"`). El frontend los traduce a
  etiquetas legibles.
- Fechas `"2026-10-22"`; instantes `"2026-10-22T08:30:00"` (hora de Madrid, sin zona).
- Decimales como número JSON (`1.5`).
- Referencias a otras entidades: en la entrada, por id (`"activoId": 3`); en la salida, id más
  los datos que la pantalla necesita (`"activo": {"id":3,"codigo":"PRN-01","nombre":"…"}`).
  Nunca se serializan entidades JPA directamente: siempre DTO (`record`).

## 3. Listas y paginación

- Las listas que pueden crecer (mis órdenes, histórico, órdenes del planificador) se paginan
  con `?pagina=0&tamano=20` (por defecto 0 y 20, máximo 100) y responden:

```json
{ "contenido": [ … ], "pagina": 0, "tamano": 20, "totalElementos": 57, "totalPaginas": 3 }
```

- Los catálogos pequeños (plantas, tipos, repuestos, técnicos) devuelven un array simple.

## 4. Códigos de estado y errores

| Código | Cuándo |
|---|---|
| 200 | Consulta o modificación correcta |
| 201 | Creación correcta (cabecera `Location` y cuerpo con el recurso) |
| 204 | Borrado o acción sin cuerpo de respuesta |
| 400 | Entrada inválida: falta un campo, formato o valor fuera de rango, regla de validación |
| 401 | No hay sesión iniciada |
| 403 | Rol no autorizado, o recurso de otro usuario (orden de otro técnico) |
| 404 | El recurso no existe |
| 409 | Conflicto de estado o de unicidad: código duplicado, orden cerrada, activo de baja, borrado con dependientes, edición concurrente |

Cuerpo de error común (todos los 4xx):

```json
{
  "estado": 400,
  "codigo": "VALIDACION",
  "mensaje": "El activo no se ha guardado: faltan campos obligatorios.",
  "campos": { "codigo": "Es obligatorio", "ubicacion": "Es obligatoria" }
}
```

- `codigo` ∈ `VALIDACION`, `CONFIRMACION_REQUERIDA`, `NO_AUTENTICADO`, `ACCESO_DENEGADO`,
  `NO_ENCONTRADO`, `CONFLICTO`. `CONFIRMACION_REQUERIDA` (400): la operación es válida pero
  necesita que el usuario la confirme; el frontend pide confirmación y repite la petición con el
  indicador correspondiente (p. ej. `confirmarExceso: true` en spec-005). `campos` solo aparece en errores de validación por campo.
- `mensaje` siempre en español y comprensible para el usuario final; el frontend lo muestra tal
  cual (`message.error` / errores del `Form` de Ant Design).
- Avisos que no bloquean (sobrecarga de un técnico, avería ya abierta en el activo, tipo sin
  checklist) se devuelven en la respuesta correcta en un campo `avisos: ["…"]`.

## 5. Autenticación (módulo `usuarios`, base común)

| Método y ruta | Roles | Entrada | Respuesta |
|---|---|---|---|
| `POST /api/auth/login` | público | `{ "usuario": "tecnico1", "contrasena": "…" }` | 200 `UsuarioActual`; 401 si credenciales incorrectas o usuario inactivo |
| `POST /api/auth/logout` | autenticado | — | 204 |
| `GET /api/auth/yo` | autenticado | — | 200 `UsuarioActual`; 401 sin sesión |
| `GET /api/usuarios/tecnicos` | PLANIFICADOR | — | 200 `[{id, nombreCompleto, capacidadSemanalHoras}]` (solo técnicos activos) |

`UsuarioActual` = `{ "id": 5, "username": "tecnico1", "nombreCompleto": "Ana López", "rol": "TECNICO" }`.

- Sesión con cookie `JSESSIONID` (`HttpOnly`, `SameSite=Strict`); el frontend llama con
  `credentials: 'include'` a través de nginx, que sirve la SPA y reenvía `/api` al backend
  (mismo origen; `research.md` R15).
- Cada método de controlador lleva `@PreAuthorize` con su(s) rol(es); las tablas de los
  demás contratos indican el rol en la columna «Roles». «autenticado» = cualquiera de los 4.
- Las comprobaciones de propiedad («solo sus órdenes») se hacen en el servicio → 403.

## 6. Roles

| Rol | Nombre en interfaz | Puede, en resumen |
|---|---|---|
| `ADMIN_DATOS_MAESTROS` | Administrador de datos maestros | Gestionar plantas, líneas, activos, tipos y repuestos (001) |
| `PLANIFICADOR` | Planificador | Planes y checklists (002), lecturas, órdenes y carga (003), reportar avería y avisos (006), histórico (007), indicadores (008) |
| `TECNICO` | Técnico de mantenimiento | Lecturas (002), sus órdenes (004), ejecutarlas (005), reportar avería y ver las suyas (006) |
| `RESPONSABLE_FIABILIDAD` | Responsable de fiabilidad | Histórico (007) e indicadores (008) |

Todos los roles autenticados pueden consultar el árbol y la ficha de activos (HU-01-CA14).

# Contrato interno: servicios públicos entre módulos

Un módulo NUNCA usa el repositorio de otro (principio II): usa estos métodos. Son el punto de
encuentro entre los dos integrantes, así que su **firma** se acuerda aquí y se crea en la
Fase 0 (clase de servicio con el método y cuerpo `throw new UnsupportedOperationException`
cuando aún no esté implementado). Su **implementación** la hace la spec propietaria.
Cambiar una firma = cambio de base común (principio VIII).

Grafo permitido (cada módulo usa solo los de su izquierda; research R9):

```text
usuarios ← activos ← planes ← ordenes ← averias ← ejecucion ← indicadores
```

## Métodos que cruzan integrantes

| Servicio y método (firma orientativa) | Módulo | Implementa | Lo usa | Para |
|---|---|---|---|---|
| `UsuariosService.usuarioActual(): Usuario` | usuarios | Base común | todas | Saber quién actúa |
| `UsuariosService.tecnicosActivos(): List<Usuario>` | usuarios | Base común | 003 | Asignación y carga |
| `UsuariosService.obtener(Long id): Usuario` (activo o no; 404 si no existe; U1 de spec-002) | usuarios | Base común | 002 | Nombre de quien registró una lectura (HU-02-CA5) |
| `ActivosService.obtener(Long id): Activo` (404 si no existe) | activos | 001 (I) | 002–008 | Lectura |
| `ActivosService.exigirNoDeBaja(Long id): Activo` (409 si de baja) | activos | 001 (I) | 002, **006 (F)** | HU-02-CA3, HU-06-CA5 |
| `ActivosService.cambiarEstado(Long id, EstadoActivo e)` (no modifica un activo DE_BAJA: solo sale de la baja con la reactivación, HU-01-CA16) | activos | 001 (I) | **006 (F)**, 005 | EN_AVERIA / OPERATIVO |
| `ActivosService.repuestoVinculado(Long activoId, Long repuestoId): boolean` | activos | 001 (I) | **005 (F)** | HU-05-CA8 |
| `ActivosService.repuestosDe(Long activoId): List<Repuesto>` | activos | 001 (I) | **004 (F)**, 005 | Detalle de orden |
| `ActivosService.activosConUbicacion(Long plantaId, Long lineaId): List<Activo>` | activos | 001 (I) | **008 (F)** | Agrupar indicadores |
| `LecturasContadorService.registrar(Long activoId, BigDecimal horas, Usuario u)` | activos | 002 (I) | **005 (F)** | HU-05-CA10 |
| `PlanesService.registrarEjecucion(Long planId, LocalDate fecha, BigDecimal horasActivo)` | planes | 002 (I) | **005 (F)** | HU-05-CA10 |
| `PlanesService.planesActivos(): List<PlanPreventivo>` (excluye los planes de activos DE_BAJA, que quedan en suspenso, HU-02-CA13/CA14) y `proximaIntervencion(plan)` | planes | 002 (I) | 003 | Generación |
| `ChecklistService.checklistVigente(Long tipoActivoId): List<ChecklistItem>` | planes | 002 (I) | 003 | Copia en la orden |
| `OrdenesService.crearCorrectiva(Averia a): OrdenTrabajo` | ordenes | 003 (I) | **006 (F)** | HU-06-CA2 |
| `OrdenesService.obtener(Long id): OrdenTrabajo` | ordenes | 003 (I) | 005, 007 | Lectura |
| `OrdenesService.marcarEnCurso(Long id)` (409 si no PENDIENTE; 409 si el activo está DE_BAJA: una pendiente de un activo de baja solo se cancela, HU-03-CA22) | ordenes | 003 (I) | **005 (F)** | HU-05-CA1 |
| `OrdenesService.marcarCompletada(Long id)` (409 si no EN_CURSO) | ordenes | 003 (I) | **005 (F)** | HU-05-CA2 |
| `OrdenesService.cerradasDeActivo(Long activoId, filtros, Pageable)` | ordenes | 003 (I) | 007 | Histórico |
| `AveriasService.resolverPorOrden(Long ordenId, LocalDateTime fin)` (+ activo a OPERATIVO si no quedan abiertas) | averias | 006 (F) | 005 | HU-05-CA11 |
| `AveriasService.abiertasDeActivo(Long activoId)` y `deActivoEnPeriodo(...)` | averias | 006 (F) | 008 (si los quiere; 007 ya no, B1 de spec-007) | Indicadores |
| `AveriasService.averiasEnPeriodo(LocalDate desde, LocalDate hasta, Long plantaId)` | averias | 006 (F) | 008 | MTBF/MTTR |
| `EjecucionService.registroDeOrden(Long ordenId): Optional<RegistroEjecucion>` | ejecucion | 005 (F) | — (007 ya no, B1 de spec-007) | Uso interno de 005 |
| `EjecucionService.consumosDeActivo(Long activoId, LocalDate desde, LocalDate hasta)` | ejecucion | 005 (F) | — (007 ya no, B1 de spec-007) | Uso interno de 005 |

**B1 de spec-007 (2026-11-12)**: el histórico (`indicadores.historico`) lee los registros de
ejecución, los resultados del checklist, los consumos y las averías abiertas con **consultas
propias de solo lectura** sobre las entidades comunes (research R2 y R3), sin usar repositorios
de otros módulos. Por eso las tres filas anteriores ya no tienen a 007 como consumidor.

En **negrita**, el consumidor es del otro integrante: son las dependencias que hay que
vigilar (ver `plan.md` §«Dependencias entre specs»).

## Interfaces de verificación (inversión de dependencia)

| Interfaz (definida en `activos`) | Implementan | Uso |
|---|---|---|
| `UsoActivoVerificador.tieneDatosAsociados(Long activoId): boolean` | planes (002), ordenes (003), averias (006) | `ActivosService.retirar` decide borrar o dar de baja (HU-01-CA6/CA7) |
| `UsoRepuestoVerificador.tieneConsumos(Long repuestoId): boolean` | ejecucion (005) | Impedir borrar un repuesto con consumos (HU-01-CA17) |
| `OrdenesAbiertasDeActivo.contar(Long activoId): long` | ordenes (003) | Aviso de órdenes abiertas al dar de baja (HU-01-CA6) |
| `PlanesActivosDeActivo.contar(Long activoId): long` | planes (002) | Aviso de planes activos al cambiar el tipo (HU-01-CA4) |

Hasta que la spec propietaria implemente su verificador, la Fase 0 deja uno que devuelve
`true` (conservador: siempre da de baja en lugar de borrar). Lo mismo para
`UsoRepuestoVerificador`: sin implementación, se trata como «tiene consumos» y no se borra. Las
dos interfaces de conteo, sin implementación, cuentan 0 (no se emite aviso).

## Transacciones

- El servicio que inicia la operación abre la transacción (`@Transactional`) y los servicios
  llamados participan en ella: p. ej. `AveriasService.reportar` crea la avería, llama a
  `OrdenesService.crearCorrectiva` y a `ActivosService.cambiarEstado` en una sola transacción;
  `EjecucionService.cerrar` hace lo mismo con orden, plan, lectura y avería.

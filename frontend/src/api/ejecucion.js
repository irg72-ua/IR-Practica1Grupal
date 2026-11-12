import { del, get, post, put } from './cliente.js'

// Ejecución de una orden del técnico (contracts/05-ejecucion.md, HU-05).
const base = (ordenId) => `/api/ejecuciones/${ordenId}`

export const getEjecucion = (ordenId) => get(base(ordenId))
export const iniciarEjecucion = (ordenId) => post(`${base(ordenId)}/inicio`)
export const marcarPunto = (ordenId, posicion, { resultado, observacion }) =>
  put(`${base(ordenId)}/puntos/${posicion}`, { resultado, observacion })
export const desmarcarPunto = (ordenId, posicion) => del(`${base(ordenId)}/puntos/${posicion}`)
export const addConsumo = (ordenId, { repuestoId, cantidad }) =>
  post(`${base(ordenId)}/consumos`, { repuestoId, cantidad })
export const removeConsumo = (ordenId, consumoId) => del(`${base(ordenId)}/consumos/${consumoId}`)
export const cerrarEjecucion = (ordenId, cierre) => post(`${base(ordenId)}/cierre`, cierre)

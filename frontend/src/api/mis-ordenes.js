import { get } from './cliente.js'

// Órdenes asignadas al técnico autenticado (contracts/03-ordenes.md, HU-04).
export const getMisOrdenes = ({ filtro = 'TODAS', pagina = 0, tamano = 20 } = {}) =>
  get(`/api/mis-ordenes?filtro=${filtro}&pagina=${pagina}&tamano=${tamano}`)

export const getMisOrden = (id) => get(`/api/mis-ordenes/${id}`)

import { del, get, post, put } from './cliente.js'

// Módulo planes (contracts/02-planes.md) y lecturas de contador (contracts/01-activos.md §Lecturas); spec-002.

export const activosParaPlanes = () => get('/api/activos?incluirBaja=true')

export const planesDeActivo = (activoId) => get(`/api/planes?activoId=${activoId}`)
export const detallePlan = (id) => get(`/api/planes/${id}`)
export const crearPlan = (datos) => post('/api/planes', datos)
export const modificarPlan = (id, datos) => put(`/api/planes/${id}`, datos)
export const desactivarPlan = (id) => post(`/api/planes/${id}/desactivacion`)
export const activarPlan = (id) => post(`/api/planes/${id}/activacion`)

export const checklist = (tipoId) => get(`/api/checklists/${tipoId}`)
export const anadirPunto = (tipoId, datos) => post(`/api/checklists/${tipoId}/puntos`, datos)
export const modificarPunto = (tipoId, puntoId, datos) => put(`/api/checklists/${tipoId}/puntos/${puntoId}`, datos)
export const retirarPunto = (tipoId, puntoId) => del(`/api/checklists/${tipoId}/puntos/${puntoId}`)
export const reordenarPuntos = (tipoId, ids) => put(`/api/checklists/${tipoId}/orden`, ids)

export const lecturas = (activoId) => get(`/api/activos/${activoId}/lecturas`)
export const registrarLectura = (activoId, valorHoras) => post(`/api/activos/${activoId}/lecturas`, { valorHoras })

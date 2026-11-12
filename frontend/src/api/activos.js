import { del, get, post, put } from './cliente.js'

// Módulo activos: jerarquía, tipos y repuestos (contracts/01-activos.md, spec-001).

export const arbol = () => get('/api/activos/arbol')
export const detalleActivo = (id) => get(`/api/activos/${id}`)
export const crearActivo = (datos) => post('/api/activos', datos)
export const editarActivo = (id, datos) => put(`/api/activos/${id}`, datos)
export const retirarActivo = (id) => del(`/api/activos/${id}`)
export const reactivarActivo = (id) => post(`/api/activos/${id}/reactivacion`)
export const vincularRepuesto = (id, repuestoId) => put(`/api/activos/${id}/repuestos/${repuestoId}`)
export const desvincularRepuesto = (id, repuestoId) => del(`/api/activos/${id}/repuestos/${repuestoId}`)

export const plantas = () => get('/api/plantas')
export const crearPlanta = (nombre) => post('/api/plantas', { nombre })
export const renombrarPlanta = (id, nombre) => put(`/api/plantas/${id}`, { nombre })
export const borrarPlanta = (id) => del(`/api/plantas/${id}`)
export const lineas = () => get('/api/lineas')
export const crearLinea = (plantaId, nombre) => post('/api/lineas', { plantaId, nombre })
export const renombrarLinea = (id, nombre) => put(`/api/lineas/${id}`, { nombre })
export const borrarLinea = (id) => del(`/api/lineas/${id}`)

export const tipos = () => get('/api/tipos-activo')
export const crearTipo = (nombre) => post('/api/tipos-activo', { nombre })
export const renombrarTipo = (id, nombre) => put(`/api/tipos-activo/${id}`, { nombre })
export const borrarTipo = (id) => del(`/api/tipos-activo/${id}`)

export const repuestos = () => get('/api/repuestos')
export const crearRepuesto = (datos) => post('/api/repuestos', datos)
export const editarRepuesto = (id, datos) => put(`/api/repuestos/${id}`, datos)
export const borrarRepuesto = (id) => del(`/api/repuestos/${id}`)

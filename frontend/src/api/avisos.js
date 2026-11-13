import { get, post } from './cliente.js'

// Avisos urgentes para planificadores (contracts/06-averias.md, HU-06-CA6–CA8).
export const listarAvisos = ({ soloNoLeidos = false } = {}) => get(`/api/avisos?soloNoLeidos=${soloNoLeidos}`)
export const totalNoLeidos = () => get('/api/avisos/no-leidos/total')
export const marcarLeido = (id) => post(`/api/avisos/${id}/lectura`)

import { get, post } from './cliente.js'

// Averías (contracts/06-averias.md, HU-06).
export const reportarAveria = (datos) => post('/api/averias', datos)
export const misAverias = () => get('/api/averias/mias')

// Activos que se pueden ofrecer en el reporte: los no dados de baja (contrato 01; HU-06-CA5).
export const activosReportables = () => get('/api/activos?incluirBaja=false')

import { get, patch, post } from './cliente.js'

// Módulo ordenes, gestión del planificador (contracts/03-ordenes.md §Gestión); spec-003.

function consulta(parametros) {
  const texto = new URLSearchParams(
    Object.entries(parametros).filter(([, valor]) => valor !== undefined && valor !== null && valor !== ''),
  ).toString()
  return texto ? `?${texto}` : ''
}

export const generar = () => post('/api/ordenes/generacion')
export const listar = ({ semana, estado, tecnicoId, sinTecnico, pagina = 0, tamano = 100 } = {}) =>
  get(`/api/ordenes${consulta({ semana, estado, tecnicoId, sinTecnico: sinTecnico ? 'true' : undefined, pagina, tamano })}`)
export const detalle = (id) => get(`/api/ordenes/${id}`)
export const carga = (semana) => get(`/api/ordenes/carga${consulta({ semana })}`)
export const reajustar = (id, cambios) => patch(`/api/ordenes/${id}`, cambios)
export const cancelar = (id, motivo) => post(`/api/ordenes/${id}/cancelacion`, { motivo })

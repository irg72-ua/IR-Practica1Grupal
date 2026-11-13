import { get } from './cliente.js'

// Indicadores de fiabilidad MTBF y MTTR (contracts/08-indicadores.md, HU-08).
const consulta = (parametros) => {
  const texto = new URLSearchParams(
    Object.entries(parametros).filter(([, valor]) => valor !== undefined && valor !== null && valor !== ''),
  ).toString()
  return texto ? `?${texto}` : ''
}

export const indicadoresActivos = ({ desde, hasta, plantaId, lineaId } = {}) =>
  get(`/api/indicadores/activos${consulta({ desde, hasta, plantaId, lineaId })}`)

export const indicadoresLineas = ({ desde, hasta, plantaId } = {}) =>
  get(`/api/indicadores/lineas${consulta({ desde, hasta, plantaId })}`)

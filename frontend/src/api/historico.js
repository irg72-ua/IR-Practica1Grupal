import { get } from './cliente.js'

// Histórico de intervenciones (contracts/07-historico.md); spec-007. La búsqueda de activos es la
// de spec-001 (contracts/01-activos.md) con los activos de baja incluidos (clarify Q3).

function consulta(parametros) {
  const texto = new URLSearchParams(
    Object.entries(parametros).filter(([, valor]) => valor !== undefined && valor !== null && valor !== ''),
  ).toString()
  return texto ? `?${texto}` : ''
}

export const buscarActivos = (texto) => get(`/api/activos${consulta({ texto, incluirBaja: 'true' })}`)
export const historico = (activoId, { tipo, desde, hasta, pagina = 0, tamano = 10 } = {}) =>
  get(`/api/historico/activos/${activoId}${consulta({ tipo, desde, hasta, pagina, tamano })}`)
export const resumen = (activoId, { tipo, desde, hasta } = {}) =>
  get(`/api/historico/activos/${activoId}/resumen${consulta({ tipo, desde, hasta })}`)
export const detalle = (ordenId) => get(`/api/historico/intervenciones/${ordenId}`)

import dayjs from 'dayjs'

// Utilidades del histórico (spec-007): colores y textos de tipo, estado y gravedad, y formatos.
// Solo presentación: las reglas están en el backend (principio III).

export const TIPOS = {
  PREVENTIVA: { texto: 'Preventiva', color: 'blue' },
  CORRECTIVA: { texto: 'Correctiva', color: 'red' },
}

export const ESTADOS_ORDEN = {
  COMPLETADA: { texto: 'Completada', color: 'green' },
  CANCELADA: { texto: 'Cancelada', color: 'default' },
  PENDIENTE: { texto: 'Pendiente', color: 'gold' },
  EN_CURSO: { texto: 'En curso', color: 'processing' },
}

export const GRAVEDADES = {
  BAJA: { texto: 'Baja', color: 'green' },
  MEDIA: { texto: 'Media', color: 'gold' },
  ALTA: { texto: 'Alta', color: 'orange' },
  CRITICA: { texto: 'Crítica', color: 'red' },
}

export const ESTADOS_ACTIVO = {
  OPERATIVO: { texto: 'Operativo', color: 'green' },
  EN_AVERIA: { texto: 'En avería', color: 'red' },
  DE_BAJA: { texto: 'De baja', color: 'default' },
}

export const RESULTADOS = {
  HECHO: { texto: 'Hecho', color: 'green' },
  NO_APLICA: { texto: 'No aplica', color: 'gold' },
}

export const formatoFechaHora = (valor) => (valor ? dayjs(valor).format('DD/MM/YYYY HH:mm') : '—')
export const formatoFecha = (valor) => (valor ? dayjs(valor).format('DD/MM/YYYY') : '—')

// 95 → «1 h 35 min»; null → «—».
export function formatearMinutos(minutos) {
  if (minutos === null || minutos === undefined) return '—'
  const horas = Math.floor(minutos / 60)
  const resto = minutos % 60
  if (horas === 0) return `${resto} min`
  return resto === 0 ? `${horas} h` : `${horas} h ${resto} min`
}

const numero = new Intl.NumberFormat('es-ES', { maximumFractionDigits: 2 })
export const formatoCantidad = (valor) => numero.format(Number(valor))

// Texto del origen de una intervención: el plan de una preventiva o la avería de una correctiva.
export function textoOrigen(intervencion) {
  const origen = intervencion.origen ?? {}
  if (intervencion.tipo === 'PREVENTIVA') return origen.descripcionPlan ? `Plan: ${origen.descripcionPlan}` : 'Plan preventivo'
  return origen.averiaId ? `Avería n.º ${origen.averiaId}` : 'Avería'
}

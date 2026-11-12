import dayjs from 'dayjs'

// Utilidades de la página «Órdenes y carga» (spec-003). Solo presentación: los cálculos de carga,
// ocupación y avisos los hace el backend.

export const ISO = 'YYYY-MM-DD'

export const PRIORIDADES = {
  CRITICA: { texto: 'Crítica', color: 'red' },
  ALTA: { texto: 'Alta', color: 'orange' },
  MEDIA: { texto: 'Media', color: 'blue' },
  BAJA: { texto: 'Baja', color: 'green' },
}

export const ESTADOS = {
  PENDIENTE: { texto: 'Pendiente', color: 'gold' },
  EN_CURSO: { texto: 'En curso', color: 'processing' },
  COMPLETADA: { texto: 'Completada', color: 'success' },
  CANCELADA: { texto: 'Cancelada', color: 'default' },
}

export const TIPOS = {
  PREVENTIVA: 'Preventiva',
  CORRECTIVA: 'Correctiva',
}

// Color de la barra de ocupación: verde < 80 %, naranja 80–100 %, rojo > 100 % (plan, decisión 14).
export const COLOR_OCUPACION = {
  normal: '#52c41a',
  alta: '#fa8c16',
  sobrecarga: '#f5222d',
}

export function nivelOcupacion(porcentaje) {
  if (porcentaje > 100) return 'sobrecarga'
  if (porcentaje >= 80) return 'alta'
  return 'normal'
}

// Lunes de la semana de una fecha (semana de lunes a domingo).
export function lunesDe(fecha) {
  const dia = dayjs(fecha).startOf('day')
  return dia.subtract((dia.day() + 6) % 7, 'day')
}

export const diasDeSemana = (lunes) => Array.from({ length: 7 }, (_, i) => lunes.add(i, 'day'))

const NOMBRES_DIAS = ['Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado', 'Domingo']
export const nombreDia = (indice) => NOMBRES_DIAS[indice]

export function textoSemana(lunes) {
  const domingo = lunes.add(6, 'day')
  return `Semana del ${lunes.format('DD/MM')} al ${domingo.format('DD/MM/YYYY')}`
}

// Fechas que no se pueden elegir al reajustar: antes de hoy o a más de 365 días (HU-03-CA10).
export function fechaNoValida(fecha, hoy = dayjs()) {
  if (!fecha) return false
  const inicio = dayjs(hoy).startOf('day')
  return fecha.isBefore(inicio, 'day') || fecha.isAfter(inicio.add(365, 'day'), 'day')
}

export function formatoHoras(horas) {
  const valor = Number(horas ?? 0)
  return `${valor.toLocaleString('es-ES', { maximumFractionDigits: 2 })} h`
}

export const formatoFecha = (fecha) => (fecha ? dayjs(fecha).format('DD/MM/YYYY') : '—')

export function iniciales(nombre) {
  return (nombre ?? '?')
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((parte) => parte[0].toUpperCase())
    .join('')
}

// Solo los campos que cambian respecto a la orden (el backend rechaza un reajuste sin cambios).
export function cambiosDeReajuste(orden, valores) {
  const cambios = {}
  const fecha = valores.fechaProgramada ? dayjs(valores.fechaProgramada).format(ISO) : undefined
  if (fecha && fecha !== orden.fechaProgramada) cambios.fechaProgramada = fecha
  if (valores.tecnicoId && valores.tecnicoId !== orden.tecnico?.id) cambios.tecnicoId = valores.tecnicoId
  if (
    valores.duracionEstimadaHoras !== undefined &&
    valores.duracionEstimadaHoras !== null &&
    Number(valores.duracionEstimadaHoras) !== Number(orden.duracionEstimadaHoras)
  ) {
    cambios.duracionEstimadaHoras = valores.duracionEstimadaHoras
  }
  return cambios
}

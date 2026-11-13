import dayjs from 'dayjs'

// Textos y colores de los planes (spec-002, plan §12). Sin componentes: solo datos.

export const PLANIFICADOR = 'PLANIFICADOR'
export const TECNICO = 'TECNICO'

const numero = new Intl.NumberFormat('es-ES', { maximumFractionDigits: 2 })
export const formatoHoras = (valor) => (valor === null || valor === undefined ? '—' : `${numero.format(valor)} h`)
export const formatoFecha = (valor) => (valor ? dayjs(valor).format('DD/MM/YYYY') : '—')

export const PRIORIDADES = {
  ALTA: { texto: 'Alta', color: 'red' },
  MEDIA: { texto: 'Media', color: 'orange' },
  BAJA: { texto: 'Baja', color: 'blue' },
}

// Estado que se muestra: «Suspendido» no se guarda, lo calcula el backend (HU-02-CA13).
export function estadoPlan(plan) {
  if (plan.suspendido) return { clave: 'SUSPENDIDO', texto: 'Suspendido: activo de baja', color: 'orange' }
  if (plan.estado === 'ACTIVO') return { clave: 'ACTIVO', texto: 'Activo', color: 'green' }
  return { clave: 'INACTIVO', texto: 'Inactivo', color: 'default' }
}

export function textoPeriodicidad(plan) {
  if (plan.tipoPeriodicidad === 'TIEMPO') return plan.intervalo === 1 ? 'Cada día' : `Cada ${numero.format(plan.intervalo)} días`
  return `Cada ${numero.format(plan.intervalo)} h de uso`
}

// Próxima intervención en palabras: «en 3 días», «hoy», «vencido hace 2 días», «faltan 250 h», «vencido por 10 h».
export function textoProxima(plan, hoy = dayjs()) {
  if (plan.tipoPeriodicidad === 'TIEMPO') {
    if (!plan.proximaFecha) return '—'
    const dias = dayjs(plan.proximaFecha).startOf('day').diff(hoy.startOf('day'), 'day')
    if (dias === 0) return 'Hoy'
    if (dias === 1) return 'Mañana'
    if (dias > 0) return `En ${dias} días`
    return dias === -1 ? 'Vencido hace 1 día' : `Vencido hace ${-dias} días`
  }
  const restantes = Number(plan.horasRestantes)
  if (restantes > 0) return `Faltan ${formatoHoras(restantes)}`
  if (restantes === 0) return 'Toca ahora (faltan 0 h)'
  return `Vencido por ${formatoHoras(-restantes)}`
}

// ¿Está vencido o a punto? Sirve para colorear la próxima intervención.
export function urgencia(plan, hoy = dayjs()) {
  if (plan.tipoPeriodicidad === 'TIEMPO') {
    if (!plan.proximaFecha) return 'normal'
    const dias = dayjs(plan.proximaFecha).startOf('day').diff(hoy.startOf('day'), 'day')
    if (dias < 0) return 'vencido'
    return dias <= 7 ? 'pronto' : 'normal'
  }
  const restantes = Number(plan.horasRestantes)
  if (restantes <= 0) return 'vencido'
  return restantes <= plan.intervalo * 0.1 ? 'pronto' : 'normal'
}

export const COLOR_URGENCIA = { vencido: '#cf1322', pronto: '#d46b08', normal: '#389e0d' }

// Porcentaje del intervalo ya consumido en un plan por horas (barra de progreso).
export function consumoHoras(plan) {
  const consumido = plan.intervalo - Number(plan.horasRestantes)
  return Math.max(0, Math.min(100, Math.round((consumido / plan.intervalo) * 100)))
}

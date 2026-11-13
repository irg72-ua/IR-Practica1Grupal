import dayjs from 'dayjs'

// Textos y colores compartidos por las pantallas de averías y avisos (HU-06).
export const GRAVEDADES = [
  { valor: 'BAJA', texto: 'Baja', color: 'green' },
  { valor: 'MEDIA', texto: 'Media', color: 'blue' },
  { valor: 'ALTA', texto: 'Alta', color: 'orange' },
  { valor: 'CRITICA', texto: 'Crítica', color: 'red' },
]

export const gravedad = (valor) => GRAVEDADES.find((g) => g.valor === valor) ?? { texto: valor, color: 'default' }

export const fechaHora = (valor) => (valor ? dayjs(valor).format('DD/MM/YYYY HH:mm') : '—')

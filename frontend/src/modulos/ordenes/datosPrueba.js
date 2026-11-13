import dayjs from 'dayjs'

// Datos de prueba compartidos por las pruebas de componentes de spec-003.

export const HOY = dayjs('2026-11-11')

export const orden = (datos = {}) => ({
  id: 1,
  tipo: 'PREVENTIVA',
  descripcion: 'Revisión mensual',
  prioridad: 'MEDIA',
  estado: 'PENDIENTE',
  fechaProgramada: '2026-11-12',
  duracionEstimadaHoras: 2,
  retrasada: false,
  tecnico: { id: 10, nombreCompleto: 'Ana López' },
  activo: {
    id: 5,
    codigo: 'PRN-01',
    nombre: 'Prensa 1',
    ubicacion: 'Nave 1',
    linea: { id: 2, nombre: 'Línea A' },
    planta: { id: 1, nombre: 'Planta Norte' },
  },
  activoDeBaja: false,
  ...datos,
})

export const carga = (id, nombre, porcentaje, datos = {}) => ({
  tecnico: { id, nombreCompleto: nombre },
  horasProgramadas: (40 * porcentaje) / 100,
  capacidad: 40,
  porcentaje,
  numOrdenes: 2,
  ...datos,
})

export const pagina = (contenido) => ({
  contenido,
  pagina: 0,
  tamano: 100,
  totalElementos: contenido.length,
  totalPaginas: 1,
})

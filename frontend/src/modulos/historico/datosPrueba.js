// Datos de las pruebas del histórico (spec-007), con la forma de contracts/07-historico.md (+ B4, B5).

export const ACTIVO = {
  id: 1,
  codigo: 'PRN-01',
  nombre: 'Prensa hidráulica 250 t',
  tipo: { id: 1, nombre: 'Prensa hidráulica' },
  estado: 'OPERATIVO',
  ubicacion: 'Nave 1, puesto 3',
  fechaBaja: null,
  linea: { id: 1, nombre: 'Estampación' },
  planta: { id: 1, nombre: 'Planta Alicante' },
}

export const INTERVENCIONES = [
  {
    ordenId: 30,
    tipo: 'CORRECTIVA',
    estado: 'COMPLETADA',
    fechaIntervencion: '2026-10-23T13:00:00',
    tecnicoNombre: 'Ana López',
    minutosEmpleados: 300,
    origen: { averiaId: 3, gravedad: 'CRITICA' },
    motivoCancelacion: null,
  },
  {
    ordenId: 20,
    tipo: 'PREVENTIVA',
    estado: 'CANCELADA',
    fechaIntervencion: '2026-10-13T10:00:00',
    tecnicoNombre: null,
    minutosEmpleados: null,
    origen: { planId: 1, descripcionPlan: 'Revisión mensual de la prensa 250 t' },
    motivoCancelacion: 'Duplicada por error',
  },
  {
    ordenId: 10,
    tipo: 'PREVENTIVA',
    estado: 'COMPLETADA',
    fechaIntervencion: '2026-09-16T11:00:00',
    tecnicoNombre: 'David Pérez',
    minutosEmpleados: 110,
    origen: { planId: 1, descripcionPlan: 'Revisión mensual de la prensa 250 t' },
    motivoCancelacion: null,
  },
]

export const pagina = (contenido) => ({
  contenido,
  pagina: 0,
  tamano: 10,
  totalElementos: contenido.length,
  totalPaginas: contenido.length ? 1 : 0,
})

export const historico = ({ activo = ACTIVO, averiasAbiertas = [], contenido = INTERVENCIONES } = {}) => ({
  activo,
  averiasAbiertas,
  intervenciones: pagina(contenido),
})

export const RESUMEN = {
  numPreventivas: 2,
  numCorrectivas: 3,
  averiasPorGravedad: { BAJA: 0, MEDIA: 1, ALTA: 1, CRITICA: 1 },
  repuestosMasConsumidos: [
    { repuesto: { id: 1, codigo: 'ACE-HLP46', nombre: 'Aceite hidráulico', unidadMedida: 'l' }, cantidadTotal: 7 },
    { repuesto: { id: 2, codigo: 'FLT-ACE', nombre: 'Filtro de aceite', unidadMedida: 'ud' }, cantidadTotal: 2 },
    { repuesto: { id: 3, codigo: 'RD-6204', nombre: 'Rodamiento 6204', unidadMedida: 'ud' }, cantidadTotal: 2 },
  ],
}

// Opciones de navegación por rol (contracts/00-convenciones-api.md §6). Ocultar opciones es solo
// comodidad: la comprobación válida de permisos la hace el backend (principio VI).

export const ROLES = {
  TECNICO: 'Técnico de mantenimiento',
  PLANIFICADOR: 'Planificador',
  RESPONSABLE_FIABILIDAD: 'Responsable de fiabilidad',
  ADMIN_DATOS_MAESTROS: 'Administrador de datos maestros',
}

const TODOS = Object.keys(ROLES)

export const OPCIONES_MENU = [
  { ruta: '/activos', etiqueta: 'Activos', spec: 'spec-001', roles: TODOS },
  { ruta: '/tipos-activo', etiqueta: 'Tipos de activo', spec: 'spec-001', roles: ['ADMIN_DATOS_MAESTROS'] },
  { ruta: '/repuestos', etiqueta: 'Repuestos', spec: 'spec-001', roles: ['ADMIN_DATOS_MAESTROS'] },
  { ruta: '/planes', etiqueta: 'Planes', spec: 'spec-002', roles: ['PLANIFICADOR'] },
  { ruta: '/checklists', etiqueta: 'Checklists', spec: 'spec-002', roles: ['PLANIFICADOR'] },
  { ruta: '/ordenes', etiqueta: 'Órdenes y carga', spec: 'spec-003', roles: ['PLANIFICADOR'] },
  { ruta: '/mis-ordenes', etiqueta: 'Mis órdenes', spec: 'spec-004', roles: ['TECNICO'] },
  { ruta: '/averias/nueva', etiqueta: 'Reportar avería', spec: 'spec-006', roles: ['TECNICO', 'PLANIFICADOR'] },
  { ruta: '/averias/mias', etiqueta: 'Mis averías', spec: 'spec-006', roles: ['TECNICO'] },
  { ruta: '/avisos', etiqueta: 'Avisos', spec: 'spec-006', roles: ['PLANIFICADOR'] },
  { ruta: '/historico', etiqueta: 'Histórico', spec: 'spec-007', roles: ['PLANIFICADOR', 'RESPONSABLE_FIABILIDAD'] },
  { ruta: '/indicadores', etiqueta: 'Indicadores', spec: 'spec-008', roles: ['PLANIFICADOR', 'RESPONSABLE_FIABILIDAD'] },
]

export const opcionesDeRol = (rol) => OPCIONES_MENU.filter((opcion) => opcion.roles.includes(rol))

// Página de inicio de cada rol: su primera opción específica (la de «Activos» es común a todos).
export const rutaInicial = (rol) => {
  const propias = opcionesDeRol(rol).filter((opcion) => opcion.roles.length < TODOS.length)
  return (propias[0] ?? OPCIONES_MENU[0]).ruta
}

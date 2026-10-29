import { message } from 'antd'

// Utilidades compartidas por las páginas de spec-001 (sin componentes).

export const ADMIN = 'ADMIN_DATOS_MAESTROS'

// Muestra los avisos no bloqueantes de una respuesta correcta (contracts/00 §4).
export function mostrarAvisos(respuesta) {
  for (const aviso of respuesta?.avisos ?? []) message.warning(aviso)
}

// Lleva los errores por campo de un 400 al formulario; el resto, como mensaje.
export function mostrarError(error, form) {
  if (form && error?.campos) {
    form.setFields(Object.entries(error.campos).map(([name, texto]) => ({ name, errors: [texto] })))
  }
  message.error(error?.message ?? 'Se ha producido un error inesperado.')
}

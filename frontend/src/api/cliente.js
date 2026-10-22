// Cliente HTTP común. Rutas relativas /api/…: nginx las reenvía al backend (mismo origen).
// Sin lógica de negocio: solo envía peticiones y convierte los errores (principio III).

export class ErrorApi extends Error {
  constructor({ estado, codigo, mensaje, campos }) {
    super(mensaje)
    this.name = 'ErrorApi'
    this.estado = estado
    this.codigo = codigo
    this.campos = campos
  }
}

export const EVENTO_SESION_CADUCADA = 'sesion-caducada'

async function leerCuerpo(respuesta) {
  const texto = await respuesta.text()
  if (!texto) return null
  try {
    return JSON.parse(texto)
  } catch {
    return null
  }
}

export async function peticion(metodo, ruta, cuerpo) {
  const opciones = {
    method: metodo,
    credentials: 'include',
    headers: { Accept: 'application/json' },
  }
  if (cuerpo !== undefined) {
    opciones.headers['Content-Type'] = 'application/json'
    opciones.body = JSON.stringify(cuerpo)
  }

  const respuesta = await fetch(ruta, opciones)
  const datos = await leerCuerpo(respuesta)

  if (!respuesta.ok) {
    if (respuesta.status === 401 && !ruta.startsWith('/api/auth/')) {
      window.dispatchEvent(new Event(EVENTO_SESION_CADUCADA))
    }
    throw new ErrorApi({
      estado: respuesta.status,
      codigo: datos?.codigo ?? 'ERROR',
      mensaje: datos?.mensaje ?? 'Se ha producido un error inesperado. Inténtelo de nuevo.',
      campos: datos?.campos,
    })
  }
  return datos
}

export const get = (ruta) => peticion('GET', ruta)
export const post = (ruta, cuerpo) => peticion('POST', ruta, cuerpo)
export const put = (ruta, cuerpo) => peticion('PUT', ruta, cuerpo)
export const patch = (ruta, cuerpo) => peticion('PATCH', ruta, cuerpo)
export const del = (ruta) => peticion('DELETE', ruta)

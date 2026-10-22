import { get, post } from './cliente.js'

// Autenticación (contracts/00-convenciones-api.md §5).
export const entrar = (usuario, contrasena) => post('/api/auth/login', { usuario, contrasena })
export const salir = () => post('/api/auth/logout')
export const yo = () => get('/api/auth/yo')

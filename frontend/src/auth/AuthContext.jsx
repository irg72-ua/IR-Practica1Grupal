import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import * as auth from '../api/auth.js'
import { EVENTO_SESION_CADUCADA } from '../api/cliente.js'

const AuthContext = createContext(null)

// Mantiene el usuario de la sesión actual. Al montar pregunta al backend quién es (401 → nadie).
export function AuthProvider({ children }) {
  const [usuario, setUsuario] = useState(null)
  const [cargando, setCargando] = useState(true)

  useEffect(() => {
    auth
      .yo()
      .then(setUsuario)
      .catch(() => setUsuario(null))
      .finally(() => setCargando(false))
  }, [])

  useEffect(() => {
    const alCaducar = () => setUsuario(null)
    window.addEventListener(EVENTO_SESION_CADUCADA, alCaducar)
    return () => window.removeEventListener(EVENTO_SESION_CADUCADA, alCaducar)
  }, [])

  const entrar = useCallback(async (nombreUsuario, contrasena) => {
    const actual = await auth.entrar(nombreUsuario, contrasena)
    setUsuario(actual)
    return actual
  }, [])

  const salir = useCallback(async () => {
    try {
      await auth.salir()
    } finally {
      setUsuario(null)
    }
  }, [])

  const valor = useMemo(() => ({ usuario, cargando, entrar, salir }), [usuario, cargando, entrar, salir])
  return <AuthContext.Provider value={valor}>{children}</AuthContext.Provider>
}

export function useAuth() {
  return useContext(AuthContext)
}

import { Result, Spin } from 'antd'
import { Navigate } from 'react-router-dom'
import { useAuth } from './AuthContext.jsx'

// Sin sesión → /login; con un rol no incluido → aviso 403. Solo comodidad: el backend decide
// (principio VI).
export default function RutaProtegida({ roles, children }) {
  const { usuario, cargando } = useAuth()

  if (cargando) return <Spin style={{ display: 'block', marginTop: 96 }} />
  if (!usuario) return <Navigate to="/login" replace />
  if (roles && !roles.includes(usuario.rol)) {
    return <Result status="403" title="403" subTitle="No tiene permiso para ver esta página." />
  }
  return children
}

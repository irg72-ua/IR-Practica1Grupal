import { Result, Spin } from 'antd'
import { Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider, useAuth } from './auth/AuthContext.jsx'
import LoginPage from './auth/LoginPage.jsx'
import RutaProtegida from './auth/RutaProtegida.jsx'
import Layout from './componentes/Layout.jsx'
import PaginaDeOpcion from './componentes/PaginaDeOpcion.jsx'
import { OPCIONES_MENU, rutaInicial } from './componentes/menu.js'
import MisOrdenesPagina from './modulos/mis-ordenes/MisOrdenesPagina.jsx'
import MisOrdenDetalle from './modulos/mis-ordenes/MisOrdenDetalle.jsx'
import EjecucionOrdenPagina from './modulos/ejecucion/EjecucionOrdenPagina.jsx'

// Rutas ya implementadas por su spec (dejan de usar PaginaPendiente).
const RUTAS_IMPLEMENTADAS = new Set(['/mis-ordenes'])

// Lleva a cada usuario a la primera opción de su rol.
function Inicio() {
  const { usuario, cargando } = useAuth()
  if (cargando) return <Spin style={{ display: 'block', marginTop: 96 }} />
  return <Navigate to={usuario ? rutaInicial(usuario.rol) : '/login'} replace />
}

export default function App() {
  return (
    <AuthProvider>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/" element={<Inicio />} />
        <Route
          element={
            <RutaProtegida>
              <Layout />
            </RutaProtegida>
          }
        >
          <Route
            path="/mis-ordenes"
            element={
              <RutaProtegida roles={['TECNICO']}>
                <MisOrdenesPagina />
              </RutaProtegida>
            }
          />
          <Route
            path="/mis-ordenes/:id"
            element={
              <RutaProtegida roles={['TECNICO']}>
                <MisOrdenDetalle />
              </RutaProtegida>
            }
          />
          <Route
            path="/ejecucion/ordenes/:id"
            element={
              <RutaProtegida roles={['TECNICO']}>
                <EjecucionOrdenPagina />
              </RutaProtegida>
            }
          />
          {OPCIONES_MENU.filter((opcion) => !RUTAS_IMPLEMENTADAS.has(opcion.ruta)).map((opcion) => (
            <Route
              key={opcion.ruta}
              path={opcion.ruta}
              element={
                <RutaProtegida roles={opcion.roles}>
                  <PaginaDeOpcion opcion={opcion} />
                </RutaProtegida>
              }
            />
          ))}
        </Route>
        <Route path="*" element={<Result status="404" title="404" subTitle="La página no existe." />} />
      </Routes>
    </AuthProvider>
  )
}

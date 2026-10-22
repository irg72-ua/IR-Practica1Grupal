import { Button, Layout as AntLayout, Menu, Space, Typography } from 'antd'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext.jsx'
import { ROLES, opcionesDeRol } from './menu.js'

// Estructura común: cabecera con el usuario y menú lateral filtrado por su rol.
export default function Layout() {
  const { usuario, salir } = useAuth()
  const navegar = useNavigate()
  const { pathname } = useLocation()

  const elementos = opcionesDeRol(usuario.rol).map((opcion) => ({ key: opcion.ruta, label: opcion.etiqueta }))

  const cerrarSesion = async () => {
    await salir()
    navegar('/login', { replace: true })
  }

  return (
    <AntLayout style={{ minHeight: '100vh' }}>
      <AntLayout.Header
        style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', background: '#fff' }}
      >
        <Typography.Title level={4} style={{ margin: 0 }}>
          SI-12 Mantenimiento
        </Typography.Title>
        <Space>
          <Typography.Text>
            {usuario.nombreCompleto} · {ROLES[usuario.rol]}
          </Typography.Text>
          <Button onClick={cerrarSesion}>Cerrar sesión</Button>
        </Space>
      </AntLayout.Header>
      <AntLayout>
        <AntLayout.Sider width={220} theme="light">
          <Menu
            mode="inline"
            items={elementos}
            selectedKeys={[pathname]}
            onClick={({ key }) => navegar(key)}
          />
        </AntLayout.Sider>
        <AntLayout.Content style={{ padding: 24 }}>
          <Outlet />
        </AntLayout.Content>
      </AntLayout>
    </AntLayout>
  )
}

import { useState } from 'react'
import { Avatar, Button, Layout as AntLayout, Menu, Tag, Tooltip } from 'antd'
import { LogoutOutlined, MenuOutlined, UserOutlined } from '@ant-design/icons'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext.jsx'
import { ROLES, opcionesDeRol } from './menu.js'
import Logotipo from './Logotipo.jsx'

// Estructura común: menú lateral oscuro filtrado por el rol y cabecera con el usuario.
// Por debajo de md (768 px) el menú se pliega a 0 y se abre encima del contenido con el botón
// de la cabecera (arreglo de N10 de spec-002: sin desplazamiento horizontal en móvil).
export default function Layout() {
  const { usuario, salir } = useAuth()
  const navegar = useNavigate()
  const { pathname } = useLocation()
  const [movil, setMovil] = useState(false)
  const [plegado, setPlegado] = useState(false)

  const elementos = opcionesDeRol(usuario.rol).map((opcion) => ({ key: opcion.ruta, label: opcion.etiqueta }))

  const cerrarSesion = async () => {
    await salir()
    navegar('/login', { replace: true })
  }

  const alElegir = ({ key }) => {
    navegar(key)
    if (movil) setPlegado(true)
  }

  return (
    <AntLayout style={{ minHeight: '100vh' }}>
      <AntLayout.Sider
        className="si12-sider"
        width={232}
        theme="dark"
        breakpoint="md"
        collapsedWidth={0}
        collapsible
        collapsed={plegado}
        trigger={null}
        onBreakpoint={(roto) => {
          setMovil(roto)
          setPlegado(roto)
        }}
      >
        <div className="si12-marca">
          <Logotipo />
          <span className="si12-marca__texto">
            <span className="si12-marca__codigo">SI-12</span>
            <span className="si12-marca__nombre">Mantenimiento</span>
          </span>
        </div>
        <Menu theme="dark" mode="inline" items={elementos} selectedKeys={[pathname]} onClick={alElegir} />
        <div className="si12-sider__franja" aria-hidden="true" />
      </AntLayout.Sider>
      {movil && !plegado && <div className="si12-velo" onClick={() => setPlegado(true)} aria-hidden="true" />}
      <AntLayout className="si12-cuerpo">
        <AntLayout.Header className="si12-cabecera">
          <Button
            className="si12-cabecera__boton-menu"
            type="text"
            icon={<MenuOutlined />}
            aria-label={plegado ? 'Abrir menú' : 'Cerrar menú'}
            aria-expanded={!plegado}
            onClick={() => setPlegado((valor) => !valor)}
          />
          <span className="si12-cabecera__marca" aria-hidden="true">
            <Logotipo tamano={28} />
            SI-12
          </span>
          <div className="si12-cabecera__usuario">
            <Avatar size="small" icon={<UserOutlined />} style={{ backgroundColor: '#323f4b', flex: 'none' }} />
            <span className="si12-cabecera__nombre">{usuario.nombreCompleto}</span>
            <Tag className="si12-cabecera__rol">{ROLES[usuario.rol]}</Tag>
            <Tooltip title="Cerrar sesión">
              <Button icon={<LogoutOutlined />} onClick={cerrarSesion} aria-label="Cerrar sesión">
                <span className="si12-cabecera__salir-texto">Cerrar sesión</span>
              </Button>
            </Tooltip>
          </div>
        </AntLayout.Header>
        <AntLayout.Content className="si12-contenido">
          <Outlet />
        </AntLayout.Content>
      </AntLayout>
    </AntLayout>
  )
}

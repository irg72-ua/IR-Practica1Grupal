import { useState } from 'react'
import { Alert, Button, Card, Form, Input, Typography } from 'antd'
import { useNavigate } from 'react-router-dom'
import { useAuth } from './AuthContext.jsx'
import { rutaInicial } from '../componentes/menu.js'
import Logotipo, { Engranaje } from '../componentes/Logotipo.jsx'

export default function LoginPage() {
  const { entrar } = useAuth()
  const navegar = useNavigate()
  const [error, setError] = useState(null)
  const [enviando, setEnviando] = useState(false)

  const alEnviar = async ({ usuario, contrasena }) => {
    setError(null)
    setEnviando(true)
    try {
      const actual = await entrar(usuario, contrasena)
      navegar(rutaInicial(actual.rol), { replace: true })
    } catch (e) {
      setError(e.message)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div className="si12-login">
      <section className="si12-login__marca">
        <Engranaje className="si12-login__engranaje" />
        <div className="si12-marca" style={{ padding: 0, border: 0, margin: 0 }}>
          <Logotipo tamano={44} />
          <span className="si12-marca__texto">
            <span className="si12-marca__codigo">SI-12</span>
            <span className="si12-marca__nombre">Mantenimiento</span>
          </span>
        </div>
        <div className="si12-login__lema">
          <h2>
            Mantenimiento preventivo de <span>activos industriales</span>
          </h2>
          <p>Planes, órdenes de trabajo, averías e indicadores de fiabilidad de la planta en un solo sitio.</p>
        </div>
      </section>
      <main className="si12-login__formulario">
        <Card className="si12-login__tarjeta">
          <Typography.Title level={3}>SI-12 Mantenimiento</Typography.Title>
          <Typography.Paragraph type="secondary">Inicie sesión para continuar.</Typography.Paragraph>
          {error && <Alert type="error" title={error} showIcon style={{ marginBottom: 16 }} />}
          <Form layout="vertical" onFinish={alEnviar} requiredMark={false}>
            <Form.Item label="Usuario" name="usuario" rules={[{ required: true, message: 'Indique el usuario' }]}>
              <Input autoComplete="username" autoFocus />
            </Form.Item>
            <Form.Item
              label="Contraseña"
              name="contrasena"
              rules={[{ required: true, message: 'Indique la contraseña' }]}
            >
              <Input.Password autoComplete="current-password" />
            </Form.Item>
            <Button type="primary" htmlType="submit" block loading={enviando}>
              Entrar
            </Button>
          </Form>
        </Card>
      </main>
    </div>
  )
}

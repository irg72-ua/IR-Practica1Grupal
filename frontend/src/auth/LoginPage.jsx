import { useState } from 'react'
import { Alert, Button, Card, Form, Input, Typography } from 'antd'
import { useNavigate } from 'react-router-dom'
import { useAuth } from './AuthContext.jsx'
import { rutaInicial } from '../componentes/menu.js'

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
    <div style={{ display: 'flex', justifyContent: 'center', paddingTop: 96 }}>
      <Card style={{ width: 360 }}>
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
    </div>
  )
}

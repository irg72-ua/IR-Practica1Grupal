import { useEffect, useState } from 'react'
import { Form, Input, Modal, Tag } from 'antd'
import { mostrarError } from './utilidades.js'

// Componentes compartidos por las páginas de spec-001.

const ESTADOS = {
  OPERATIVO: { texto: 'Operativo', color: 'green' },
  EN_AVERIA: { texto: 'En avería', color: 'red' },
  DE_BAJA: { texto: 'De baja', color: 'default' },
}

export function EtiquetaEstado({ estado }) {
  const { texto, color } = ESTADOS[estado] ?? { texto: estado, color: 'default' }
  return <Tag color={color}>{texto}</Tag>
}

// Diálogo con un único campo «Nombre» (plantas, líneas y tipos).
export function DialogoNombre({ titulo, abierto, valorInicial, alCerrar, alGuardar }) {
  const [form] = Form.useForm()
  const [guardando, setGuardando] = useState(false)

  // Cada vez que se abre muestra el nombre actual (vacío en las altas).
  useEffect(() => {
    if (abierto) form.setFieldsValue({ nombre: valorInicial })
  }, [abierto, valorInicial, form])

  const guardar = async ({ nombre }) => {
    setGuardando(true)
    try {
      await alGuardar(nombre)
      form.resetFields()
    } catch (e) {
      if (e?.estado === 409) form.setFields([{ name: 'nombre', errors: [e.message] }])
      mostrarError(e, form)
    } finally {
      setGuardando(false)
    }
  }

  return (
    <Modal
      title={titulo}
      open={abierto}
      okText="Guardar"
      cancelText="Cancelar"
      confirmLoading={guardando}
      onOk={() => form.submit()}
      onCancel={() => {
        form.resetFields()
        alCerrar()
      }}
      forceRender
    >
      <Form form={form} layout="vertical" onFinish={guardar}>
        <Form.Item label="Nombre" name="nombre" rules={[{ required: true, whitespace: true, message: 'Es obligatorio' }]}>
          <Input autoFocus />
        </Form.Item>
      </Form>
    </Modal>
  )
}

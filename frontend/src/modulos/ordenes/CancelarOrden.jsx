import { useState } from 'react'
import { Form, Input, Modal, Space, Typography, message } from 'antd'
import { StopOutlined } from '@ant-design/icons'
import * as api from '../../api/ordenes.js'
import { mostrarError } from '../activos/utilidades.js'

const { Text } = Typography

// Cancelación de una orden pendiente con motivo obligatorio (HU-03-CA12, CA22).
export default function CancelarOrden({ orden, abierto, alCerrar, alCancelada }) {
  const [form] = Form.useForm()
  const [enviando, setEnviando] = useState(false)

  const confirmar = async () => {
    let motivo
    try {
      ;({ motivo } = await form.validateFields())
    } catch {
      return // El formulario ya muestra el error del campo.
    }
    setEnviando(true)
    try {
      await api.cancelar(orden.id, motivo.trim())
      message.success(`OT-${orden.id} cancelada`)
      form.resetFields()
      alCancelada?.()
    } catch (e) {
      mostrarError(e, form)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <Modal
      open={abierto}
      title={
        <Space>
          <StopOutlined style={{ color: '#f5222d' }} />
          <span>Cancelar OT-{orden?.id}</span>
        </Space>
      }
      okText="Cancelar la orden"
      okButtonProps={{ danger: true }}
      cancelText="Volver"
      confirmLoading={enviando}
      onOk={confirmar}
      onCancel={alCerrar}
      destroyOnHidden
      forceRender
    >
      {orden && (
        <Text type="secondary">
          {orden.activo.codigo} · {orden.descripcion}. Dejará de contar en la carga y el plan podrá generar la
          siguiente.
        </Text>
      )}
      <Form form={form} layout="vertical" style={{ marginTop: 16 }}>
        <Form.Item
          name="motivo"
          label="Motivo"
          rules={[{ required: true, whitespace: true, message: 'Indique el motivo de la cancelación' }]}
        >
          <Input.TextArea rows={3} maxLength={255} showCount placeholder="Por ejemplo: parada de línea" />
        </Form.Item>
      </Form>
    </Modal>
  )
}

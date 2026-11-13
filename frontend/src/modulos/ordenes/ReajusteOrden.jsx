import { useEffect, useState } from 'react'
import dayjs from 'dayjs'
import { Alert, DatePicker, Form, InputNumber, Modal, Select, Space, Tag, Typography, message, notification } from 'antd'
import { CalendarOutlined } from '@ant-design/icons'
import * as api from '../../api/ordenes.js'
import { mostrarError } from '../activos/utilidades.js'
import { COLOR_OCUPACION, ISO, cambiosDeReajuste, fechaNoValida, lunesDe, nivelOcupacion } from './utilidades.js'

const { Text } = Typography

// Reajuste de fecha, técnico y duración de una orden pendiente (HU-03-CA7–CA10, CA18).
export default function ReajusteOrden({ orden, abierto, hoy = dayjs(), alCerrar, alGuardar }) {
  const [form] = Form.useForm()
  const [cargas, setCargas] = useState([])
  const [guardando, setGuardando] = useState(false)
  const fecha = Form.useWatch('fechaProgramada', form)
  const semana = fecha ? lunesDe(fecha).format(ISO) : null

  useEffect(() => {
    if (abierto && orden) {
      form.setFieldsValue({
        fechaProgramada: dayjs(orden.fechaProgramada),
        tecnicoId: orden.tecnico?.id,
        duracionEstimadaHoras: Number(orden.duracionEstimadaHoras),
      })
    }
  }, [abierto, orden, form])

  // Ocupación de cada técnico en la semana elegida, para decidir a quién asignarla.
  useEffect(() => {
    if (!abierto || !semana) return
    api.carga(semana).then(setCargas).catch(() => setCargas([]))
  }, [abierto, semana])

  const guardar = async () => {
    let valores
    try {
      valores = await form.validateFields()
    } catch {
      return // El formulario ya muestra los errores de los campos.
    }
    const cambios = cambiosDeReajuste(orden, valores)
    if (Object.keys(cambios).length === 0) {
      message.info('No hay cambios que guardar.')
      return
    }
    setGuardando(true)
    try {
      const respuesta = await api.reajustar(orden.id, cambios)
      message.success(`OT-${orden.id} reajustada`)
      for (const aviso of respuesta?.avisos ?? []) {
        notification.warning({ title: 'Sobrecarga', description: aviso })
      }
      alGuardar?.(respuesta)
    } catch (e) {
      mostrarError(e, form)
    } finally {
      setGuardando(false)
    }
  }

  const opciones = cargas.map((c) => {
    const color = COLOR_OCUPACION[nivelOcupacion(c.porcentaje)]
    return {
      value: c.tecnico.id,
      label: (
        <Space>
          <span>{c.tecnico.nombreCompleto}</span>
          <Tag color={color} style={{ marginInlineEnd: 0 }}>
            {c.porcentaje} %
          </Tag>
        </Space>
      ),
      textoBusqueda: c.tecnico.nombreCompleto,
    }
  })
  if (orden?.tecnico && !opciones.some((o) => o.value === orden.tecnico.id)) {
    opciones.unshift({ value: orden.tecnico.id, label: `${orden.tecnico.nombreCompleto} (inactivo)` })
  }

  return (
    <Modal
      open={abierto}
      title={
        <Space>
          <CalendarOutlined />
          <span>Reajustar OT-{orden?.id}</span>
        </Space>
      }
      okText="Guardar"
      cancelText="Cancelar"
      confirmLoading={guardando}
      onOk={guardar}
      onCancel={alCerrar}
      destroyOnHidden
      forceRender
    >
      {orden && (
        <Text type="secondary">
          {orden.activo.codigo} · {orden.descripcion}
        </Text>
      )}
      <Form form={form} layout="vertical" style={{ marginTop: 16 }}>
        <Form.Item
          name="fechaProgramada"
          label="Fecha programada"
          rules={[{ required: true, message: 'Es obligatoria' }]}
          extra="Entre hoy y dentro de 365 días."
        >
          <DatePicker
            format="DD/MM/YYYY"
            style={{ width: '100%' }}
            allowClear={false}
            disabledDate={(d) => fechaNoValida(d, hoy)}
          />
        </Form.Item>
        <Form.Item name="tecnicoId" label="Técnico (ocupación en esa semana)">
          <Select
            placeholder="Sin asignar"
            options={opciones}
            showSearch={{ filterOption: (texto, opcion) => (opcion?.textoBusqueda ?? '').toLowerCase().includes(texto.toLowerCase()) }}
            aria-label="Técnico"
          />
        </Form.Item>
        <Form.Item
          name="duracionEstimadaHoras"
          label="Duración estimada (h)"
          rules={[{ required: true, message: 'Es obligatoria' }]}
        >
          <InputNumber min={0.01} max={40} step={0.5} precision={2} style={{ width: '100%' }} aria-label="Duración" />
        </Form.Item>
      </Form>
      <Alert
        type="info"
        showIcon
        title="Si el técnico supera su capacidad semanal, el cambio se guarda igualmente y se avisa."
      />
    </Modal>
  )
}

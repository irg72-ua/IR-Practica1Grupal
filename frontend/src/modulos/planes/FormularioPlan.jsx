import { useEffect, useState } from 'react'
import { Alert, DatePicker, Form, Input, InputNumber, Modal, Radio, Segmented, message } from 'antd'
import { CalendarOutlined, DashboardOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import * as api from '../../api/planes.js'
import { mostrarAvisos, mostrarError } from '../activos/utilidades.js'
import { formatoHoras } from './utilidades.js'

const MAXIMO = { TIEMPO: 3650, HORAS: 100000 }

// Alta y edición de un plan (HU-02-CA1…CA4, CA9, CA17, CA19). Los límites coinciden con los del
// backend (clarify Q3); los errores por campo que devuelve el servidor se muestran en su campo.
export default function FormularioPlan({ abierto, activo, plan, alCerrar, alGuardar }) {
  const [form] = Form.useForm()
  const [guardando, setGuardando] = useState(false)
  const tipo = Form.useWatch('tipoPeriodicidad', form) ?? 'TIEMPO'
  const editando = Boolean(plan)

  useEffect(() => {
    if (!abierto) return
    form.resetFields()
    form.setFieldsValue(
      plan
        ? {
            descripcion: plan.descripcion,
            tipoPeriodicidad: plan.tipoPeriodicidad,
            intervalo: plan.intervalo,
            fechaInicio: plan.fechaInicio ? dayjs(plan.fechaInicio) : undefined,
            duracionEstimadaHoras: Number(plan.duracionEstimadaHoras),
            prioridad: plan.prioridad,
          }
        : { tipoPeriodicidad: 'TIEMPO', prioridad: 'MEDIA' },
    )
  }, [abierto, plan, form])

  const guardar = async (valores) => {
    const datos = {
      activoId: activo.id,
      descripcion: valores.descripcion,
      tipoPeriodicidad: valores.tipoPeriodicidad,
      intervalo: valores.intervalo,
      fechaInicio: valores.tipoPeriodicidad === 'TIEMPO' ? valores.fechaInicio?.format('YYYY-MM-DD') : null,
      duracionEstimadaHoras: valores.duracionEstimadaHoras,
      prioridad: valores.prioridad,
    }
    setGuardando(true)
    try {
      const respuesta = editando ? await api.modificarPlan(plan.id, datos) : await api.crearPlan(datos)
      mostrarAvisos(respuesta)
      message.success(editando ? 'Plan modificado.' : 'Plan creado.')
      alGuardar(respuesta)
    } catch (e) {
      mostrarError(e, form)
    } finally {
      setGuardando(false)
    }
  }

  // Referencia que tomará un plan por horas: la actual si ya lo era; si no, las horas del activo.
  const referencia =
    editando && plan.tipoPeriodicidad === 'HORAS' ? plan.horasReferencia : activo?.horasUso

  return (
    <Modal
      title={editando ? 'Editar plan preventivo' : `Nuevo plan preventivo · ${activo?.codigo ?? ''}`}
      open={abierto}
      okText="Guardar"
      cancelText="Cancelar"
      confirmLoading={guardando}
      onOk={() => form.submit()}
      onCancel={alCerrar}
      forceRender
      destroyOnHidden={false}
    >
      <Form form={form} layout="vertical" onFinish={guardar} requiredMark="optional">
        <Form.Item
          label="Descripción"
          name="descripcion"
          rules={[{ required: true, whitespace: true, message: 'Es obligatoria' }, { max: 255 }]}
        >
          <Input placeholder="Revisión mensual de la prensa" />
        </Form.Item>
        <Form.Item label="Periodicidad" name="tipoPeriodicidad" rules={[{ required: true }]}>
          <Segmented
            block
            options={[
              { label: 'Por tiempo', value: 'TIEMPO', icon: <CalendarOutlined /> },
              { label: 'Por horas de uso', value: 'HORAS', icon: <DashboardOutlined /> },
            ]}
          />
        </Form.Item>
        <Form.Item
          label={tipo === 'TIEMPO' ? 'Intervalo (días)' : 'Intervalo (horas de uso)'}
          name="intervalo"
          extra={`Número entero de 1 a ${MAXIMO[tipo].toLocaleString('es-ES')}`}
          rules={[{ required: true, message: 'Es obligatorio' }]}
        >
          <InputNumber min={1} max={MAXIMO[tipo]} precision={0} style={{ width: '100%' }} suffix={tipo === 'TIEMPO' ? 'días' : 'h'} />
        </Form.Item>
        {tipo === 'TIEMPO' ? (
          <Form.Item
            label="Fecha de inicio"
            name="fechaInicio"
            extra="Puede estar en el pasado: la primera intervención quedaría vencida."
            rules={[{ required: true, message: 'Es obligatoria en los planes por tiempo' }]}
          >
            <DatePicker format="DD/MM/YYYY" style={{ width: '100%' }} />
          </Form.Item>
        ) : (
          <Alert
            type="info"
            showIcon
            style={{ marginBottom: 16 }}
            title={`Se tomarán ${formatoHoras(referencia)} del activo como referencia.`}
          />
        )}
        <Form.Item
          label="Duración estimada"
          name="duracionEstimadaHoras"
          extra="Mayor que 0 y como máximo 40 h"
          rules={[{ required: true, message: 'Es obligatoria' }]}
        >
          <InputNumber min={0.01} max={40} step={0.5} precision={2} style={{ width: '100%' }} suffix="h" />
        </Form.Item>
        <Form.Item label="Prioridad" name="prioridad" rules={[{ required: true, message: 'Es obligatoria' }]}>
          <Radio.Group
            optionType="button"
            buttonStyle="solid"
            options={[
              { label: 'Alta', value: 'ALTA' },
              { label: 'Media', value: 'MEDIA' },
              { label: 'Baja', value: 'BAJA' },
            ]}
          />
        </Form.Item>
      </Form>
    </Modal>
  )
}

import { useCallback, useEffect, useState } from 'react'
import { Button, Card, Form, Input, Modal, Popconfirm, Space, Table, message } from 'antd'
import * as api from '../../api/activos.js'
import { mostrarAvisos, mostrarError } from './utilidades.js'

// Catálogo de repuestos (HU-01-CA11, CA17, CA18). Solo lo ve el administrador (menú y backend).
export default function RepuestosPagina() {
  const [repuestos, setRepuestos] = useState([])
  const [cargando, setCargando] = useState(true)
  const [editando, setEditando] = useState(null) // { repuesto: null } alta | { repuesto } edición
  const [guardando, setGuardando] = useState(false)
  const [form] = Form.useForm()

  const cargar = useCallback(() => {
    api
      .repuestos()
      .then(setRepuestos)
      .catch((e) => mostrarError(e))
      .finally(() => setCargando(false))
  }, [])

  useEffect(() => {
    cargar()
  }, [cargar])

  const abrir = (repuesto) => {
    form.resetFields()
    if (repuesto) form.setFieldsValue(repuesto)
    setEditando({ repuesto })
  }

  const guardar = async (valores) => {
    setGuardando(true)
    try {
      if (editando.repuesto) await api.editarRepuesto(editando.repuesto.id, valores)
      else await api.crearRepuesto(valores)
      setEditando(null)
      cargar()
    } catch (e) {
      if (e?.estado === 409) form.setFields([{ name: 'codigo', errors: [e.message] }])
      mostrarError(e, form)
    } finally {
      setGuardando(false)
    }
  }

  const borrar = async (repuesto) => {
    try {
      const resultado = await api.borrarRepuesto(repuesto.id)
      message.success(`Repuesto ${repuesto.codigo} eliminado.`)
      mostrarAvisos(resultado)
      cargar()
    } catch (e) {
      mostrarError(e)
    }
  }

  const obligatorio = [{ required: true, whitespace: true, message: 'Es obligatorio' }]
  const columnas = [
    { title: 'Código', dataIndex: 'codigo', width: 160 },
    { title: 'Nombre', dataIndex: 'nombre' },
    { title: 'Unidad', dataIndex: 'unidadMedida', width: 100 },
    {
      title: 'Acciones',
      width: 180,
      render: (_, repuesto) => (
        <Space>
          <Button type="link" size="small" onClick={() => abrir(repuesto)}>
            Editar
          </Button>
          <Popconfirm
            title={`¿Eliminar el repuesto ${repuesto.codigo}?`}
            description="Se quitará también de los activos que lo admiten."
            okText="Eliminar"
            cancelText="Cancelar"
            onConfirm={() => borrar(repuesto)}
          >
            <Button type="link" size="small" danger>
              Eliminar
            </Button>
          </Popconfirm>
        </Space>
      ),
    },
  ]

  return (
    <Card
      title="Repuestos"
      extra={
        <Button type="primary" onClick={() => abrir(null)}>
          Nuevo repuesto
        </Button>
      }
    >
      <Table rowKey="id" columns={columnas} dataSource={repuestos} loading={cargando} pagination={false} size="small" />
      <Modal
        title={editando?.repuesto ? `Editar ${editando.repuesto.codigo}` : 'Nuevo repuesto'}
        open={Boolean(editando)}
        okText="Guardar"
        cancelText="Cancelar"
        confirmLoading={guardando}
        onOk={() => form.submit()}
        onCancel={() => setEditando(null)}
        forceRender
      >
        <Form form={form} layout="vertical" onFinish={guardar}>
          <Form.Item label="Código" name="codigo" rules={obligatorio}>
            <Input maxLength={30} disabled={Boolean(editando?.repuesto)} placeholder="RD-6204" />
          </Form.Item>
          <Form.Item label="Nombre" name="nombre" rules={obligatorio}>
            <Input maxLength={120} />
          </Form.Item>
          <Form.Item label="Unidad de medida" name="unidadMedida" rules={obligatorio}>
            <Input maxLength={20} placeholder="ud, l, kg, m" />
          </Form.Item>
        </Form>
      </Modal>
    </Card>
  )
}

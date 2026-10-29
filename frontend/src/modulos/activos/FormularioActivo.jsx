import { useEffect, useState } from 'react'
import { Form, Input, Modal, Select } from 'antd'
import * as api from '../../api/activos.js'
import { mostrarAvisos, mostrarError } from './utilidades.js'

// Alta y edición de un activo (HU-01-CA1–CA4). En la edición el código no cambia.
export default function FormularioActivo({ abierto, activo, alCerrar, alGuardar }) {
  const [form] = Form.useForm()
  const [tipos, setTipos] = useState([])
  const [lineas, setLineas] = useState([])
  const [guardando, setGuardando] = useState(false)
  const esAlta = !activo

  useEffect(() => {
    if (!abierto) return
    Promise.all([api.tipos(), api.lineas(), api.plantas()])
      .then(([listaTipos, listaLineas, listaPlantas]) => {
        const nombrePlanta = Object.fromEntries(listaPlantas.map((p) => [p.id, p.nombre]))
        setTipos(listaTipos.map((t) => ({ value: t.id, label: t.nombre })))
        setLineas(listaLineas.map((l) => ({ value: l.id, label: `${nombrePlanta[l.plantaId] ?? ''} › ${l.nombre}` })))
      })
      .catch((e) => mostrarError(e))
  }, [abierto])

  useEffect(() => {
    if (!abierto) return
    form.resetFields()
    if (activo) {
      form.setFieldsValue({
        nombre: activo.nombre,
        tipoId: activo.tipo?.id,
        lineaId: activo.linea?.id,
        ubicacion: activo.ubicacion,
      })
    }
  }, [abierto, activo, form])

  const guardar = async (valores) => {
    setGuardando(true)
    try {
      const resultado = esAlta ? await api.crearActivo(valores) : await api.editarActivo(activo.id, valores)
      mostrarAvisos(resultado)
      alGuardar(resultado)
    } catch (e) {
      if (e?.estado === 409 && esAlta) form.setFields([{ name: 'codigo', errors: [e.message] }])
      mostrarError(e, form)
    } finally {
      setGuardando(false)
    }
  }

  const obligatorio = [{ required: true, whitespace: true, message: 'Es obligatorio' }]
  return (
    <Modal
      title={esAlta ? 'Nuevo activo' : `Editar ${activo.codigo}`}
      open={abierto}
      okText="Guardar"
      cancelText="Cancelar"
      confirmLoading={guardando}
      onOk={() => form.submit()}
      onCancel={alCerrar}
      forceRender
    >
      <Form form={form} layout="vertical" onFinish={guardar}>
        {esAlta && (
          <Form.Item label="Código" name="codigo" rules={obligatorio}>
            <Input placeholder="PRN-01" maxLength={30} />
          </Form.Item>
        )}
        <Form.Item label="Nombre" name="nombre" rules={obligatorio}>
          <Input maxLength={120} />
        </Form.Item>
        <Form.Item label="Tipo" name="tipoId" rules={[{ required: true, message: 'Es obligatorio' }]}>
          <Select options={tipos} placeholder="Seleccione un tipo" />
        </Form.Item>
        <Form.Item label="Línea" name="lineaId" rules={[{ required: true, message: 'Es obligatoria' }]}>
          <Select options={lineas} placeholder="Seleccione planta y línea" />
        </Form.Item>
        <Form.Item label="Ubicación" name="ubicacion" rules={obligatorio}>
          <Input placeholder="Nave 2, puesto 14, lado norte" maxLength={255} />
        </Form.Item>
      </Form>
    </Modal>
  )
}

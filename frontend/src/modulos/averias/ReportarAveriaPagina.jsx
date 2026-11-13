import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import dayjs from 'dayjs'
import { Alert, Button, DatePicker, Form, Input, Radio, Result, Select, Space, Typography, message } from 'antd'
import { activosReportables, reportarAveria } from '../../api/averias.js'
import { useAuth } from '../../auth/AuthContext.jsx'
import { GRAVEDADES, gravedad } from './comun.js'

// Reporte de una avería imprevista (HU-06-CA1–CA6). El backend aplica las reglas (activo no dado
// de baja, fecha no futura, orden correctiva y aviso urgente); aquí se recogen y se muestran.
export default function ReportarAveriaPagina() {
  const { usuario } = useAuth()
  const [form] = Form.useForm()
  const [activos, setActivos] = useState([])
  const [enviando, setEnviando] = useState(false)
  const [registrada, setRegistrada] = useState(null)

  useEffect(() => {
    let vivo = true
    activosReportables()
      .then((lista) => vivo && setActivos(lista))
      .catch((e) => message.error(e.message))
    return () => {
      vivo = false
    }
  }, [])

  const enviar = async ({ activoId, gravedad: valorGravedad, descripcion, fechaDeteccion }) => {
    setEnviando(true)
    try {
      setRegistrada(
        await reportarAveria({
          activoId,
          gravedad: valorGravedad,
          descripcion,
          fechaDeteccion: fechaDeteccion ? fechaDeteccion.second(0).format('YYYY-MM-DDTHH:mm:ss') : undefined,
        }),
      )
    } catch (e) {
      if (e.campos) form.setFields(Object.entries(e.campos).map(([name, texto]) => ({ name, errors: [texto] })))
      message.error(e.message)
    } finally {
      setEnviando(false)
    }
  }

  if (registrada) {
    const orden = registrada.ordenCorrectiva
    return (
      <Result
        status="success"
        title="Avería registrada"
        subTitle={`${registrada.activo.codigo} ${registrada.activo.nombre} queda en avería. Se ha creado la orden correctiva #${orden.id} (prioridad ${gravedad(orden.prioridad).texto.toLowerCase()}, pendiente de asignar).`}
        extra={
          <Space orientation="vertical" style={{ width: '100%' }}>
            {registrada.gravedad === 'CRITICA' && (
              <Alert type="error" showIcon title="Avería crítica: se ha enviado un aviso urgente a los planificadores." />
            )}
            {registrada.avisos.map((aviso) => (
              <Alert key={aviso} type="warning" showIcon title={aviso} />
            ))}
            <Space>
              <Button
                type="primary"
                onClick={() => {
                  setRegistrada(null)
                  form.resetFields()
                }}
              >
                Reportar otra avería
              </Button>
              {usuario?.rol === 'TECNICO' && <Link to="/averias/mias">Ver mis averías</Link>}
            </Space>
          </Space>
        }
      />
    )
  }

  return (
    <Space orientation="vertical" size="middle" style={{ display: 'block', maxWidth: 640 }}>
      <Typography.Title level={4}>Reportar avería</Typography.Title>
      <Form form={form} layout="vertical" onFinish={enviar} initialValues={{ gravedad: 'MEDIA' }}>
        <Form.Item label="Activo" name="activoId" rules={[{ required: true, message: 'Elija el activo averiado' }]}>
          <Select
            showSearch
            placeholder="Busque por código o nombre"
            optionFilterProp="label"
            virtual={false}
            options={activos.map((a) => ({ value: a.id, label: `${a.codigo} — ${a.nombre} (${a.ubicacion})` }))}
          />
        </Form.Item>
        <Form.Item label="Gravedad" name="gravedad" rules={[{ required: true, message: 'Indique la gravedad' }]}>
          <Radio.Group
            optionType="button"
            options={GRAVEDADES.map((g) => ({ value: g.valor, label: g.texto }))}
          />
        </Form.Item>
        <Form.Item
          label="Descripción"
          name="descripcion"
          rules={[{ required: true, whitespace: true, message: 'Describa la avería' }]}
        >
          <Input.TextArea rows={4} maxLength={1000} showCount placeholder="Qué ha fallado y cómo se ha detectado" />
        </Form.Item>
        <Form.Item
          label="Fecha y hora de detección"
          name="fechaDeteccion"
          extra="Si la deja vacía, se toma el momento actual. No puede ser futura."
        >
          <DatePicker
            showTime={{ format: 'HH:mm' }}
            format="DD/MM/YYYY HH:mm"
            disabledDate={(dia) => dia && dia.isAfter(dayjs(), 'day')}
            style={{ width: '100%' }}
          />
        </Form.Item>
        <Button type="primary" htmlType="submit" loading={enviando}>
          Reportar avería
        </Button>
      </Form>
    </Space>
  )
}

import { useEffect, useState } from 'react'
import dayjs from 'dayjs'
import { Link, useParams } from 'react-router-dom'
import {
  Alert,
  Button,
  Descriptions,
  Form,
  Input,
  InputNumber,
  Modal,
  Result,
  Select,
  Space,
  Spin,
  Table,
  Tag,
  Typography,
  message,
} from 'antd'
import { getMisOrden } from '../../api/mis-ordenes.js'
import {
  addConsumo,
  cerrarEjecucion,
  desmarcarPunto,
  getEjecucion,
  iniciarEjecucion,
  marcarPunto,
  removeConsumo,
} from '../../api/ejecucion.js'

// Ejecución de una orden (HU-05): iniciar, marcar el checklist, registrar repuestos y cerrar.
// Las reglas las aplica el backend (principio III); aquí solo se recogen datos y se muestran
// sus respuestas (mensaje y `campos`).

const TEXTO_RESULTADO = { HECHO: 'Hecho', NO_APLICA: 'No aplica' }
const fechaHora = (valor) => (valor ? dayjs(valor).format('DD/MM/YYYY HH:mm') : '—')

export default function EjecucionOrdenPagina() {
  const { id } = useParams()
  const [orden, setOrden] = useState(null)
  const [ejecucion, setEjecucion] = useState(null)
  const [cargando, setCargando] = useState(true)
  const [errorCarga, setErrorCarga] = useState(null)
  const [ocupado, setOcupado] = useState(false)
  const [pendientesCierre, setPendientesCierre] = useState(null)
  const [puntoNoAplica, setPuntoNoAplica] = useState(null)
  const [observacion, setObservacion] = useState('')
  const [modal, contextoModal] = Modal.useModal()
  const [formConsumo] = Form.useForm()
  const [formCierre] = Form.useForm()

  useEffect(() => {
    let vivo = true
    Promise.all([
      getMisOrden(id),
      getEjecucion(id).catch((e) => {
        if (e.estado === 404) return null // aún no iniciada
        throw e
      }),
    ])
      .then(([datosOrden, datosEjecucion]) => {
        if (!vivo) return
        setOrden(datosOrden)
        setEjecucion(datosEjecucion)
      })
      .catch((e) => vivo && setErrorCarga(e))
      .finally(() => vivo && setCargando(false))
    return () => {
      vivo = false
    }
  }, [id])

  // Ejecuta una llamada al backend y muestra su error; devuelve el resultado o undefined.
  const llamar = async (accion) => {
    setOcupado(true)
    try {
      return await accion()
    } catch (e) {
      message.error(e.message)
      return undefined
    } finally {
      setOcupado(false)
    }
  }

  const recargar = async () => setEjecucion(await getEjecucion(id))

  const iniciar = async () => {
    const datos = await llamar(() => iniciarEjecucion(id))
    if (datos) setEjecucion(datos)
  }

  const marcar = async (posicion, resultado, obs) => {
    const datos = await llamar(() => marcarPunto(id, posicion, { resultado, observacion: obs }))
    if (datos) {
      setEjecucion(datos)
      setPendientesCierre(null)
    }
    return datos
  }

  const desmarcar = async (posicion) => {
    const hecho = await llamar(async () => {
      await desmarcarPunto(id, posicion)
      return true
    })
    if (hecho) await recargar()
  }

  const confirmarNoAplica = async () => {
    const datos = await marcar(puntoNoAplica.posicion, 'NO_APLICA', observacion.trim())
    if (datos) {
      setPuntoNoAplica(null)
      setObservacion('')
    }
  }

  const anadirConsumo = async ({ repuestoId, cantidad }) => {
    const consumo = await llamar(() => addConsumo(id, { repuestoId, cantidad }))
    if (consumo) {
      setEjecucion((actual) => ({ ...actual, consumos: [...actual.consumos, consumo] }))
      formConsumo.resetFields()
    }
  }

  const quitarConsumo = async (consumoId) => {
    const hecho = await llamar(async () => {
      await removeConsumo(id, consumoId)
      return true
    })
    if (hecho) {
      setEjecucion((actual) => ({ ...actual, consumos: actual.consumos.filter((c) => c.id !== consumoId) }))
    }
  }

  const enviarCierre = async (valores, confirmarExceso = false) => {
    setOcupado(true)
    try {
      const datos = await cerrarEjecucion(id, { ...valores, confirmarExceso })
      setEjecucion(datos)
      setPendientesCierre(null)
    } catch (e) {
      if (e.codigo === 'CONFIRMACION_REQUERIDA') {
        modal.confirm({
          title: 'Tiempo muy superior al estimado',
          content: e.message,
          okText: 'Cerrar igualmente',
          cancelText: 'Revisar',
          onOk: () => enviarCierre(valores, true),
        })
      } else if (e.campos && Object.keys(e.campos).some((campo) => campo.startsWith('puntos['))) {
        setPendientesCierre({ mensaje: e.message, puntos: Object.values(e.campos) })
      } else {
        message.error(e.message)
      }
    } finally {
      setOcupado(false)
    }
  }

  if (cargando) return <Spin style={{ display: 'block', margin: '96px auto' }} />

  if (errorCarga) {
    return (
      <Space orientation="vertical" size="middle" style={{ display: 'block' }}>
        <Alert type={errorCarga.estado === 404 ? 'warning' : 'error'} showIcon title={errorCarga.message} />
        <Link to="/mis-ordenes">← Volver a mis órdenes</Link>
      </Space>
    )
  }

  const estado = ejecucion?.estadoOrden ?? orden.estado
  const enCurso = estado === 'EN_CURSO'
  const puntos = ejecucion?.puntos ?? orden.checklist.map((p) => ({ ...p, resultado: null, observacion: null }))
  const pendientes = new Set(
    (pendientesCierre?.puntos ?? []).map((texto) => texto.slice(texto.indexOf(': ') + 2)),
  )

  if (estado === 'COMPLETADA' && ejecucion) {
    return (
      <Result
        status="success"
        title={`Orden #${orden.id} completada`}
        subTitle={`Fin: ${fechaHora(ejecucion.fin)} · Tiempo empleado: ${ejecucion.minutosEmpleados} min`}
        extra={<Link to="/mis-ordenes">Volver a mis órdenes</Link>}
      />
    )
  }

  return (
    <Space orientation="vertical" size="large" style={{ display: 'block', width: '100%' }}>
      {contextoModal}
      <Typography.Title level={4}>{`Ejecución de la orden #${orden.id}`}</Typography.Title>
      <Descriptions bordered size="small" column={1}>
        <Descriptions.Item label="Descripción">{orden.descripcion}</Descriptions.Item>
        <Descriptions.Item label="Tipo">{orden.tipo}</Descriptions.Item>
        <Descriptions.Item label="Estado">
          <Tag color={enCurso ? 'warning' : 'processing'}>{estado.replace('_', ' ')}</Tag>
        </Descriptions.Item>
        <Descriptions.Item label="Duración estimada">{`${orden.duracionEstimadaHoras} h`}</Descriptions.Item>
        {ejecucion && <Descriptions.Item label="Inicio">{fechaHora(ejecucion.inicio)}</Descriptions.Item>}
        <Descriptions.Item label="Ubicación">
          {`${orden.activo.planta.nombre} › ${orden.activo.linea.nombre} · ${orden.activo.codigo} ${orden.activo.nombre} · ${orden.activo.ubicacion}`}
        </Descriptions.Item>
      </Descriptions>

      {estado === 'PENDIENTE' && (
        <Space>
          <Button type="primary" loading={ocupado} onClick={iniciar}>
            Iniciar ejecución
          </Button>
          <Link to={`/mis-ordenes/${orden.id}`}>Volver al detalle</Link>
        </Space>
      )}

      <Typography.Title level={5}>Checklist</Typography.Title>
      {pendientesCierre && (
        <Alert
          type="error"
          showIcon
          title={pendientesCierre.mensaje}
          description={
            <ul style={{ margin: 0, paddingLeft: 20 }}>
              {pendientesCierre.puntos.map((texto) => (
                <li key={texto}>{texto}</li>
              ))}
            </ul>
          }
        />
      )}
      {puntos.length === 0 ? (
        <Typography.Paragraph>Esta orden no tiene checklist: basta con indicar el tiempo empleado.</Typography.Paragraph>
      ) : (
        <ul style={{ paddingLeft: 20 }}>
          {puntos.map((punto) => (
            <li
              key={punto.posicion}
              data-testid={`punto-${punto.posicion}`}
              style={{ marginBottom: 8, color: pendientes.has(punto.texto) ? '#cf1322' : undefined }}
            >
              <Space wrap>
                <span>{`${punto.posicion}. ${punto.texto}`}</span>
                {punto.critico && <Tag color="red">Crítico</Tag>}
                {punto.resultado && (
                  <Tag color={punto.resultado === 'HECHO' ? 'green' : 'default'}>
                    {TEXTO_RESULTADO[punto.resultado]}
                  </Tag>
                )}
                {punto.observacion && <Typography.Text type="secondary">{punto.observacion}</Typography.Text>}
                {enCurso && (
                  <>
                    <Button size="small" disabled={ocupado} onClick={() => marcar(punto.posicion, 'HECHO')}>
                      Hecho
                    </Button>
                    <Button
                      size="small"
                      disabled={ocupado || punto.critico}
                      title={punto.critico ? 'Un punto crítico solo puede quedar como «hecho»' : undefined}
                      onClick={() => setPuntoNoAplica(punto)}
                    >
                      No aplica
                    </Button>
                    {punto.resultado && (
                      <Button size="small" type="link" disabled={ocupado} onClick={() => desmarcar(punto.posicion)}>
                        Desmarcar
                      </Button>
                    )}
                  </>
                )}
              </Space>
            </li>
          ))}
        </ul>
      )}

      {enCurso && (
        <>
          <Typography.Title level={5}>Repuestos utilizados</Typography.Title>
          <Table
            rowKey="id"
            size="small"
            pagination={false}
            dataSource={ejecucion.consumos}
            locale={{ emptyText: 'Sin repuestos registrados' }}
            columns={[
              {
                title: 'Repuesto',
                key: 'repuesto',
                render: (_, c) => `${c.repuesto.codigo} — ${c.repuesto.nombre}`,
              },
              { title: 'Cantidad', key: 'cantidad', render: (_, c) => `${c.cantidad} ${c.repuesto.unidadMedida}` },
              {
                title: '',
                key: 'quitar',
                render: (_, c) => (
                  <Button size="small" type="link" danger disabled={ocupado} onClick={() => quitarConsumo(c.id)}>
                    Quitar
                  </Button>
                ),
              },
            ]}
          />
          {orden.repuestosActivo.length === 0 ? (
            <Typography.Paragraph type="secondary">
              El activo no tiene repuestos vinculados; si usó alguno, indíquelo en las observaciones.
            </Typography.Paragraph>
          ) : (
            <Form form={formConsumo} layout="inline" onFinish={anadirConsumo}>
              <Form.Item name="repuestoId" rules={[{ required: true, message: 'Elija el repuesto' }]}>
                <Select
                  aria-label="Repuesto"
                  placeholder="Repuesto del activo"
                  style={{ minWidth: 260 }}
                  virtual={false}
                  options={orden.repuestosActivo.map((r) => ({
                    value: r.id,
                    label: `${r.codigo} — ${r.nombre} (${r.unidadMedida})`,
                  }))}
                />
              </Form.Item>
              <Form.Item
                name="cantidad"
                rules={[
                  { required: true, message: 'Indique la cantidad' },
                  { type: 'number', min: 0.01, message: 'La cantidad debe ser mayor que 0' },
                ]}
              >
                <InputNumber aria-label="Cantidad" placeholder="Cantidad" step={1} precision={2} />
              </Form.Item>
              <Form.Item>
                <Button htmlType="submit" disabled={ocupado}>
                  Añadir repuesto
                </Button>
              </Form.Item>
            </Form>
          )}
          <Typography.Paragraph type="secondary">
            Solo se ofrecen los repuestos vinculados al activo; si usó otro, indíquelo en las observaciones.
          </Typography.Paragraph>

          <Typography.Title level={5}>Cerrar la orden</Typography.Title>
          <Form form={formCierre} layout="vertical" onFinish={(valores) => enviarCierre(valores)} style={{ maxWidth: 480 }}>
            <Form.Item
              label="Tiempo empleado (minutos)"
              name="minutosEmpleados"
              rules={[
                { required: true, message: 'Indique el tiempo empleado' },
                { type: 'number', min: 1, message: 'El tiempo debe ser mayor que 0' },
              ]}
            >
              <InputNumber style={{ width: '100%' }} precision={0} />
            </Form.Item>
            <Form.Item label="Observaciones" name="observaciones">
              <Input.TextArea rows={3} maxLength={1000} />
            </Form.Item>
            {orden.tipo === 'PREVENTIVA' && (
              <Form.Item
                label="Lectura del contador (h)"
                name="lecturaHoras"
                extra="Opcional y solo para planes por horas: actualiza las horas de uso del activo."
              >
                <InputNumber style={{ width: '100%' }} min={0} precision={2} />
              </Form.Item>
            )}
            <Button type="primary" htmlType="submit" loading={ocupado}>
              Cerrar orden
            </Button>
          </Form>
        </>
      )}

      <Modal
        open={puntoNoAplica !== null}
        title="El punto no aplica"
        okText="Guardar"
        cancelText="Cancelar"
        okButtonProps={{ disabled: observacion.trim() === '' || ocupado }}
        onOk={confirmarNoAplica}
        onCancel={() => {
          setPuntoNoAplica(null)
          setObservacion('')
        }}
      >
        <Typography.Paragraph>{puntoNoAplica?.texto}</Typography.Paragraph>
        <Input.TextArea
          aria-label="Observación"
          placeholder="Explique por qué no aplica (obligatorio)"
          rows={3}
          maxLength={500}
          value={observacion}
          onChange={(e) => setObservacion(e.target.value)}
        />
      </Modal>
    </Space>
  )
}

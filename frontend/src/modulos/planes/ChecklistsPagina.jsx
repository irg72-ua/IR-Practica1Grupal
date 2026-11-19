import { useCallback, useEffect, useState } from 'react'
import {
  Avatar,
  Button,
  Card,
  Col,
  Empty,
  Flex,
  Form,
  Input,
  Modal,
  Popconfirm,
  Row,
  Select,
  Space,
  Statistic,
  Switch,
  Tag,
  Tooltip,
  Typography,
  message,
} from 'antd'
import {
  ArrowDownOutlined,
  ArrowUpOutlined,
  CheckSquareOutlined,
  DeleteOutlined,
  EditOutlined,
  PlusOutlined,
  WarningOutlined,
} from '@ant-design/icons'
import * as api from '../../api/planes.js'
import { tipos as tiposActivo } from '../../api/activos.js'
import { mostrarError } from '../activos/utilidades.js'

const { Text, Title } = Typography

// Diálogo de edición de un punto (texto y marca de crítico).
function DialogoPunto({ punto, alCerrar, alGuardar }) {
  const [form] = Form.useForm()
  useEffect(() => {
    if (punto) form.setFieldsValue({ texto: punto.texto, critico: punto.critico })
  }, [punto, form])
  return (
    <Modal
      title="Editar punto del checklist"
      open={Boolean(punto)}
      okText="Guardar"
      cancelText="Cancelar"
      onOk={() => form.submit()}
      onCancel={alCerrar}
      forceRender
    >
      <Form form={form} layout="vertical" onFinish={(valores) => alGuardar(valores, form)}>
        <Form.Item label="Comprobación" name="texto" rules={[{ required: true, whitespace: true, message: 'Es obligatorio' }, { max: 255 }]}>
          <Input />
        </Form.Item>
        <Form.Item label="Crítico" name="critico" valuePropName="checked">
          <Switch />
        </Form.Item>
      </Form>
    </Modal>
  )
}

// Checklist por tipo de activo (HU-02-CA7, CA8). Los cambios solo afectan a las órdenes futuras.
export default function ChecklistsPagina() {
  const [tipos, setTipos] = useState([])
  const [tipoId, setTipoId] = useState()
  const [puntos, setPuntos] = useState([])
  const [editando, setEditando] = useState(null)
  const [form] = Form.useForm()

  useEffect(() => {
    tiposActivo().then(setTipos).catch((e) => mostrarError(e))
  }, [])

  const cargar = useCallback(() => {
    if (tipoId) api.checklist(tipoId).then(setPuntos).catch((e) => mostrarError(e))
  }, [tipoId])

  useEffect(() => {
    cargar()
  }, [cargar])

  const elegirTipo = (id) => {
    setPuntos([])
    setTipoId(id)
  }

  const anadir = async ({ texto, critico }) => {
    try {
      await api.anadirPunto(tipoId, { texto, critico: Boolean(critico) })
      form.resetFields()
      message.success('Punto añadido al final del checklist.')
      cargar()
    } catch (e) {
      mostrarError(e, form)
    }
  }

  const mover = async (indice, desplazamiento) => {
    const ids = puntos.map((p) => p.id)
    const destino = indice + desplazamiento
    ;[ids[indice], ids[destino]] = [ids[destino], ids[indice]]
    try {
      setPuntos(await api.reordenarPuntos(tipoId, ids))
    } catch (e) {
      mostrarError(e)
      cargar()
    }
  }

  const guardarEdicion = async (valores, formEdicion) => {
    try {
      await api.modificarPunto(tipoId, editando.id, { texto: valores.texto, critico: Boolean(valores.critico) })
      setEditando(null)
      message.success('Punto modificado. Las órdenes ya generadas conservan su checklist.')
      cargar()
    } catch (e) {
      mostrarError(e, formEdicion)
    }
  }

  const retirar = async (punto) => {
    try {
      await api.retirarPunto(tipoId, punto.id)
      message.success('Punto retirado. Las órdenes ya generadas lo conservan.')
      cargar()
    } catch (e) {
      mostrarError(e)
    }
  }

  const criticos = puntos.filter((p) => p.critico).length

  return (
    <Flex vertical gap={16}>
      <Flex justify="space-between" align="center" wrap gap={12}>
        <Title level={3} style={{ margin: 0 }}>
          <CheckSquareOutlined /> Checklists por tipo de activo
        </Title>
        <Select
          style={{ minWidth: 260 }}
          placeholder="Elija un tipo de activo"
          aria-label="Tipo de activo"
          value={tipoId}
          onChange={elegirTipo}
          options={tipos.map((t) => ({ value: t.id, label: `${t.nombre} (${t.numActivos} activos)` }))}
        />
      </Flex>

      {!tipoId ? (
        <Card>
          <Empty description="Elija un tipo de activo para ver y editar su checklist." />
        </Card>
      ) : (
        <Row gutter={[16, 16]}>
          <Col xs={24} lg={16}>
            <Card title="Comprobaciones en orden" extra={<Text type="secondary">Las órdenes ya generadas no cambian</Text>}>
              {puntos.length === 0 ? (
                <Empty description="Este tipo no tiene checklist: las órdenes de sus planes no tendrán comprobaciones." />
              ) : (
                <Flex vertical gap={8}>
                  {puntos.map((p, i) => (
                    <Card key={p.id} size="small" data-testid={`punto-${p.id}`}>
                      <Flex justify="space-between" align="center" gap={8} wrap>
                        <Space>
                          <Avatar size="small" style={{ backgroundColor: p.critico ? '#cf1322' : '#323f4b' }}>
                            {p.posicion}
                          </Avatar>
                          <span>{p.texto}</span>
                          {p.critico && (
                            <Tag color="red" icon={<WarningOutlined />}>
                              Crítico
                            </Tag>
                          )}
                        </Space>
                        <Space size={0}>
                          <Tooltip title="Subir">
                            <Button type="text" aria-label={`Subir ${p.texto}`} icon={<ArrowUpOutlined />} disabled={i === 0} onClick={() => mover(i, -1)} />
                          </Tooltip>
                          <Tooltip title="Bajar">
                            <Button
                              type="text"
                              aria-label={`Bajar ${p.texto}`}
                              icon={<ArrowDownOutlined />}
                              disabled={i === puntos.length - 1}
                              onClick={() => mover(i, 1)}
                            />
                          </Tooltip>
                          <Tooltip title="Editar">
                            <Button type="text" aria-label={`Editar ${p.texto}`} icon={<EditOutlined />} onClick={() => setEditando(p)} />
                          </Tooltip>
                          <Popconfirm
                            title="¿Retirar este punto?"
                            description="Las órdenes ya generadas conservan su checklist."
                            okText="Retirar"
                            cancelText="Cancelar"
                            onConfirm={() => retirar(p)}
                          >
                            <Button type="text" danger aria-label={`Retirar ${p.texto}`} icon={<DeleteOutlined />} />
                          </Popconfirm>
                        </Space>
                      </Flex>
                    </Card>
                  ))}
                </Flex>
              )}
            </Card>
          </Col>
          <Col xs={24} lg={8}>
            <Flex vertical gap={16}>
              <Card>
                <Row gutter={16}>
                  <Col span={12}>
                    <Statistic title="Puntos" value={puntos.length} />
                  </Col>
                  <Col span={12}>
                    <Statistic title="Críticos" value={criticos} styles={{ content: { color: criticos ? '#cf1322' : undefined } }} />
                  </Col>
                </Row>
              </Card>
              <Card title="Añadir punto">
                <Form form={form} layout="vertical" onFinish={anadir} initialValues={{ critico: false }}>
                  <Form.Item label="Comprobación" name="texto" rules={[{ required: true, whitespace: true, message: 'Es obligatorio' }, { max: 255 }]}>
                    <Input placeholder="Revisar nivel de aceite" />
                  </Form.Item>
                  <Form.Item label="Crítico" name="critico" valuePropName="checked">
                    <Switch />
                  </Form.Item>
                  <Button type="primary" htmlType="submit" icon={<PlusOutlined />} block>
                    Añadir punto
                  </Button>
                </Form>
              </Card>
            </Flex>
          </Col>
        </Row>
      )}

      <DialogoPunto punto={editando} alCerrar={() => setEditando(null)} alGuardar={guardarEdicion} />
    </Flex>
  )
}

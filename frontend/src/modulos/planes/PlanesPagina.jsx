import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  Alert,
  Button,
  Card,
  Col,
  Descriptions,
  Drawer,
  Empty,
  Flex,
  Popconfirm,
  Progress,
  Row,
  Select,
  Space,
  Statistic,
  Switch,
  Tag,
  Typography,
  message,
} from 'antd'
import {
  CalendarOutlined,
  CheckSquareOutlined,
  DashboardOutlined,
  EditOutlined,
  ExclamationCircleOutlined,
  PauseCircleOutlined,
  PlayCircleOutlined,
  PlusOutlined,
  ScheduleOutlined,
  ToolOutlined,
} from '@ant-design/icons'
import * as api from '../../api/planes.js'
import { detalleActivo } from '../../api/activos.js'
import { EtiquetaEstado } from '../activos/comun.jsx'
import { mostrarError } from '../activos/utilidades.js'
import FormularioPlan from './FormularioPlan.jsx'
import {
  COLOR_URGENCIA,
  PRIORIDADES,
  consumoHoras,
  estadoPlan,
  formatoFecha,
  formatoHoras,
  textoPeriodicidad,
  textoProxima,
  urgencia,
} from './utilidades.js'

const { Text, Title } = Typography

// Tarjeta de un plan: periodicidad, prioridad, estado y próxima intervención (HU-02-CA11, CA13).
function TarjetaPlan({ plan, activoDeBaja, alEditar, alDesactivar, alActivar, alVerChecklist }) {
  const estado = estadoPlan(plan)
  const prioridad = PRIORIDADES[plan.prioridad] ?? { texto: plan.prioridad, color: 'default' }
  const nivel = urgencia(plan)
  const activo = plan.estado === 'ACTIVO'

  const acciones = [
    <Button key="checklist" type="text" icon={<CheckSquareOutlined />} onClick={() => alVerChecklist(plan)}>
      Checklist
    </Button>,
  ]
  if (!activoDeBaja) {
    acciones.unshift(
      <Button key="editar" type="text" icon={<EditOutlined />} onClick={() => alEditar(plan)}>
        Editar
      </Button>,
    )
  }
  if (activo) {
    acciones.push(
      <Popconfirm
        key="desactivar"
        title="¿Desactivar este plan?"
        description="Dejará de generar órdenes; las ya generadas se mantienen."
        okText="Desactivar"
        cancelText="Cancelar"
        onConfirm={() => alDesactivar(plan)}
      >
        <Button type="text" danger icon={<PauseCircleOutlined />}>
          Desactivar
        </Button>
      </Popconfirm>,
    )
  } else if (!activoDeBaja) {
    acciones.push(
      <Button key="activar" type="text" icon={<PlayCircleOutlined />} onClick={() => alActivar(plan)}>
        Activar
      </Button>,
    )
  }

  return (
    <Card
      data-testid={`plan-${plan.id}`}
      title={
        <Space>
          {plan.tipoPeriodicidad === 'TIEMPO' ? <CalendarOutlined /> : <DashboardOutlined />}
          <span>{plan.descripcion}</span>
        </Space>
      }
      extra={<Tag color={estado.color}>{estado.texto}</Tag>}
      actions={acciones}
      style={{ height: '100%', opacity: estado.clave === 'INACTIVO' ? 0.7 : 1 }}
    >
      <Flex vertical gap={12}>
        <Flex justify="space-between" wrap gap={8}>
          <Text strong>{textoPeriodicidad(plan)}</Text>
          <Space size={4}>
            <Tag color={prioridad.color}>Prioridad {prioridad.texto.toLowerCase()}</Tag>
            <Tag icon={<ToolOutlined />}>{formatoHoras(plan.duracionEstimadaHoras)}</Tag>
          </Space>
        </Flex>
        <div>
          <Text type="secondary">Próxima intervención</Text>
          <div style={{ color: estado.clave === 'ACTIVO' ? COLOR_URGENCIA[nivel] : undefined, fontSize: 18, fontWeight: 600 }}>
            {nivel === 'vencido' && estado.clave === 'ACTIVO' && <ExclamationCircleOutlined style={{ marginRight: 6 }} />}
            {textoProxima(plan)}
          </div>
          <Text type="secondary">
            {plan.tipoPeriodicidad === 'TIEMPO'
              ? formatoFecha(plan.proximaFecha)
              : `A las ${formatoHoras(plan.proximasHoras)} (referencia ${formatoHoras(plan.proximasHoras - plan.intervalo)})`}
          </Text>
        </div>
        {plan.tipoPeriodicidad === 'HORAS' && (
          <Progress
            percent={consumoHoras(plan)}
            strokeColor={COLOR_URGENCIA[nivel]}
            status={nivel === 'vencido' ? 'exception' : 'normal'}
            format={(p) => `${p} %`}
          />
        )}
        <Text type="secondary" style={{ fontSize: 12 }}>
          Última ejecución: {formatoFecha(plan.fechaUltimaEjecucion)}
        </Text>
      </Flex>
    </Card>
  )
}

// Planes preventivos de un activo (HU-02, Escenarios 1, 2 y 4). Solo para el planificador.
export default function PlanesPagina() {
  const [activos, setActivos] = useState([])
  const [activoId, setActivoId] = useState()
  const [activo, setActivo] = useState(null)
  const [planes, setPlanes] = useState([])
  const [verInactivos, setVerInactivos] = useState(true)
  const [formulario, setFormulario] = useState({ abierto: false, plan: null })
  const [checklistDe, setChecklistDe] = useState(null)

  useEffect(() => {
    api.activosParaPlanes().then(setActivos).catch((e) => mostrarError(e))
  }, [])

  const cargar = useCallback(() => {
    if (!activoId) return
    detalleActivo(activoId).then(setActivo).catch((e) => mostrarError(e))
    api.planesDeActivo(activoId).then(setPlanes).catch((e) => mostrarError(e))
  }, [activoId])

  useEffect(() => {
    cargar()
  }, [cargar])

  // Al cambiar de activo no se muestran los datos del anterior mientras llegan los nuevos.
  const elegirActivo = (id) => {
    setActivo(null)
    setPlanes([])
    setActivoId(id)
  }

  const deBaja = activo?.estado === 'DE_BAJA'
  const visibles = useMemo(() => planes.filter((p) => verInactivos || p.estado === 'ACTIVO'), [planes, verInactivos])
  const activosCount = planes.filter((p) => p.estado === 'ACTIVO').length
  const vencidos = planes.filter((p) => p.estado === 'ACTIVO' && !p.suspendido && urgencia(p) === 'vencido').length

  const cambiarEstado = async (accion, plan, texto) => {
    try {
      await accion(plan.id)
      message.success(texto)
      cargar()
    } catch (e) {
      mostrarError(e)
    }
  }

  const verChecklist = async (plan) => {
    try {
      setChecklistDe(await api.detallePlan(plan.id))
    } catch (e) {
      mostrarError(e)
    }
  }

  return (
    <Flex vertical gap={16}>
      <Flex justify="space-between" align="center" wrap gap={12}>
        <Title level={3} style={{ margin: 0 }}>
          <ScheduleOutlined /> Planes preventivos
        </Title>
        <Select
          style={{ minWidth: 280, flex: '0 1 420px' }}
          placeholder="Elija un activo (código o nombre)"
          value={activoId}
          onChange={elegirActivo}
          showSearch={{ optionFilterProp: 'label' }}
          aria-label="Activo"
          options={activos.map((a) => ({
            value: a.id,
            label: `${a.codigo} · ${a.nombre}${a.estado === 'DE_BAJA' ? ' (de baja)' : ''}`,
          }))}
        />
      </Flex>

      {!activoId && (
        <Card>
          <Empty description="Elija un activo para ver y gestionar sus planes preventivos." />
        </Card>
      )}

      {activo && (
        <Card>
          <Row gutter={[16, 16]} align="middle">
            <Col xs={24} md={10}>
              <Title level={4} style={{ margin: 0 }}>
                {activo.codigo} · {activo.nombre}
              </Title>
              <Space wrap style={{ marginTop: 8 }}>
                <EtiquetaEstado estado={activo.estado} />
                <Tag>{activo.tipo?.nombre}</Tag>
                <Text type="secondary">
                  {activo.planta?.nombre} › {activo.linea?.nombre}
                </Text>
              </Space>
            </Col>
            <Col xs={8} md={4}>
              <Statistic title="Horas de uso" value={Number(activo.horasUso)} suffix="h" groupSeparator="." />
            </Col>
            <Col xs={8} md={4}>
              <Statistic title="Planes activos" value={activosCount} />
            </Col>
            <Col xs={8} md={3}>
              <Statistic title="Vencidos" value={vencidos} styles={{ content: { color: vencidos ? '#cf1322' : undefined } }} />
            </Col>
            <Col xs={24} md={3} style={{ textAlign: 'right' }}>
              {!deBaja && (
                <Button type="primary" icon={<PlusOutlined />} onClick={() => setFormulario({ abierto: true, plan: null })}>
                  Nuevo plan
                </Button>
              )}
            </Col>
          </Row>
          {deBaja && (
            <Alert
              style={{ marginTop: 16 }}
              type="warning"
              showIcon
              title="El activo está dado de baja"
              description="Sus planes activos quedan en suspenso: no generan órdenes y no se pueden modificar ni activar. Se reanudarán solos si el administrador lo reactiva."
            />
          )}
        </Card>
      )}

      {activo && (
        <Flex justify="flex-end">
          <Space>
            <Switch checked={verInactivos} onChange={setVerInactivos} aria-label="Mostrar inactivos" />
            <Text>Mostrar inactivos</Text>
          </Space>
        </Flex>
      )}

      {activo && visibles.length === 0 && (
        <Card>
          <Empty description={planes.length ? 'No hay planes activos.' : 'Este activo no tiene planes preventivos.'} />
        </Card>
      )}

      <Row gutter={[16, 16]}>
        {activo &&
          visibles.map((plan) => (
            <Col key={plan.id} xs={24} md={12} xl={8}>
              <TarjetaPlan
                plan={plan}
                activoDeBaja={deBaja}
                alEditar={(p) => setFormulario({ abierto: true, plan: p })}
                alDesactivar={(p) => cambiarEstado(api.desactivarPlan, p, 'Plan desactivado.')}
                alActivar={(p) => cambiarEstado(api.activarPlan, p, 'Plan activado.')}
                alVerChecklist={verChecklist}
              />
            </Col>
          ))}
      </Row>

      <FormularioPlan
        abierto={formulario.abierto}
        activo={activo}
        plan={formulario.plan}
        alCerrar={() => setFormulario({ abierto: false, plan: null })}
        alGuardar={() => {
          setFormulario({ abierto: false, plan: null })
          cargar()
        }}
      />

      <Drawer
        title={checklistDe ? `Checklist · ${checklistDe.descripcion}` : 'Checklist'}
        open={Boolean(checklistDe)}
        onClose={() => setChecklistDe(null)}
        size={420}
      >
        {checklistDe && (
          <>
            <Descriptions size="small" column={1} style={{ marginBottom: 16 }}>
              <Descriptions.Item label="Tipo de activo">{checklistDe.activo?.tipo?.nombre}</Descriptions.Item>
            </Descriptions>
            {checklistDe.checklist?.length ? (
              <Flex vertical gap={8}>
                {checklistDe.checklist.map((p) => (
                  <Card key={p.id} size="small">
                    <Space>
                      <Tag>{p.posicion}</Tag>
                      <span>{p.texto}</span>
                      {p.critico && <Tag color="red">Crítico</Tag>}
                    </Space>
                  </Card>
                ))}
              </Flex>
            ) : (
              <Empty description="El tipo de este activo no tiene checklist: las órdenes no tendrán comprobaciones." />
            )}
          </>
        )}
      </Drawer>
    </Flex>
  )
}

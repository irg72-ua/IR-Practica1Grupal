import { useCallback, useEffect, useMemo, useState } from 'react'
import dayjs from 'dayjs'
import {
  Alert,
  Button,
  Card,
  Col,
  DatePicker,
  Empty,
  Flex,
  Modal,
  Popconfirm,
  Row,
  Segmented,
  Select,
  Space,
  Statistic,
  Switch,
  Table,
  Tag,
  Tooltip,
  Typography,
} from 'antd'
import {
  AppstoreOutlined,
  CalendarOutlined,
  CheckCircleOutlined,
  ClockCircleOutlined,
  EditOutlined,
  EnvironmentOutlined,
  FileSearchOutlined,
  LeftOutlined,
  RightOutlined,
  StopOutlined,
  ThunderboltOutlined,
  ToolOutlined,
  UnorderedListOutlined,
  WarningOutlined,
} from '@ant-design/icons'
import * as api from '../../api/ordenes.js'
import { mostrarError } from '../activos/utilidades.js'
import CargaTecnicos from './CargaTecnicos.jsx'
import VistaSemana from './VistaSemana.jsx'
import ReajusteOrden from './ReajusteOrden.jsx'
import CancelarOrden from './CancelarOrden.jsx'
import DetalleOrden from './DetalleOrden.jsx'
import { ESTADOS, ISO, PRIORIDADES, TIPOS, formatoFecha, formatoHoras, lunesDe, textoSemana } from './utilidades.js'

const { Text, Title } = Typography

const FILTRO_ESTADO = [
  { value: '', label: 'Abiertas (pendientes y en curso)' },
  { value: 'PENDIENTE', label: 'Pendientes' },
  { value: 'EN_CURSO', label: 'En curso' },
  { value: 'COMPLETADA', label: 'Completadas' },
  { value: 'CANCELADA', label: 'Canceladas' },
]

// Por qué no se puede reajustar una orden (o null si se puede).
function motivoSinReajuste(orden) {
  if (orden.estado === 'EN_CURSO') return 'La orden está en curso y no se puede reajustar.'
  if (orden.estado !== 'PENDIENTE') return 'La orden ya está cerrada.'
  if (orden.activoDeBaja) return 'El activo está dado de baja: la orden solo se puede cancelar.'
  return null
}

// Resumen de una generación (HU-03-CA1, CA3, CA16).
function ResultadoGeneracion({ resultado, alCerrar }) {
  return (
    <Modal
      open={!!resultado}
      title={
        <Space>
          <ThunderboltOutlined />
          <span>Resultado de la generación</span>
        </Space>
      }
      onCancel={alCerrar}
      footer={
        <Button type="primary" onClick={alCerrar}>
          Entendido
        </Button>
      }
    >
      {resultado && (
        <Flex vertical gap={16}>
          <Row gutter={16}>
            <Col span={8}>
              <Statistic title="Creadas" value={resultado.ordenesCreadas.length} prefix={<CheckCircleOutlined />} />
            </Col>
            <Col span={8}>
              <Statistic title="Planes revisados" value={resultado.planesRevisados} />
            </Col>
            <Col span={8}>
              <Statistic title="Ya con orden abierta" value={resultado.planesConOrdenAbierta} />
            </Col>
          </Row>
          {resultado.ordenesCreadas.length > 0 && (
            <Flex vertical gap={4}>
              {resultado.ordenesCreadas.map((o) => (
                <Text key={o.id}>
                  <Tag color={PRIORIDADES[o.prioridad]?.color}>{PRIORIDADES[o.prioridad]?.texto}</Tag>
                  OT-{o.id} · {o.activo.codigo} · {formatoFecha(o.fechaProgramada)} ·{' '}
                  {o.tecnico?.nombreCompleto ?? 'Sin asignar'}
                </Text>
              ))}
            </Flex>
          )}
          {resultado.avisos.length > 0 && (
            <Alert
              type="warning"
              showIcon
              title="Avisos"
              description={
                <ul style={{ margin: 0, paddingInlineStart: 18 }}>
                  {resultado.avisos.map((a) => (
                    <li key={a}>{a}</li>
                  ))}
                </ul>
              }
            />
          )}
        </Flex>
      )}
    </Modal>
  )
}

// «Órdenes y carga» del planificador (HU-03, Escenarios 1–3). Solo PLANIFICADOR (menú y backend).
export default function OrdenesPagina({ hoy = dayjs() }) {
  const [lunes, setLunes] = useState(() => lunesDe(hoy))
  const [vista, setVista] = useState('lista')
  const [estado, setEstado] = useState('')
  const [tecnicoId, setTecnicoId] = useState()
  const [sinTecnico, setSinTecnico] = useState(false)
  const [cargas, setCargas] = useState([])
  const [ordenes, setOrdenes] = useState([])
  const [sinAsignar, setSinAsignar] = useState(0)
  const [cargando, setCargando] = useState(false)
  const [generando, setGenerando] = useState(false)
  const [resultado, setResultado] = useState(null)
  const [aReajustar, setAReajustar] = useState(null)
  const [aCancelar, setACancelar] = useState(null)
  const [detalleId, setDetalleId] = useState(null)

  const semana = lunes.format(ISO)

  const cargar = useCallback(async () => {
    setCargando(true)
    try {
      const [carga, lista, sinTec] = await Promise.all([
        api.carga(semana),
        api.listar({ semana, estado, tecnicoId, sinTecnico }),
        api.listar({ semana, sinTecnico: true, tamano: 1 }),
      ])
      setCargas(carga)
      setOrdenes(lista.contenido)
      setSinAsignar(sinTec.totalElementos)
    } catch (e) {
      mostrarError(e)
    } finally {
      setCargando(false)
    }
  }, [semana, estado, tecnicoId, sinTecnico])

  useEffect(() => {
    cargar()
  }, [cargar])

  const generar = async () => {
    setGenerando(true)
    try {
      setResultado(await api.generar())
      cargar()
    } catch (e) {
      mostrarError(e)
    } finally {
      setGenerando(false)
    }
  }

  const horasSemana = useMemo(() => cargas.reduce((total, c) => total + Number(c.horasProgramadas), 0), [cargas])
  const sobrecargados = cargas.filter((c) => c.porcentaje > 100).length

  const columnas = [
    {
      title: 'OT',
      dataIndex: 'id',
      width: 80,
      render: (id) => (
        <Button type="link" style={{ padding: 0, fontWeight: 600 }} onClick={() => setDetalleId(id)}>
          OT-{id}
        </Button>
      ),
    },
    {
      title: 'Tipo',
      dataIndex: 'tipo',
      width: 120,
      render: (tipo) => (
        <Space size={4}>
          {tipo === 'PREVENTIVA' ? <CalendarOutlined /> : <ThunderboltOutlined style={{ color: '#fa541c' }} />}
          {TIPOS[tipo]}
        </Space>
      ),
    },
    {
      title: 'Activo',
      key: 'activo',
      render: (_, o) => (
        <Flex vertical>
          <Text>
            {o.activo.codigo} · {o.activo.nombre}
          </Text>
          <Text type="secondary" style={{ fontSize: 12 }}>
            <EnvironmentOutlined /> {o.activo.planta.nombre} › {o.activo.linea.nombre} · {o.activo.ubicacion}
          </Text>
        </Flex>
      ),
    },
    {
      title: 'Prioridad',
      dataIndex: 'prioridad',
      width: 100,
      render: (p) => <Tag color={PRIORIDADES[p]?.color}>{PRIORIDADES[p]?.texto ?? p}</Tag>,
    },
    {
      title: 'Fecha',
      dataIndex: 'fechaProgramada',
      width: 130,
      render: (f, o) => (
        <Flex vertical align="start">
          <span>{formatoFecha(f)}</span>
          {o.retrasada && (
            <Tag color="red" icon={<ClockCircleOutlined />}>
              Retrasada
            </Tag>
          )}
        </Flex>
      ),
    },
    {
      title: 'Técnico',
      key: 'tecnico',
      width: 150,
      render: (_, o) => (o.tecnico ? o.tecnico.nombreCompleto : <Tag color="warning">Sin asignar</Tag>),
    },
    {
      title: 'Duración',
      dataIndex: 'duracionEstimadaHoras',
      width: 90,
      render: (h) => (
        <Space size={4}>
          <ToolOutlined />
          {formatoHoras(h)}
        </Space>
      ),
    },
    {
      title: 'Estado',
      key: 'estado',
      width: 150,
      render: (_, o) => (
        <Flex vertical gap={4} align="start">
          <Tag color={ESTADOS[o.estado]?.color}>{ESTADOS[o.estado]?.texto ?? o.estado}</Tag>
          {o.activoDeBaja && <Tag icon={<WarningOutlined />}>Activo de baja</Tag>}
        </Flex>
      ),
    },
    {
      title: 'Acciones',
      key: 'acciones',
      width: 130,
      fixed: 'right',
      render: (_, o) => {
        if (o.estado !== 'PENDIENTE' && o.estado !== 'EN_CURSO') return null
        const motivo = motivoSinReajuste(o)
        return (
          <Space size={0}>
            <Tooltip title={motivo ?? 'Reajustar fecha, técnico o duración'}>
              <Button
                type="text"
                icon={<EditOutlined />}
                aria-label={`Reajustar OT-${o.id}`}
                disabled={!!motivo}
                onClick={() => setAReajustar(o)}
              />
            </Tooltip>
            {o.estado === 'PENDIENTE' && (
              <Tooltip title="Cancelar con motivo">
                <Button
                  type="text"
                  danger
                  icon={<StopOutlined />}
                  aria-label={`Cancelar OT-${o.id}`}
                  onClick={() => setACancelar(o)}
                />
              </Tooltip>
            )}
          </Space>
        )
      },
    },
  ]

  return (
    <Flex vertical gap={16}>
      <Flex justify="space-between" align="center" wrap gap={12}>
        <div>
          <Title level={3} style={{ margin: 0 }}>
            Órdenes y carga
          </Title>
          <Text type="secondary">Revise las órdenes de la semana y reparta la carga entre los técnicos.</Text>
        </div>
        <Popconfirm
          title="¿Generar las órdenes preventivas ahora?"
          description="Se crean las de los planes que vencen en 7 días o les quedan 50 h o menos."
          okText="Generar"
          cancelText="Cancelar"
          onConfirm={generar}
        >
          <Button type="primary" icon={<ThunderboltOutlined />} loading={generando}>
            Generar órdenes
          </Button>
        </Popconfirm>
      </Flex>

      <Card size="small">
        <Flex justify="space-between" align="center" wrap gap={12}>
          <Space wrap>
            <Button icon={<LeftOutlined />} aria-label="Semana anterior" onClick={() => setLunes(lunes.subtract(7, 'day'))} />
            <DatePicker
              picker="week"
              value={lunes}
              allowClear={false}
              format={() => textoSemana(lunes)}
              onChange={(d) => d && setLunes(lunesDe(d))}
              style={{ minWidth: 250 }}
            />
            <Button icon={<RightOutlined />} aria-label="Semana siguiente" onClick={() => setLunes(lunes.add(7, 'day'))} />
            <Button onClick={() => setLunes(lunesDe(hoy))}>Esta semana</Button>
          </Space>
          <Space size="large" wrap>
            <Statistic title="Horas programadas" value={horasSemana} precision={1} suffix="h" />
            <Statistic
              title="Técnicos sobrecargados"
              value={sobrecargados}
              styles={{ content: { color: sobrecargados > 0 ? '#f5222d' : undefined } }}
              prefix={sobrecargados > 0 ? <WarningOutlined /> : null}
            />
          </Space>
        </Flex>
      </Card>

      <CargaTecnicos
        cargas={cargas}
        sinAsignar={sinAsignar}
        filtroSinTecnico={sinTecnico}
        alFiltrarSinTecnico={setSinTecnico}
      />

      <Card
        title={
          <Space>
            <FileSearchOutlined />
            <span>Órdenes de la semana</span>
          </Space>
        }
        extra={
          <Segmented
            value={vista}
            onChange={setVista}
            options={[
              { value: 'lista', label: 'Lista', icon: <UnorderedListOutlined /> },
              { value: 'semana', label: 'Semana', icon: <AppstoreOutlined /> },
            ]}
          />
        }
      >
        <Flex wrap gap={12} style={{ marginBottom: 16 }}>
          <Select
            value={estado}
            onChange={setEstado}
            options={FILTRO_ESTADO}
            style={{ minWidth: 240 }}
            aria-label="Filtrar por estado"
          />
          <Select
            allowClear
            placeholder="Todos los técnicos"
            value={tecnicoId}
            onChange={setTecnicoId}
            options={cargas.map((c) => ({ value: c.tecnico.id, label: c.tecnico.nombreCompleto }))}
            style={{ minWidth: 200 }}
            aria-label="Filtrar por técnico"
          />
          <Space>
            <Switch checked={sinTecnico} onChange={setSinTecnico} aria-label="Solo sin asignar" />
            <Text>Solo sin asignar</Text>
          </Space>
        </Flex>
        {vista === 'lista' ? (
          <Table
            rowKey="id"
            size="middle"
            loading={cargando}
            columns={columnas}
            dataSource={ordenes}
            pagination={false}
            scroll={{ x: 1100 }}
            locale={{ emptyText: <Empty description="No hay órdenes en esta semana con estos filtros" /> }}
            onRow={(o) => ({ 'data-testid': `orden-${o.id}` })}
          />
        ) : (
          <VistaSemana
            lunes={lunes}
            ordenes={ordenes}
            hoy={hoy}
            alAbrir={(o) => setDetalleId(o.id)}
          />
        )}
      </Card>

      <ResultadoGeneracion resultado={resultado} alCerrar={() => setResultado(null)} />
      <DetalleOrden
        ordenId={detalleId}
        alCerrar={() => setDetalleId(null)}
        alReajustar={(o) => {
          setDetalleId(null)
          setAReajustar(o)
        }}
        alCancelar={(o) => {
          setDetalleId(null)
          setACancelar(o)
        }}
      />
      <ReajusteOrden
        orden={aReajustar}
        abierto={!!aReajustar}
        hoy={hoy}
        alCerrar={() => setAReajustar(null)}
        alGuardar={() => {
          setAReajustar(null)
          cargar()
        }}
      />
      <CancelarOrden
        orden={aCancelar}
        abierto={!!aCancelar}
        alCerrar={() => setACancelar(null)}
        alCancelada={() => {
          setACancelar(null)
          cargar()
        }}
      />
    </Flex>
  )
}

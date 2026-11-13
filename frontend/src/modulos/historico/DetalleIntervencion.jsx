import { useEffect, useState } from 'react'
import { Alert, Card, Descriptions, Drawer, Grid, Skeleton, Space, Table, Tag, Tooltip, Typography } from 'antd'
import { ExclamationCircleOutlined } from '@ant-design/icons'
import * as api from '../../api/historico.js'
import {
  ESTADOS_ORDEN,
  GRAVEDADES,
  RESULTADOS,
  TIPOS,
  formatearMinutos,
  formatoCantidad,
  formatoFechaHora,
  textoOrigen,
} from './utilidades.js'

const { Text, Title } = Typography

// Detalle de una intervención del histórico (HU-07-CA6, CA7, CA21): checklist con resultados,
// consumos, observaciones, horas y avería de origen. Una cancelada solo muestra cabecera y motivo.
export default function DetalleIntervencion({ ordenId, alCerrar }) {
  // Resultado de la última petición, con el id de la orden a la que corresponde.
  const [resultado, setResultado] = useState({ ordenId: null })
  const pantallas = Grid.useBreakpoint()
  // Mientras llega el detalle de otra intervención no se muestra la anterior.
  const actual = resultado.ordenId === ordenId ? resultado : {}
  const detalle = actual.detalle ?? null
  const error = actual.error ?? null

  useEffect(() => {
    if (!ordenId) return undefined
    let vigente = true
    api
      .detalle(ordenId)
      .then((d) => vigente && setResultado({ ordenId, detalle: d }))
      .catch((e) => vigente && setResultado({ ordenId, error: e }))
    return () => {
      vigente = false
    }
  }, [ordenId])

  const cancelada = detalle?.estado === 'CANCELADA'

  return (
    <Drawer
      title={detalle ? `${TIPOS[detalle.tipo]?.texto ?? detalle.tipo} · ${formatoFechaHora(detalle.fechaIntervencion)}` : 'Intervención'}
      open={Boolean(ordenId)}
      onClose={alCerrar}
      size={pantallas.md ? 640 : '100%'}
    >
      {error && <Alert type="error" showIcon title={error.message} />}
      {!error && !detalle && <Skeleton active />}
      {detalle && (
        <Space orientation="vertical" size={16} style={{ width: '100%' }}>
          <Descriptions column={1} size="small" bordered>
            <Descriptions.Item label="Estado">
              <Tag color={ESTADOS_ORDEN[detalle.estado]?.color}>{ESTADOS_ORDEN[detalle.estado]?.texto}</Tag>
            </Descriptions.Item>
            <Descriptions.Item label="Descripción">{detalle.descripcion}</Descriptions.Item>
            <Descriptions.Item label="Origen">{textoOrigen(detalle)}</Descriptions.Item>
            <Descriptions.Item label="Técnico">{detalle.tecnicoNombre ?? 'Sin técnico'}</Descriptions.Item>
            {cancelada ? (
              <>
                <Descriptions.Item label="Cancelada el">{formatoFechaHora(detalle.fechaIntervencion)}</Descriptions.Item>
                <Descriptions.Item label="Motivo">{detalle.motivoCancelacion}</Descriptions.Item>
              </>
            ) : (
              <>
                <Descriptions.Item label="Inicio">{formatoFechaHora(detalle.inicio)}</Descriptions.Item>
                <Descriptions.Item label="Fin">{formatoFechaHora(detalle.fin)}</Descriptions.Item>
                <Descriptions.Item label="Tiempo empleado">{formatearMinutos(detalle.minutosEmpleados)}</Descriptions.Item>
                <Descriptions.Item label="Observaciones">{detalle.observaciones || '—'}</Descriptions.Item>
              </>
            )}
          </Descriptions>

          {detalle.averia && (
            <Card size="small" title="Avería de origen">
              <Space orientation="vertical" size={4}>
                <Tag color={GRAVEDADES[detalle.averia.gravedad]?.color}>
                  Gravedad {GRAVEDADES[detalle.averia.gravedad]?.texto}
                </Tag>
                <Text>{detalle.averia.descripcion}</Text>
                <Text type="secondary">Detectada: {formatoFechaHora(detalle.averia.fechaDeteccion)}</Text>
                <Text type="secondary">
                  Resuelta: {detalle.averia.fechaResolucion ? formatoFechaHora(detalle.averia.fechaResolucion) : 'sin resolver'}
                </Text>
              </Space>
            </Card>
          )}

          {!cancelada && (
            <>
              <Title level={5} style={{ margin: 0 }}>
                Checklist
              </Title>
              <Table
                size="small"
                rowKey="posicion"
                pagination={false}
                dataSource={detalle.puntos}
                locale={{ emptyText: 'Sin checklist' }}
                columns={[
                  { title: '#', dataIndex: 'posicion', width: 40 },
                  {
                    title: 'Punto',
                    key: 'texto',
                    render: (_, p) => (
                      <Space size={4}>
                        {p.critico && (
                          <Tooltip title="Punto crítico">
                            <ExclamationCircleOutlined style={{ color: '#cf1322' }} aria-label="Punto crítico" />
                          </Tooltip>
                        )}
                        {p.texto}
                      </Space>
                    ),
                  },
                  {
                    title: 'Resultado',
                    key: 'resultado',
                    render: (_, p) =>
                      p.resultado ? (
                        <Space orientation="vertical" size={0}>
                          <Tag color={RESULTADOS[p.resultado]?.color}>{RESULTADOS[p.resultado]?.texto}</Tag>
                          {p.observacion && <Text type="secondary">{p.observacion}</Text>}
                        </Space>
                      ) : (
                        <Text type="secondary">Sin marcar</Text>
                      ),
                  },
                ]}
              />
              <Title level={5} style={{ margin: 0 }}>
                Repuestos consumidos
              </Title>
              <Table
                size="small"
                rowKey="id"
                pagination={false}
                dataSource={detalle.consumos}
                locale={{ emptyText: 'Sin consumos' }}
                columns={[
                  { title: 'Código', key: 'codigo', render: (_, c) => c.repuesto.codigo },
                  { title: 'Repuesto', key: 'nombre', render: (_, c) => c.repuesto.nombre },
                  {
                    title: 'Cantidad',
                    key: 'cantidad',
                    align: 'right',
                    render: (_, c) => `${formatoCantidad(c.cantidad)} ${c.repuesto.unidadMedida}`,
                  },
                ]}
              />
            </>
          )}
        </Space>
      )}
    </Drawer>
  )
}

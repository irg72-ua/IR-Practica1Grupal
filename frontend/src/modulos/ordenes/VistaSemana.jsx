import dayjs from 'dayjs'
import { Card, Col, Empty, Flex, Row, Tag, Typography } from 'antd'
import { PRIORIDADES, diasDeSemana, formatoHoras, nombreDia } from './utilidades.js'

const { Text } = Typography

const COLOR_BORDE = { red: '#f5222d', orange: '#fa8c16', blue: '#1677ff', green: '#52c41a' }

// Tarjeta compacta de una orden dentro de su día.
function OrdenCompacta({ orden, alAbrir }) {
  const prioridad = PRIORIDADES[orden.prioridad]
  return (
    <Card
      size="small"
      hoverable
      data-testid={`semana-orden-${orden.id}`}
      onClick={() => alAbrir?.(orden)}
      style={{ borderLeft: `4px solid ${COLOR_BORDE[prioridad?.color] ?? '#d9d9d9'}`, opacity: orden.activoDeBaja ? 0.65 : 1 }}
      styles={{ body: { padding: 8 } }}
    >
      <Flex vertical gap={2}>
        <Text strong style={{ fontSize: 12 }}>
          OT-{orden.id} · {orden.activo.codigo}
        </Text>
        <Text type="secondary" style={{ fontSize: 12 }} ellipsis>
          {orden.tecnico?.nombreCompleto ?? 'Sin asignar'} · {formatoHoras(orden.duracionEstimadaHoras)}
        </Text>
        {orden.activoDeBaja && <Tag style={{ width: 'fit-content' }}>Activo de baja</Tag>}
      </Flex>
    </Card>
  )
}

// Órdenes de la semana en 7 columnas lunes–domingo; en móvil se apilan por días (plan, decisión 14).
export default function VistaSemana({ lunes, ordenes, hoy = dayjs(), alAbrir }) {
  return (
    <Row gutter={[8, 8]} wrap>
      {diasDeSemana(lunes).map((dia, indice) => {
        const delDia = ordenes.filter((o) => o.fechaProgramada === dia.format('YYYY-MM-DD'))
        const esHoy = dia.isSame(hoy, 'day')
        return (
          <Col key={indice} xs={24} md={{ flex: '1 1 0' }} style={{ minWidth: 0 }}>
            <Card
              size="small"
              data-testid={`dia-${dia.format('YYYY-MM-DD')}`}
              title={
                <Flex justify="space-between">
                  <span>{nombreDia(indice)}</span>
                  <Text type={esHoy ? undefined : 'secondary'} strong={esHoy}>
                    {dia.format('DD/MM')}
                  </Text>
                </Flex>
              }
              style={{ height: '100%', background: esHoy ? '#e6f4ff' : undefined }}
              styles={{ body: { padding: 8 } }}
            >
              <Flex vertical gap={6}>
                {delDia.length === 0 ? (
                  <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Sin órdenes" style={{ margin: 0 }} />
                ) : (
                  delDia.map((orden) => <OrdenCompacta key={orden.id} orden={orden} alAbrir={alAbrir} />)
                )}
              </Flex>
            </Card>
          </Col>
        )
      })}
    </Row>
  )
}

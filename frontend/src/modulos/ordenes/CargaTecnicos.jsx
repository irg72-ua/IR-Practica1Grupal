import { Avatar, Badge, Card, Col, Empty, Flex, Progress, Row, Tooltip, Typography } from 'antd'
import { UserOutlined, UserSwitchOutlined, WarningOutlined } from '@ant-design/icons'
import { COLOR_OCUPACION, formatoHoras, iniciales, nivelOcupacion } from './utilidades.js'

const { Text } = Typography

// Tarjeta de la ocupación de un técnico en la semana (HU-03-CA6, CA9).
function TarjetaCarga({ carga }) {
  const nivel = nivelOcupacion(carga.porcentaje)
  const color = COLOR_OCUPACION[nivel]
  const ordenes = `${carga.numOrdenes} ${carga.numOrdenes === 1 ? 'orden' : 'órdenes'}`
  return (
    <Card size="small" data-testid={`carga-${carga.tecnico.id}`} data-nivel={nivel} style={{ height: '100%' }}>
      <Flex gap={12} align="center">
        <Avatar style={{ backgroundColor: color, flexShrink: 0 }}>{iniciales(carga.tecnico.nombreCompleto)}</Avatar>
        <Flex vertical style={{ flex: 1, minWidth: 0 }}>
          <Flex justify="space-between" align="center" gap={8}>
            <Text strong ellipsis>
              {carga.tecnico.nombreCompleto}
            </Text>
            {nivel === 'sobrecarga' && (
              <Tooltip title="Sobrecargado: supera su capacidad semanal">
                <WarningOutlined aria-label="sobrecargado" style={{ color }} />
              </Tooltip>
            )}
          </Flex>
          <Progress
            percent={Math.min(carga.porcentaje, 100)}
            strokeColor={color}
            status={nivel === 'sobrecarga' ? 'exception' : 'normal'}
            format={() => `${carga.porcentaje} %`}
            size="small"
          />
          <Text type="secondary" style={{ fontSize: 12 }}>
            {formatoHoras(carga.horasProgramadas)} / {formatoHoras(carga.capacidad)} · {ordenes}
          </Text>
        </Flex>
      </Flex>
    </Card>
  )
}

// Carga de cada técnico activo en la semana, más la tarjeta «Sin asignar» (plan, decisión 14).
export default function CargaTecnicos({ cargas, sinAsignar = 0, filtroSinTecnico = false, alFiltrarSinTecnico }) {
  return (
    <Row gutter={[12, 12]}>
      {cargas.length === 0 && (
        <Col span={24}>
          <Empty image={<UserOutlined style={{ fontSize: 40 }} />} description="No hay técnicos activos" />
        </Col>
      )}
      {cargas.map((carga) => (
        <Col key={carga.tecnico.id} xs={24} sm={12} lg={6}>
          <TarjetaCarga carga={carga} />
        </Col>
      ))}
      <Col xs={24} sm={12} lg={6}>
        <Card
          size="small"
          hoverable
          data-testid="carga-sin-asignar"
          onClick={() => alFiltrarSinTecnico?.(!filtroSinTecnico)}
          style={{ height: '100%', borderStyle: 'dashed', borderColor: filtroSinTecnico ? '#c2410c' : undefined }}
        >
          <Flex gap={12} align="center">
            <Badge count={sinAsignar} showZero color={sinAsignar > 0 ? '#fa8c16' : '#bfbfbf'}>
              <Avatar icon={<UserSwitchOutlined />} />
            </Badge>
            <Flex vertical>
              <Text strong>Sin asignar</Text>
              <Text type="secondary" style={{ fontSize: 12 }}>
                {filtroSinTecnico ? 'Mostrando solo las órdenes sin técnico' : 'Pulse para ver las órdenes sin técnico'}
              </Text>
            </Flex>
          </Flex>
        </Card>
      </Col>
    </Row>
  )
}

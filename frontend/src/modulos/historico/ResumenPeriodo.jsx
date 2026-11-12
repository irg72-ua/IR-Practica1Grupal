import { Card, Col, Empty, Flex, Row, Space, Statistic, Tag, Typography } from 'antd'
import { AlertOutlined, InboxOutlined, ToolOutlined, WarningOutlined } from '@ant-design/icons'
import { GRAVEDADES, formatoCantidad } from './utilidades.js'

const { Text } = Typography

// Resumen del periodo filtrado (HU-07-CA11, CA14): preventivas y correctivas completadas, averías
// de origen por gravedad y los 3 repuestos más consumidos. Los cálculos los hace el backend.
export default function ResumenPeriodo({ resumen }) {
  if (!resumen) return null
  return (
    <Row gutter={[16, 16]}>
      <Col xs={12} md={6}>
        <Card size="small">
          <Statistic title="Preventivas completadas" value={resumen.numPreventivas} prefix={<ToolOutlined />} />
        </Card>
      </Col>
      <Col xs={12} md={6}>
        <Card size="small">
          <Statistic title="Correctivas completadas" value={resumen.numCorrectivas} prefix={<WarningOutlined />} />
        </Card>
      </Col>
      <Col xs={24} md={12}>
        <Card size="small" title={<Space><AlertOutlined />Averías por gravedad</Space>}>
          <Flex gap={8} wrap>
            {Object.entries(GRAVEDADES).map(([clave, { texto, color }]) => (
              <Tag key={clave} color={color} aria-label={`Averías ${texto}`}>
                {texto}: {resumen.averiasPorGravedad?.[clave] ?? 0}
              </Tag>
            ))}
          </Flex>
        </Card>
      </Col>
      <Col xs={24}>
        <Card size="small" title={<Space><InboxOutlined />Repuestos más consumidos</Space>}>
          {resumen.repuestosMasConsumidos?.length ? (
            <Flex vertical gap={8}>
              {resumen.repuestosMasConsumidos.map((fila, indice) => (
                <Flex key={fila.repuesto.id} justify="space-between" gap={8} wrap>
                  <Text>
                    <Text strong>{indice + 1}.</Text> {fila.repuesto.codigo} · {fila.repuesto.nombre}
                  </Text>
                  <Text strong>
                    {formatoCantidad(fila.cantidadTotal)} {fila.repuesto.unidadMedida}
                  </Text>
                </Flex>
              ))}
            </Flex>
          ) : (
            <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Sin consumos en el periodo" />
          )}
        </Card>
      </Col>
    </Row>
  )
}

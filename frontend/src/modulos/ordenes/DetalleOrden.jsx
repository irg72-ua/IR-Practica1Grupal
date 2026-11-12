import { useEffect, useState } from 'react'
import { Alert, Button, Descriptions, Drawer, Empty, Flex, Skeleton, Space, Tag, Typography } from 'antd'
import {
  CheckSquareOutlined,
  EditOutlined,
  EnvironmentOutlined,
  StopOutlined,
  ThunderboltOutlined,
  ToolOutlined,
} from '@ant-design/icons'
import * as api from '../../api/ordenes.js'
import { mostrarError } from '../activos/utilidades.js'
import { ESTADOS, PRIORIDADES, TIPOS, formatoFecha, formatoHoras } from './utilidades.js'

const { Text, Title } = Typography

const GRAVEDADES = { BAJA: 'Baja', MEDIA: 'Media', ALTA: 'Alta', CRITICA: 'Crítica' }

// Detalle de una orden: datos, checklist copiado, repuestos del activo y avería (plan §10; T053).
export default function DetalleOrden({ ordenId, alCerrar, alReajustar, alCancelar }) {
  const [detalle, setDetalle] = useState(null)

  useEffect(() => {
    if (!ordenId) return
    let vigente = true
    api
      .detalle(ordenId)
      .then((d) => vigente && setDetalle(d))
      .catch((e) => mostrarError(e))
    return () => {
      vigente = false
      setDetalle(null)
    }
  }, [ordenId])

  const pendiente = detalle?.estado === 'PENDIENTE'
  const puedeReajustar = pendiente && !detalle?.activoDeBaja
  const prioridad = detalle ? PRIORIDADES[detalle.prioridad] : null
  const estado = detalle ? ESTADOS[detalle.estado] : null

  return (
    <Drawer
      open={!!ordenId}
      onClose={alCerrar}
      size="large"
      title={`OT-${ordenId ?? ''}`}
      extra={
        detalle && (
          <Space>
            {puedeReajustar && (
              <Button icon={<EditOutlined />} onClick={() => alReajustar?.(detalle)}>
                Reajustar
              </Button>
            )}
            {pendiente && (
              <Button danger icon={<StopOutlined />} onClick={() => alCancelar?.(detalle)}>
                Cancelar
              </Button>
            )}
          </Space>
        )
      }
    >
      {!detalle ? (
        <Skeleton active />
      ) : (
        <Flex vertical gap={20}>
          <Flex vertical gap={4}>
            <Title level={4} style={{ margin: 0 }}>
              {detalle.descripcion}
            </Title>
            <Space wrap>
              <Tag icon={detalle.tipo === 'CORRECTIVA' ? <ThunderboltOutlined /> : null}>{TIPOS[detalle.tipo]}</Tag>
              <Tag color={prioridad?.color}>Prioridad {prioridad?.texto.toLowerCase()}</Tag>
              <Tag color={estado?.color}>{estado?.texto}</Tag>
              {detalle.retrasada && <Tag color="red">Retrasada</Tag>}
              {detalle.activoDeBaja && <Tag>Activo de baja</Tag>}
            </Space>
          </Flex>
          {detalle.activoDeBaja && pendiente && (
            <Alert type="warning" showIcon title="El activo está dado de baja: la orden solo se puede cancelar." />
          )}
          <Descriptions column={{ xs: 1, sm: 2 }} size="small" bordered>
            <Descriptions.Item label="Activo">
              {detalle.activo.codigo} · {detalle.activo.nombre}
            </Descriptions.Item>
            <Descriptions.Item label="Ubicación">
              <EnvironmentOutlined /> {detalle.activo.planta.nombre} › {detalle.activo.linea.nombre} ·{' '}
              {detalle.activo.ubicacion}
            </Descriptions.Item>
            <Descriptions.Item label="Fecha programada">{formatoFecha(detalle.fechaProgramada)}</Descriptions.Item>
            <Descriptions.Item label="Duración estimada">{formatoHoras(detalle.duracionEstimadaHoras)}</Descriptions.Item>
            <Descriptions.Item label="Técnico">
              {detalle.tecnico?.nombreCompleto ?? <Tag color="warning">Sin asignar</Tag>}
            </Descriptions.Item>
            {detalle.motivoCancelacion && (
              <Descriptions.Item label="Motivo de cancelación">{detalle.motivoCancelacion}</Descriptions.Item>
            )}
          </Descriptions>

          {detalle.averia && (
            <Alert
              type={detalle.averia.gravedad === 'CRITICA' ? 'error' : 'info'}
              showIcon
              title={`Avería de gravedad ${GRAVEDADES[detalle.averia.gravedad]?.toLowerCase()}`}
              description={`${detalle.averia.descripcion} · detectada el ${formatoFecha(detalle.averia.fechaDeteccion)}`}
            />
          )}

          <div>
            <Title level={5}>
              <CheckSquareOutlined /> Checklist
            </Title>
            {detalle.checklist.length === 0 ? (
              <Empty
                image={Empty.PRESENTED_IMAGE_SIMPLE}
                description={detalle.tipo === 'CORRECTIVA' ? 'Las correctivas no llevan checklist' : 'Sin puntos'}
              />
            ) : (
              <Flex vertical style={{ border: '1px solid #f0f0f0', borderRadius: 8 }}>
                {detalle.checklist.map((p, i) => (
                  <Flex
                    key={p.posicion}
                    data-testid={`punto-${p.posicion}`}
                    gap={8}
                    align="center"
                    style={{ padding: '8px 12px', borderTop: i === 0 ? undefined : '1px solid #f0f0f0' }}
                  >
                    <Text type="secondary">{p.posicion}.</Text>
                    <span style={{ flex: 1 }}>{p.texto}</span>
                    {p.critico && <Tag color="red">Crítico</Tag>}
                  </Flex>
                ))}
              </Flex>
            )}
          </div>

          <div>
            <Title level={5}>
              <ToolOutlined /> Repuestos del activo
            </Title>
            {detalle.repuestosActivo.length === 0 ? (
              <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="El activo no tiene repuestos vinculados" />
            ) : (
              <Space wrap>
                {detalle.repuestosActivo.map((r) => (
                  <Tag key={r.id}>
                    {r.codigo} · {r.nombre} ({r.unidadMedida})
                  </Tag>
                ))}
              </Space>
            )}
          </div>
        </Flex>
      )}
    </Drawer>
  )
}

import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { Alert, Button, Descriptions, Space, Spin, Tag, Typography } from 'antd'
import { getMisOrden } from '../../api/mis-ordenes.js'

// Detalle de una orden asignada al técnico (HU-04, FR-006/FR-008): checklist, repuestos del
// activo y avería si es correctiva; el botón «Iniciar» solo navega a la HU-05, no modifica nada.

const COLORES_PRIORIDAD = { CRITICA: 'red', ALTA: 'orange', MEDIA: 'blue', BAJA: 'green' }
const COLORES_ESTADO = { PENDIENTE: 'processing', EN_CURSO: 'warning' }

export default function MisOrdenDetalle() {
  const { id } = useParams()
  const navegar = useNavigate()
  const [orden, setOrden] = useState(null)
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState(null)

  useEffect(() => {
    let vivo = true
    getMisOrden(id)
      .then((datos) => vivo && setOrden(datos))
      .catch((e) => vivo && setError(e))
      .finally(() => vivo && setCargando(false))
    return () => {
      vivo = false
    }
  }, [id])

  if (cargando) {
    return <Spin style={{ display: 'block', margin: '96px auto' }} />
  }

  if (error) {
    // 404 del backend = orden cerrada (la propiedad de otro técnico es 403 y sale como error).
    return (
      <Space orientation="vertical" size="middle" style={{ display: 'block' }}>
        <Alert
          type={error.estado === 404 ? 'warning' : 'error'}
          showIcon
          title={error.estado === 404 ? 'La orden ya está cerrada.' : error.message}
        />
        <Link to="/mis-ordenes">← Volver a mis órdenes</Link>
      </Space>
    )
  }

  return (
    <Space orientation="vertical" size="large" style={{ display: 'block', width: '100%' }}>
      <Typography.Title level={4}>{`Orden #${orden.id}`}</Typography.Title>
      <Descriptions bordered size="small" column={1}>
        <Descriptions.Item label="Descripción">{orden.descripcion}</Descriptions.Item>
        <Descriptions.Item label="Tipo">{orden.tipo}</Descriptions.Item>
        <Descriptions.Item label="Prioridad">
          <Tag color={COLORES_PRIORIDAD[orden.prioridad]}>{orden.prioridad}</Tag>
        </Descriptions.Item>
        <Descriptions.Item label="Estado">
          <Tag color={COLORES_ESTADO[orden.estado]}>{orden.estado.replace('_', ' ')}</Tag>
        </Descriptions.Item>
        <Descriptions.Item label="Fecha programada">
          <Space>
            <span>{orden.fechaProgramada}</span>
            {orden.retrasada && <Tag color="red">Retrasada</Tag>}
          </Space>
        </Descriptions.Item>
        <Descriptions.Item label="Duración estimada">{`${orden.duracionEstimadaHoras} h`}</Descriptions.Item>
        <Descriptions.Item label="Ubicación">
          <Space wrap>
            <span>{`${orden.activo.planta.nombre} › ${orden.activo.linea.nombre} · ${orden.activo.codigo} ${orden.activo.nombre} · ${orden.activo.ubicacion}`}</span>
            {orden.activoDeBaja && <Tag color="default">Activo de baja</Tag>}
          </Space>
        </Descriptions.Item>
      </Descriptions>

      <Typography.Title level={5}>Checklist</Typography.Title>
      {orden.checklist.length === 0 ? (
        <Typography.Paragraph>Esta orden correctiva no tiene checklist</Typography.Paragraph>
      ) : (
        <>
          <Typography.Paragraph strong>Puntos de verificación</Typography.Paragraph>
          <ul style={{ paddingLeft: 20 }}>
            {orden.checklist.map((punto) => (
              <li key={punto.posicion}>
                <Space>
                  <span>{`${punto.posicion}. ${punto.texto}`}</span>
                  {punto.critico && <Tag color="red">Crítico</Tag>}
                </Space>
              </li>
            ))}
          </ul>
        </>
      )}

      {orden.averia && (
        <>
          <Typography.Title level={5}>Avería asociada</Typography.Title>
          <Descriptions bordered size="small" column={1}>
            <Descriptions.Item label="Descripción">{orden.averia.descripcion}</Descriptions.Item>
            <Descriptions.Item label="Gravedad">{orden.averia.gravedad}</Descriptions.Item>
            <Descriptions.Item label="Fecha de detección">{orden.averia.fechaDeteccion}</Descriptions.Item>
            <Descriptions.Item label="Estado de la avería">{orden.averia.estado}</Descriptions.Item>
          </Descriptions>
        </>
      )}

      <Typography.Title level={5}>Repuestos vinculados al activo</Typography.Title>
      {orden.repuestosActivo.length === 0 ? (
        <Typography.Paragraph>El activo no tiene repuestos vinculados.</Typography.Paragraph>
      ) : (
        <ul style={{ paddingLeft: 20 }}>
          {orden.repuestosActivo.map((repuesto) => (
            <li key={repuesto.id}>{`${repuesto.codigo} — ${repuesto.nombre} (${repuesto.unidadMedida})`}</li>
          ))}
        </ul>
      )}

      <Space>
        <Button onClick={() => navegar('/mis-ordenes')}>Volver</Button>
        {orden.estado === 'PENDIENTE' && (
          <Button
            type="primary"
            disabled={orden.activoDeBaja}
            title={orden.activoDeBaja ? 'El activo está dado de baja: la orden no se puede iniciar' : undefined}
            onClick={() => navegar(`/ejecucion/ordenes/${orden.id}`)}
          >
            Iniciar
          </Button>
        )}
      </Space>
    </Space>
  )
}

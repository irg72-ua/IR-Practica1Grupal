import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Alert, Badge, Button, Empty, List, Space, Tag, Typography, message } from 'antd'
import { listarAvisos, marcarLeido } from '../../api/avisos.js'
import { fechaHora, gravedad } from '../averias/comun.js'

// Bandeja de avisos urgentes del planificador (HU-06-CA7, CA8). El número de avisos sin leer se
// muestra aquí, en la cabecera de la bandeja. Cada aviso indica su orden correctiva y enlaza con
// «Órdenes y carga» (spec-003), donde el planificador la asigna.
export default function AvisosPagina() {
  const [avisos, setAvisos] = useState([])
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState(null)

  const cargar = useCallback(
    () =>
      listarAvisos()
        .then((lista) => {
          setAvisos(lista)
          setError(null)
        })
        .catch((e) => setError(e))
        .finally(() => setCargando(false)),
    [],
  )

  useEffect(() => {
    cargar()
  }, [cargar])

  const leer = async (aviso) => {
    try {
      const actualizado = await marcarLeido(aviso.id)
      setAvisos((lista) => lista.map((a) => (a.id === actualizado.id ? actualizado : a)))
    } catch (e) {
      message.error(e.message)
    }
  }

  if (error) return <Alert type="error" showIcon title={error.message} />

  const sinLeer = avisos.filter((a) => !a.leido).length

  return (
    <Space orientation="vertical" size="middle" style={{ display: 'block' }}>
      <Space align="center">
        <Typography.Title level={4} style={{ margin: 0 }}>
          Avisos urgentes
        </Typography.Title>
        <Badge count={sinLeer} showZero color={sinLeer ? '#cf1322' : '#8c8c8c'} title="Avisos sin leer" />
        <Typography.Text type="secondary">{sinLeer === 1 ? '1 sin leer' : `${sinLeer} sin leer`}</Typography.Text>
      </Space>
      <List
        loading={cargando}
        dataSource={avisos}
        locale={{ emptyText: <Empty description="No hay avisos urgentes" /> }}
        renderItem={(aviso) => (
          <List.Item
            data-testid={`aviso-${aviso.id}`}
            style={{
              background: aviso.leido ? undefined : '#fff1f0',
              borderLeft: `4px solid ${aviso.leido ? '#d9d9d9' : '#cf1322'}`,
              paddingLeft: 12,
            }}
            actions={[
              !aviso.leido && (
                <Button key="leer" size="small" onClick={() => leer(aviso)}>
                  Marcar como leído
                </Button>
              ),
              aviso.ordenCorrectivaId && (
                <Link key="orden" to="/ordenes">
                  {`Orden correctiva #${aviso.ordenCorrectivaId} en «Órdenes y carga»`}
                </Link>
              ),
            ].filter(Boolean)}
          >
            <List.Item.Meta
              title={
                <Space wrap>
                  <Tag color={gravedad(aviso.averia.gravedad).color}>{gravedad(aviso.averia.gravedad).texto}</Tag>
                  <Typography.Text strong={!aviso.leido}>{`${aviso.activo.codigo} ${aviso.activo.nombre}`}</Typography.Text>
                  {aviso.leido ? (
                    <Tag>{`Leído por ${aviso.leidoPor?.nombreCompleto ?? '—'}`}</Tag>
                  ) : (
                    <Tag color="red">No leído</Tag>
                  )}
                </Space>
              }
              description={
                <Space orientation="vertical" size={0}>
                  <span>{aviso.averia.descripcion}</span>
                  <Typography.Text type="secondary">
                    {`${aviso.activo.planta.nombre} › ${aviso.activo.linea.nombre} · ${aviso.activo.ubicacion} · ${fechaHora(aviso.fechaHora)}`}
                  </Typography.Text>
                </Space>
              }
            />
          </List.Item>
        )}
      />
    </Space>
  )
}

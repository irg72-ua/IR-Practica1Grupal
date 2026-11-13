import { useEffect, useState } from 'react'
import { Alert, Empty, Space, Table, Tag, Typography } from 'antd'
import { misAverias } from '../../api/averias.js'
import { fechaHora, gravedad } from './comun.js'

// «Mis averías» (HU-06-CA10): las averías que ha reportado el usuario, con su orden correctiva.
export default function MisAveriasPagina() {
  const [averias, setAverias] = useState([])
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState(null)

  useEffect(() => {
    let vivo = true
    misAverias()
      .then((lista) => vivo && setAverias(lista))
      .catch((e) => vivo && setError(e))
      .finally(() => vivo && setCargando(false))
    return () => {
      vivo = false
    }
  }, [])

  if (error) return <Alert type="error" showIcon title={error.message} />

  return (
    <Space orientation="vertical" size="middle" style={{ display: 'block' }}>
      <Typography.Title level={4}>Mis averías</Typography.Title>
      <Table
        rowKey="id"
        loading={cargando}
        dataSource={averias}
        pagination={{ pageSize: 20, hideOnSinglePage: true }}
        scroll={{ x: true }}
        locale={{ emptyText: <Empty description="No ha reportado ninguna avería" /> }}
        columns={[
          { title: 'Detección', key: 'fecha', render: (_, a) => fechaHora(a.fechaDeteccion) },
          { title: 'Activo', key: 'activo', render: (_, a) => `${a.activo.codigo} — ${a.activo.nombre}` },
          { title: 'Descripción', dataIndex: 'descripcion', key: 'descripcion' },
          {
            title: 'Gravedad',
            key: 'gravedad',
            render: (_, a) => <Tag color={gravedad(a.gravedad).color}>{gravedad(a.gravedad).texto}</Tag>,
          },
          {
            title: 'Estado',
            key: 'estado',
            render: (_, a) =>
              a.estado === 'RESUELTA' ? (
                <Tag color="green">{`Resuelta ${fechaHora(a.fechaResolucion)}`}</Tag>
              ) : (
                <Tag color="orange">Abierta</Tag>
              ),
          },
          {
            title: 'Orden correctiva',
            key: 'orden',
            render: (_, a) =>
              a.ordenCorrectiva
                ? `#${a.ordenCorrectiva.id} · ${a.ordenCorrectiva.estado.replace('_', ' ').toLowerCase()}`
                : '—',
          },
        ]}
      />
    </Space>
  )
}

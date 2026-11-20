import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Alert, Result, Segmented, Space, Table, Tag, Typography } from 'antd'
import { getMisOrdenes } from '../../api/mis-ordenes.js'

// Lista «mis órdenes» del técnico (HU-04): columnas de FR-003, marca de retrasada (FR-004),
// filtros Todas/Hoy/Esta semana (FR-005), paginación de servidor y fila clicable al detalle.
// `activoDeBaja` (contrato 03, B3 de spec-003) se marca junto a la ubicación.

const COLORES_PRIORIDAD = { CRITICA: 'red', ALTA: 'orange', MEDIA: 'blue', BAJA: 'green' }
const COLORES_ESTADO = { PENDIENTE: 'processing', EN_CURSO: 'warning' }
const FILTROS = [
  { label: 'Todas', value: 'TODAS' },
  { label: 'Hoy', value: 'HOY' },
  { label: 'Esta semana', value: 'SEMANA' },
]

const ubicacionCompleta = (fila) =>
  `${fila.activo.planta.nombre} › ${fila.activo.linea.nombre} · ${fila.activo.codigo} ${fila.activo.nombre} · ${fila.activo.ubicacion}`

const COLUMNAS = [
  { title: 'Tipo', dataIndex: 'tipo', key: 'tipo' },
  { title: 'Descripción', dataIndex: 'descripcion', key: 'descripcion' },
  {
    title: 'Prioridad',
    dataIndex: 'prioridad',
    key: 'prioridad',
    render: (prioridad) => <Tag color={COLORES_PRIORIDAD[prioridad]}>{prioridad}</Tag>,
  },
  {
    title: 'Estado',
    dataIndex: 'estado',
    key: 'estado',
    render: (estado) => <Tag color={COLORES_ESTADO[estado]}>{estado.replace('_', ' ')}</Tag>,
  },
  {
    title: 'Fecha programada',
    dataIndex: 'fechaProgramada',
    key: 'fechaProgramada',
    render: (fecha, fila) => (
      <Space>
        <span>{fecha}</span>
        {fila.retrasada && <Tag color="red">Retrasada</Tag>}
      </Space>
    ),
  },
  { title: 'Duración (h)', dataIndex: 'duracionEstimadaHoras', key: 'duracionEstimadaHoras' },
  {
    title: 'Ubicación',
    key: 'ubicacion',
    render: (_, fila) => (
      <Space wrap>
        <span>{ubicacionCompleta(fila)}</span>
        {fila.activoDeBaja && <Tag color="default">Activo de baja</Tag>}
      </Space>
    ),
  },
]

export default function MisOrdenesPagina() {
  const navegar = useNavigate()
  const [filtro, setFiltro] = useState('TODAS')
  const [pagina, setPagina] = useState(0)
  const [tamano, setTamano] = useState(20)
  const [datos, setDatos] = useState({ contenido: [], pagina: 0, tamano: 20, totalElementos: 0 })
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState(null)

  // Los setState solo se llaman en la respuesta asíncrona, no al montar el efecto (oxlint, T039).
  useEffect(() => {
    let vivo = true
    getMisOrdenes({ filtro, pagina, tamano })
      .then((respuesta) => vivo && setDatos(respuesta))
      .catch((e) => vivo && setError(e))
      .finally(() => vivo && setCargando(false))
    return () => {
      vivo = false
    }
  }, [filtro, pagina, tamano])

  // El estado de carga se gestiona en los eventos (no dentro del efect).
  const cambiarFiltro = (nuevo) => {
    setFiltro(nuevo)
    setPagina(0)
    setCargando(true)
    setError(null)
  }

  const paginar = (nuevaPagina, nuevoTamano) => {
    setPagina(nuevaPagina - 1)
    setTamano(nuevoTamano)
    setCargando(true)
    setError(null)
  }

  if (error) {
    return <Alert type="error" showIcon title={error.message} />
  }

  if (!cargando && datos.totalElementos === 0) {
    return (
      <Space orientation="vertical" size="middle" style={{ display: 'block' }}>
        <Segmented value={filtro} options={FILTROS} onChange={cambiarFiltro} />
        <Result
          status="info"
          title="No tiene trabajo asignado"
          subTitle="Cuando le asignen una orden de mantenimiento, aparecerá en esta lista."
        />
      </Space>
    )
  }

  return (
    <Space orientation="vertical" size="middle" style={{ display: 'block', width: '100%' }}>
      <Typography.Title level={4}>Mis órdenes</Typography.Title>
      <Segmented value={filtro} options={FILTROS} onChange={cambiarFiltro} />
      <Table
        rowKey="id"
        loading={cargando}
        dataSource={datos.contenido}
        columns={COLUMNAS}
        scroll={{ x: 'max-content' }}
        pagination={{
          current: datos.pagina + 1,
          pageSize: datos.tamano,
          total: datos.totalElementos,
          showSizeChanger: true,
          pageSizeOptions: [10, 20, 50],
          showTotal: (total) => `${total} órdenes`,
          onChange: paginar,
        }}
        onRow={(fila) => ({
          onClick: () => navegar(`/mis-ordenes/${fila.id}`),
          style: { cursor: 'pointer' },
        })}
      />
    </Space>
  )
}

import { useEffect, useState } from 'react'
import dayjs from 'dayjs'
import { Alert, Button, DatePicker, Select, Space, Table, Tabs, Tag, Typography } from 'antd'
import { indicadoresActivos, indicadoresLineas } from '../../api/indicadores.js'
import { plantas as listarPlantas } from '../../api/activos.js'

// Indicadores de fiabilidad (HU-08): por activo y por línea, con periodo y planta. Los valores
// (y sus textos «Sin fallos en el periodo» / «Sin datos») los calcula el backend; aquí solo se
// muestran y se ordenan (contrato 08: los nulos van al final).

const ISO = 'YYYY-MM-DD'
// useGrouping 'always': en español Intl no separa los miles de 4 cifras y el backend sí («8.760,5 h»).
const numero = new Intl.NumberFormat('es-ES', { minimumFractionDigits: 1, maximumFractionDigits: 1, useGrouping: 'always' })

// Orden con los nulos siempre al final, en ascendente y en descendente (Ant Design invierte el signo).
const conNulosAlFinal = (campo) => (a, b, orden) => {
  if (a[campo] == null && b[campo] == null) return 0
  if (a[campo] == null) return orden === 'descend' ? -1 : 1
  if (b[campo] == null) return orden === 'descend' ? 1 : -1
  return a[campo] - b[campo]
}

const columnasComunes = [
  { title: 'Horas de alta', dataIndex: 'horasAlta', key: 'horasAlta', align: 'right', render: (v) => numero.format(v) },
  { title: 'Fallos', dataIndex: 'fallos', key: 'fallos', align: 'right', sorter: (a, b) => a.fallos - b.fallos },
  {
    title: 'Abiertas',
    dataIndex: 'averiasAbiertas',
    key: 'abiertas',
    align: 'right',
    render: (v) => (v > 0 ? <Tag color="orange">{v}</Tag> : 0),
  },
  { title: 'MTBF', dataIndex: 'mtbfTexto', key: 'mtbf', align: 'right', sorter: conNulosAlFinal('mtbfHoras') },
  { title: 'MTTR', dataIndex: 'mttrTexto', key: 'mttr', align: 'right', sorter: conNulosAlFinal('mttrHoras') },
]

const columnasActivo = [
  {
    title: 'Activo',
    key: 'activo',
    render: (_, f) => `${f.activo.codigo} — ${f.activo.nombre}`,
    sorter: (a, b) => a.activo.nombre.localeCompare(b.activo.nombre, 'es'),
    defaultSortOrder: 'ascend',
  },
  { title: 'Línea', key: 'linea', render: (_, f) => `${f.planta.nombre} › ${f.linea.nombre}` },
  ...columnasComunes,
]

// Desglose de una línea (HU-08-CA7): `GET /api/indicadores/activos?lineaId=` (contrato 08).
function ActivosDeLinea({ lineaId, desde, hasta }) {
  const [datos, setDatos] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    let vivo = true
    indicadoresActivos({ desde, hasta, lineaId })
      .then((respuesta) => vivo && setDatos(respuesta.filas))
      .catch((e) => vivo && setError(e))
    return () => {
      vivo = false
    }
  }, [lineaId, desde, hasta])

  if (error) return <Alert type="error" showIcon title={error.message} />
  return (
    <Table
      rowKey={(f) => f.activo.id}
      size="small"
      loading={!datos}
      dataSource={datos ?? []}
      pagination={false}
      columns={columnasActivo.filter((c) => c.key !== 'linea')}
    />
  )
}

export default function IndicadoresPagina() {
  const [rango, setRango] = useState([dayjs().subtract(12, 'month'), dayjs()])
  const [plantaId, setPlantaId] = useState()
  const [plantas, setPlantas] = useState([])
  const [vista, setVista] = useState('activos')
  // Resultado de la última consulta terminada y su clave: se está cargando mientras la clave
  // de la consulta actual (vista, planta y periodo) no coincida con la del resultado.
  const [resultado, setResultado] = useState({ clave: null, datos: null, error: null })

  const periodo = { desde: rango[0].format(ISO), hasta: rango[1].format(ISO) }
  const clave = `${vista}|${plantaId ?? ''}|${periodo.desde}|${periodo.hasta}`
  const cargando = resultado.clave !== clave
  // Solo se pintan datos de la consulta actual: al cambiar de pestaña, las filas por activo no
  // deben aparecer en la tabla por línea mientras llega su respuesta (recorrido V4, 2026-11-13).
  const datos = cargando ? null : resultado.datos
  const error = cargando ? null : resultado.error

  useEffect(() => {
    listarPlantas()
      .then(setPlantas)
      .catch(() => setPlantas([]))
  }, [])

  useEffect(() => {
    let vivo = true
    const [vistaActual, planta, desde, hasta] = clave.split('|')
    const pedir = vistaActual === 'activos' ? indicadoresActivos : indicadoresLineas
    pedir({ desde, hasta, plantaId: planta === '' ? undefined : Number(planta) })
      .then((respuesta) => vivo && setResultado({ clave, datos: respuesta, error: null }))
      .catch((e) => vivo && setResultado({ clave, datos: null, error: e }))
    return () => {
      vivo = false
    }
  }, [clave])

  const tabla =
    vista === 'activos' ? (
      <Table
        rowKey={(f) => f.activo.id}
        loading={cargando}
        dataSource={datos?.filas ?? []}
        columns={columnasActivo}
        pagination={{ pageSize: 50, hideOnSinglePage: true }}
        scroll={{ x: true }}
        locale={{ emptyText: 'No hay activos dados de alta en el periodo' }}
      />
    ) : (
      <Table
        rowKey={(f) => f.linea.id}
        loading={cargando}
        dataSource={datos?.filas ?? []}
        pagination={false}
        scroll={{ x: true }}
        locale={{ emptyText: 'No hay líneas con activos en el periodo' }}
        expandable={{
          expandedRowRender: (f) => <ActivosDeLinea lineaId={f.linea.id} desde={periodo.desde} hasta={periodo.hasta} />,
        }}
        columns={[
          { title: 'Línea', key: 'linea', render: (_, f) => `${f.planta.nombre} › ${f.linea.nombre}` },
          { title: 'Activos', dataIndex: 'numActivos', key: 'numActivos', align: 'right' },
          ...columnasComunes,
        ]}
      />
    )

  return (
    <Space orientation="vertical" size="middle" style={{ display: 'block' }}>
      <Typography.Title level={4}>Indicadores de fiabilidad</Typography.Title>
      <Space wrap>
        <DatePicker.RangePicker
          aria-label="Periodo"
          format="DD/MM/YYYY"
          allowClear={false}
          value={rango}
          onChange={(valor) => valor && setRango(valor)}
          disabledDate={(dia) => dia && dia.isAfter(dayjs(), 'day')}
        />
        <Button onClick={() => setRango([dayjs().subtract(30, 'day'), dayjs()])}>Últimos 30 días</Button>
        <Button onClick={() => setRango([dayjs().subtract(12, 'month'), dayjs()])}>Últimos 12 meses</Button>
        <Select
          aria-label="Planta"
          allowClear
          placeholder="Todas las plantas"
          style={{ minWidth: 200 }}
          value={plantaId}
          onChange={setPlantaId}
          options={plantas.map((p) => ({ value: p.id, label: p.nombre }))}
        />
      </Space>
      <Typography.Text type="secondary">
        MTBF = horas de alta ÷ fallos; MTTR = media de las horas de reparación de las averías resueltas.
      </Typography.Text>
      {error && <Alert type="error" showIcon title={error.message} />}
      <Tabs
        activeKey={vista}
        onChange={setVista}
        items={[
          { key: 'activos', label: 'Por activo', children: vista === 'activos' && tabla },
          { key: 'lineas', label: 'Por línea', children: vista === 'lineas' && tabla },
        ]}
      />
    </Space>
  )
}

import { Empty, Flex, Pagination, Segmented, Space, Table, Tag, Timeline, Typography } from 'antd'
import { CloseCircleOutlined, HistoryOutlined, ToolOutlined, UnorderedListOutlined, UserOutlined, WarningOutlined } from '@ant-design/icons'
import { ESTADOS_ORDEN, TIPOS, formatearMinutos, formatoFechaHora, textoOrigen } from './utilidades.js'

const { Text } = Typography

// Lista de intervenciones cerradas de un activo (HU-07-CA1–CA4): línea de tiempo o tabla, con la
// paginación del servidor. Al pulsar una intervención se abre su detalle.
export default function ListaIntervenciones({ pagina, vista, alCambiarVista, alCambiarPagina, alAbrir, conFiltros }) {
  const contenido = pagina?.contenido ?? []
  const tecnico = (i) => i.tecnicoNombre ?? 'Sin técnico'

  const selector = (
    <Segmented
      value={vista}
      onChange={alCambiarVista}
      options={[
        { value: 'linea', label: 'Línea de tiempo', icon: <HistoryOutlined /> },
        { value: 'tabla', label: 'Tabla', icon: <UnorderedListOutlined /> },
      ]}
    />
  )

  if (contenido.length === 0) {
    return (
      <Flex vertical gap={16}>
        {selector}
        <Empty description={conFiltros ? 'No hay intervenciones en ese periodo' : 'No hay intervenciones'} />
      </Flex>
    )
  }

  const paginacion = {
    current: (pagina.pagina ?? 0) + 1,
    pageSize: pagina.tamano,
    total: pagina.totalElementos,
    hideOnSinglePage: true,
    showSizeChanger: false,
    onChange: (numero) => alCambiarPagina(numero - 1),
  }

  const etiquetas = (i) => (
    <Space size={4} wrap>
      <Tag color={TIPOS[i.tipo]?.color}>{TIPOS[i.tipo]?.texto ?? i.tipo}</Tag>
      <Tag color={ESTADOS_ORDEN[i.estado]?.color}>{ESTADOS_ORDEN[i.estado]?.texto ?? i.estado}</Tag>
    </Space>
  )

  if (vista === 'tabla') {
    return (
      <Flex vertical gap={16}>
        {selector}
        <Table
          size="small"
          rowKey="ordenId"
          dataSource={contenido}
          pagination={paginacion}
          scroll={{ x: 720 }}
          onRow={(i) => ({ onClick: () => alAbrir(i.ordenId), style: { cursor: 'pointer' } })}
          columns={[
            { title: 'Fecha', key: 'fecha', render: (_, i) => formatoFechaHora(i.fechaIntervencion) },
            { title: 'Tipo y estado', key: 'tipo', render: (_, i) => etiquetas(i) },
            { title: 'Técnico', key: 'tecnico', render: (_, i) => tecnico(i) },
            { title: 'Tiempo', key: 'tiempo', align: 'right', render: (_, i) => formatearMinutos(i.minutosEmpleados) },
            {
              title: 'Origen',
              key: 'origen',
              render: (_, i) => (
                <Space orientation="vertical" size={0}>
                  <Text>{textoOrigen(i)}</Text>
                  {i.motivoCancelacion && <Text type="secondary">Motivo: {i.motivoCancelacion}</Text>}
                </Space>
              ),
            },
          ]}
        />
      </Flex>
    )
  }

  const icono = (i) => {
    if (i.estado === 'CANCELADA') return <CloseCircleOutlined />
    return i.tipo === 'CORRECTIVA' ? <WarningOutlined /> : <ToolOutlined />
  }

  return (
    <Flex vertical gap={16}>
      {selector}
      <Timeline
        items={contenido.map((i) => ({
          key: i.ordenId,
          color: i.estado === 'CANCELADA' ? 'gray' : TIPOS[i.tipo]?.color,
          icon: icono(i),
          title: <Text strong>{formatoFechaHora(i.fechaIntervencion)}</Text>,
          content: (
            <div
              role="button"
              tabIndex={0}
              aria-label={`Intervención ${i.ordenId}`}
              style={{ cursor: 'pointer' }}
              onClick={() => alAbrir(i.ordenId)}
              onKeyDown={(e) => e.key === 'Enter' && alAbrir(i.ordenId)}
            >
              {etiquetas(i)}
              <div>
                <Text>{textoOrigen(i)}</Text>
              </div>
              <Text type="secondary">
                <UserOutlined /> {tecnico(i)} · {formatearMinutos(i.minutosEmpleados)}
              </Text>
              {i.motivoCancelacion && (
                <div>
                  <Text type="secondary">Motivo: {i.motivoCancelacion}</Text>
                </div>
              )}
            </div>
          ),
        }))}
      />
      <Flex justify="end">
        <Pagination size="small" {...paginacion} />
      </Flex>
    </Flex>
  )
}

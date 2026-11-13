import { useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { Alert, AutoComplete, Card, Col, DatePicker, Descriptions, Empty, Flex, Input, Row, Segmented, Skeleton, Space, Tag, Typography } from 'antd'
import { AlertOutlined, EnvironmentOutlined, FilterOutlined, HistoryOutlined, SearchOutlined } from '@ant-design/icons'
import * as api from '../../api/historico.js'
import ListaIntervenciones from './ListaIntervenciones.jsx'
import ResumenPeriodo from './ResumenPeriodo.jsx'
import DetalleIntervencion from './DetalleIntervencion.jsx'
import { ESTADOS_ACTIVO, ESTADOS_ORDEN, GRAVEDADES, formatoFecha, formatoFechaHora } from './utilidades.js'

const { Text, Title } = Typography
const ISO = 'YYYY-MM-DD'
const TAMANO = 10

const etiquetaEstado = (estado) => (
  <Tag color={ESTADOS_ACTIVO[estado]?.color}>{ESTADOS_ACTIVO[estado]?.texto ?? estado}</Tag>
)

// Histórico de intervenciones de un activo (spec-007, HU-07): buscador (incluye los de baja),
// cabecera, averías abiertas, filtros, resumen y lista. Solo lectura; los errores van en un Alert
// (sin `message`). Se abre con ?activo=ID desde la ficha del activo (HU-07-CA19).
export default function HistoricoPagina() {
  const [parametros, setParametros] = useSearchParams()
  const activoId = parametros.get('activo')

  const [texto, setTexto] = useState('')
  const [opciones, setOpciones] = useState([])
  const [tipo, setTipo] = useState('')
  const [rango, setRango] = useState([null, null])
  const [pagina, setPagina] = useState(0)
  const [vista, setVista] = useState('linea')
  // Último resultado correcto (se sigue mostrando mientras carga otra página o filtro) y
  // resultado de la última petición, con la clave de lo que se pidió.
  const [datos, setDatos] = useState(null)
  const [resumen, setResumen] = useState(null)
  const [ultima, setUltima] = useState({ clave: null })
  const [abierta, setAbierta] = useState(null)

  const filtro = useMemo(
    () => ({ tipo, desde: rango[0]?.format(ISO), hasta: rango[1]?.format(ISO) }),
    [tipo, rango],
  )
  const clave = JSON.stringify([activoId, filtro, pagina])
  const error = ultima.clave === clave ? ultima.error : null

  // Búsqueda de activos por código o nombre, con los de baja marcados (HU-07-CA17).
  useEffect(() => {
    const consulta = texto.trim()
    if (!consulta) return undefined
    let vigente = true
    api
      .buscarActivos(consulta)
      .then((lista) => vigente && setOpciones(lista))
      .catch(() => vigente && setOpciones([]))
    return () => {
      vigente = false
    }
  }, [texto])

  // Histórico y resumen con los mismos filtros (HU-07-CA8–CA11).
  useEffect(() => {
    if (!activoId) return undefined
    let vigente = true
    const pedida = JSON.stringify([activoId, filtro, pagina])
    Promise.all([api.historico(activoId, { ...filtro, pagina, tamano: TAMANO }), api.resumen(activoId, filtro)])
      .then(([h, r]) => {
        if (!vigente) return
        setDatos(h)
        setResumen(r)
        setUltima({ clave: pedida })
      })
      .catch((e) => vigente && setUltima({ clave: pedida, error: e }))
    return () => {
      vigente = false
    }
  }, [activoId, filtro, pagina])

  const elegirActivo = (id) => {
    setTipo('')
    setRango([null, null])
    setPagina(0)
    setDatos(null)
    setResumen(null)
    setTexto('')
    setParametros({ activo: String(id) })
  }

  const conFiltros = Boolean(tipo || filtro.desde || filtro.hasta)
  // Un 404 no deja ver datos anteriores; el resto de errores, sí (p. ej. un filtro rechazado).
  const cargado = datos && String(datos.activo.id) === activoId && error?.estado !== 404
  const activo = cargado ? datos.activo : null
  const sugerencias = texto.trim() ? opciones : []

  return (
    <Flex vertical gap={16}>
      <Card>
        <Flex justify="space-between" align="center" wrap gap={16}>
          <Space>
            <HistoryOutlined style={{ fontSize: 24 }} />
            <div>
              <Title level={4} style={{ margin: 0 }}>
                Histórico de intervenciones
              </Title>
              <Text type="secondary">Intervenciones preventivas y correctivas cerradas de un activo</Text>
            </div>
          </Space>
          <AutoComplete
            style={{ width: '100%', maxWidth: 420 }}
            value={texto}
            onChange={setTexto}
            onSelect={(valor) => elegirActivo(valor)}
            options={sugerencias.map((a) => ({
              value: String(a.id),
              label: (
                <Flex justify="space-between" gap={8}>
                  <span>
                    {a.codigo} · {a.nombre}
                  </span>
                  {etiquetaEstado(a.estado)}
                </Flex>
              ),
            }))}
          >
            <Input prefix={<SearchOutlined />} placeholder="Buscar activo por código o nombre" aria-label="Buscar activo" allowClear />
          </AutoComplete>
        </Flex>
      </Card>

      {error && (
        <Alert
          type="error"
          showIcon
          title={error.estado === 404 ? 'El activo no existe.' : error.message}
          description={error.estado === 400 ? 'Revise los filtros.' : undefined}
        />
      )}

      {!activoId && (
        <Card>
          <Empty description="Busque un activo para ver su histórico" />
        </Card>
      )}

      {activoId && !activo && !error && (
        <Card>
          <Skeleton active />
        </Card>
      )}

      {activo && (
        <>
          <Card
            title={
              <Space wrap>
                <span>
                  {activo.codigo} · {activo.nombre}
                </span>
                {etiquetaEstado(activo.estado)}
              </Space>
            }
          >
            <Descriptions size="small" column={{ xs: 1, md: 2, lg: 4 }}>
              <Descriptions.Item label="Tipo">{activo.tipo?.nombre}</Descriptions.Item>
              <Descriptions.Item label="Planta › línea">
                {activo.planta?.nombre} › {activo.linea?.nombre}
              </Descriptions.Item>
              <Descriptions.Item label="Ubicación">
                <Space size={4}>
                  <EnvironmentOutlined />
                  {activo.ubicacion}
                </Space>
              </Descriptions.Item>
              {activo.estado === 'DE_BAJA' && (
                <Descriptions.Item label="Fecha de baja">{formatoFecha(activo.fechaBaja)}</Descriptions.Item>
              )}
            </Descriptions>
          </Card>

          {datos.averiasAbiertas.length > 0 && (
            <Alert
              type="warning"
              showIcon
              icon={<AlertOutlined />}
              title={`Averías abiertas (${datos.averiasAbiertas.length})`}
              description={
                <Flex vertical gap={4}>
                  {datos.averiasAbiertas.map((av) => (
                    <Space key={av.id} wrap>
                      <Tag color={GRAVEDADES[av.gravedad]?.color}>{GRAVEDADES[av.gravedad]?.texto}</Tag>
                      <Text>{av.descripcion}</Text>
                      <Text type="secondary">detectada {formatoFechaHora(av.fechaDeteccion)}</Text>
                      {av.ordenCorrectiva ? (
                        <Tag color={ESTADOS_ORDEN[av.ordenCorrectiva.estado]?.color}>
                          Orden {ESTADOS_ORDEN[av.ordenCorrectiva.estado]?.texto?.toLowerCase()}
                        </Tag>
                      ) : (
                        <Tag>Sin orden</Tag>
                      )}
                    </Space>
                  ))}
                </Flex>
              }
            />
          )}

          <Card size="small">
            <Row gutter={[16, 12]} align="middle">
              <Col>
                <Space>
                  <FilterOutlined />
                  <Text strong>Filtros</Text>
                </Space>
              </Col>
              <Col xs={24} md="auto">
                <Segmented
                  value={tipo}
                  onChange={(valor) => {
                    setTipo(valor)
                    setPagina(0)
                  }}
                  options={[
                    { value: '', label: 'Todas' },
                    { value: 'PREVENTIVA', label: 'Preventivas' },
                    { value: 'CORRECTIVA', label: 'Correctivas' },
                  ]}
                />
              </Col>
              <Col xs={24} md="auto">
                <DatePicker.RangePicker
                  format="DD/MM/YYYY"
                  allowEmpty={[true, true]}
                  placeholder={['Desde', 'Hasta']}
                  value={rango}
                  onChange={(valores) => {
                    setRango(valores ? [valores[0] ?? null, valores[1] ?? null] : [null, null])
                    setPagina(0)
                  }}
                />
              </Col>
            </Row>
          </Card>

          <ResumenPeriodo resumen={resumen} />

          <Card title="Intervenciones">
            <ListaIntervenciones
              pagina={datos.intervenciones}
              vista={vista}
              alCambiarVista={setVista}
              alCambiarPagina={setPagina}
              alAbrir={setAbierta}
              conFiltros={conFiltros}
            />
          </Card>
        </>
      )}

      <DetalleIntervencion ordenId={abierta} alCerrar={() => setAbierta(null)} />
    </Flex>
  )
}

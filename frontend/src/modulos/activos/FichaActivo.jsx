import { useCallback, useEffect, useState } from 'react'
import { Button, Descriptions, Drawer, Popconfirm, Select, Space, Table, Typography, message } from 'antd'
import dayjs from 'dayjs'
import { HistoryOutlined } from '@ant-design/icons'
import * as api from '../../api/activos.js'
import FormularioActivo from './FormularioActivo.jsx'
import LecturasActivo from './LecturasActivo.jsx'
import { EtiquetaEstado } from './comun.jsx'
import { mostrarAvisos, mostrarError } from './utilidades.js'

const fecha = (valor) => (valor ? dayjs(valor).format('DD/MM/YYYY') : '—')

// Roles que consultan el histórico de intervenciones (spec-007, HU-07-CA19).
const LECTORES_HISTORICO = ['PLANIFICADOR', 'RESPONSABLE_FIABILIDAD']

// Ficha de un activo (HU-01-CA4, CA6, CA10, CA12, CA14–CA16). Solo el administrador ve las acciones;
// con un activo de baja solo se ofrece «Reactivar». Planificador y técnico ven además la sección
// «Horas de uso» con las lecturas del contador (spec-002).
export default function FichaActivo({ activoId, esAdmin, rol, alCerrar, alCambiar }) {
  const [cargado, setActivo] = useState(null)
  // Mientras llega el detalle de otro activo no se muestra el anterior.
  const activo = cargado?.id === activoId ? cargado : null
  const [catalogo, setCatalogo] = useState([])
  const [aVincular, setAVincular] = useState()
  const [editando, setEditando] = useState(false)

  const cargar = useCallback(() => {
    if (!activoId) return
    api.detalleActivo(activoId).then(setActivo).catch((e) => mostrarError(e))
  }, [activoId])

  useEffect(() => {
    cargar()
  }, [cargar])

  useEffect(() => {
    if (esAdmin && activoId) api.repuestos().then(setCatalogo).catch(() => setCatalogo([]))
  }, [esAdmin, activoId])

  const tras = async (accion) => {
    try {
      const respuesta = await accion()
      mostrarAvisos(respuesta)
      alCambiar()
      return respuesta
    } catch (e) {
      mostrarError(e)
      return null
    }
  }

  const retirar = async () => {
    const respuesta = await tras(() => api.retirarActivo(activo.id))
    if (!respuesta) return
    if (respuesta.resultado === 'BORRADO') {
      message.success('Activo eliminado.')
      alCerrar()
    } else {
      message.success('Activo dado de baja.')
      cargar()
    }
  }

  const reactivar = async () => {
    if (await tras(() => api.reactivarActivo(activo.id))) {
      message.success('Activo reactivado.')
      cargar()
    }
  }

  const vincular = async () => {
    await tras(() => api.vincularRepuesto(activo.id, aVincular))
    setAVincular(undefined)
    cargar()
  }

  const desvincular = async (repuestoId) => {
    await tras(() => api.desvincularRepuesto(activo.id, repuestoId))
    cargar()
  }

  const deBaja = activo?.estado === 'DE_BAJA'
  const editable = esAdmin && activo && !deBaja
  const vinculados = new Set(activo?.repuestos?.map((r) => r.id) ?? [])

  let acciones = null
  if (esAdmin && activo) {
    acciones = deBaja ? (
      <Button type="primary" onClick={reactivar}>
        Reactivar
      </Button>
    ) : (
      <Space>
        <Button onClick={() => setEditando(true)}>Editar</Button>
        <Popconfirm
          title="¿Retirar este activo?"
          description="Si tiene historial se dará de baja; si no, se eliminará."
          okText="Retirar"
          cancelText="Cancelar"
          onConfirm={retirar}
        >
          <Button danger>Retirar</Button>
        </Popconfirm>
      </Space>
    )
  }

  return (
    <Drawer
      title={activo ? `${activo.codigo} · ${activo.nombre}` : 'Activo'}
      open={Boolean(activoId)}
      onClose={alCerrar}
      size={520}
      extra={acciones}
    >
      {activo && (
        <>
          <Descriptions column={1} size="small" bordered>
            <Descriptions.Item label="Estado">
              <EtiquetaEstado estado={activo.estado} />
            </Descriptions.Item>
            <Descriptions.Item label="Planta">{activo.planta?.nombre}</Descriptions.Item>
            <Descriptions.Item label="Línea">{activo.linea?.nombre}</Descriptions.Item>
            <Descriptions.Item label="Tipo">{activo.tipo?.nombre}</Descriptions.Item>
            <Descriptions.Item label="Ubicación">{activo.ubicacion}</Descriptions.Item>
            <Descriptions.Item label="Horas de uso">{activo.horasUso}</Descriptions.Item>
            <Descriptions.Item label="Fecha de alta">{fecha(activo.fechaAlta)}</Descriptions.Item>
            {deBaja && <Descriptions.Item label="Fecha de baja">{fecha(activo.fechaBaja)}</Descriptions.Item>}
          </Descriptions>

          {LECTORES_HISTORICO.includes(rol) && (
            <Button icon={<HistoryOutlined />} href={`/historico?activo=${activo.id}`} style={{ marginTop: 16 }}>
              Ver histórico
            </Button>
          )}

          <LecturasActivo
            activo={activo}
            rol={rol}
            alCambiar={() => {
              cargar()
              alCambiar()
            }}
          />

          <Typography.Title level={5} style={{ marginTop: 24 }}>
            Repuestos admitidos
          </Typography.Title>
          {editable && (
            <Space.Compact style={{ width: '100%', marginBottom: 12 }}>
              <Select
                style={{ width: '100%' }}
                placeholder="Repuesto del catálogo"
                value={aVincular}
                onChange={setAVincular}
                showSearch={{ optionFilterProp: 'label' }}
                options={catalogo
                  .filter((r) => !vinculados.has(r.id))
                  .map((r) => ({ value: r.id, label: `${r.codigo} · ${r.nombre}` }))}
              />
              <Button type="primary" disabled={!aVincular} onClick={vincular}>
                Vincular
              </Button>
            </Space.Compact>
          )}
          <Table
            size="small"
            rowKey="id"
            showHeader={false}
            pagination={false}
            bordered
            locale={{ emptyText: 'Sin repuestos vinculados' }}
            dataSource={activo.repuestos}
            columns={[
              { key: 'repuesto', render: (_, r) => `${r.codigo} · ${r.nombre} (${r.unidadMedida})` },
              ...(editable
                ? [
                    {
                      key: 'acciones',
                      width: 90,
                      render: (_, r) => (
                        <Button type="link" size="small" onClick={() => desvincular(r.id)}>
                          Quitar
                        </Button>
                      ),
                    },
                  ]
                : []),
            ]}
          />
          <FormularioActivo
            abierto={editando}
            activo={activo}
            alCerrar={() => setEditando(false)}
            alGuardar={() => {
              setEditando(false)
              cargar()
              alCambiar()
            }}
          />
        </>
      )}
    </Drawer>
  )
}

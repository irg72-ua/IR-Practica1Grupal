import { useCallback, useEffect, useState } from 'react'
import { Button, Card, Popconfirm, Space, Table, message } from 'antd'
import * as api from '../../api/activos.js'
import { DialogoNombre } from './comun.jsx'
import { mostrarError } from './utilidades.js'

// Catálogo de tipos de activo (HU-01-CA8, CA9). Solo lo ve el administrador (menú y backend).
export default function TiposActivoPagina() {
  const [tipos, setTipos] = useState([])
  const [cargando, setCargando] = useState(true)
  const [dialogo, setDialogo] = useState(null) // { tipo: null } alta | { tipo } edición

  const cargar = useCallback(() => {
    api
      .tipos()
      .then(setTipos)
      .catch((e) => mostrarError(e))
      .finally(() => setCargando(false))
  }, [])

  useEffect(() => {
    cargar()
  }, [cargar])

  const borrar = async (tipo) => {
    try {
      await api.borrarTipo(tipo.id)
      message.success(`Tipo «${tipo.nombre}» eliminado.`)
      cargar()
    } catch (e) {
      mostrarError(e)
    }
  }

  const columnas = [
    { title: 'Nombre', dataIndex: 'nombre' },
    { title: 'Activos', dataIndex: 'numActivos', width: 120 },
    {
      title: 'Acciones',
      width: 200,
      render: (_, tipo) => (
        <Space>
          <Button type="link" size="small" onClick={() => setDialogo({ tipo })}>
            Renombrar
          </Button>
          <Popconfirm
            title={`¿Eliminar el tipo ${tipo.nombre}?`}
            okText="Eliminar"
            cancelText="Cancelar"
            onConfirm={() => borrar(tipo)}
          >
            <Button type="link" size="small" danger>
              Eliminar
            </Button>
          </Popconfirm>
        </Space>
      ),
    },
  ]

  return (
    <Card
      title="Tipos de activo"
      extra={
        <Button type="primary" onClick={() => setDialogo({ tipo: null })}>
          Nuevo tipo
        </Button>
      }
    >
      <Table rowKey="id" columns={columnas} dataSource={tipos} loading={cargando} pagination={false} size="small" />
      <DialogoNombre
        titulo={dialogo?.tipo ? 'Renombrar tipo' : 'Nuevo tipo'}
        abierto={Boolean(dialogo)}
        valorInicial={dialogo?.tipo?.nombre}
        alCerrar={() => setDialogo(null)}
        alGuardar={async (nombre) => {
          if (dialogo.tipo) await api.renombrarTipo(dialogo.tipo.id, nombre)
          else await api.crearTipo(nombre)
          setDialogo(null)
          cargar()
        }}
      />
    </Card>
  )
}

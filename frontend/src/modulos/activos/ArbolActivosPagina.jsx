import { useCallback, useEffect, useMemo, useState } from 'react'
import { Button, Card, Empty, Input, Popconfirm, Space, Switch, Tree, Typography, message } from 'antd'
import { useAuth } from '../../auth/AuthContext.jsx'
import * as api from '../../api/activos.js'
import FichaActivo from './FichaActivo.jsx'
import FormularioActivo from './FormularioActivo.jsx'
import { DialogoNombre, EtiquetaEstado } from './comun.jsx'
import { ADMIN, mostrarError } from './utilidades.js'

// Árbol planta › línea › activo (HU-01-CA1, CA5, CA14; FR-001: alta, renombrado y borrado de plantas y líneas). Plegable por planta y línea; los activos
// de baja se ocultan salvo que se active «Mostrar dados de baja» (filtro en el cliente).
export default function ArbolActivosPagina() {
  const { usuario } = useAuth()
  const esAdmin = usuario?.rol === ADMIN
  const [arbol, setArbol] = useState([])
  const [cargando, setCargando] = useState(true)
  const [verBaja, setVerBaja] = useState(false)
  const [texto, setTexto] = useState('')
  const [abiertas, setAbiertas] = useState([])
  const [activoId, setActivoId] = useState(null)
  const [nuevoActivo, setNuevoActivo] = useState(false)
  // { tipo: 'planta' | 'linea', plantaId? } para dar de alta; con { id, nombre } para renombrar.
  const [dialogo, setDialogo] = useState(null)

  const cargar = useCallback(() => {
    return api
      .arbol()
      .then((datos) => {
        setArbol(datos)
        setAbiertas(datos.flatMap((p) => [`p-${p.planta.id}`, ...p.lineas.map((l) => `l-${l.linea.id}`)]))
      })
      .catch((e) => mostrarError(e))
      .finally(() => setCargando(false))
  }, [])

  useEffect(() => {
    cargar()
  }, [cargar])

  const borrar = useCallback(
    async (accion, exito) => {
      try {
        await accion()
        message.success(exito)
        cargar()
      } catch (e) {
        mostrarError(e)
      }
    },
    [cargar],
  )

  const datosArbol = useMemo(() => {
    const filtro = texto.trim().toLowerCase()
    const visible = (a) =>
      (verBaja || a.estado !== 'DE_BAJA') &&
      (!filtro || a.codigo.toLowerCase().includes(filtro) || a.nombre.toLowerCase().includes(filtro))
    return arbol.map(({ planta, lineas }) => ({
      key: `p-${planta.id}`,
      selectable: false,
      title: (
        <Space>
          <Typography.Text strong>{planta.nombre}</Typography.Text>
          {esAdmin && (
            <>
              <Button size="small" type="link" onClick={() => setDialogo({ tipo: 'linea', plantaId: planta.id })}>
                Nueva línea
              </Button>
              <Button size="small" type="link" onClick={() => setDialogo({ tipo: 'planta', id: planta.id, nombre: planta.nombre })}>
                Renombrar
              </Button>
              <Popconfirm
                title={`¿Eliminar la planta ${planta.nombre}?`}
                okText="Eliminar"
                cancelText="Cancelar"
                onConfirm={() => borrar(() => api.borrarPlanta(planta.id), 'Planta eliminada.')}
              >
                <Button size="small" type="link" danger>
                  Eliminar
                </Button>
              </Popconfirm>
            </>
          )}
        </Space>
      ),
      children: lineas.map(({ linea, activos }) => ({
        key: `l-${linea.id}`,
        selectable: false,
        title: (
          <Space>
            <Typography.Text>{linea.nombre}</Typography.Text>
            {esAdmin && (
              <>
                <Button size="small" type="link" onClick={() => setDialogo({ tipo: 'linea', id: linea.id, nombre: linea.nombre })}>
                  Renombrar
                </Button>
                <Popconfirm
                  title={`¿Eliminar la línea ${linea.nombre}?`}
                  okText="Eliminar"
                  cancelText="Cancelar"
                  onConfirm={() => borrar(() => api.borrarLinea(linea.id), 'Línea eliminada.')}
                >
                  <Button size="small" type="link" danger>
                    Eliminar
                  </Button>
                </Popconfirm>
              </>
            )}
          </Space>
        ),
        children: activos.filter(visible).map((a) => ({
          key: `a-${a.id}`,
          isLeaf: true,
          title: (
            <Space>
              <span>
                {a.codigo} · {a.nombre}
              </span>
              <Typography.Text type="secondary">{a.tipo.nombre}</Typography.Text>
              <EtiquetaEstado estado={a.estado} />
            </Space>
          ),
        })),
      })),
    }))
  }, [arbol, verBaja, texto, esAdmin, borrar])

  return (
    <Card
      title="Activos"
      extra={
        esAdmin && (
          <Space>
            <Button onClick={() => setDialogo({ tipo: 'planta' })}>Nueva planta</Button>
            <Button type="primary" onClick={() => setNuevoActivo(true)}>
              Nuevo activo
            </Button>
          </Space>
        )
      }
    >
      <Space style={{ marginBottom: 16 }} wrap>
        <Input.Search
          placeholder="Buscar por código o nombre"
          allowClear
          onChange={(e) => setTexto(e.target.value)}
          style={{ width: 280 }}
        />
        <Space>
          <Switch checked={verBaja} onChange={setVerBaja} aria-label="Mostrar dados de baja" />
          <span>Mostrar dados de baja</span>
        </Space>
      </Space>

      {!cargando && arbol.length === 0 ? (
        <Empty description="No hay plantas dadas de alta" />
      ) : (
        <Tree
          treeData={datosArbol}
          expandedKeys={abiertas}
          onExpand={setAbiertas}
          selectedKeys={activoId ? [`a-${activoId}`] : []}
          onSelect={(claves) => {
            const clave = String(claves[0] ?? '')
            if (clave.startsWith('a-')) setActivoId(Number(clave.slice(2)))
          }}
          blockNode
        />
      )}

      <FichaActivo activoId={activoId} esAdmin={esAdmin} rol={usuario?.rol} alCerrar={() => setActivoId(null)} alCambiar={cargar} />
      <FormularioActivo
        abierto={nuevoActivo}
        activo={null}
        alCerrar={() => setNuevoActivo(false)}
        alGuardar={(creado) => {
          setNuevoActivo(false)
          message.success(`Activo ${creado.codigo} creado.`)
          cargar()
        }}
      />
      <DialogoNombre
        titulo={`${dialogo?.id ? 'Renombrar' : 'Nueva'} ${dialogo?.tipo === 'linea' ? 'línea' : 'planta'}`}
        abierto={Boolean(dialogo)}
        valorInicial={dialogo?.nombre}
        alCerrar={() => setDialogo(null)}
        alGuardar={async (nombre) => {
          const { tipo, id, plantaId } = dialogo
          if (tipo === 'linea') await (id ? api.renombrarLinea(id, nombre) : api.crearLinea(plantaId, nombre))
          else await (id ? api.renombrarPlanta(id, nombre) : api.crearPlanta(nombre))
          setDialogo(null)
          cargar()
        }}
      />
    </Card>
  )
}

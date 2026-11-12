import { useCallback, useEffect, useState } from 'react'
import { Alert, Button, Card, Flex, InputNumber, Space, Statistic, Table, message } from 'antd'
import { DashboardOutlined, PlusOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import * as api from '../../api/planes.js'
import { mostrarError } from './utilidades.js'

const ROLES_LECTURA = ['PLANIFICADOR', 'TECNICO']
const numero = new Intl.NumberFormat('es-ES', { maximumFractionDigits: 2 })

// Sección «Horas de uso» de la ficha de un activo (spec-002, HU-02-CA5, CA6, CA18, CA22): solo la
// ven planificador y técnico; con el activo de baja no se pueden registrar lecturas.
export default function LecturasActivo({ activo, rol, alCambiar }) {
  const [lecturas, setLecturas] = useState([])
  const [valor, setValor] = useState(null)
  const [guardando, setGuardando] = useState(false)
  const permitido = ROLES_LECTURA.includes(rol)
  const activoId = activo?.id

  const cargar = useCallback(() => {
    if (permitido && activoId) api.lecturas(activoId).then(setLecturas).catch((e) => mostrarError(e))
  }, [permitido, activoId])

  useEffect(() => {
    cargar()
  }, [cargar])

  if (!permitido || !activo) return null
  const deBaja = activo.estado === 'DE_BAJA'

  const registrar = async () => {
    setGuardando(true)
    try {
      const respuesta = await api.registrarLectura(activo.id, valor)
      message.success(`Lectura registrada: ${numero.format(respuesta.horasUso)} h.`)
      setValor(null)
      cargar()
      alCambiar?.()
    } catch (e) {
      mostrarError(e)
    } finally {
      setGuardando(false)
    }
  }

  return (
    <Card size="small" title={<Space><DashboardOutlined />Horas de uso</Space>} style={{ marginTop: 24 }}>
      <Flex vertical gap={12}>
        <Statistic title="Horas acumuladas" value={Number(activo.horasUso)} suffix="h" groupSeparator="." />
        {deBaja ? (
          <Alert type="info" showIcon title="El activo está dado de baja: no admite lecturas nuevas." />
        ) : (
          <Space.Compact style={{ width: '100%' }}>
            <InputNumber
              aria-label="Nueva lectura (h)"
              style={{ width: '100%' }}
              placeholder={`Igual o mayor que ${numero.format(activo.horasUso)}`}
              min={0}
              max={9999999}
              precision={2}
              value={valor}
              onChange={setValor}
              suffix="h"
            />
            <Button type="primary" icon={<PlusOutlined />} disabled={valor === null || valor === undefined} loading={guardando} onClick={registrar}>
              Registrar lectura
            </Button>
          </Space.Compact>
        )}
        <Table
          size="small"
          rowKey={(l) => `${l.fechaHora}-${l.valorHoras}`}
          pagination={{ pageSize: 5, hideOnSinglePage: true }}
          locale={{ emptyText: 'Sin lecturas registradas' }}
          dataSource={lecturas}
          columns={[
            { title: 'Fecha', key: 'fecha', render: (_, l) => dayjs(l.fechaHora).format('DD/MM/YYYY HH:mm') },
            { title: 'Lectura', key: 'valor', align: 'right', render: (_, l) => `${numero.format(l.valorHoras)} h` },
            // Solo el id mientras no se acuerde con Francisco el nombre del usuario (analyze U1).
            { title: 'Registrada por', key: 'usuario', render: (_, l) => `Usuario n.º ${l.usuario?.id}` },
          ]}
        />
      </Flex>
    </Card>
  )
}

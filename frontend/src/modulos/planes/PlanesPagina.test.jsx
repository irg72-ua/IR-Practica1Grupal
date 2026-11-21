import '../activos/entornoPruebas.js'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { vi } from 'vitest'
import dayjs from 'dayjs'
import PlanesPagina from './PlanesPagina.jsx'
import * as api from '../../api/planes.js'
import * as apiActivos from '../../api/activos.js'

vi.mock('../../api/planes.js')
vi.mock('../../api/activos.js')

const hoy = dayjs()
const plan = (datos) => ({
  tipoPeriodicidad: 'TIEMPO',
  intervalo: 30,
  prioridad: 'MEDIA',
  duracionEstimadaHoras: 2,
  estado: 'ACTIVO',
  suspendido: false,
  proximaFecha: hoy.add(3, 'day').format('YYYY-MM-DD'),
  ...datos,
})

async function elegirActivo(estado, planes) {
  vi.mocked(api.activosParaPlanes).mockResolvedValue([{ id: 1, codigo: 'PRN-01', nombre: 'Prensa', estado }])
  vi.mocked(apiActivos.detalleActivo).mockResolvedValue({
    id: 1,
    codigo: 'PRN-01',
    nombre: 'Prensa',
    estado,
    horasUso: 1960,
    tipo: { id: 7, nombre: 'Prensa hidráulica' },
  })
  vi.mocked(api.planesDeActivo).mockResolvedValue(planes)
  render(<PlanesPagina />)
  await userEvent.click(screen.getByRole('combobox'))
  await userEvent.click(await screen.findByText('PRN-01 · Prensa' + (estado === 'DE_BAJA' ? ' (de baja)' : '')))
}

describe('Planes de un activo', () => {
  it('HU-02-CA11: cada plan se muestra con periodicidad, estado y próxima intervención', async () => {
    await elegirActivo('OPERATIVO', [
      plan({ id: 1, descripcion: 'Revisión mensual' }),
      plan({
        id: 2,
        descripcion: 'Cambio de aceite',
        tipoPeriodicidad: 'HORAS',
        intervalo: 2000,
        proximaFecha: null,
        horasReferencia: 0,
        proximasHoras: 2000,
        horasRestantes: 40,
      }),
      plan({ id: 3, descripcion: 'Revisión antigua', estado: 'INACTIVO' }),
    ])
    const mensual = await screen.findByTestId('plan-1')
    expect(within(mensual).getByText('Cada 30 días')).toBeInTheDocument()
    expect(within(mensual).getByText('En 3 días')).toBeInTheDocument()
    expect(within(mensual).getByText('Activo')).toBeInTheDocument()
    expect(within(screen.getByTestId('plan-2')).getByText('Faltan 40 h')).toBeInTheDocument()
    expect(within(screen.getByTestId('plan-3')).getByText('Inactivo')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /nuevo plan/i })).toBeInTheDocument()
  })

  it('HU-02-CA16: tras ejecutar la orden con una lectura, la referencia mostrada es la lectura', async () => {
    await elegirActivo('OPERATIVO', [
      plan({
        id: 4,
        descripcion: 'Mantenimiento cada 500 h',
        tipoPeriodicidad: 'HORAS',
        intervalo: 500,
        proximaFecha: null,
        horasReferencia: 4800,
        proximasHoras: 5900,
        horasRestantes: 500,
      }),
    ])
    const tarjeta = await screen.findByTestId('plan-4')
    expect(within(tarjeta).getByText('Faltan 500 h')).toBeInTheDocument()
    expect(within(tarjeta).getByText(/A las 5900 h \(referencia 5400 h\)/)).toBeInTheDocument()
  })

  it('HU-02-CA13: con el activo de baja los planes aparecen en suspenso y solo se pueden desactivar', async () => {
    await elegirActivo('DE_BAJA', [
      plan({ id: 1, descripcion: 'Revisión mensual', suspendido: true }),
      plan({ id: 2, descripcion: 'Revisión antigua', estado: 'INACTIVO' }),
    ])
    const suspendido = await screen.findByTestId('plan-1')
    expect(within(suspendido).getByText('Suspendido: activo de baja')).toBeInTheDocument()
    expect(within(suspendido).getByRole('button', { name: /desactivar/i })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /nuevo plan/i })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /editar/i })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /^activar$/i })).not.toBeInTheDocument()
    expect(screen.getByText('El activo está dado de baja')).toBeInTheDocument()
  })

  it('HU-02-CA10: desactivar un plan pide confirmación y refresca la lista', async () => {
    vi.mocked(api.desactivarPlan).mockResolvedValue({})
    await elegirActivo('OPERATIVO', [plan({ id: 1, descripcion: 'Revisión mensual' })])
    const tarjeta = await screen.findByTestId('plan-1')
    await userEvent.click(within(tarjeta).getByRole('button', { name: /desactivar/i }))
    const botones = await screen.findAllByRole('button', { name: /desactivar/i })
    await userEvent.click(botones[botones.length - 1])
    expect(api.desactivarPlan).toHaveBeenCalledWith(1)
    expect(vi.mocked(api.planesDeActivo).mock.calls.length).toBeGreaterThanOrEqual(2)
  })
})

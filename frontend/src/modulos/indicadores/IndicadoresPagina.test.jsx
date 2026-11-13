import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import dayjs from 'dayjs'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import IndicadoresPagina from './IndicadoresPagina.jsx'
import { indicadoresActivos, indicadoresLineas } from '../../api/indicadores.js'
import { plantas } from '../../api/activos.js'
import { ErrorApi } from '../../api/cliente.js'

vi.mock('../../api/indicadores.js', () => ({ indicadoresActivos: vi.fn(), indicadoresLineas: vi.fn() }))
vi.mock('../../api/activos.js', () => ({ plantas: vi.fn() }))

const LINEA = { id: 2, nombre: 'Pintura' }
const PLANTA = { id: 1, nombre: 'Planta Alicante' }

const fila = (id, codigo, nombre, extra) => ({
  activo: { id, codigo, nombre, estado: 'OPERATIVO' },
  linea: LINEA,
  planta: PLANTA,
  horasAlta: 720,
  fallos: 0,
  averiasAbiertas: 0,
  mtbfHoras: null,
  mttrHoras: null,
  mtbfTexto: 'Sin fallos en el periodo',
  mttrTexto: 'Sin datos',
  ...extra,
})

const ACTIVOS = {
  periodo: { desde: '2025-11-13', hasta: '2026-11-13' },
  filas: [
    fila(1, 'CMP-02', 'Compresor', { fallos: 2, averiasAbiertas: 1, mtbfHoras: 360, mttrHoras: 5, mtbfTexto: '360,0 h', mttrTexto: '5,0 h' }),
    fila(2, 'CNV-01', 'Cinta', {}),
    fila(3, 'PRN-01', 'Prensa', { fallos: 6, mtbfHoras: 120, mttrHoras: 4, mtbfTexto: '120,0 h', mttrTexto: '4,0 h' }),
  ],
}

const LINEAS = {
  periodo: ACTIVOS.periodo,
  filas: [
    {
      linea: LINEA,
      planta: PLANTA,
      numActivos: 3,
      horasAlta: 2160,
      fallos: 8,
      averiasAbiertas: 1,
      mtbfHoras: 270,
      mttrHoras: 4.3,
      mtbfTexto: '270,0 h',
      mttrTexto: '4,3 h',
    },
  ],
}

const codigos = () =>
  within(screen.getByRole('table'))
    .getAllByRole('row')
    .slice(1)
    .map((fila) => fila.textContent.slice(0, 6))

describe('Indicadores de fiabilidad (HU-08)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    indicadoresActivos.mockResolvedValue(ACTIVOS)
    indicadoresLineas.mockResolvedValue(LINEAS)
    plantas.mockResolvedValue([PLANTA, { id: 9, nombre: 'Planta Elche' }])
  })

  it('HU-08-CA1/CA3/CA4: muestra fallos, abiertas, MTBF y MTTR, y los textos sin fallos / sin datos', async () => {
    render(<IndicadoresPagina />)

    expect(await screen.findByText('360,0 h')).toBeInTheDocument()
    expect(screen.getByText('Sin fallos en el periodo')).toBeInTheDocument()
    expect(screen.getByText('Sin datos')).toBeInTheDocument()
    expect(screen.getByText('5,0 h')).toBeInTheDocument()
    expect(indicadoresActivos).toHaveBeenCalledWith({
      desde: dayjs().subtract(12, 'month').format('YYYY-MM-DD'),
      hasta: dayjs().format('YYYY-MM-DD'),
      plantaId: undefined,
    })
  })

  it('HU-08-CA5: ordenar por MTBF ascendente pone primero el activo que más falla y los nulos al final', async () => {
    const user = userEvent.setup()
    render(<IndicadoresPagina />)
    await screen.findByText('360,0 h')
    expect(codigos()).toEqual(['CNV-01', 'CMP-02', 'PRN-01']) // por defecto, por nombre

    await user.click(screen.getAllByText('MTBF')[0]) // con scroll, Ant Design duplica la cabecera

    expect(codigos()).toEqual(['PRN-01', 'CMP-02', 'CNV-01'])
  })

  it('HU-08-CA6/CA7: la vista por línea muestra el agregado y, al abrir la línea, sus activos', async () => {
    const user = userEvent.setup()
    render(<IndicadoresPagina />)
    await screen.findByText('360,0 h')

    await user.click(screen.getByRole('tab', { name: 'Por línea' }))
    expect(await screen.findByText('270,0 h')).toBeInTheDocument()
    expect(screen.getByText('Planta Alicante › Pintura')).toBeInTheDocument()

    indicadoresActivos.mockClear()
    await user.click(screen.getByRole('button', { name: /expand/i }))

    await waitFor(() => expect(indicadoresActivos).toHaveBeenCalledWith(expect.objectContaining({ lineaId: 2 })))
    expect(await screen.findByText('PRN-01 — Prensa')).toBeInTheDocument()
  })

  it('HU-08-CA6: mientras llega la vista por línea no se muestran las filas de la vista por activo', async () => {
    const user = userEvent.setup()
    let responder
    indicadoresLineas.mockReturnValue(new Promise((resolver) => (responder = resolver)))
    render(<IndicadoresPagina />)
    await screen.findByText('360,0 h')

    await user.click(screen.getByRole('tab', { name: 'Por línea' }))

    expect(screen.queryByText('360,0 h')).toBeNull()
    responder(LINEAS)
    expect(await screen.findByText('270,0 h')).toBeInTheDocument()
    expect(screen.queryByText('120,0 h')).toBeNull()
  })

  it('HU-08-CA8: al cambiar el periodo se vuelven a pedir los indicadores con las nuevas fechas', async () => {
    const user = userEvent.setup()
    render(<IndicadoresPagina />)
    await screen.findByText('360,0 h')

    await user.click(screen.getByRole('button', { name: 'Últimos 30 días' }))

    await waitFor(() =>
      expect(indicadoresActivos).toHaveBeenLastCalledWith({
        desde: dayjs().subtract(30, 'day').format('YYYY-MM-DD'),
        hasta: dayjs().format('YYYY-MM-DD'),
        plantaId: undefined,
      }),
    )
  })

  it('HU-08-CA9: si el periodo no es válido se muestra el mensaje del servidor', async () => {
    indicadoresActivos.mockRejectedValue(
      new ErrorApi({ estado: 400, codigo: 'VALIDACION', mensaje: 'El periodo no es válido.', campos: { hasta: 'x' } }),
    )
    render(<IndicadoresPagina />)
    expect(await screen.findByText('El periodo no es válido.')).toBeInTheDocument()
  })

  it('HU-08-CA10: al elegir una planta se piden solo sus indicadores', async () => {
    const user = userEvent.setup()
    render(<IndicadoresPagina />)
    await screen.findByText('360,0 h')

    await user.click(screen.getByRole('combobox'))
    await user.click(await screen.findByText('Planta Elche'))

    await waitFor(() => expect(indicadoresActivos).toHaveBeenLastCalledWith(expect.objectContaining({ plantaId: 9 })))
  })

  it('HU-08-CA12: un acceso denegado muestra el mensaje del servidor', async () => {
    indicadoresActivos.mockRejectedValue(
      new ErrorApi({ estado: 403, codigo: 'ACCESO_DENEGADO', mensaje: 'No tiene permiso para esta operación.' }),
    )
    render(<IndicadoresPagina />)
    expect(await screen.findByText('No tiene permiso para esta operación.')).toBeInTheDocument()
  })
})

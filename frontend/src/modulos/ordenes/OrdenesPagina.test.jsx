import './entornoPruebas.js'
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { vi } from 'vitest'
import OrdenesPagina from './OrdenesPagina.jsx'
import * as api from '../../api/ordenes.js'
import { HOY, carga, orden, pagina } from './datosPrueba.js'

vi.mock('../../api/ordenes.js')

function preparar(ordenes, { sinAsignar = 0, cargas = [carga(10, 'Ana López', 25)] } = {}) {
  vi.mocked(api.carga).mockResolvedValue(cargas)
  vi.mocked(api.listar).mockImplementation(async ({ sinTecnico, tamano }) =>
    tamano === 1 ? { ...pagina([]), totalElementos: sinAsignar } : pagina(sinTecnico ? ordenes.filter((o) => !o.tecnico) : ordenes),
  )
}

describe('Órdenes y carga', () => {
  beforeEach(() => vi.resetAllMocks())

  it('HU-03-CA1: «Generar órdenes» pide confirmación y muestra el resumen con las cifras', async () => {
    preparar([])
    vi.mocked(api.generar).mockResolvedValue({
      ordenesCreadas: [orden({ id: 7, prioridad: 'ALTA' }), orden({ id: 8, tecnico: null })],
      planesRevisados: 7,
      planesConOrdenAbierta: 4,
      avisos: [],
    })
    render(<OrdenesPagina hoy={HOY} />)

    await userEvent.click(screen.getByRole('button', { name: /Generar órdenes/ }))
    await userEvent.click(await screen.findByRole('button', { name: 'Generar' }))

    const dialogo = (await screen.findByText('Resultado de la generación')).closest('.ant-modal')
    expect(api.generar).toHaveBeenCalledTimes(1)
    expect(within(dialogo).getByText('Creadas').closest('.ant-statistic')).toHaveTextContent('2')
    expect(within(dialogo).getByText('Planes revisados').closest('.ant-statistic')).toHaveTextContent('7')
    expect(within(dialogo).getByText('Ya con orden abierta').closest('.ant-statistic')).toHaveTextContent('4')
    expect(within(dialogo).getByText(/OT-8 · PRN-01/)).toHaveTextContent('Sin asignar')
  })

  it('HU-03-CA16: los avisos de sobrecarga de la generación aparecen en un aviso destacado', async () => {
    preparar([])
    vi.mocked(api.generar).mockResolvedValue({
      ordenesCreadas: [orden({ id: 9 })],
      planesRevisados: 1,
      planesConOrdenAbierta: 0,
      avisos: ['OT-9 asignada a Ana López: 105 % de ocupación en la semana del 09/11/2026.'],
    })
    render(<OrdenesPagina hoy={HOY} />)

    await userEvent.click(screen.getByRole('button', { name: /Generar órdenes/ }))
    await userEvent.click(await screen.findByRole('button', { name: 'Generar' }))

    const dialogo = (await screen.findByText('Resultado de la generación')).closest('.ant-modal')
    expect(within(dialogo).getByRole('alert')).toHaveTextContent('105 % de ocupación')
  })

  it('HU-03-CA3: sin planes nuevos el resumen indica 0 creadas y los que ya tenían orden abierta', async () => {
    preparar([])
    vi.mocked(api.generar).mockResolvedValue({ ordenesCreadas: [], planesRevisados: 6, planesConOrdenAbierta: 6, avisos: [] })
    render(<OrdenesPagina hoy={HOY} />)

    await userEvent.click(screen.getByRole('button', { name: /Generar órdenes/ }))
    await userEvent.click(await screen.findByRole('button', { name: 'Generar' }))

    const dialogo = (await screen.findByText('Resultado de la generación')).closest('.ant-modal')
    expect(within(dialogo).getByText('Creadas').closest('.ant-statistic')).toHaveTextContent('0')
    expect(within(dialogo).getByText('Ya con orden abierta').closest('.ant-statistic')).toHaveTextContent('6')
  })

  it('HU-03-CA6: la lista muestra prioridad con su color, ubicación, «Retrasada» y «Sin asignar»', async () => {
    preparar(
      [
        orden({ id: 1, prioridad: 'CRITICA', tipo: 'CORRECTIVA', tecnico: null }),
        orden({ id: 2, prioridad: 'BAJA', retrasada: true, fechaProgramada: '2026-11-09' }),
      ],
      { sinAsignar: 1 },
    )
    render(<OrdenesPagina hoy={HOY} />)

    const fila1 = await screen.findByTestId('orden-1')
    expect(within(fila1).getByText('Crítica')).toHaveClass('ant-tag-red')
    expect(within(fila1).getByText('Sin asignar')).toBeInTheDocument()
    expect(within(fila1).getByText(/Planta Norte › Línea A · Nave 1/)).toBeInTheDocument()
    const fila2 = screen.getByTestId('orden-2')
    expect(within(fila2).getByText('Baja')).toHaveClass('ant-tag-green')
    expect(within(fila2).getByText('Retrasada')).toBeInTheDocument()
    expect(within(screen.getByTestId('carga-sin-asignar')).getByText('1')).toBeInTheDocument()
    expect(api.carga).toHaveBeenCalledWith('2026-11-09')
  })

  it('HU-03-CA22: una orden de un activo de baja muestra la etiqueta y solo permite cancelar', async () => {
    preparar([orden({ id: 3, activoDeBaja: true })])
    render(<OrdenesPagina hoy={HOY} />)

    const fila = await screen.findByTestId('orden-3')
    expect(within(fila).getByText('Activo de baja')).toBeInTheDocument()
    expect(within(fila).getByRole('button', { name: 'Reajustar OT-3' })).toBeDisabled()
    expect(within(fila).getByRole('button', { name: 'Cancelar OT-3' })).toBeEnabled()
  })

  it('HU-03-CA11: una orden cerrada no tiene acciones; una en curso no se reajusta ni se cancela', async () => {
    preparar([orden({ id: 4, estado: 'COMPLETADA' }), orden({ id: 5, estado: 'EN_CURSO' })])
    render(<OrdenesPagina hoy={HOY} />)

    const cerrada = await screen.findByTestId('orden-4')
    expect(within(cerrada).queryByRole('button', { name: /Reajustar|Cancelar/ })).toBeNull()
    const enCurso = screen.getByTestId('orden-5')
    expect(within(enCurso).getByRole('button', { name: 'Reajustar OT-5' })).toBeDisabled()
    expect(within(enCurso).queryByRole('button', { name: 'Cancelar OT-5' })).toBeNull()
  })

  it('HU-03-CA8: cambiar de semana vuelve a pedir la carga de la semana nueva y la vista «Semana» coloca cada orden en su día', async () => {
    preparar([orden({ id: 6, fechaProgramada: '2026-11-13' })])
    render(<OrdenesPagina hoy={HOY} />)
    await screen.findByTestId('orden-6')

    await userEvent.click(screen.getByText('Semana'))
    expect(within(screen.getByTestId('dia-2026-11-13')).getByTestId('semana-orden-6')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Semana siguiente' }))
    await waitFor(() => expect(api.carga).toHaveBeenCalledWith('2026-11-16'))
  })
})
